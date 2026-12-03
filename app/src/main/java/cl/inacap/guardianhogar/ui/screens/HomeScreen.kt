package cl.inacap.guardianhogar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.data.ConnState
import cl.inacap.guardianhogar.data.Member
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.theme.Danger
import cl.inacap.guardianhogar.ui.theme.Ok
import cl.inacap.guardianhogar.ui.theme.Warn

private data class Tab(val title: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("Panel", Icons.Default.Home),
    Tab("Control", Icons.Default.Build),
    Tab("Historial", Icons.Default.DateRange),
    Tab("Familia", Icons.Default.Notifications),
    Tab("Ajustes", Icons.Default.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: MainViewModel, member: Member) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    val conn by vm.connState.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val alarm = telemetry?.alarm == true

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Guardián del Hogar", fontWeight = FontWeight.Bold)
                        Text("${member.nombre} · ${member.role.label}", style = MaterialTheme.typography.labelMedium)
                    }
                },
                actions = { ConnBadge(conn) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(t.icon, contentDescription = t.title) },
                        label = { Text(t.title) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            if (alarm) AlarmBanner(onAttend = { vm.attendAlarm() })
            Box(Modifier.fillMaxSize()) {
                when (tab) {
                    0 -> PanelTab(vm)
                    1 -> ControlTab(vm, member)
                    2 -> HistorialTab(vm)
                    3 -> FamiliaTab(vm, member)
                    else -> AjustesTab(vm, member)
                }
            }
        }
    }
}

@Composable
private fun ConnBadge(state: ConnState) {
    val color = when (state) {
        ConnState.CONECTADO -> Ok
        ConnState.CONECTANDO -> Warn
        ConnState.DESCONECTADO -> Danger
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Text(
            when (state) {
                ConnState.CONECTADO -> " En línea"
                ConnState.CONECTANDO -> " Reconectando"
                ConnState.DESCONECTADO -> " Sin conexión"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}

@Composable
private fun AlarmBanner(onAttend: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Danger).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.Warning, null, tint = Color.White)
            Text(
                "  EMERGENCIA DE GAS – extractor activado",
                color = Color.White, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Button(
            onClick = onAttend,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Danger)
        ) { Text("Atender") }
    }
}
