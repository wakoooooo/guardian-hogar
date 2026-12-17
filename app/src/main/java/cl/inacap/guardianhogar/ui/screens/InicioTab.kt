package cl.inacap.guardianhogar.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.data.Member
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.avatar.CanaryView
import cl.inacap.guardianhogar.ui.avatar.Mood
import cl.inacap.guardianhogar.ui.avatar.deriveCanary
import cl.inacap.guardianhogar.ui.avatar.petPhrases
import cl.inacap.guardianhogar.ui.avatar.phraseFor
import cl.inacap.guardianhogar.ui.components.AppButton
import cl.inacap.guardianhogar.ui.components.ButtonKind
import cl.inacap.guardianhogar.ui.components.Panel
import cl.inacap.guardianhogar.ui.components.PanelShape
import cl.inacap.guardianhogar.ui.components.StatusPill
import cl.inacap.guardianhogar.ui.components.pressScale
import cl.inacap.guardianhogar.ui.theme.Card
import cl.inacap.guardianhogar.ui.theme.Caution
import cl.inacap.guardianhogar.ui.theme.CautionSoft
import cl.inacap.guardianhogar.ui.theme.Danger
import cl.inacap.guardianhogar.ui.theme.DangerSoft
import cl.inacap.guardianhogar.ui.theme.Ink
import cl.inacap.guardianhogar.ui.theme.Ink2
import cl.inacap.guardianhogar.ui.theme.Ink3
import cl.inacap.guardianhogar.ui.theme.Line
import cl.inacap.guardianhogar.ui.theme.LocalReduceMotion
import cl.inacap.guardianhogar.ui.theme.Motion
import cl.inacap.guardianhogar.ui.theme.Pixel
import kotlinx.coroutines.delay

@Composable
fun InicioTab(vm: MainViewModel, member: Member, onOpenCasa: () -> Unit) {
    val t by vm.telemetry.collectAsStateWithLifecycle()
    val conn by vm.connState.collectAsStateWithLifecycle()
    val online by vm.nodeOnline.collectAsStateWithLifecycle()
    val name by vm.canaryName.collectAsStateWithLifecycle()
    val vibrate by vm.vibrate.collectAsStateWithLifecycle()
    val now = rememberNow()
    val reduce = LocalReduceMotion.current

    val state = deriveCanary(t, conn, online, isStale(t, now))
    var variant by remember { mutableIntStateOf(0) }
    var petLine by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { while (true) { delay(12_000); variant++ } }
    LaunchedEffect(petLine) { if (petLine != null) { delay(2600); petLine = null } }
    val phrase = petLine ?: phraseFor(state, variant)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---------------------------------------------------- Hábitat del canario
        val habitat by animateColorAsState(state.mood.soft, tween(Motion.SLOW, easing = Motion.EaseOut), label = "habitat")
        Column(
            Modifier.fillMaxWidth().clip(PanelShape).background(habitat).padding(top = 16.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StatusPill(state.mood.label, state.mood.tone, Card)
            Spacer(Modifier.height(4.dp))
            CanaryView(
                state = state, name = name, phrase = phrase, vibrate = vibrate,
                onPet = { ok -> petLine = if (ok) petPhrases.random() else "¡Ahora no! Primero ventila la cocina." }
            )
            Text(name.uppercase(), fontFamily = Pixel, fontSize = 18.sp, color = Ink, letterSpacing = 1.sp)
            Spacer(Modifier.height(12.dp))
            SpeechBubble(phrase, reduce)
        }

        // ---------------------------------------------------- Emergencia o prealarma
        AnimatedVisibility(
            visible = state.mood == Mood.ALARMA,
            enter = if (reduce) EnterTransition.None else expandVertically(Motion.base()) + fadeIn(Motion.base()),
            exit = if (reduce) ExitTransition.None else shrinkVertically(Motion.fast()) + fadeOut(Motion.fast())
        ) { EmergencyPanel(onAttend = { vm.attendAlarm() }) }

        AnimatedVisibility(
            visible = state.mood == Mood.INQUIETO,
            enter = if (reduce) EnterTransition.None else expandVertically(Motion.base()) + fadeIn(Motion.base()),
            exit = if (reduce) ExitTransition.None else shrinkVertically(Motion.fast()) + fadeOut(Motion.fast())
        ) {
            Panel(color = CautionSoft, border = CautionSoft) {
                Text("Revisa la cocina", style = MaterialTheme.typography.titleMedium, color = Caution)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Hay más gas de lo normal, pero todavía no es peligroso. Cierra las perillas de la cocina y abre una ventana.",
                    style = MaterialTheme.typography.bodyMedium, color = Ink
                )
            }
        }

        // ---------------------------------------------------- Resumen rápido
        val air = airLevel(t?.gas, t?.warn == true, t?.alarm == true)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile("Aire", if (t == null) "--" else air.word, air.tone, Modifier.weight(1f), onOpenCasa)
            QuickTile("Temperatura", state.temp?.let { "%.0f°".format(it) } ?: "--", tempWord(state.temp).second, Modifier.weight(1f), onOpenCasa)
            QuickTile("Humedad", state.hum?.let { "%.0f%%".format(it) } ?: "--", humWord(state.hum).second, Modifier.weight(1f), onOpenCasa)
        }
        val ago = t?.let { (now - it.receivedAt) / 1000 }
        Text(
            buildString {
                append(if (t?.extractor == true) "Extractor encendido" else "Extractor apagado")
                append(if (ago == null) "  ·  Sin lecturas todavía" else "  ·  Actualizado ${agoText(ago)}")
            },
            style = MaterialTheme.typography.bodySmall, color = Ink3,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SpeechBubble(text: String, reduce: Boolean) {
    Box(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Card)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                if (reduce) EnterTransition.None togetherWith ExitTransition.None
                else (fadeIn(tween(Motion.BASE, easing = Motion.EaseOut)) + scaleIn(tween(Motion.BASE, easing = Motion.EaseOut), initialScale = 0.96f)) togetherWith
                    fadeOut(tween(Motion.FAST))
            },
            label = "frase"
        ) { phrase ->
            Text(phrase, style = MaterialTheme.typography.bodyLarge, color = Ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun QuickTile(label: String, value: String, tone: Color, modifier: Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressScale(source)
            .clip(RoundedCornerShape(16.dp))
            .background(Card)
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .clickable(source, indication = null, role = Role.Button, onClickLabel = "Ver detalle", onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Ink2)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = tone, maxLines = 1)
    }
}

@Composable
private fun EmergencyPanel(onAttend: () -> Unit) {
    val context = LocalContext.current
    Panel(color = DangerSoft, border = Danger) {
        Text("Qué hacer ahora", style = MaterialTheme.typography.titleLarge, color = Danger)
        Spacer(Modifier.height(10.dp))
        listOf(
            "Abre puertas y ventanas.",
            "No enciendas luces, fósforos ni enchufes.",
            "Cierra la llave del gas si puedes hacerlo sin riesgo.",
            "Si el olor es fuerte, sal de la casa."
        ).forEachIndexed { i, step ->
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(Danger), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", color = Card, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Text(step, style = MaterialTheme.typography.bodyLarge, color = Ink, modifier = Modifier.padding(top = 1.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        AppButton("Estoy atendiendo", onAttend, Modifier.fillMaxWidth(), kind = ButtonKind.Danger)
        Spacer(Modifier.height(8.dp))
        AppButton(
            "Llamar a Bomberos (132)",
            { context.startActivity(Intent(Intent.ACTION_DIAL, "tel:132".toUri())) },
            Modifier.fillMaxWidth(), kind = ButtonKind.Secondary
        )
    }
}
