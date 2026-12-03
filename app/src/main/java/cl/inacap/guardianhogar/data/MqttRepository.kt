package cl.inacap.guardianhogar.data

import android.util.Log
import cl.inacap.guardianhogar.BuildConfig
import cl.inacap.guardianhogar.security.FrameCodec
import com.hivemq.client.mqtt.MqttGlobalPublishFilter
import com.hivemq.client.mqtt.datatypes.MqttQos
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient
import com.hivemq.client.mqtt.mqtt3.Mqtt3Client
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Cliente MQTT 3.1.1 sobre TLS (puerto 8883) con:
 *  - verificación del certificado del broker con los certificados del sistema
 *  - reconexión automática con espera exponencial (1 s … 30 s)
 *  - cola local de comandos cuando no hay conexión (se envían al reconectar; los
 *    comandos con más de 60 s se descartan por seguridad, para no activar actuadores tarde)
 */
class MqttRepository {

    data class Incoming(val topic: String, val payload: String)
    private data class Pending(val topic: String, val cmd: String, val payload: String, val createdAt: Long)

    val clientId: String = "app-" + UUID.randomUUID().toString().take(8)
    val homeId: String = BuildConfig.HOME_ID
    private val base = "gh/$homeId/"
    val topicCmd = base + "cmd"
    val topicApp = base + "app"

    private val _state = MutableStateFlow(ConnState.DESCONECTADO)
    val state: StateFlow<ConnState> = _state

    private val _incoming = MutableSharedFlow<Incoming>(extraBufferCapacity = 128)
    val incoming: SharedFlow<Incoming> = _incoming

    private val _queued = MutableStateFlow(0)
    val queued: StateFlow<Int> = _queued

    /** Tramas enviadas (para el monitor serial de la app). */
    private val _sent = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val sent: SharedFlow<String> = _sent

    private val queue = ArrayDeque<Pending>()
    private var lastSeq = 0L
    private var started = false

    private val client: Mqtt3AsyncClient = Mqtt3Client.builder()
        .identifier(clientId)
        .serverHost(BuildConfig.MQTT_HOST)
        .serverPort(BuildConfig.MQTT_PORT)
        .sslWithDefaultConfig()
        .automaticReconnect()
            .initialDelay(1, TimeUnit.SECONDS)
            .maxDelay(30, TimeUnit.SECONDS)
            .applyAutomaticReconnect()
        .addConnectedListener {
            _state.value = ConnState.CONECTADO
            subscribe()
            flushQueue()
        }
        .addDisconnectedListener { ctx ->
            _state.value = if (started) ConnState.CONECTANDO else ConnState.DESCONECTADO
            Log.w(TAG, "Desconectado: ${ctx.cause.message}")
        }
        .buildAsync()

    init {
        client.publishes(MqttGlobalPublishFilter.ALL) { publish ->
            _incoming.tryEmit(Incoming(publish.topic.toString(), String(publish.payloadAsBytes, Charsets.UTF_8)))
        }
    }

    fun connect() {
        if (started) return
        started = true
        _state.value = ConnState.CONECTANDO
        var builder = client.connectWith().cleanSession(true).keepAlive(30)
        if (BuildConfig.MQTT_USER.isNotEmpty()) {
            builder = builder.simpleAuth()
                .username(BuildConfig.MQTT_USER)
                .password(BuildConfig.MQTT_PASS.toByteArray())
                .applySimpleAuth()
        }
        builder.send().whenComplete { _, err ->
            if (err != null) Log.w(TAG, "Conexión inicial fallida, se reintentará: ${err.message}")
        }
    }

    fun disconnect() {
        if (!started) return
        started = false
        client.disconnect()
        _state.value = ConnState.DESCONECTADO
    }

    private fun subscribe() {
        client.subscribeWith()
            .topicFilter(base + "#")
            .qos(MqttQos.AT_LEAST_ONCE)
            .send()
            .whenComplete { _, err -> if (err != null) Log.w(TAG, "Suscripción fallida", err) }
    }

    @Synchronized
    private fun nextSeq(): Long {
        lastSeq = maxOf(System.currentTimeMillis(), lastSeq + 1)
        return lastSeq
    }

    /**
     * Firma y publica un comando. Devuelve el seq si se envió, o null si quedó en cola (sin conexión).
     */
    fun sendCommand(topic: String, cmd: String, payload: String = ""): Long? {
        if (_state.value != ConnState.CONECTADO) {
            synchronized(queue) {
                if (queue.size >= 20) queue.removeFirst()
                queue.addLast(Pending(topic, cmd, payload, System.currentTimeMillis()))
                _queued.value = queue.size
            }
            return null
        }
        return publishNow(topic, cmd, payload)
    }

    private fun publishNow(topic: String, cmd: String, payload: String): Long {
        val seq = nextSeq()
        val frame = FrameCodec.build(BuildConfig.HMAC_KEY, clientId, seq, cmd, payload)
        client.publishWith()
            .topic(topic)
            .qos(MqttQos.AT_LEAST_ONCE)
            .payload(frame.toByteArray(Charsets.UTF_8))
            .send()
        _sent.tryEmit(frame)
        return seq
    }

    private fun flushQueue() {
        val pending = synchronized(queue) {
            val list = queue.toList()
            queue.clear()
            _queued.value = 0
            list
        }
        val now = System.currentTimeMillis()
        pending.filter { now - it.createdAt <= 60_000 }.forEach { publishNow(it.topic, it.cmd, it.payload) }
    }

    companion object { private const val TAG = "MqttRepo" }
}
