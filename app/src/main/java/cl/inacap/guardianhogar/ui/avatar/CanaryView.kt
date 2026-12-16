package cl.inacap.guardianhogar.ui.avatar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.inacap.guardianhogar.notify.Haptics
import cl.inacap.guardianhogar.ui.avatar.CanarySprite.drawCanary
import cl.inacap.guardianhogar.ui.avatar.CanarySprite.drawPattern
import cl.inacap.guardianhogar.ui.theme.LocalReduceMotion
import cl.inacap.guardianhogar.ui.theme.Motion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.random.Random

private const val TICK_MS = 120L     // reloj de animación "a pasos", como un tamagotchi
private const val PET_MS = 1400L

/**
 * Canario animado. Todo el movimiento depende de un único reloj de 120 ms que solo provoca
 * redibujar el Canvas (no recomponer la pantalla). Con "quitar animaciones" activo queda estático.
 */
@Composable
fun CanaryView(
    state: CanaryState,
    name: String,
    phrase: String,
    vibrate: Boolean,
    onPet: (accepted: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 232.dp
) {
    val context = LocalContext.current
    val reduce = LocalReduceMotion.current
    val scope = rememberCoroutineScope()

    val tick = remember { mutableIntStateOf(0) }
    var blink by remember { mutableStateOf(false) }
    var petting by remember { mutableStateOf(false) }
    var petStartTick by remember { mutableIntStateOf(0) }
    var pressed by remember { mutableStateOf(false) }

    LaunchedEffect(reduce) {
        if (reduce) return@LaunchedEffect
        while (true) { delay(TICK_MS); tick.intValue++ }
    }
    LaunchedEffect(reduce) {
        if (reduce) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(2600, 5600))
            blink = true; delay(140); blink = false
        }
    }

    // Respuesta inmediata al presionar (0.96), sin escalar desde 0 (Emil Kowalski)
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, Motion.fast(), label = "press")

    fun pet() {
        val accepted = state.mood != Mood.ALARMA
        onPet(accepted)
        if (!accepted) return
        if (vibrate) Haptics.purr(context)
        petStartTick = tick.intValue
        petting = true
        scope.launch { delay(PET_MS); petting = false }
    }

    Canvas(
        modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .pointerInput(state.mood) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { pet() }
                )
            }
            .clearAndSetSemantics {
                contentDescription = describeCanary(name, state, phrase)
                role = Role.Button
                onClick(label = "Acariciar a $name") { pet(); true }
            }
    ) {
        val t = tick.intValue
        // 28 unidades de alto: 24 del canario + espacio arriba para corazones, "Z" o "!"
        val px = floor(minOf(this.size.width / 26f, this.size.height / 28f))
        val origin = Offset((this.size.width - 24 * px) / 2f, this.size.height - 24 * px)
        val mood = state.mood
        val still = reduce

        val bob = if (still) 0 else when (mood) {
            Mood.ALARMA -> t % 2
            Mood.DURMIENDO, Mood.SIN_INTERNET -> (t / 8) % 2
            else -> (t / 5) % 2
        }
        val shake = if (still) 0 else when (mood) {
            Mood.ALARMA -> if (t % 2 == 0) -1 else 1
            Mood.FRIO -> if ((t / 2) % 5 == 0) (if (t % 2 == 0) -1 else 1) else 0
            else -> 0
        }
        val sway = if (state.extractorOn && !still && (t / 4) % 2 == 0) 1 else 0

        val frame = CanarySprite.frameFor(mood, blink, petting, sway)
        drawCanary(frame, px, origin, bob, shake)

        // Efectos según el estado
        when (mood) {
            Mood.ALARMA -> if (still || (t / 3) % 2 == 0) drawPattern(CanarySprite.BANG, 21, -2, px, origin)
            Mood.INQUIETO -> drawPattern(CanarySprite.DROP, 19, 4, px, origin)
            Mood.CALOR -> drawPattern(CanarySprite.DROP, 19, 4 + if (still) 0 else (t / 3) % 3, px, origin)
            Mood.HUMEDO -> drawPattern(CanarySprite.CLOUD, 17, -2, px, origin)
            Mood.FRIO -> if (still || (t / 3) % 2 == 0) {
                drawPattern(CanarySprite.SHIVER, -1, 12, px, origin)
                drawPattern(CanarySprite.SHIVER, 24, 12, px, origin)
            }
            Mood.SIN_SENSOR -> drawPattern(CanarySprite.QUESTION, 19, -3, px, origin)
            Mood.DURMIENDO, Mood.SIN_INTERNET -> {
                val rise = if (still) 0 else (t / 4) % 4
                drawPattern(CanarySprite.ZED, 18, 1 - rise, px, origin, alpha = 1f - rise * 0.2f)
            }
            Mood.ESPERANDO -> {
                val n = if (still) 3 else (t / 3) % 4
                for (i in 0 until n) drawPattern(arrayOf("z"), 17 + i * 2, 2, px, origin)
            }
            Mood.TRANQUILO -> Unit
        }
        // Extractor encendido: dos trazos de viento leves
        if (state.extractorOn && mood != Mood.DURMIENDO && mood != Mood.SIN_INTERNET) {
            val x = if (still) -3 else -6 + (t % 6)
            drawPattern(CanarySprite.WIND, x, 8, px, origin, alpha = 0.8f)
            drawPattern(CanarySprite.WIND, x - 2, 16, px, origin, alpha = 0.6f)
        }
        // Corazones de la caricia
        if (petting) {
            val up = if (still) 2 else ((t - petStartTick) / 2).coerceIn(0, 4)
            drawPattern(CanarySprite.HEART, 18, 2 - up, px, origin, alpha = 1f - up * 0.15f)
            if (up >= 1) drawPattern(CanarySprite.HEART, 1, 4 - up, px, origin, alpha = 0.85f - up * 0.15f)
        }
    }
}
