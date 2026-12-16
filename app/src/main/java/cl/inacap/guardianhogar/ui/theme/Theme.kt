package cl.inacap.guardianhogar.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import cl.inacap.guardianhogar.R

/*
 * Sistema de diseño ER03 – "papel y canario".
 * Paleta cálida y sobria: fondo crema, tinta café oscuro y un solo acento (amarillo canario).
 * Los estados usan colores apagados (verde musgo, ámbar, rojo ladrillo) para no alarmar sin motivo.
 */

// Superficies
val Paper = Color(0xFFF6F1E7)        // fondo
val Card = Color(0xFFFFFCF6)         // tarjetas
val Sunken = Color(0xFFEDE5D6)       // zonas hundidas / pistas
val Line = Color(0xFFE0D5C2)         // bordes de 1 dp (en lugar de sombras)

// Tinta
val Ink = Color(0xFF221B12)          // texto principal (contraste 15:1 sobre Paper)
val Ink2 = Color(0xFF5C5244)         // texto secundario (7:1)
val Ink3 = Color(0xFF857A69)         // ayudas y etiquetas (4.6:1)

// Acento
val Canary = Color(0xFFF2C230)
val CanaryDeep = Color(0xFF8A6500)   // texto sobre fondo claro con tono canario
val CanarySoft = Color(0xFFFBEFC4)

// Estados
val Calm = Color(0xFF3E7B4F)
val CalmSoft = Color(0xFFE3EEDC)
val Caution = Color(0xFFB86E0B)
val CautionSoft = Color(0xFFF8E7CC)
val Danger = Color(0xFFB3322A)
val DangerSoft = Color(0xFFF6DEDA)
val Sleep = Color(0xFF6E6A63)
val SleepSoft = Color(0xFFE9E5DE)
val Cool = Color(0xFF3F6F9E)
val CoolSoft = Color(0xFFDDE8F2)

// Compatibilidad con el código anterior (Modo técnico)
val Ok = Calm
val Warn = Caution
val Orange = Caution

val Atkinson = FontFamily(
    Font(R.font.atkinson_regular, FontWeight.Normal),
    Font(R.font.atkinson_bold, FontWeight.Bold)
)
val Pixel = FontFamily(Font(R.font.silkscreen, FontWeight.Normal))

private val Scheme = lightColorScheme(
    primary = Ink,
    onPrimary = Card,
    primaryContainer = CanarySoft,
    onPrimaryContainer = Ink,
    secondary = CanaryDeep,
    onSecondary = Card,
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Sunken,
    onSurfaceVariant = Ink2,
    surfaceContainerLowest = Card,
    surfaceContainerLow = Card,
    surfaceContainer = Card,
    surfaceContainerHigh = Card,
    surfaceContainerHighest = Sunken,
    outline = Line,
    outlineVariant = Line,
    error = Danger,
    onError = Card
)

// Tamaños generosos: el público objetivo incluye personas mayores.
private val Type = Typography(
    displaySmall = TextStyle(fontFamily = Atkinson, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = Atkinson, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = Atkinson, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = Atkinson, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp),
    titleMedium = TextStyle(fontFamily = Atkinson, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = Atkinson, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = Atkinson, fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = Atkinson, fontSize = 16.sp, lineHeight = 23.sp),
    bodySmall = TextStyle(fontFamily = Atkinson, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = Atkinson, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 22.sp),
    labelMedium = TextStyle(fontFamily = Atkinson, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = Atkinson, fontSize = 13.sp, lineHeight = 17.sp, letterSpacing = 0.2.sp)
)

/**
 * Movimiento (filosofía de Emil Kowalski): curvas ease-out marcadas, duraciones cortas (150–260 ms),
 * solo transform/opacidad, nunca escalar desde 0 y respeto total por "quitar animaciones" del sistema.
 */
object Motion {
    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    const val FAST = 160
    const val BASE = 220
    const val SLOW = 280
    fun <T> fast() = tween<T>(FAST, easing = EaseOut)
    fun <T> base() = tween<T>(BASE, easing = EaseOut)
    fun <T> slow() = tween<T>(SLOW, easing = EaseOut)
}

/** true cuando la persona desactivó las animaciones en Ajustes del sistema (accesibilidad). */
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun GuardianTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val reduce = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    CompositionLocalProvider(LocalReduceMotion provides reduce) {
        MaterialTheme(colorScheme = Scheme, typography = Type, content = content)
    }
}
