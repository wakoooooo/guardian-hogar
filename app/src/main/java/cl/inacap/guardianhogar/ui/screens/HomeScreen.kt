package cl.inacap.guardianhogar.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.data.ConnState
import cl.inacap.guardianhogar.data.Member
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.components.pressScale
import cl.inacap.guardianhogar.ui.theme.Calm
import cl.inacap.guardianhogar.ui.theme.CalmSoft
import cl.inacap.guardianhogar.ui.theme.CanarySoft
import cl.inacap.guardianhogar.ui.theme.Card
import cl.inacap.guardianhogar.ui.theme.Caution
import cl.inacap.guardianhogar.ui.theme.CautionSoft
import cl.inacap.guardianhogar.ui.theme.Danger
import cl.inacap.guardianhogar.ui.theme.Ink
import cl.inacap.guardianhogar.ui.theme.Ink2
import cl.inacap.guardianhogar.ui.theme.Ink3
import cl.inacap.guardianhogar.ui.theme.Line
import cl.inacap.guardianhogar.ui.theme.LocalReduceMotion
import cl.inacap.guardianhogar.ui.theme.Motion
import cl.inacap.guardianhogar.ui.theme.Paper
import cl.inacap.guardianhogar.ui.theme.Sleep
import cl.inacap.guardianhogar.ui.theme.SleepSoft

private data class Dest(val title: String, val on: ImageVector, val off: ImageVector)

private val dests = listOf(
    Dest("Inicio", Icons.Filled.Face, Icons.Outlined.Face),
    Dest("Mi casa", Icons.Filled.Home, Icons.Outlined.Home),
    Dest("Historial", Icons.Filled.DateRange, Icons.Outlined.DateRange),
    Dest("Familia", Icons.Filled.Person, Icons.Outlined.Person)
)

private const val PAGE_NONE = 0
private const val PAGE_AJUSTES = 1
private const val PAGE_TECNICO = 2

@Composable
fun HomeScreen(vm: MainViewModel, member: Member) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var page by rememberSaveable { mutableIntStateOf(PAGE_NONE) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(it) } }

    BackHandler(page != PAGE_NONE) { page = if (page == PAGE_TECNICO) PAGE_AJUSTES else PAGE_NONE }
    BackHandler(page == PAGE_NONE && tab != 0) { tab = 0 }

    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val conn by vm.connState.collectAsStateWithLifecycle()
    val alarm = telemetry?.alarm == true
    val reduce = LocalReduceMotion.current

    Box(Modifier.fillMaxSize().background(Paper)) {
        Column(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = page * 10 + tab,
                transitionSpec = {
                    if (reduce) EnterTransition.None togetherWith ExitTransition.None
                    else (fadeIn(tween(Motion.BASE, easing = Motion.EaseOut)) +
                        slideInVertically(tween(Motion.BASE, easing = Motion.EaseOut)) { it / 40 }) togetherWith
                        fadeOut(tween(Motion.FAST))
                },
                modifier = Modifier.weight(1f),
                label = "pantallas"
            ) { key ->
                val p = key / 10
                val t = key % 10
                when (p) {
                    PAGE_AJUSTES -> AjustesScreen(vm, member, onBack = { page = PAGE_NONE }, onTecnico = { page = PAGE_TECNICO })
                    PAGE_TECNICO -> TecnicoScreen(vm, member, onBack = { page = PAGE_AJUSTES })
                    else -> Column(Modifier.fillMaxSize()) {
                        TopBar(
                            title = if (t == 0) "Hola, ${member.nombre.substringBefore(' ')}" else dests[t].title,
                            conn = conn,
                            onSettings = { page = PAGE_AJUSTES }
                        )
                        AnimatedVisibility(
                            visible = alarm && t != 0,
                            enter = if (reduce) EnterTransition.None else expandVertically(Motion.base()) + fadeIn(Motion.base()),
                            exit = if (reduce) ExitTransition.None else shrinkVertically(Motion.fast()) + fadeOut(Motion.fast())
                        ) { AlarmStrip(onClick = { tab = 0 }) }
                        Box(Modifier.weight(1f)) {
                            when (t) {
                                0 -> InicioTab(vm, member, onOpenCasa = { tab = 1 })
                                1 -> MiCasaTab(vm, member)
                                2 -> HistorialTab(vm)
                                else -> FamiliaTab(vm, member)
                            }
                        }
                    }
                }
            }
            if (page == PAGE_NONE) BottomBar(tab) { tab = it }
        }
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = if (page == PAGE_NONE) 84.dp else 16.dp)
        ) { data -> AppSnackbar(data.visuals.message) }
    }
}

@Composable
private fun TopBar(title: String, conn: ConnState, onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Ink, maxLines = 1)
        }
        ConnPill(conn)
        val source = remember { MutableInteractionSource() }
        Box(
            Modifier
                .size(48.dp)
                .pressScale(source, 0.92f)
                .clip(CircleShape)
                .clickable(source, indication = null, role = Role.Button, onClick = onSettings)
                .semantics { contentDescription = "Ajustes" },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Settings, null, tint = Ink2) }
    }
}

@Composable
private fun ConnPill(conn: ConnState) {
    val (text, tone, soft) = when (conn) {
        ConnState.CONECTADO -> Triple("En línea", Calm, CalmSoft)
        ConnState.CONECTANDO -> Triple("Conectando", Caution, CautionSoft)
        ConnState.DESCONECTADO -> Triple("Sin internet", Sleep, SleepSoft)
    }
    val bg by animateColorAsState(soft, Motion.base(), label = "conn")
    Row(
        Modifier.clip(CircleShape).background(bg).padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics { contentDescription = "Conexión: $text" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(tone))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = tone)
    }
}

@Composable
private fun AlarmStrip(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Danger)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Hay gas en la cocina", color = Card, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Text("Qué hacer  ›", color = Card, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Card).navigationBarsPadding()) {
        HorizontalDivider(color = Line, thickness = 1.dp)
        Row(Modifier.fillMaxWidth().height(72.dp), verticalAlignment = Alignment.CenterVertically) {
            dests.forEachIndexed { i, d ->
                val active = i == selected
                val source = remember { MutableInteractionSource() }
                val pill by animateColorAsState(if (active) CanarySoft else Card, Motion.fast(), label = "tab")
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 64.dp)
                        .clickable(source, indication = null, role = Role.Tab) { onSelect(i) }
                        .semantics { this.selected = active },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier.pressScale(source, 0.9f).clip(CircleShape).background(pill).padding(horizontal = 18.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) { Icon(if (active) d.on else d.off, null, tint = if (active) Ink else Ink3, modifier = Modifier.size(24.dp)) }
                    Spacer(Modifier.height(4.dp))
                    Text(d.title, style = MaterialTheme.typography.labelSmall, color = if (active) Ink else Ink3)
                }
            }
        }
    }
}

/** Aviso breve tipo "Sonner": píldora oscura, sin botones, una sola línea de idea. */
@Composable
fun AppSnackbar(message: String) {
    Box(
        Modifier
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Ink)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) { Text(message, color = Card, style = MaterialTheme.typography.bodyMedium) }
}

@Composable
internal fun rememberNow(): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { kotlinx.coroutines.delay(1000); now = System.currentTimeMillis() }
    }
    return now
}
