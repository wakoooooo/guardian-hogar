package cl.inacap.guardianhogar.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.data.ConnState
import cl.inacap.guardianhogar.data.Member
import cl.inacap.guardianhogar.data.Role
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.components.AppButton
import cl.inacap.guardianhogar.ui.components.ButtonKind
import cl.inacap.guardianhogar.ui.components.KeyValue
import cl.inacap.guardianhogar.ui.components.Panel
import cl.inacap.guardianhogar.ui.components.SectionTitle
import cl.inacap.guardianhogar.ui.components.SwitchRow
import cl.inacap.guardianhogar.ui.theme.Calm
import cl.inacap.guardianhogar.ui.theme.CalmSoft
import cl.inacap.guardianhogar.ui.theme.Card
import cl.inacap.guardianhogar.ui.theme.Caution
import cl.inacap.guardianhogar.ui.theme.CautionSoft
import cl.inacap.guardianhogar.ui.theme.Danger
import cl.inacap.guardianhogar.ui.theme.DangerSoft
import cl.inacap.guardianhogar.ui.theme.Ink
import cl.inacap.guardianhogar.ui.theme.Ink2
import cl.inacap.guardianhogar.ui.theme.Ink3
import cl.inacap.guardianhogar.ui.theme.Line
import cl.inacap.guardianhogar.ui.theme.Motion

@Composable
fun MiCasaTab(vm: MainViewModel, member: Member) {
    val t by vm.telemetry.collectAsStateWithLifecycle()
    val online by vm.nodeOnline.collectAsStateWithLifecycle()
    val conn by vm.connState.collectAsStateWithLifecycle()
    val hist by vm.historial.collectAsStateWithLifecycle()
    val queued by vm.queued.collectAsStateWithLifecycle()
    val now = rememberNow()
    val admin = member.role == Role.ADMIN
    val stale = isStale(t, now)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Lo que mide el sensor de la cocina", style = MaterialTheme.typography.bodyMedium, color = Ink2)

        // ------------------------------------------------ Aire (gas)
        val air = airLevel(t?.gas, t?.warn == true, t?.alarm == true)
        Panel {
            Text("Aire", style = MaterialTheme.typography.labelMedium, color = Ink2)
            Text(if (t == null) "Sin datos" else air.word, style = MaterialTheme.typography.displaySmall, color = air.tone)
            Spacer(Modifier.height(12.dp))
            GasMeter(t?.gas)
            Spacer(Modifier.height(8.dp))
            Text(
                when (air.word) {
                    "Peligro" -> "Hay gas. El extractor y la alarma se encendieron solos."
                    "Atención" -> "Hay más gas de lo normal. Revisa las perillas de la cocina."
                    "Limpio" -> "No se detecta gas en la cocina."
                    else -> "Esperando la primera lectura."
                },
                style = MaterialTheme.typography.bodyMedium, color = Ink
            )
            t?.let { Text("Nivel ${it.gas} de 4095", style = MaterialTheme.typography.bodySmall, color = Ink3) }
        }

        // ------------------------------------------------ Temperatura y humedad
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val temp = t?.tempOrNull()
            val hum = t?.humOrNull()
            Measure("Temperatura", temp?.let { "%.1f °C".format(it) } ?: "--", tempWord(temp), Modifier.weight(1f))
            Measure("Humedad", hum?.let { "%.0f %%".format(it) } ?: "--", humWord(hum), Modifier.weight(1f))
        }
        if (t?.dhtOk == false) {
            Panel(color = CautionSoft, border = CautionSoft) {
                Text("El sensor de temperatura no responde", style = MaterialTheme.typography.titleSmall, color = Caution)
                Text("Revisa que el sensor esté bien conectado. La detección de gas sigue funcionando.", style = MaterialTheme.typography.bodyMedium, color = Ink)
            }
        }

        // ------------------------------------------------ Extractor y alarma
        SectionTitle("Control")
        Panel {
            val extOn = t?.extractor == true
            SwitchRow(
                title = if (extOn) "Extractor encendido" else "Extractor apagado",
                subtitle = if (admin) "Se enciende solo si hay gas o más de 40 °C." else "Solo quien administra la casa puede cambiarlo.",
                checked = extOn,
                enabled = admin && t != null && !stale,
                onChange = { on ->
                    if (on) vm.sendCommand("EXT_ON", label = "Encender extractor")
                    else vm.sendCommand("EXT_OFF", label = "Apagar extractor")
                }
            )
            if (t?.alarm == true && t?.buzzerOn == true) {
                Spacer(Modifier.height(10.dp))
                AppButton(
                    "Silenciar la alarma sonora",
                    { vm.sendCommand("BUZ_MUTE", label = "Silenciar alarma") },
                    Modifier.fillMaxWidth(), kind = ButtonKind.Danger, enabled = admin
                )
                Text(
                    "El extractor sigue funcionando aunque silencies el sonido.",
                    style = MaterialTheme.typography.bodySmall, color = Ink3, modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        // ------------------------------------------------ Estado del equipo
        SectionTitle("Equipo")
        Panel {
            val ago = t?.let { (now - it.receivedAt) / 1000 }
            KeyValue(
                "Sensor de la cocina",
                when {
                    conn != ConnState.CONECTADO -> "Sin internet"
                    online == false || stale -> "Sin señal"
                    t == null -> "Buscando…"
                    else -> "Conectado"
                },
                valueColor = if (online == false || stale) Danger else Calm
            )
            KeyValue("Última lectura", agoText(ago))
            KeyValue("Señal WiFi del sensor", wifiWord(t?.rssi))
            KeyValue("Copia en la nube", if (hist.pendientes) "Pendiente" else "Al día", valueColor = if (hist.pendientes) Caution else Calm)
            if (queued > 0) KeyValue("Órdenes esperando internet", "$queued", valueColor = Caution)
        }
    }
}

@Composable
private fun Measure(label: String, value: String, word: Pair<String, Color>, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(Card).border(1.dp, Line, RoundedCornerShape(20.dp)).padding(16.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Ink2)
        Text(value, style = MaterialTheme.typography.headlineMedium, color = Ink)
        Text(word.first, style = MaterialTheme.typography.labelLarge, color = word.second)
    }
}

/** Medidor de gas en 3 zonas (Limpio / Atención / Peligro) con un marcador. */
@Composable
private fun GasMeter(gas: Int?) {
    val target = ((gas ?: 0) / 4095f).coerceIn(0f, 1f)
    val pos by animateFloatAsState(target, Motion.slow(), label = "gas")
    val warnAt = MainViewModel.GAS_WARN / 4095f
    val alarmAt = MainViewModel.GAS_ALARM / 4095f
    Column {
        Canvas(
            Modifier.fillMaxWidth().height(22.dp)
                .semantics { contentDescription = "Medidor de gas: ${airLevel(gas).word}" }
        ) {
            val h = 12.dp.toPx()
            val y = (size.height - h) / 2
            val r = CornerRadius(h / 2, h / 2)
            drawRoundRect(CalmSoft, Offset(0f, y), Size(size.width, h), r)
            drawRect(CautionSoft, Offset(size.width * warnAt, y), Size(size.width * (alarmAt - warnAt), h))
            drawRoundRect(DangerSoft, Offset(size.width * alarmAt, y), Size(size.width * (1 - alarmAt), h), r)
            if (gas != null) {
                val x = size.width * pos
                drawCircle(Ink, radius = size.height / 2, center = Offset(x.coerceIn(size.height / 2, size.width - size.height / 2), size.height / 2))
                drawCircle(Card, radius = size.height / 2 - 4.dp.toPx(), center = Offset(x.coerceIn(size.height / 2, size.width - size.height / 2), size.height / 2))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text("Limpio", style = MaterialTheme.typography.labelSmall, color = Calm, modifier = Modifier.weight(warnAt))
            Text("Atención", style = MaterialTheme.typography.labelSmall, color = Caution, modifier = Modifier.weight(alarmAt - warnAt + 0.12f))
            Text("Peligro", style = MaterialTheme.typography.labelSmall, color = Danger, modifier = Modifier.weight(1 - alarmAt))
        }
    }
}
