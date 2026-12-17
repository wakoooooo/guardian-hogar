package cl.inacap.guardianhogar.ui.avatar

import androidx.compose.ui.graphics.Color
import cl.inacap.guardianhogar.data.ConnState
import cl.inacap.guardianhogar.data.Telemetry
import cl.inacap.guardianhogar.ui.theme.Calm
import cl.inacap.guardianhogar.ui.theme.CalmSoft
import cl.inacap.guardianhogar.ui.theme.Caution
import cl.inacap.guardianhogar.ui.theme.CautionSoft
import cl.inacap.guardianhogar.ui.theme.Cool
import cl.inacap.guardianhogar.ui.theme.CoolSoft
import cl.inacap.guardianhogar.ui.theme.Danger
import cl.inacap.guardianhogar.ui.theme.DangerSoft
import cl.inacap.guardianhogar.ui.theme.Sleep
import cl.inacap.guardianhogar.ui.theme.SleepSoft

/**
 * Estado de ánimo del canario. Se deduce de la telemetría del ESP32 y del estado de la conexión,
 * en orden de prioridad: la seguridad (gas) siempre gana sobre el confort (temperatura, humedad).
 */
enum class Mood(val label: String, val tone: Color, val soft: Color) {
    ALARMA("Hay gas en la cocina", Danger, DangerSoft),
    INQUIETO("Atención: gas elevado", Caution, CautionSoft),
    SIN_INTERNET("Sin internet", Sleep, SleepSoft),
    DURMIENDO("Sensor sin señal", Sleep, SleepSoft),
    ESPERANDO("Buscando el sensor", Sleep, SleepSoft),
    SIN_SENSOR("Revisar sensor", Caution, CautionSoft),
    CALOR("Hace calor", Caution, CautionSoft),
    FRIO("Hace frío", Cool, CoolSoft),
    HUMEDO("Mucha humedad", Cool, CoolSoft),
    TRANQUILO("Todo en orden", Calm, CalmSoft)
}

object Comfort {
    const val HOT = 30.0
    const val COLD = 12.0
    const val HUMID = 75.0
}

data class CanaryState(
    val mood: Mood,
    val extractorOn: Boolean,
    val temp: Double?,
    val hum: Double?
)

fun deriveCanary(t: Telemetry?, conn: ConnState, nodeOnline: Boolean?, stale: Boolean): CanaryState {
    val temp = t?.temp?.takeIf { it > -90 && t.dhtOk }
    val hum = t?.hum?.takeIf { it >= 0 && t.dhtOk }
    val mood = when {
        conn == ConnState.DESCONECTADO -> Mood.SIN_INTERNET
        t == null && conn == ConnState.CONECTANDO -> Mood.ESPERANDO
        t == null -> if (nodeOnline == false) Mood.DURMIENDO else Mood.ESPERANDO
        nodeOnline == false || stale -> Mood.DURMIENDO
        t.alarm -> Mood.ALARMA
        t.warn -> Mood.INQUIETO
        !t.dhtOk -> Mood.SIN_SENSOR
        temp != null && temp >= Comfort.HOT -> Mood.CALOR
        temp != null && temp <= Comfort.COLD -> Mood.FRIO
        hum != null && hum >= Comfort.HUMID -> Mood.HUMEDO
        else -> Mood.TRANQUILO
    }
    // Si el nodo duerme no sabemos si el extractor sigue encendido: no se dibuja el viento
    val ext = t?.extractor == true && mood != Mood.DURMIENDO && mood != Mood.SIN_INTERNET
    return CanaryState(mood, ext, temp, hum)
}

/** Lo que dice el canario en su globo: lenguaje simple, una idea por frase, con acción concreta. */
fun phraseFor(s: CanaryState, variant: Int): String {
    val t = s.temp?.let { "%.0f °C".format(it) } ?: ""
    return when (s.mood) {
        Mood.ALARMA -> "¡Hay gas! Ya encendí el extractor. Abre las ventanas y no enciendas luces."
        Mood.INQUIETO -> "Siento un poco de gas. Revisa que las perillas de la cocina estén cerradas."
        Mood.SIN_INTERNET -> "Este teléfono no tiene internet. Te aviso apenas vuelva."
        Mood.DURMIENDO -> "No escucho al sensor de la cocina. ¿Estará desenchufado?"
        Mood.ESPERANDO -> "Buscando al sensor de la cocina…"
        Mood.SIN_SENSOR -> "No puedo sentir la temperatura. Revisa el sensor de la cocina."
        Mood.CALOR -> "Uf, hace calor en la cocina: $t."
        Mood.FRIO -> "Brr… la cocina está fría: $t."
        Mood.HUMEDO -> "El aire está muy húmedo. Abre un poco la ventana."
        Mood.TRANQUILO -> when {
            s.extractorOn -> "Todo bien. El extractor está funcionando."
            else -> listOf(
                "El aire de la cocina está limpio.",
                "Todo tranquilo por aquí.",
                "Estoy cuidando la cocina por ti."
            )[Math.floorMod(variant, 3)]
        }
    }
}

val petPhrases = listOf("¡Gracias! Me encanta que me cuides.", "Pío pío.", "¡Qué rico!", "Aquí sigo, atento.")

/** Descripción completa para TalkBack (lectores de pantalla). */
fun describeCanary(name: String, s: CanaryState, phrase: String): String =
    "$name, tu canario. Estado: ${s.mood.label}. Dice: $phrase" +
        (if (s.extractorOn) " El extractor está encendido." else "") +
        " Toca dos veces para acariciarlo."
