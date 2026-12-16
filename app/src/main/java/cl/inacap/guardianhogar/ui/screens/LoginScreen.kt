package cl.inacap.guardianhogar.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.avatar.CanaryState
import cl.inacap.guardianhogar.ui.avatar.CanaryView
import cl.inacap.guardianhogar.ui.avatar.Mood
import cl.inacap.guardianhogar.ui.components.AppButton
import cl.inacap.guardianhogar.ui.components.AppTextField
import cl.inacap.guardianhogar.ui.components.ButtonKind
import cl.inacap.guardianhogar.ui.theme.CanarySoft
import cl.inacap.guardianhogar.ui.theme.Ink
import cl.inacap.guardianhogar.ui.theme.Ink2
import cl.inacap.guardianhogar.ui.theme.Ink3
import cl.inacap.guardianhogar.ui.theme.Line
import cl.inacap.guardianhogar.ui.theme.Motion
import cl.inacap.guardianhogar.ui.theme.Paper

@Composable
fun LoginScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val busy by vm.busy.collectAsStateWithLifecycle()
    val vibrate by vm.vibrate.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(it) } }

    var register by rememberSaveable { mutableStateOf(false) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    // La contraseña no se guarda en el estado persistente (rememberSaveable) por seguridad
    var password by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Paper)) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Box(Modifier.fillMaxWidth().background(CanarySoft, MaterialTheme.shapes.extraLarge), contentAlignment = Alignment.Center) {
                CanaryView(
                    state = CanaryState(Mood.TRANQUILO, extractorOn = false, temp = null, hum = null),
                    name = "Guardián", phrase = "Hola", vibrate = vibrate, onPet = {},
                    modifier = Modifier.padding(vertical = 12.dp), size = 150.dp
                )
            }
            Spacer(Modifier.height(20.dp))
            Text("Guardián del Hogar", style = MaterialTheme.typography.headlineMedium, color = Ink)
            Text(
                "Un canario que cuida el aire de tu cocina y avisa a toda la familia.",
                style = MaterialTheme.typography.bodyLarge, color = Ink2, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))

            AnimatedVisibility(
                register,
                enter = expandVertically(Motion.base()) + fadeIn(Motion.base()),
                exit = shrinkVertically(Motion.fast()) + fadeOut(Motion.fast())
            ) {
                Column {
                    AppTextField(nombre, { nombre = it }, "Tu nombre")
                    Spacer(Modifier.height(8.dp))
                }
            }
            AppTextField(email, { email = it.trim() }, "Correo", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            Spacer(Modifier.height(8.dp))
            AppTextField(
                password, { password = it }, "Contraseña",
                supporting = if (register) "Mínimo 8 caracteres, con letras y números" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                trailing = { TextButton(onClick = { show = !show }) { Text(if (show) "Ocultar" else "Ver", color = Ink2) } }
            )
            Spacer(Modifier.height(16.dp))

            if (busy) {
                Box(Modifier.height(56.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Ink, modifier = Modifier.size(28.dp)) }
            } else {
                AppButton(
                    if (register) "Crear cuenta" else "Ingresar",
                    { if (register) vm.register(email, password, nombre) else vm.signIn(email, password) },
                    Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                AppButton("Continuar con Google", { vm.signInGoogle(context) }, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary)
                Spacer(Modifier.height(4.dp))
                AppButton(
                    if (register) "Ya tengo cuenta" else "Crear una cuenta nueva",
                    { register = !register }, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet
                )
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Line)
            Row(Modifier.padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
                Text(
                    "Conexión cifrada. Solo entran las personas que tu familia autorizó.",
                    style = MaterialTheme.typography.bodySmall, color = Ink3, textAlign = TextAlign.Center
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp)) { AppSnackbar(it.visuals.message) }
    }
}
