package cl.inacap.guardianhogar.ui.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Canario en pixel art de 24×24 dibujado en código (sin imágenes): nítido en cualquier densidad
 * de pantalla y fácil de animar cambiando píxeles. La mitad izquierda se refleja para formar el cuerpo.
 *
 *  o contorno · y plumas · l pecho · s ala · b/d pico · e ojo · w brillo · c/h mejillas · f patas
 */
object CanarySprite {
    const val GRID = 24

    private val LEFT = arrayOf(
        "............", "............", "............", "............",
        "........oooo", "......ooyyyy", ".....oyyyyyy", "....oyyyyyyy",
        "...oyyyyyyyy", "...oyyyyyyyy", "..oyyyyyyyyy", "..oyyyyyyyyy",
        "..oyyyyyyyyy", ".oyyyyyyyyyy", ".oyyyyyyylll", ".osoyyyyllll",
        ".ossoyyyllll", ".osssoylllll", "..ossoylllll", "..oosoyyllll",
        "...ooyyyyyll", ".....oooyyyy", ".......ooooo", "............"
    )
    private val BASE: Array<CharArray> = Array(GRID) { (LEFT[it] + LEFT[it].reversed()).toCharArray() }

    private val NORMAL = mapOf(
        'o' to Color(0xFF3B2A14), 'y' to Color(0xFFF4C430), 'l' to Color(0xFFFBE38A), 's' to Color(0xFFD6A01B),
        'b' to Color(0xFFE8892B), 'd' to Color(0xFFB05C18), 'e' to Color(0xFF3B2A14), 'w' to Color(0xFFFFFFFF),
        'c' to Color(0xFFF29A8E), 'h' to Color(0xFFE2505A), 'f' to Color(0xFFC9762A), 'z' to Color(0xFF8A8478),
        'r' to Color(0xFFB3322A), 'a' to Color(0xFF6EAADC), 'g' to Color(0xFFB9AF9E), 'k' to Color(0xFFD9D1C3)
    )
    // Dormido / sin conexión: colores apagados para que se note de un vistazo
    private val MUTED = NORMAL + mapOf(
        'y' to Color(0xFFE2CC86), 'l' to Color(0xFFF1E6C2), 's' to Color(0xFFC6B172), 'b' to Color(0xFFD29A66)
    )

    enum class Eyes { OPEN, CLOSED, HAPPY, WIDE, TIRED }
    enum class Beak { CLOSED, OPEN, SMALL }

    data class Frame(
        val eyes: Eyes,
        val beak: Beak,
        val worried: Boolean = false,
        val scared: Boolean = false,
        val cheeks: Char? = 'c',
        val crestSway: Int = 0,
        val muted: Boolean = false
    )

    fun frameFor(mood: Mood, blink: Boolean, petting: Boolean, crestSway: Int = 0): Frame {
        if (petting) return Frame(Eyes.HAPPY, Beak.OPEN, cheeks = 'h', crestSway = crestSway)
        val f = when (mood) {
            Mood.TRANQUILO -> Frame(Eyes.OPEN, Beak.CLOSED)
            Mood.INQUIETO -> Frame(Eyes.OPEN, Beak.SMALL, worried = true, cheeks = null)
            Mood.ALARMA -> Frame(Eyes.WIDE, Beak.OPEN, scared = true, cheeks = null)
            Mood.CALOR -> Frame(Eyes.TIRED, Beak.OPEN, cheeks = 'h')
            Mood.FRIO -> Frame(Eyes.TIRED, Beak.SMALL, cheeks = 'c')
            Mood.HUMEDO -> Frame(Eyes.TIRED, Beak.CLOSED, worried = true, cheeks = 'c')
            Mood.SIN_SENSOR -> Frame(Eyes.OPEN, Beak.SMALL, worried = true, cheeks = null)
            Mood.DURMIENDO, Mood.SIN_INTERNET -> Frame(Eyes.CLOSED, Beak.CLOSED, cheeks = null, muted = true)
            Mood.ESPERANDO -> Frame(Eyes.OPEN, Beak.CLOSED, cheeks = null)
        }.copy(crestSway = crestSway)
        // Parpadeo: solo con los ojos abiertos (no en alarma, para transmitir alerta)
        return if (blink && (f.eyes == Eyes.OPEN || f.eyes == Eyes.TIRED)) f.copy(eyes = Eyes.CLOSED) else f
    }

    private fun build(frame: Frame): Array<CharArray> {
        val g = Array(GRID) { BASE[it].copyOf() }
        fun put(x: Int, y: Int, c: Char) { if (x in 0 until GRID && y in 0 until GRID) g[y][x] = c }

        // Mechón de plumas (se mece con el viento del extractor)
        val s = frame.crestSway
        listOf(12 to 1, 13 to 1).forEach { (x, y) -> put(x + s, y, 'o') }
        put(11 + s, 2, 'o'); put(12 + s, 2, 'y'); put(13 + s, 2, 'y'); put(14 + s, 2, 'o')
        put(10, 3, 'o'); put(11, 3, 'y'); put(12, 3, 'y'); put(13, 3, 'o')
        put(11, 4, 'y'); put(12, 4, 'y')

        for (ex in intArrayOf(7, 15)) when (frame.eyes) {
            Eyes.OPEN -> { for (y in 10..12) { put(ex, y, 'e'); put(ex + 1, y, 'e') }; put(ex, 10, 'w') }
            Eyes.CLOSED -> { put(ex, 12, 'e'); put(ex + 1, 12, 'e') }
            Eyes.HAPPY -> { put(ex, 11, 'e'); put(ex + 1, 11, 'e'); put(ex - 1, 12, 'e'); put(ex + 2, 12, 'e') }
            Eyes.TIRED -> { put(ex, 11, 'o'); put(ex + 1, 11, 'o'); put(ex, 12, 'e'); put(ex + 1, 12, 'e') }
            Eyes.WIDE -> {
                for (y in 9..12) for (x in ex - 1..ex + 2) put(x, y, 'w')
                put(ex, 11, 'e'); put(ex + 1, 11, 'e')
                put(ex - 1, 9, 'o'); put(ex + 2, 9, 'o')
            }
        }
        if (frame.worried) {
            put(6, 8, 'o'); put(7, 8, 'o'); put(8, 7, 'o')
            put(17, 8, 'o'); put(16, 8, 'o'); put(15, 7, 'o')
        }
        if (frame.scared) {
            put(6, 7, 'o'); put(7, 7, 'o'); put(8, 6, 'o')
            put(17, 7, 'o'); put(16, 7, 'o'); put(15, 6, 'o')
        }
        when (frame.beak) {
            Beak.CLOSED -> { put(11, 13, 'b'); put(12, 13, 'b'); put(11, 14, 'd'); put(12, 14, 'd') }
            Beak.OPEN -> { put(11, 13, 'b'); put(12, 13, 'b'); put(11, 14, 'o'); put(12, 14, 'o'); put(11, 15, 'b'); put(12, 15, 'b') }
            Beak.SMALL -> { put(11, 13, 'b'); put(12, 13, 'd') }
        }
        frame.cheeks?.let { c -> for (x in intArrayOf(5, 6, 17, 18)) put(x, 13, c) }
        return g
    }

    /**
     * Dibuja el canario. [bob] sube el cuerpo 1 píxel (respiración) dejando las patas en su lugar;
     * [shakeX] lo desplaza en horizontal (susto o frío).
     */
    fun DrawScope.drawCanary(frame: Frame, px: Float, origin: Offset, bob: Int, shakeX: Int) {
        val pal = if (frame.muted) MUTED else NORMAL
        val g = build(frame)
        val cell = Size(px, px)
        for (y in 0 until GRID) for (x in 0 until GRID) {
            val ch = g[y][x]
            if (ch == '.') continue
            val color = pal[ch] ?: continue
            drawRect(color, Offset(origin.x + (x + shakeX) * px, origin.y + (y - bob) * px), cell)
        }
        // Patas (fijas al suelo)
        val feet = pal.getValue('f')
        for (x in intArrayOf(8, 9, 14, 15)) drawRect(feet, Offset(origin.x + x * px, origin.y + 23 * px), cell)
        for (x in intArrayOf(9, 14)) drawRect(feet, Offset(origin.x + x * px, origin.y + 22 * px), cell)
    }

    /** Dibuja un patrón de píxeles (filas de texto) en coordenadas de la grilla, admite valores negativos. */
    fun DrawScope.drawPattern(rows: Array<String>, gx: Int, gy: Int, px: Float, origin: Offset, alpha: Float = 1f) {
        val cell = Size(px, px)
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, ch ->
                val c = NORMAL[ch] ?: return@forEachIndexed
                drawRect(c, Offset(origin.x + (gx + x) * px, origin.y + (gy + y) * px), cell, alpha = alpha)
            }
        }
    }

    val HEART = arrayOf(".h.h.", "hhhhh", ".hhh.", "..h..")
    val ZED = arrayOf("zzzz", "..z.", ".z..", "zzzz")
    val QUESTION = arrayOf("ooo", "..o", ".oo", "...", ".o.")
    val BANG = arrayOf("r", "r", "r", ".", "r")
    val DROP = arrayOf(".a.", "aaa", ".a.")
    val CLOUD = arrayOf(".kkk.", "kkkkk", ".a.a.")
    val WIND = arrayOf("ggg")
    val SHIVER = arrayOf("a", ".", "a")
}
