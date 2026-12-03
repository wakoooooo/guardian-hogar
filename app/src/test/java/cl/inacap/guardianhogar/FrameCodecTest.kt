package cl.inacap.guardianhogar

import cl.inacap.guardianhogar.security.FrameCodec
import cl.inacap.guardianhogar.security.ReplayGuard
import cl.inacap.guardianhogar.ui.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del protocolo seguro. Los vectores HMAC fueron calculados aparte (Python hmac/sha256). */
class FrameCodecTest {
    private val key = "clave-de-prueba"

    @Test fun hmacCoincideConVectorDeReferencia() {
        assertEquals("1da581909da3e271", FrameCodec.hmacHex(key, "GH1|app-1234abcd|1733250000000|EXT_ON|"))
        assertEquals("55b7d228a4ab950e", FrameCodec.hmacHex(key, "GH1|nodo1-a1b2c3|7|TEL|{\"gas\":2100,\"t\":24.0}"))
    }

    @Test fun tramaValidaSeAcepta() {
        val raw = FrameCodec.build(key, "nodo1-a1b2c3", 7, "TEL", "{\"gas\":2100,\"t\":24.0}")
        val r = FrameCodec.parse(key, raw, ReplayGuard())
        assertTrue(r is FrameCodec.Result.Ok)
        assertEquals("TEL", (r as FrameCodec.Result.Ok).frame.cmd)
    }

    @Test fun tramaAlteradaSeRechaza() {
        val raw = FrameCodec.build(key, "nodo1-a1b2c3", 7, "TEL", "{\"gas\":100}")
        val alterada = raw.replace("\"gas\":100", "\"gas\":999")
        assertTrue(FrameCodec.parse(key, alterada, null) is FrameCodec.Result.Rejected)
    }

    @Test fun claveDistintaSeRechaza() {
        val raw = FrameCodec.build("otra-clave", "app-1", 1, "EXT_OFF", "")
        assertTrue(FrameCodec.parse(key, raw, null) is FrameCodec.Result.Rejected)
    }

    @Test fun repeticionSeRechaza() {
        val guard = ReplayGuard()
        val raw = FrameCodec.build(key, "app-1", 10, "EXT_ON", "")
        assertTrue(FrameCodec.parse(key, raw, guard) is FrameCodec.Result.Ok)
        assertTrue(FrameCodec.parse(key, raw, guard) is FrameCodec.Result.Rejected)       // misma trama
        val vieja = FrameCodec.build(key, "app-1", 9, "EXT_ON", "")
        assertTrue(FrameCodec.parse(key, vieja, guard) is FrameCodec.Result.Rejected)     // seq anterior
    }

    @Test fun formatoInvalidoSeRechaza() {
        assertTrue(FrameCodec.parse(key, "hola", null) is FrameCodec.Result.Rejected)
        assertTrue(FrameCodec.parse(key, "GH2|a|1|X||0000000000000000", null) is FrameCodec.Result.Rejected)
        assertTrue(FrameCodec.parse(key, "x".repeat(400), null) is FrameCodec.Result.Rejected)
    }

    @Test fun politicaDeContrasenas() {
        assertFalse(MainViewModel.isStrongPassword("1234567"))
        assertFalse(MainViewModel.isStrongPassword("abcdefgh"))
        assertTrue(MainViewModel.isStrongPassword("gas2025seguro"))
    }
}
