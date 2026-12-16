package cl.inacap.guardianhogar.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.inacap.guardianhogar.ui.theme.Calm
import cl.inacap.guardianhogar.ui.theme.Canary
import cl.inacap.guardianhogar.ui.theme.Card
import cl.inacap.guardianhogar.ui.theme.Ink
import cl.inacap.guardianhogar.ui.theme.Ink2
import cl.inacap.guardianhogar.ui.theme.Ink3
import cl.inacap.guardianhogar.ui.theme.Line
import cl.inacap.guardianhogar.ui.theme.LocalReduceMotion
import cl.inacap.guardianhogar.ui.theme.Motion
import cl.inacap.guardianhogar.ui.theme.Sunken

val PanelShape = RoundedCornerShape(20.dp)
val ControlShape = RoundedCornerShape(14.dp)

/** Al presionar, el elemento se achica a 0.97: confirma el toque sin esperar (Emil Kowalski). */
fun Modifier.pressScale(source: MutableInteractionSource, pressedScale: Float = 0.97f): Modifier = composed {
    val reduce = LocalReduceMotion.current
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed && !reduce) pressedScale else 1f, Motion.fast(), label = "press")
    graphicsLayer { scaleX = s; scaleY = s }
}

/** Tarjeta plana con borde de 1 dp: sin sombras ni degradados. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    color: Color = Card,
    border: Color = Line,
    padding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(PanelShape)
            .background(color)
            .border(BorderStroke(1.dp, border), PanelShape)
            .padding(padding),
        content = content
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text, style = MaterialTheme.typography.titleMedium, color = Ink,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        trailing?.invoke()
    }
}

enum class ButtonKind { Primary, Secondary, Danger, Quiet }

/** Botón de 56 dp de alto (área táctil cómoda) con estilo propio. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 56.dp
) {
    val source = remember { MutableInteractionSource() }
    val (bg, fg, border) = when (kind) {
        ButtonKind.Primary -> Triple(Ink, Card, Ink)
        ButtonKind.Secondary -> Triple(Card, Ink, Line)
        ButtonKind.Danger -> Triple(cl.inacap.guardianhogar.ui.theme.Danger, Card, cl.inacap.guardianhogar.ui.theme.Danger)
        ButtonKind.Quiet -> Triple(Color.Transparent, Ink, Color.Transparent)
    }
    val alpha = if (enabled) 1f else 0.38f
    Row(
        modifier
            .heightIn(min = height)
            .pressScale(source)
            .graphicsLayer { this.alpha = alpha }
            .clip(ControlShape)
            .background(bg)
            .border(1.dp, border, ControlShape)
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/** Píldora de estado: punto de color + texto (el color nunca es la única señal). */
@Composable
fun StatusPill(text: String, tone: Color, soft: Color, modifier: Modifier = Modifier) {
    val bg by animateColorAsState(soft, Motion.base(), label = "pillBg")
    val fg by animateColorAsState(tone, Motion.base(), label = "pillFg")
    Row(
        modifier.clip(CircleShape).background(bg).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(fg))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

@Composable
fun KeyValue(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Ink) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Ink2, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = valueColor, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
    }
}

/** Fila de ajuste con interruptor; toda la fila es tocable (área grande). */
@Composable
fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(ControlShape)
            .clickable(source, indication = null, enabled = enabled, role = Role.Switch) { onChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (enabled) Ink else Ink3)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Ink3) }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked, onCheckedChange = null, enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Card, checkedTrackColor = Calm, checkedBorderColor = Calm,
                uncheckedThumbColor = Ink3, uncheckedTrackColor = Sunken, uncheckedBorderColor = Line
            )
        )
    }
}

/** Fila navegable (abre otra pantalla). */
@Composable
fun NavRow(title: String, subtitle: String?, onClick: () -> Unit, icon: ImageVector? = null) {
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .pressScale(source, 0.985f)
            .clip(ControlShape)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Sunken), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Ink, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Ink)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Ink3) }
        }
        Text("›", style = MaterialTheme.typography.headlineSmall, color = Ink3)
    }
}

/** Selector segmentado (por ejemplo Observador / Administrador). */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(ControlShape).background(Sunken).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label -> SegmentItem(label, i == selected, { onSelect(i) }) }
    }
}

@Composable
private fun RowScope.SegmentItem(label: String, active: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (active) Card else Sunken, Motion.fast(), label = "seg")
    Box(
        Modifier
            .weight(1f)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) Ink else Ink2)
    }
}

/** Campo de texto con el estilo de la app (borde de 1 dp, foco en tinta, sin morado de Material). */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true
) {
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        shape = ControlShape,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        trailingIcon = trailing,
        supportingText = supporting?.let { { Text(it) } },
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Ink, unfocusedBorderColor = Line,
            focusedLabelColor = Ink, unfocusedLabelColor = Ink3,
            cursorColor = Ink, focusedContainerColor = Card, unfocusedContainerColor = Card,
            focusedSupportingTextColor = Ink3, unfocusedSupportingTextColor = Ink3
        )
    )
}
