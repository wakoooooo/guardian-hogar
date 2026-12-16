package cl.inacap.guardianhogar

import cl.inacap.guardianhogar.data.ConnState
import cl.inacap.guardianhogar.data.Telemetry
import cl.inacap.guardianhogar.ui.avatar.Mood
import cl.inacap.guardianhogar.ui.avatar.deriveCanary
import cl.inacap.guardianhogar.ui.screens.airLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifica que el canario refleje la telemetría con la prioridad correcta (seguridad antes que confort). */
class CanaryMoodTest {

    private fun t(
        gas: Int = 400, temp: Double = 22.0, hum: Double = 50.0, ext: Boolean = false,
        alarm: Boolean = false, warn: Boolean = false, dht: Boolean = true
    ) = Telemetry(gas, temp, hum, ext, alarm, warn, dht, false, 5, 0, -55, "nodo1", 1, false)

    private fun mood(x: Telemetry?, conn: ConnState = ConnState.CONECTADO, online: Boolean? = true, stale: Boolean = false) =
        deriveCanary(x, conn, online, stale).mood

    @Test fun tranquiloConAireLimpio() = assertEquals(Mood.TRANQUILO, mood(t()))

    @Test fun prealarmaPoneInquieto() = assertEquals(Mood.INQUIETO, mood(t(gas = 1600, warn = true)))

    @Test fun alarmaGanaSobreCalorYHumedad() =
        assertEquals(Mood.ALARMA, mood(t(gas = 2500, alarm = true, temp = 45.0, hum = 90.0, warn = false)))

    @Test fun nodoSinSenalDuerme() {
        assertEquals(Mood.DURMIENDO, mood(t(), online = false))
        assertEquals(Mood.DURMIENDO, mood(t(), stale = true))
    }

    @Test fun telefonoSinInternet() = assertEquals(Mood.SIN_INTERNET, mood(t(alarm = true), conn = ConnState.DESCONECTADO))

    @Test fun fallaDht() = assertEquals(Mood.SIN_SENSOR, mood(t(dht = false)))

    @Test fun confort() {
        assertEquals(Mood.CALOR, mood(t(temp = 31.0)))
        assertEquals(Mood.FRIO, mood(t(temp = 10.0)))
        assertEquals(Mood.HUMEDO, mood(t(hum = 80.0)))
    }

    @Test fun extractorSoloSiElNodoEstaDespierto() {
        assertTrue(deriveCanary(t(ext = true), ConnState.CONECTADO, true, false).extractorOn)
        assertFalse(deriveCanary(t(ext = true), ConnState.CONECTADO, false, false).extractorOn)
    }

    @Test fun nivelesDeAire() {
        assertEquals("Limpio", airLevel(800).word)
        assertEquals("Atención", airLevel(1500).word)
        assertEquals("Peligro", airLevel(2000).word)
    }
}
