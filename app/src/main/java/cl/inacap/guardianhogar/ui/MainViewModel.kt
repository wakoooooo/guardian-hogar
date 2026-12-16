package cl.inacap.guardianhogar.ui

import android.app.Application
import android.content.Context
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.guardianhogar.BuildConfig
import cl.inacap.guardianhogar.data.AppPrefs
import cl.inacap.guardianhogar.data.AuthRepository
import cl.inacap.guardianhogar.data.ConnState
import cl.inacap.guardianhogar.data.Evento
import cl.inacap.guardianhogar.data.FirestoreRepository
import cl.inacap.guardianhogar.data.HistorialState
import cl.inacap.guardianhogar.data.LogEntry
import cl.inacap.guardianhogar.data.Member
import cl.inacap.guardianhogar.data.MemberState
import cl.inacap.guardianhogar.data.MqttRepository
import cl.inacap.guardianhogar.data.Role
import cl.inacap.guardianhogar.data.Telemetry
import cl.inacap.guardianhogar.notify.AlertNotifier
import cl.inacap.guardianhogar.notify.Haptics
import cl.inacap.guardianhogar.security.FrameCodec
import cl.inacap.guardianhogar.security.ReplayGuard
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val auth = AuthRepository()
    private val fs = FirestoreRepository()
    val mqtt = MqttRepository()
    private val guard = ReplayGuard()
    private val key = BuildConfig.HMAC_KEY
    private val ctx: Context get() = getApplication()

    // ---------------------------------------------------------------- Preferencias locales (ER03)
    private val prefs = AppPrefs(app)
    val onboardingDone: StateFlow<Boolean> = prefs.onboardingDone
    val canaryName: StateFlow<String> = prefs.canaryName
    val vibrate: StateFlow<Boolean> = prefs.vibrate
    fun finishOnboarding(name: String) { prefs.setCanaryName(name); prefs.setOnboardingDone(true) }
    fun replayOnboarding() = prefs.setOnboardingDone(false)
    fun renameCanary(name: String) { prefs.setCanaryName(name); toast("Ahora se llama ${prefs.canaryName.value}") }
    fun setVibrate(on: Boolean) = prefs.setVibrate(on)

    // ---------------------------------------------------------------- Estado de sesión
    private val refreshUser = MutableStateFlow(0)

    val memberState: StateFlow<MemberState> = refreshUser.flatMapLatest { auth.userFlow() }
        .flatMapLatest { user ->
            when {
                user == null -> flowOf(MemberState.SignedOut)
                !auth.isVerified(user) -> flowOf(MemberState.Unverified(user.email ?: ""))
                else -> fs.memberFlow((user.email ?: "").lowercase())
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, MemberState.Loading)

    private val member: Member? get() = (memberState.value as? MemberState.Ok)?.member
    val isAdmin: Boolean get() = member?.role == Role.ADMIN

    val historial: StateFlow<HistorialState> = memberState.flatMapLatest {
        if (it is MemberState.Ok) fs.historialFlow() else flowOf(HistorialState())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HistorialState())

    val eventos: StateFlow<List<Evento>> = memberState.flatMapLatest {
        if (it is MemberState.Ok) fs.eventosFlow() else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val miembros: StateFlow<List<Member>> = memberState.flatMapLatest {
        if (it is MemberState.Ok) fs.membersFlow() else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ---------------------------------------------------------------- Estado IoT
    val connState: StateFlow<ConnState> = mqtt.state
    val queued: StateFlow<Int> = mqtt.queued

    private val _telemetry = MutableStateFlow<Telemetry?>(null)
    val telemetry: StateFlow<Telemetry?> = _telemetry.asStateFlow()

    private val _nodeOnline = MutableStateFlow<Boolean?>(null)
    val nodeOnline: StateFlow<Boolean?> = _nodeOnline.asStateFlow()

    private val _log = MutableStateFlow<List<LogEntry>>(emptyList())
    val serialLog: StateFlow<List<LogEntry>> = _log.asStateFlow()

    private val _lastLatency = MutableStateFlow<Long?>(null)
    val lastLatency: StateFlow<Long?> = _lastLatency.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _energySaver = MutableStateFlow(false)
    val energySaver: StateFlow<Boolean> = _energySaver.asStateFlow()

    private var lastSaved: Telemetry? = null
    private var alarmActive = false
    private var warnActive = false

    init {
        viewModelScope.launch {
            memberState.collect { st -> if (st is MemberState.Ok) mqtt.connect() else mqtt.disconnect() }
        }
        viewModelScope.launch { mqtt.incoming.collect { handleIncoming(it.topic, it.payload) } }
        viewModelScope.launch { mqtt.sent.collect { addLog("TX", it) } }
        viewModelScope.launch {
            var prev: ConnState? = null
            mqtt.state.collect { s ->
                if (prev != null && prev != s) addLog("SYS", "MQTT: ${s.label}")
                prev = s
            }
        }
    }

    private fun addLog(dir: String, text: String) {
        _log.update { (listOf(LogEntry(System.currentTimeMillis(), dir, text)) + it).take(120) }
    }

    private fun toast(msg: String) { _messages.tryEmit(msg) }

    // ---------------------------------------------------------------- Recepción
    private fun handleIncoming(topic: String, payload: String) {
        if (topic.endsWith("/estado")) {
            _nodeOnline.value = payload == "ONLINE"
            addLog("RX", "estado nodo: $payload")
            return
        }
        when (val r = FrameCodec.parse(key, payload, guard)) {
            is FrameCodec.Result.Rejected -> {
                // Nuestras propias tramas vuelven por la suscripción: el guard las marca como repetidas
                if (!r.raw.contains("|${mqtt.clientId}|")) addLog("ERR", "Rechazada: ${r.reason}")
            }
            is FrameCodec.Result.Ok -> {
                val f = r.frame
                if (f.src == mqtt.clientId) return
                addLog("RX", f.raw)
                runCatching { process(f) }.onFailure { addLog("ERR", "Payload inválido: ${it.message}") }
            }
        }
    }

    private fun process(f: FrameCodec.Frame) {
        when (f.cmd) {
            "TEL", "TELB" -> {
                val j = JSONObject(f.payload)
                val t = Telemetry(
                    gas = j.optInt("gas"),
                    temp = j.optDouble("t", -99.0),
                    hum = j.optDouble("h", -1.0),
                    extractor = j.optInt("ext") == 1,
                    alarm = j.optInt("alarm") == 1,
                    // Campos nuevos del firmware ER03; con el firmware anterior se deducen o se asumen correctos
                    warn = if (j.has("warn")) j.optInt("warn") == 1 else (j.optInt("alarm") == 0 && j.optInt("gas") >= GAS_WARN),
                    dhtOk = j.optInt("dht", 1) == 1,
                    buzzerOn = j.optInt("buz", 1) == 1,
                    intervalS = j.optInt("int", 5),
                    ts = j.optLong("ts"),
                    rssi = j.optInt("rssi"),
                    src = f.src,
                    seq = f.seq,
                    buffered = f.cmd == "TELB"
                )
                if (!t.buffered) {
                    _telemetry.value = t
                    _nodeOnline.value = true
                    if (t.alarm && !alarmActive) {
                        AlertNotifier.gasAlarm(ctx, t.gas)
                        if (prefs.vibrate.value) Haptics.alarm(ctx)
                    }
                    if (t.warn && !warnActive && !t.alarm) AlertNotifier.gasWarn(ctx)
                    if (!t.alarm && !t.warn && (alarmActive || warnActive)) AlertNotifier.gasNormal(ctx)
                    alarmActive = t.alarm
                    warnActive = t.warn
                }
                maybeSave(t)
            }
            "ACK" -> {
                val j = JSONObject(f.payload)
                val ref = j.optLong("ref")
                val ok = j.optInt("ok") == 1
                val msg = j.optString("msg")
                val latency = System.currentTimeMillis() - ref
                if (latency in 0..60_000) {
                    _lastLatency.value = latency
                    toast(if (ok) "Listo: ${friendlyAck(msg)}" else friendlyReject(msg))
                }
            }
            "EVT" -> {
                val j = JSONObject(f.payload)
                val nombre = j.optString("nombre")
                val detalle = j.optString("detalle")
                AlertNotifier.event(ctx, "Aviso de $nombre", detalle)
                toast("$nombre: $detalle")
            }
            "EXT_ON", "EXT_OFF", "BUZ_MUTE", "INTERVAL", "PING" ->
                addLog("SYS", "Otro dispositivo envió ${f.cmd}")
        }
    }

    /** Guarda en Firestore cada 30 s, o de inmediato si cambia el estado de alarma/extractor. */
    private fun maybeSave(t: Telemetry) {
        val last = lastSaved
        val save = t.buffered || last == null || last.alarm != t.alarm ||
            last.extractor != t.extractor || t.ts - last.ts >= 30
        if (save && t.ts > 0) {
            fs.saveLectura(t)
            if (!t.buffered) lastSaved = t
        }
    }

    // ---------------------------------------------------------------- Acciones IoT
    fun sendCommand(cmd: String, payload: String = "", label: String) {
        val m = member ?: return
        if (m.role != Role.ADMIN) { toast("Solo quien administra la casa puede hacer esto"); return }
        val seq = mqtt.sendCommand(mqtt.topicCmd, cmd, payload)
        if (seq == null) toast("Sin internet: lo enviaremos apenas vuelva la conexión")
        fs.logEvento("COMANDO", label, m)
    }

    /** Cualquier miembro puede atender la alarma: silencia el buzzer y avisa a los otros teléfonos. */
    fun attendAlarm() {
        val m = member ?: return
        mqtt.sendCommand(mqtt.topicCmd, "BUZ_MUTE")
        val nombre = m.nombre.replace("|", " ").replace("\"", "'")
        val evt = JSONObject().put("tipo", "ATENDIDA").put("nombre", nombre)
            .put("detalle", "$nombre está atendiendo la alarma de gas").toString()
        mqtt.sendCommand(mqtt.topicApp, "EVT", evt)
        fs.logEvento("ALARMA_ATENDIDA", "$nombre atendió la alarma", m)
        toast("Avisamos a tu familia que estás atendiendo")
    }

    fun sendNotice(text: String) {
        val m = member ?: return
        val clean = text.replace("|", " ").replace("\"", "'").take(80)
        if (clean.isBlank()) return
        val evt = JSONObject().put("tipo", "AVISO").put("nombre", m.nombre).put("detalle", clean).toString()
        mqtt.sendCommand(mqtt.topicApp, "EVT", evt)
        fs.logEvento("AVISO", clean, m)
    }

    fun ping() {
        val seq = mqtt.sendCommand(mqtt.topicCmd, "PING")
        if (seq == null) toast("Sin conexión con el broker")
    }

    fun setInterval(seconds: Int) = sendCommand("INTERVAL", seconds.toString(), "Intervalo de reporte: $seconds s")

    fun setEnergySaver(on: Boolean) {
        if (!isAdmin) { toast("Solo el administrador cambia el modo de energía"); return }
        _energySaver.value = on
        setInterval(if (on) 30 else 5)
    }

    fun addMember(email: String, nombre: String, role: Role) {
        if (!isAdmin) return
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) { toast("Correo inválido"); return }
        viewModelScope.launch {
            runCatching { fs.addMember(email, nombre.ifBlank { email }, role) }
                .onSuccess { member?.let { m -> fs.logEvento("MIEMBRO", "Agregó a $email (${role.label})", m) }; toast("Miembro agregado") }
                .onFailure { toast("No se pudo agregar: ${it.message}") }
        }
    }

    // ---------------------------------------------------------------- Autenticación
    private fun runAuth(block: suspend () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            try { block() } catch (e: Exception) { toast(authError(e)) } finally { _busy.value = false }
        }
    }

    private fun authError(e: Exception): String = when (e) {
        is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" -> "Correo o contraseña incorrectos"
            "ERROR_EMAIL_ALREADY_IN_USE" -> "Ese correo ya tiene cuenta"
            "ERROR_WEAK_PASSWORD" -> "Contraseña débil"
            "ERROR_TOO_MANY_REQUESTS" -> "Demasiados intentos. Espera unos minutos."
            else -> e.message ?: "Error de autenticación"
        }
        is androidx.credentials.exceptions.GetCredentialCancellationException -> "Inicio con Google cancelado"
        is androidx.credentials.exceptions.NoCredentialException -> "No hay cuentas de Google en este teléfono. Agrega una en Ajustes del sistema."
        else -> e.message ?: "Error"
    }

    fun signIn(email: String, password: String) {
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) { toast("Correo inválido"); return }
        if (password.isEmpty()) { toast("Ingresa tu contraseña"); return }
        runAuth { auth.signInEmail(email, password) }
    }

    fun register(email: String, password: String, nombre: String) {
        if (nombre.isBlank()) { toast("Ingresa tu nombre"); return }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) { toast("Correo inválido"); return }
        if (!isStrongPassword(password)) { toast("La contraseña debe tener 8+ caracteres, letras y números"); return }
        runAuth { auth.register(email, password, nombre); toast("Cuenta creada. Revisa tu correo para verificarla.") }
    }

    fun signInGoogle(activityContext: Context) = runAuth { auth.signInWithGoogle(activityContext) }

    fun checkVerified() = runAuth {
        val u = auth.reload()
        if (u != null && auth.isVerified(u)) refreshUser.value++ else toast("Aún no verificas tu correo")
    }

    fun resendVerification() = runAuth { auth.resendVerification(); toast("Correo de verificación reenviado") }

    fun signOut(context: Context) {
        viewModelScope.launch {
            member?.let { fs.logEvento("SESION", "Cerró sesión", it) }
            mqtt.disconnect()
            auth.signOut(context)
            _telemetry.value = null
            _log.value = emptyList()
        }
    }

    override fun onCleared() {
        mqtt.disconnect()
        super.onCleared()
    }

    /** Traduce las confirmaciones técnicas del nodo a lenguaje simple. */
    private fun friendlyAck(msg: String): String = when {
        msg.contains("pong", true) -> "el sensor de la cocina responde"
        msg.contains("temperatura", true) -> "sigue encendido porque hace mucho calor"
        msg.contains("silenc", true) -> "alarma sonora silenciada"
        msg.contains("intervalo", true) -> "frecuencia de lectura actualizada"
        else -> msg
    }

    private fun friendlyReject(msg: String): String = when {
        msg.contains("emergencia", true) -> "Por seguridad, el extractor no se apaga mientras haya gas"
        msg.contains("vencida", true) -> "La orden llegó tarde y se descartó por seguridad. Inténtalo otra vez."
        else -> "No se pudo: $msg"
    }

    companion object {
        const val GAS_WARN = 1500
        const val GAS_ALARM = 2000
        fun isStrongPassword(p: String) = p.length >= 8 && p.any { it.isLetter() } && p.any { it.isDigit() }
    }
}
