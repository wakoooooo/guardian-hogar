package cl.inacap.guardianhogar.notify

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Vibraciones de la app: un toque suave (caricia, botones) y un patrón fuerte para la emergencia. */
object Haptics {

    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    /** Toque corto y suave. */
    fun tick(context: Context) {
        val v = vibrator(context) ?: return
        if (!v.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(18, 60))
        } else {
            @Suppress("DEPRECATION") v.vibrate(18)
        }
    }

    /** Ronroneo de la caricia: tres pulsos suaves. */
    fun purr(context: Context) {
        val v = vibrator(context) ?: return
        if (!v.hasVibrator()) return
        val timings = longArrayOf(0, 22, 70, 22, 70, 30)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val amps = intArrayOf(0, 70, 0, 90, 0, 60)
            v.vibrate(
                if (v.hasAmplitudeControl()) VibrationEffect.createWaveform(timings, amps, -1)
                else VibrationEffect.createWaveform(timings, -1)
            )
        } else {
            @Suppress("DEPRECATION") v.vibrate(timings, -1)
        }
    }

    /** Patrón de emergencia: largo-corto-largo, reconocible sin mirar la pantalla. */
    val ALARM_PATTERN = longArrayOf(0, 600, 200, 250, 200, 600, 200, 250, 200, 900)

    fun alarm(context: Context) {
        val v = vibrator(context) ?: return
        if (!v.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createWaveform(ALARM_PATTERN, -1))
        } else {
            @Suppress("DEPRECATION") v.vibrate(ALARM_PATTERN, -1)
        }
    }
}
