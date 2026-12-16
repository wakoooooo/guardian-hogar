package cl.inacap.guardianhogar.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.BuildConfig
import cl.inacap.guardianhogar.data.Member
import cl.inacap.guardianhogar.data.Role as UserRole
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.components.AppButton
import cl.inacap.guardianhogar.ui.components.AppTextField
import cl.inacap.guardianhogar.ui.components.ButtonKind
import cl.inacap.guardianhogar.ui.components.KeyValue
import cl.inacap.guardianhogar.ui.components.NavRow
import cl.inacap.guardianhogar.ui.components.Panel
import cl.inacap.guardianhogar.ui.components.SectionTitle
import cl.inacap.guardianhogar.ui.components.SwitchRow
import cl.inacap.guardianhogar.ui.components.pressScale
import cl.inacap.guardianhogar.ui.theme.Calm
import cl.inacap.guardianhogar.ui.theme.Caution
import cl.inacap.guardianhogar.ui.theme.Danger
import cl.inacap.guardianhogar.ui.theme.Ink
import cl.inacap.guardianhogar.ui.theme.Ink2
import cl.inacap.guardianhogar.ui.theme.Ink3
import cl.inacap.guardianhogar.ui.theme.Line
import cl.inacap.guardianhogar.ui.theme.Sunken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun PageHeader(title: String, onBack: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(48.dp).pressScale(source, 0.92f).clip(CircleShape)
                .clickable(source, indication = null, role = Role.Button, onClick = onBack)
                .semantics { contentDescription = "Volver" },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Ink) }
        Spacer(Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Ink, modifier = Modifier.semantics { heading() })
    }
}

@Composable
fun AjustesScreen(vm: MainViewModel, member: Member, onBack: () -> Unit, onTecnico: () -> Unit) {
    val context = LocalContext.current
    val canary by vm.canaryName.collectAsStateWithLifecycle()
    val vibrate by vm.vibrate.collectAsStateWithLifecycle()
    val saver by vm.energySaver.collectAsStateWithLifecycle()
    var nameDraft by remember(canary) { mutableStateOf(canary) }
    val admin = member.role == UserRole.ADMIN

    Column(Modifier.fillMaxSize()) {
        PageHeader("Ajustes", onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Panel {
                Text(member.nombre, style = MaterialTheme.typography.titleLarge, color = Ink)
                Text(member.email, style = MaterialTheme.typography.bodyMedium, color = Ink2)
                Text(
                    if (admin) "Administras la casa" else "Puedes ver y atender alarmas",
                    style = MaterialTheme.typography.bodySmall, color = Ink3
                )
            }

            SectionTitle("Tu canario")
            Panel {
                AppTextField(nameDraft, { nameDraft = it.take(14) }, "Nombre del canario", supporting = "Hasta 14 letras")
                Spacer(Modifier.height(8.dp))
                AppButton(
                    "Guardar nombre", { vm.renameCanary(nameDraft) }, Modifier.fillMaxWidth(),
                    kind = ButtonKind.Secondary, enabled = nameDraft.isNotBlank() && nameDraft.trim() != canary
                )
            }

            SectionTitle("Avisos")
            Panel(padding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
                SwitchRow("Vibrar con las alarmas", "El teléfono vibra fuerte si hay gas y suave al acariciar al canario.", vibrate, { vm.setVibrate(it) })
                HorizontalDivider(color = Line)
                SwitchRow(
                    "Ahorro de energía del sensor",
                    if (admin) "El sensor informa cada 30 segundos en vez de 5. Las alarmas siguen siendo inmediatas."
                    else "Solo quien administra la casa puede cambiarlo.",
                    saver, { vm.setEnergySaver(it) }, enabled = admin
                )
            }

            SectionTitle("Más")
            Panel(padding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                NavRow("Ver la bienvenida otra vez", "Repasa cómo funciona la app", { vm.replayOnboarding() }, Icons.Filled.Refresh)
                HorizontalDivider(color = Line)
                NavRow("Modo técnico", "Seguridad, pruebas y datos del equipo", onTecnico, Icons.Filled.Build)
            }

            Spacer(Modifier.height(4.dp))
            AppButton("Cerrar sesión", { vm.signOut(context) }, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary)
            Text(
                "Guardián del Hogar ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall, color = Ink3,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

private val hms = SimpleDateFormat("HH:mm:ss", Locale.US)

/**
 * Modo técnico: todo lo que en la ER02 estaba a la vista (seguridad, latencia, intervalo, monitor
 * serial) se conserva aquí, fuera del camino de quien solo quiere saber si su casa está bien.
 */
@Composable
fun TecnicoScreen(vm: MainViewModel, member: Member, onBack: () -> Unit) {
    val t by vm.telemetry.collectAsStateWithLifecycle()
    val conn by vm.connState.collectAsStateWithLifecycle()
    val log by vm.serialLog.collectAsStateWithLifecycle()
    val latency by vm.lastLatency.collectAsStateWithLifecycle()
    val admin = member.role == UserRole.ADMIN
    var interval by remember { mutableFloatStateOf((t?.intervalS ?: 5).toFloat()) }

    Column(Modifier.fillMaxSize()) {
        PageHeader("Modo técnico", onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Panel {
                    Text("Seguridad de la conexión", style = MaterialTheme.typography.titleMedium, color = Ink)
                    Spacer(Modifier.height(4.dp))
                    KeyValue("Estado MQTT", conn.label, valueColor = if (conn.name == "CONECTADO") Calm else Caution)
                    KeyValue("Broker", "${BuildConfig.MQTT_HOST.take(18)}…:${BuildConfig.MQTT_PORT}")
                    KeyValue("Cifrado", "TLS (MQTTS)", valueColor = Calm)
                    KeyValue("Integridad", "HMAC-SHA256 por trama", valueColor = Calm)
                    KeyValue("Anti-repetición", "Secuencia + 120 s", valueColor = Calm)
                    KeyValue("Tráfico HTTP plano", "Bloqueado", valueColor = Calm)
                    KeyValue("Respaldo en la nube", "Deshabilitado", valueColor = Calm)
                }
            }
            item {
                Panel {
                    Text("Pruebas", style = MaterialTheme.typography.titleMedium, color = Ink)
                    Text(
                        "Ping mide cuánto tarda el sensor en responder una orden firmada.",
                        style = MaterialTheme.typography.bodySmall, color = Ink3
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppButton("Ping", { vm.ping() }, kind = ButtonKind.Secondary, height = 48.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(
                            "Latencia: ${latency?.let { "$it ms" } ?: "--"}",
                            style = MaterialTheme.typography.bodyLarge, color = Ink
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Intervalo de reporte: ${interval.toInt()} s", style = MaterialTheme.typography.bodyLarge, color = Ink)
                    Slider(
                        value = interval, onValueChange = { interval = it }, valueRange = 2f..60f, enabled = admin,
                        colors = SliderDefaults.colors(thumbColor = Ink, activeTrackColor = Ink, inactiveTrackColor = Sunken)
                    )
                    AppButton(
                        "Aplicar intervalo", { vm.setInterval(interval.toInt()) },
                        Modifier.fillMaxWidth(), kind = ButtonKind.Secondary, enabled = admin, height = 48.dp
                    )
                    Text(
                        "El sensor rechaza apagar el extractor durante una emergencia de gas.",
                        style = MaterialTheme.typography.bodySmall, color = Ink3, modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            item {
                Panel {
                    Text("Última trama", style = MaterialTheme.typography.titleMedium, color = Ink)
                    KeyValue("Gas (ADC 0-4095)", t?.gas?.toString() ?: "--")
                    KeyValue("Prealarma / alarma", t?.let { "${if (it.warn) "sí" else "no"} / ${if (it.alarm) "sí" else "no"}" } ?: "--")
                    KeyValue("DHT22", t?.let { if (it.dhtOk) "OK" else "Falla" } ?: "--", valueColor = if (t?.dhtOk == false) Danger else Ink)
                    KeyValue("RSSI", t?.let { "${it.rssi} dBm" } ?: "--")
                    KeyValue("Secuencia", t?.seq?.toString() ?: "--")
                    KeyValue("Origen", t?.src ?: "--")
                    KeyValue("ID de hogar", BuildConfig.HOME_ID)
                    KeyValue("ID de esta app", vm.mqtt.clientId)
                }
            }
            item {
                Panel {
                    Text("Compatibilidad", style = MaterialTheme.typography.titleMedium, color = Ink)
                    KeyValue("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                    KeyValue("Modelo", "${Build.MANUFACTURER} ${Build.MODEL}")
                    KeyValue("Arquitectura", Build.SUPPORTED_ABIS.firstOrNull() ?: "?")
                    KeyValue("Soporte", "Android 7.0 a 16 (API 24-36)")
                }
            }
            item { SectionTitle("Monitor serial (tramas GH1)") }
            if (log.isEmpty()) item { Text("Sin tramas todavía.", color = Ink3) }
            items(log) { e ->
                val c = when (e.dir) { "TX" -> Ink; "ERR" -> Danger; "SYS" -> Caution; else -> Calm }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Sunken).padding(10.dp)
                ) {
                    Text("${hms.format(Date(e.time))}  ${e.dir}", color = c, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(e.text, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Ink2)
                }
            }
        }
    }
}
