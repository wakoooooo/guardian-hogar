package cl.inacap.guardianhogar.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cl.inacap.guardianhogar.MainActivity
import cl.inacap.guardianhogar.R

object AlertNotifier {
    // v2 (ER03): el canal nuevo incluye vibración con patrón de emergencia. Los canales no se pueden
    // modificar una vez creados, por eso se reemplaza el anterior ("alarmas").
    private const val CHANNEL = "alarmas_v2"
    private const val OLD_CHANNEL = "alarmas"
    private const val ID_ALARM = 1
    private const val ID_EVENT = 2

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL, context.getString(R.string.channel_alarm), NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_alarm_desc)
                enableVibration(true)
                vibrationPattern = Haptics.ALARM_PATTERN
            }
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.deleteNotificationChannel(OLD_CHANNEL)
            nm.createNotificationChannel(ch)
        }
    }

    private fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun show(context: Context, id: Int, title: String, text: String, urgent: Boolean) {
        if (!canNotify(context)) return
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pi = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(if (urgent) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(if (urgent) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_STATUS)
            // Privacidad: en pantalla bloqueada no se muestra el detalle
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .apply { if (urgent) setVibrate(Haptics.ALARM_PATTERN) }   // Android 7.x (sin canales)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) { }
    }

    fun gasAlarm(context: Context, gas: Int) = show(
        context, ID_ALARM, "Hay gas en la cocina",
        "El extractor ya se encendió solo. Abre las ventanas y no enciendas luces ni fósforos. (Nivel $gas)", true
    )

    fun gasWarn(context: Context) = show(
        context, ID_ALARM, "El aire de la cocina se está cargando",
        "Hay más gas de lo normal. Revisa que las perillas de la cocina estén cerradas.", false
    )

    fun gasNormal(context: Context) = show(context, ID_ALARM, "El aire volvió a estar limpio", "Los niveles de gas son normales otra vez.", false)

    fun event(context: Context, title: String, text: String) = show(context, ID_EVENT, title, text, false)
}
