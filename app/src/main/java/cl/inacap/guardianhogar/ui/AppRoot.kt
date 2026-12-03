package cl.inacap.guardianhogar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.data.MemberState
import cl.inacap.guardianhogar.ui.screens.HomeScreen
import cl.inacap.guardianhogar.ui.screens.LoginScreen

@Composable
fun AppRoot(vm: MainViewModel) {
    val state by vm.memberState.collectAsStateWithLifecycle()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (val s = state) {
            MemberState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            MemberState.SignedOut -> LoginScreen(vm)
            is MemberState.Unverified -> InfoScreen(
                icon = { Icon(Icons.Default.Email, null, Modifier.padding(8.dp)) },
                title = "Verifica tu correo",
                text = "Enviamos un enlace de verificación a ${s.email}. Ábrelo y luego presiona \"Ya verifiqué\".",
                vm = vm,
                primary = "Ya verifiqué" to { vm.checkVerified() },
                secondary = "Reenviar correo" to { vm.resendVerification() }
            )
            is MemberState.Denied -> InfoScreen(
                icon = { Icon(Icons.Default.Lock, null, Modifier.padding(8.dp)) },
                title = "Acceso restringido",
                text = "${s.email}\n\n${s.reason}",
                vm = vm
            )
            is MemberState.Ok -> HomeScreen(vm, s.member)
        }
    }
}

@Composable
private fun InfoScreen(
    icon: @Composable () -> Unit,
    title: String,
    text: String,
    vm: MainViewModel,
    primary: Pair<String, () -> Unit>? = null,
    secondary: Pair<String, () -> Unit>? = null
) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon()
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Text(text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        primary?.let { Button(onClick = it.second) { Text(it.first) } }
        secondary?.let { OutlinedButton(onClick = it.second) { Text(it.first) } }
        TextButton(onClick = { vm.signOut(context) }) { Text("Cerrar sesión") }
    }
}
