package cl.inacap.guardianhogar.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.data.Lectura
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.components.Panel
import cl.inacap.guardianhogar.ui.components.SectionTitle
import cl.inacap.guardianhogar.ui.theme.CalmSoft
import cl.inacap.guardianhogar.ui.theme.Caution
import cl.inacap.guardianhogar.ui.theme.CautionSoft
import cl.inacap.guardianhogar.ui.theme.DangerSoft
import cl.inacap.guardianhogar.ui.theme.Ink
import cl.inacap.guardianhogar.ui.theme.Ink2
import cl.inacap.guardianhogar.ui.theme.Ink3
import cl.inacap.guardianhogar.ui.theme.Line
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dia = SimpleDateFormat("EEEE d 'de' MMMM", Locale.forLanguageTag("es-CL"))
private val hora = SimpleDateFormat("HH:mm", Locale.forLanguageTag("es-CL"))

@Composable
fun HistorialTab(vm: MainViewModel) {
    val hist by vm.historial.collectAsStateWithLifecycle()
    val lecturas = hist.lecturas
    val alertas = lecturas.count { it.alarm }
    val avisos = lecturas.count { !it.alarm && it.gas >= MainViewModel.GAS_WARN }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Panel {
                Text("Aire de la cocina", style = MaterialTheme.typography.titleMedium, color = Ink)
                Text(
                    when {
                        lecturas.isEmpty() -> "Todavía no hay lecturas guardadas."
                        alertas > 0 -> "Hubo $alertas lecturas con gas peligroso en este período."
                        avisos > 0 -> "Hubo $avisos lecturas con un poco de gas, sin llegar a ser peligroso."
                        else -> "El aire estuvo limpio todo el tiempo."
                    },
                    style = MaterialTheme.typography.bodyMedium, color = Ink2
                )
                Spacer(Modifier.height(14.dp))
                GasChart(lecturas.map { it.gas }.reversed())
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Text("Más antiguo", style = MaterialTheme.typography.labelSmall, color = Ink3, modifier = Modifier.weight(1f))
                    Text("Ahora", style = MaterialTheme.typography.labelSmall, color = Ink3)
                }
                if (hist.pendientes) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Algunas lecturas están guardadas en este teléfono y se subirán a la nube al volver internet.",
                        style = MaterialTheme.typography.bodySmall, color = Caution
                    )
                }
            }
        }
        if (lecturas.isNotEmpty()) item { SectionTitle("Lecturas") }

        var lastDay = ""
        lecturas.forEach { l ->
            val d = dia.format(Date(l.ts * 1000)).replaceFirstChar { it.uppercase() }
            if (d != lastDay) {
                lastDay = d
                item(key = "dia-$d") { Text(d, style = MaterialTheme.typography.labelMedium, color = Ink2, modifier = Modifier.padding(top = 4.dp)) }
            }
            item(key = l.id) { LecturaRow(l) }
        }
    }
}

@Composable
private fun LecturaRow(l: Lectura) {
    val air = airLevel(l.gas, alarm = l.alarm)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(hora.format(Date(l.ts * 1000)), style = MaterialTheme.typography.bodyMedium, color = Ink2, modifier = Modifier.width(56.dp))
        Box(Modifier.size(10.dp).clip(CircleShape).background(air.tone))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Aire ${air.word.lowercase()}" + if (l.ext) " · extractor encendido" else "", style = MaterialTheme.typography.bodyMedium, color = Ink)
        }
        Text(
            buildString {
                if (l.temp > -90) append("%.0f°".format(l.temp))
                if (l.hum >= 0) append("  %.0f%%".format(l.hum))
            },
            style = MaterialTheme.typography.bodySmall, color = Ink3
        )
    }
    HorizontalDivider(color = Line, thickness = 1.dp, modifier = Modifier.padding(top = 8.dp))
}

/** Gráfico de gas sobre bandas de color (limpio / atención / peligro). */
@Composable
private fun GasChart(values: List<Int>) {
    val desc = if (values.isEmpty()) "Sin datos" else "Gráfico de ${values.size} lecturas de gas, máximo ${values.max()}"
    Canvas(Modifier.fillMaxWidth().height(150.dp).semantics { contentDescription = desc }) {
        val maxV = 4095f
        fun y(v: Float) = size.height * (1 - v / maxV)
        val yWarn = y(MainViewModel.GAS_WARN.toFloat())
        val yAlarm = y(MainViewModel.GAS_ALARM.toFloat())
        drawRect(DangerSoft, Offset.Zero, Size(size.width, yAlarm))
        drawRect(CautionSoft, Offset(0f, yAlarm), Size(size.width, yWarn - yAlarm))
        drawRect(CalmSoft, Offset(0f, yWarn), Size(size.width, size.height - yWarn))
        if (values.size < 2) return@Canvas
        val step = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val px = i * step
            val py = y(v.toFloat()).coerceIn(2f, size.height - 2f)
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path, Ink, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val last = values.last()
        drawCircle(Ink, 5.dp.toPx(), Offset(size.width, y(last.toFloat()).coerceIn(5.dp.toPx(), size.height - 5.dp.toPx())))
    }
}
