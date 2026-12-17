package cl.inacap.guardianhogar.ui.screens

import androidx.compose.ui.graphics.Color
import cl.inacap.guardianhogar.data.Telemetry
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.avatar.Comfort
import cl.inacap.guardianhogar.ui.theme.Calm
import cl.inacap.guardianhogar.ui.theme.CalmSoft
import cl.inacap.guardianhogar.ui.theme.Caution
import cl.inacap.guardianhogar.ui.theme.CautionSoft
import cl.inacap.guardianhogar.ui.theme.Cool
import cl.inacap.guardianhogar.ui.theme.Danger
import cl.inacap.guardianhogar.ui.theme.DangerSoft
import cl.inacap.guardianhogar.ui.theme.Ink

/*
 * Traducciones de datos técnicos a lenguaje simple. El número exacto sigue visible en "Mi casa",
 * pero lo primero que se lee es una palabra que cualquier persona entiende.
 */

data class Level(val word: String, val tone: Color, val soft: Color)

fun airLevel(gas: Int?, warn: Boolean = false, alarm: Boolean = false): Level = when {
    gas == null -> Level("Sin datos", Ink, CalmSoft)
    alarm || gas >= MainViewModel.GAS_ALARM -> Level("Peligro", Danger, DangerSoft)
    warn || gas >= MainViewModel.GAS_WARN -> Level("Atención", Caution, CautionSoft)
    else -> Level("Limpio", Calm, CalmSoft)
}

fun tempWord(t: Double?): Pair<String, Color> = when {
    t == null -> "Sin datos" to Ink
    t >= 40 -> "Muy caluroso" to Danger
    t >= Comfort.HOT -> "Caluroso" to Caution
    t <= Comfort.COLD -> "Frío" to Cool
    else -> "Agradable" to Calm
}

fun humWord(h: Double?): Pair<String, Color> = when {
    h == null -> "Sin datos" to Ink
    h >= Comfort.HUMID -> "Muy húmeda" to Cool
    h < 30 -> "Seca" to Caution
    else -> "Normal" to Calm
}

fun wifiWord(rssi: Int?): String = when {
    rssi == null || rssi == 0 -> "Sin datos"
    rssi >= -60 -> "Buena"
    rssi >= -75 -> "Regular"
    else -> "Débil"
}

fun agoText(seconds: Long?): String = when {
    seconds == null -> "sin lecturas todavía"
    seconds < 5 -> "recién"
    seconds < 60 -> "hace $seconds s"
    seconds < 3600 -> "hace ${seconds / 60} min"
    else -> "hace más de una hora"
}

fun Telemetry.tempOrNull(): Double? = temp.takeIf { it > -90 && dhtOk }
fun Telemetry.humOrNull(): Double? = hum.takeIf { it >= 0 && dhtOk }

/**
 * Respaldo del aviso "offline" (LWT de MQTT): el nodo se considera "sin señal" si pasan 6 intervalos
 * (mínimo 60 s) sin lecturas. Es holgado porque un simulador o una WiFi lenta pueden atrasar envíos.
 */
fun isStale(t: Telemetry?, now: Long): Boolean {
    if (t == null) return false
    val limit = maxOf(60, t.intervalS * 6)
    return (now - t.receivedAt) / 1000 > limit
}
