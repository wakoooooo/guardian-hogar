package cl.inacap.guardianhogar.ui.screens

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.BuildConfig
import cl.inacap.guardianhogar.data.ConnState
import cl.inacap.guardianhogar.data.Member
import cl.inacap.guardianhogar.data.Role
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.theme.Danger
import cl.inacap.guardianhogar.ui.theme.Ok
import cl.inacap.guardianhogar.ui.theme.Orange
import cl.inacap.guardianhogar.ui.theme.Warn
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val GAS_UMBRAL = 2000
private val hora = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
private val fechaHora = SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault())

@Composable
private fun nowTicker(): Long {
    val now by produceState(System.currentTimeMillis()) {
        while (true) { delay(1000); value = System.currentTimeMillis() }
    }
    return now
}

@Composable
private fun SectionCard(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, color: Color = Color.Unspecified) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun MetricCard(title: String, value: String, unit: String, modifier: Modifier, color: Color = Color.Unspecified) {
    Card(modifier, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = color)
                Text(" $unit", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 6.dp))
            }
        }
    }
}

// ============================================================ PANEL
@Composable
fun PanelTab(vm: MainViewModel) {
    val t by vm.telemetry.collectAsStateWithLifecycle()
    val online by vm.nodeOnline.collectAsStateWithLifecycle()
    val conn by vm.connState.collectAsStateWithLifecycle()
    val hist by vm.historial.collectAsStateWithLifecycle()
    val queued by vm.queued.collectAsStateWithLifecycle()
    val now = nowTicker()

    val age = t?.let { (now - it.receivedAt) / 1000 }
    val staleLimit = maxOf(15, (t?.intervalS ?: 5) * 3)
    val sinSenal = t == null || online == false || (age != null && age > staleLimit)

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val (estado, color) = when {
            conn != ConnState.CONECTADO -> "Sin conexión con el broker" to Warn
            sinSenal -> "Nodo sin señal" to Warn
            t?.alarm == true -> "EMERGENCIA DE GAS" to Danger
            else -> "Todo normal" to Ok
        }
        Card(
            Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = color)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("Estado del hogar", color = Color.White, style = MaterialTheme.typography.labelLarge)
                Text(estado, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (age != null) "Última lectura hace $age s" else "Esperando datos del Nodo Cocina…",
                    color = Color.White, style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("Temperatura", t?.temp?.takeIf { it > -90 }?.let { "%.1f".format(it) } ?: "--", "°C", Modifier.weight(1f),
                if ((t?.temp ?: 0.0) >= 40) Danger else Color.Unspecified)
            MetricCard("Humedad", t?.hum?.takeIf { it >= 0 }?.let { "%.0f".format(it) } ?: "--", "%", Modifier.weight(1f))
        }

        SectionCard("Sensor de gas (MQ2)") {
            val gas = t?.gas ?: 0
            Text("$gas / 4095", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = if (gas >= GAS_UMBRAL) Danger else Color.Unspecified)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { gas / 4095f },
                modifier = Modifier.fillMaxWidth().height(10.dp),
                color = if (gas >= GAS_UMBRAL) Danger else Orange
            )
            Text("Umbral de emergencia: $GAS_UMBRAL", style = MaterialTheme.typography.labelSmall)
        }

        SectionCard("Actuadores y nodo") {
            InfoRow("Extractor", if (t?.extractor == true) "ENCENDIDO" else "Apagado", if (t?.extractor == true) Orange else Color.Unspecified)
            InfoRow("Alarma sonora", when { t?.alarm != true -> "En espera"; t?.buzzerOn == true -> "SONANDO"; else -> "Silenciada" })
            InfoRow("Nodo Cocina", when (online) { true -> "En línea"; false -> "Fuera de línea (LWT)"; null -> "Desconocido" })
            InfoRow("Intensidad WiFi", t?.rssi?.let { "$it dBm" } ?: "--")
            InfoRow("Intervalo de reporte", t?.intervalS?.let { "$it s" } ?: "--")
        }

        SectionCard("Sincronización") {
            InfoRow("Datos en la nube", if (hist.pendientes) "Pendientes (guardados en el teléfono)" else "Sincronizados",
                if (hist.pendientes) Warn else Ok)
            InfoRow("Comandos en cola", "$queued")
        }
    }
}

// ============================================================ CONTROL
@Composable
fun ControlTab(vm: MainViewModel, member: Member) {
    val t by vm.telemetry.collectAsStateWithLifecycle()
    val log by vm.serialLog.collectAsStateWithLifecycle()
    val latency by vm.lastLatency.collectAsStateWithLifecycle()
    val admin = member.role == Role.ADMIN
    var interval by remember { mutableFloatStateOf((t?.intervalS ?: 5).toFloat()) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionCard("Control del Nodo Cocina") {
                if (!admin) Text("Tu rol es Observador: solo puedes ver y atender alarmas.", color = Warn)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ vm.sendCommand("EXT_ON", label = "Encender extractor") }, Modifier.weight(1f), enabled = admin) { Text("Extractor ON") }
                    OutlinedButton({ vm.sendCommand("EXT_OFF", label = "Apagar extractor") }, Modifier.weight(1f), enabled = admin) { Text("Extractor OFF") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        { vm.sendCommand("BUZ_MUTE", label = "Silenciar alarma") }, Modifier.weight(1f), enabled = admin,
                        colors = ButtonDefaults.buttonColors(containerColor = Orange)
                    ) { Text("Silenciar") }
                    OutlinedButton({ vm.ping() }, Modifier.weight(1f)) { Text("Ping") }
                }
                Text(
                    "Latencia último comando: ${latency?.let { "$it ms" } ?: "--"}",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    "Regla de seguridad: el nodo rechaza apagar el extractor durante una emergencia de gas.",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        item {
            SectionCard("Intervalo de reporte del sensor") {
                Text("${interval.toInt()} s  (más alto = menos consumo de energía)")
                Slider(value = interval, onValueChange = { interval = it }, valueRange = 2f..60f, enabled = admin)
                Button({ vm.setInterval(interval.toInt()) }, enabled = admin) { Text("Aplicar") }
            }
        }
        item {
            Text("Monitor serial (tramas firmadas GH1)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        items(log) { e ->
            val c = when (e.dir) { "TX" -> MaterialTheme.colorScheme.primary; "ERR" -> Danger; "SYS" -> Warn; else -> Ok }
            Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(8.dp)
            ) {
                Text("${hora.format(Date(e.time))}  ${e.dir}", color = c, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(e.text, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
        }
    }
}

// ============================================================ HISTORIAL
@Composable
fun HistorialTab(vm: MainViewModel) {
    val hist by vm.historial.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            SectionCard("Nivel de gas (últimas ${hist.lecturas.size} lecturas)") {
                GasChart(hist.lecturas.map { it.gas }.reversed())
                if (hist.pendientes) Text("Hay datos guardados en el teléfono pendientes de subir a Firestore", color = Warn,
                    style = MaterialTheme.typography.labelSmall)
            }
        }
        if (hist.lecturas.isEmpty()) item { Text("Aún no hay lecturas guardadas.") }
        items(hist.lecturas, key = { it.id }) { l ->
            Card(shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(fechaHora.format(Date(l.ts * 1000)), fontWeight = FontWeight.SemiBold)
                        Text("Gas ${l.gas} · ${"%.1f".format(l.temp)} °C · ${"%.0f".format(l.hum)} %", style = MaterialTheme.typography.bodySmall)
                    }
                    if (l.alarm) AssistChip(onClick = {}, label = { Text("ALARMA", color = Danger) })
                    else if (l.ext) AssistChip(onClick = {}, label = { Text("Extractor") })
                }
            }
        }
    }
}

@Composable
private fun GasChart(values: List<Int>) {
    val line = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val maxV = 4095f
        val yUmbral = size.height * (1 - GAS_UMBRAL / maxV)
        drawLine(Danger, Offset(0f, yUmbral), Offset(size.width, yUmbral), 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
        if (values.size < 2) return@Canvas
        val step = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * step
            val y = size.height * (1 - v / maxV)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, line, style = Stroke(width = 4f))
    }
}

// ============================================================ FAMILIA (interconexión entre teléfonos)
@Composable
fun FamiliaTab(vm: MainViewModel, member: Member) {
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val miembros by vm.miembros.collectAsStateWithLifecycle()
    var aviso by remember { mutableStateOf("") }
    var nuevoEmail by remember { mutableStateOf("") }
    var nuevoNombre by remember { mutableStateOf("") }
    var nuevoAdmin by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            SectionCard("Enviar aviso a los otros teléfonos") {
                OutlinedTextField(aviso, { aviso = it.take(80) }, label = { Text("Mensaje") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ vm.sendNotice(aviso); aviso = "" }, enabled = aviso.isNotBlank()) { Text("Enviar") }
                    OutlinedButton({ vm.sendNotice("Voy camino a la casa") }) { Text("Voy camino") }
                }
            }
        }
        item {
            SectionCard("Miembros del hogar") {
                miembros.forEach { m -> InfoRow(m.nombre, m.role.label) }
                if (member.role == Role.ADMIN) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    OutlinedTextField(nuevoEmail, { nuevoEmail = it.trim() }, label = { Text("Correo del nuevo miembro") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(nuevoNombre, { nuevoNombre = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(selected = !nuevoAdmin, onClick = { nuevoAdmin = false }, label = { Text("Observador") })
                        FilterChip(selected = nuevoAdmin, onClick = { nuevoAdmin = true }, label = { Text("Administrador") })
                        Spacer(Modifier.width(4.dp))
                        Button({
                            vm.addMember(nuevoEmail, nuevoNombre, if (nuevoAdmin) Role.ADMIN else Role.OBSERVADOR)
                            nuevoEmail = ""; nuevoNombre = ""
                        }) { Text("Agregar") }
                    }
                }
            }
        }
        item { Text("Actividad reciente (auditoría)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
        if (eventos.isEmpty()) item { Text("Sin actividad todavía.") }
        items(eventos, key = { it.id }) { e ->
            Card(shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("${e.autorNombre} · ${e.tipo.replace('_', ' ')}", fontWeight = FontWeight.SemiBold)
                    Text(e.detalle, style = MaterialTheme.typography.bodyMedium)
                    Text(fechaHora.format(Date(e.tsMs)), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

// ============================================================ AJUSTES
@Composable
fun AjustesTab(vm: MainViewModel, member: Member) {
    val context = LocalContext.current
    val saver by vm.energySaver.collectAsStateWithLifecycle()
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionCard("Cuenta") {
            InfoRow("Nombre", member.nombre)
            InfoRow("Correo", member.email)
            InfoRow("Rol", member.role.label)
        }
        SectionCard("Energía") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Modo ahorro")
                    Text("El nodo reporta cada 30 s en vez de 5 s (WiFi en modem-sleep)", style = MaterialTheme.typography.labelSmall)
                }
                Switch(checked = saver, onCheckedChange = { vm.setEnergySaver(it) }, enabled = member.role == Role.ADMIN)
            }
        }
        SectionCard("Seguridad de la conexión (ISO/IEC 27400)") {
            InfoRow("Broker", "${BuildConfig.MQTT_HOST}:${BuildConfig.MQTT_PORT}")
            InfoRow("Cifrado", "TLS (MQTTS)", Ok)
            InfoRow("Integridad", "HMAC-SHA256 por trama", Ok)
            InfoRow("Anti-repetición", "Secuencia + ventana 120 s", Ok)
            InfoRow("Tráfico HTTP plano", "Bloqueado", Ok)
            InfoRow("Respaldo en la nube", "Deshabilitado", Ok)
            InfoRow("ID de hogar", BuildConfig.HOME_ID)
            InfoRow("ID de esta app", vm.mqtt.clientId)
        }
        SectionCard("Compatibilidad del dispositivo") {
            InfoRow("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            InfoRow("Modelo", "${Build.MANUFACTURER} ${Build.MODEL}")
            InfoRow("Arquitectura", Build.SUPPORTED_ABIS.firstOrNull() ?: "?")
            InfoRow("Soporte de la app", "Android 7.0 (API 24) a 16 (API 36)")
            InfoRow("Versión app", BuildConfig.VERSION_NAME)
        }
        Button(
            onClick = { vm.signOut(context) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Danger)
        ) { Text("Cerrar sesión") }
    }
}
