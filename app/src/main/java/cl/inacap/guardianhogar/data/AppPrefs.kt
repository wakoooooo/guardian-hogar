package cl.inacap.guardianhogar.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Preferencias locales del teléfono (no son datos sensibles): bienvenida vista, nombre del canario
 * y vibración. Se guardan en SharedPreferences privadas de la app (excluidas del respaldo en la nube).
 */
class AppPrefs(context: Context) {
    private val sp = context.getSharedPreferences("preferencias", Context.MODE_PRIVATE)

    private val _onboardingDone = MutableStateFlow(sp.getBoolean(KEY_ONBOARDING, false))
    val onboardingDone: StateFlow<Boolean> = _onboardingDone.asStateFlow()

    private val _canaryName = MutableStateFlow(sp.getString(KEY_NAME, DEFAULT_NAME) ?: DEFAULT_NAME)
    val canaryName: StateFlow<String> = _canaryName.asStateFlow()

    private val _vibrate = MutableStateFlow(sp.getBoolean(KEY_VIBRATE, true))
    val vibrate: StateFlow<Boolean> = _vibrate.asStateFlow()

    fun setOnboardingDone(done: Boolean) {
        sp.edit { putBoolean(KEY_ONBOARDING, done) }
        _onboardingDone.value = done
    }

    fun setCanaryName(name: String) {
        val clean = sanitizeName(name)
        sp.edit { putString(KEY_NAME, clean) }
        _canaryName.value = clean
    }

    fun setVibrate(on: Boolean) {
        sp.edit { putBoolean(KEY_VIBRATE, on) }
        _vibrate.value = on
    }

    companion object {
        const val DEFAULT_NAME = "Piñón"
        const val MAX_NAME = 14
        private const val KEY_ONBOARDING = "bienvenida_vista"
        private const val KEY_NAME = "nombre_canario"
        private const val KEY_VIBRATE = "vibracion"

        /** Solo letras, números y espacios; máximo 14 caracteres para que quepa en la pantalla. */
        fun sanitizeName(name: String): String =
            name.filter { it.isLetterOrDigit() || it == ' ' }.trim().replace(Regex("\\s+"), " ")
                .take(MAX_NAME).ifBlank { DEFAULT_NAME }
    }
}
