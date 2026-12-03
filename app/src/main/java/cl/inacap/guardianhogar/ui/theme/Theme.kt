package cl.inacap.guardianhogar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Teal = Color(0xFF0F4C5C)
val Orange = Color(0xFFE36414)
val Danger = Color(0xFFC62828)
val Ok = Color(0xFF2E7D32)
val Warn = Color(0xFFF9A825)

private val Light = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Orange,
    onSecondary = Color.White,
    error = Danger,
    background = Color(0xFFF6F8F9),
    surface = Color.White,
    surfaceVariant = Color(0xFFE6EEF0)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF6FC3D6),
    secondary = Color(0xFFFF9F5A),
    error = Color(0xFFEF5350)
)

@Composable
fun GuardianTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
