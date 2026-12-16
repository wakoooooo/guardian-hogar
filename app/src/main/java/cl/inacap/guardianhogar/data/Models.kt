package cl.inacap.guardianhogar.data

/** Lectura recibida del Nodo 1 (ESP32). */
data class Telemetry(
    val gas: Int,
    val temp: Double,
    val hum: Double,
    val extractor: Boolean,
    val alarm: Boolean,
    val warn: Boolean,       // prealarma: gas elevado bajo el umbral de emergencia (firmware ER03)
    val dhtOk: Boolean,      // false si el DHT22 falló 3 lecturas seguidas (firmware ER03)
    val buzzerOn: Boolean,
    val intervalS: Int,
    val ts: Long,            // epoch (s) según el ESP32 (0 = sin hora)
    val rssi: Int,
    val src: String,
    val seq: Long,
    val buffered: Boolean,   // true = venía del buffer offline del ESP32
    val receivedAt: Long = System.currentTimeMillis()
)

enum class Role(val label: String) { ADMIN("Administrador"), OBSERVADOR("Observador") }

data class Member(val email: String, val nombre: String, val role: Role)

sealed class MemberState {
    data object SignedOut : MemberState()
    data object Loading : MemberState()
    data class Unverified(val email: String) : MemberState()
    data class Denied(val email: String, val reason: String) : MemberState()
    data class Ok(val member: Member) : MemberState()
}

enum class ConnState(val label: String) {
    DESCONECTADO("Desconectado"), CONECTANDO("Conectando…"), CONECTADO("Conectado (TLS)")
}

data class LogEntry(val time: Long, val dir: String, val text: String)

data class Lectura(
    val id: String,
    val gas: Int,
    val temp: Double,
    val hum: Double,
    val ext: Boolean,
    val alarm: Boolean,
    val ts: Long
)

data class Evento(
    val id: String,
    val tipo: String,
    val detalle: String,
    val autorNombre: String,
    val autorEmail: String,
    val tsMs: Long
)

data class HistorialState(val lecturas: List<Lectura> = emptyList(), val pendientes: Boolean = false)
