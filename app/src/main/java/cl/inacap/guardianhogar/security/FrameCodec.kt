package cl.inacap.guardianhogar.security

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Protocolo de tramas seriales firmadas (idéntico al firmware del ESP32):
 *
 *     GH1|origen|seq|CMD|payload|hmac
 *
 * - hmac  = primeros 8 bytes (16 hex) de HMAC-SHA256(clave, "GH1|origen|seq|CMD|payload")
 * - seq   = contador estrictamente creciente por origen (anti-repetición / replay)
 * - CMD   = lista blanca de comandos; payload sin el carácter '|'
 */
object FrameCodec {
    const val PROTO = "GH1"
    private const val MAX_LEN = 300

    data class Frame(val src: String, val seq: Long, val cmd: String, val payload: String, val raw: String)

    sealed class Result {
        data class Ok(val frame: Frame) : Result()
        data class Rejected(val reason: String, val raw: String) : Result()
    }

    fun build(key: String, src: String, seq: Long, cmd: String, payload: String): String {
        require(!payload.contains('|') && !cmd.contains('|') && !src.contains('|')) { "Carácter '|' no permitido" }
        val body = "$PROTO|$src|$seq|$cmd|$payload"
        return "$body|${hmacHex(key, body)}"
    }

    fun parse(key: String, raw: String, guard: ReplayGuard?): Result {
        val line = raw.trim()
        if (line.isEmpty() || line.length > MAX_LEN) return Result.Rejected("longitud inválida", raw)
        val f = line.split('|')
        if (f.size != 6) return Result.Rejected("formato inválido", raw)
        if (f[0] != PROTO) return Result.Rejected("versión desconocida", raw)
        val seq = f[2].toLongOrNull() ?: return Result.Rejected("seq inválido", raw)
        val body = f.subList(0, 5).joinToString("|")
        val expected = hmacHex(key, body)
        // Comparación en tiempo constante
        if (!MessageDigest.isEqual(expected.toByteArray(), f[5].toByteArray())) {
            return Result.Rejected("HMAC inválido (trama alterada o clave distinta)", raw)
        }
        if (guard != null && !guard.accept(f[1], seq)) return Result.Rejected("repetición detectada (replay)", raw)
        return Result.Ok(Frame(f[1], seq, f[3], f[4], line))
    }

    fun hmacHex(key: String, msg: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val out = mac.doFinal(msg.toByteArray(Charsets.UTF_8))
        return out.take(8).joinToString("") { "%02x".format(it) }
    }
}

/** Acepta una trama solo si su seq es mayor que el último aceptado para ese origen. */
class ReplayGuard {
    private val last = HashMap<String, Long>()

    @Synchronized
    fun accept(src: String, seq: Long): Boolean {
        val prev = last[src]
        if (prev != null && seq <= prev) return false
        last[src] = seq
        if (last.size > 64) last.keys.firstOrNull()?.let { last.remove(it) }
        return true
    }
}
