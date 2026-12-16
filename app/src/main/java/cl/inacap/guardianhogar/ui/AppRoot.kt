package cl.inacap.guardianhogar.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.data.MemberState
import cl.inacap.guardianhogar.ui.avatar.CanaryState
import cl.inacap.guardianhogar.ui.avatar.CanaryView
import cl.inacap.guardianhogar.ui.avatar.Mood
import cl.inacap.guardianhogar.ui.components.AppButton
import cl.inacap.guardianhogar.ui.components.ButtonKind
import cl.inacap.guardianhogar.ui.screens.AppSnackbar
import cl.inacap.guardianhogar.ui.screens.HomeScreen
import cl.inacap.guardianhogar.ui.screens.LoginScreen
import cl.inacap.guardianhogar.ui.screens.OnboardingScreen
import cl.inacap.guardianhogar.ui.theme.Ink
import cl.inacap.guardianhogar.ui.theme.Ink2
import cl.inacap.guardianhogar.ui.theme.Motion
import cl.inacap.guardianhogar.ui.theme.Paper

@Composable
fun AppRoot(vm: MainViewModel) {
    val state by vm.memberState.collectAsStateWithLifecycle()
    val onboarded by vm.onboardingDone.collectAsStateWithLifecycle()

    // La clave agrupa estados para animar solo cambios de pantalla reales (no cada actualización)
    val key = when (val s = state) {
        MemberState.Loading -> "loading"
        MemberState.SignedOut -> "login"
        is MemberState.Unverified -> "unverified"
        is MemberState.Denied -> "denied"
        is MemberState.Ok -> if (onboarded) "home" else "onboarding"
    }
    Box(Modifier.fillMaxSize().background(Paper)) {
        Crossfade(key, animationSpec = Motion.base(), label = "raiz") { k ->
            val s = state
            when {
                k == "loading" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Ink, modifier = Modifier.size(32.dp))
                }
                k == "login" -> LoginScreen(vm)
                k == "unverified" && s is MemberState.Unverified -> InfoScreen(
                    mood = Mood.ESPERANDO,
                    title = "Revisa tu correo",
                    text = "Te enviamos un enlace a ${s.email}. Ábrelo y después toca \"Ya lo abrí\".",
                    vm = vm,
                    primary = "Ya lo abrí" to { vm.checkVerified() },
                    secondary = "Enviar el correo otra vez" to { vm.resendVerification() }
                )
                k == "denied" && s is MemberState.Denied -> InfoScreen(
                    mood = Mood.DURMIENDO,
                    title = "Todavía no tienes acceso",
                    text = "${s.reason}\n\nPídele a quien administra la casa que agregue ${s.email} en la pestaña Familia.",
                    vm = vm
                )
                k == "onboarding" -> OnboardingScreen(vm)
                s is MemberState.Ok -> HomeScreen(vm, s.member)
            }
        }
    }
}

@Composable
private fun InfoScreen(
    mood: Mood,
    title: String,
    text: String,
    vm: MainViewModel,
    primary: Pair<String, () -> Unit>? = null,
    secondary: Pair<String, () -> Unit>? = null
) {
    val context = LocalContext.current
    val vibrate by vm.vibrate.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(it) } }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CanaryView(CanaryState(mood, false, null, null), "Guardián", title, vibrate, onPet = {}, size = 160.dp)
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge, color = Ink2, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            primary?.let { AppButton(it.first, it.second, Modifier.fillMaxWidth()) }
            secondary?.let { Spacer(Modifier.height(8.dp)); AppButton(it.first, it.second, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary) }
            Spacer(Modifier.height(4.dp))
            AppButton("Cerrar sesión", { vm.signOut(context) }, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp)) { AppSnackbar(it.visuals.message) }
    }
}
