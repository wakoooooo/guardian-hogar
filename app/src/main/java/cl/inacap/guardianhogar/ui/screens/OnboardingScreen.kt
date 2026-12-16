package cl.inacap.guardianhogar.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.avatar.CanaryState
import cl.inacap.guardianhogar.ui.avatar.CanaryView
import cl.inacap.guardianhogar.ui.avatar.Mood
import cl.inacap.guardianhogar.ui.components.AppButton
import cl.inacap.guardianhogar.ui.components.AppTextField
import cl.inacap.guardianhogar.ui.components.ButtonKind
import cl.inacap.guardianhogar.ui.components.Panel
import cl.inacap.guardianhogar.ui.components.SwitchRow
import cl.inacap.guardianhogar.ui.theme.Card
import cl.inacap.guardianhogar.ui.theme.Ink
import cl.inacap.guardianhogar.ui.theme.Ink2
import cl.inacap.guardianhogar.ui.theme.Line
import cl.inacap.guardianhogar.ui.theme.LocalReduceMotion
import cl.inacap.guardianhogar.ui.theme.Motion
import cl.inacap.guardianhogar.ui.theme.Paper
import cl.inacap.guardianhogar.ui.theme.Pixel

/** Bienvenida de 3 pasos: conocer y nombrar al canario, qué significa cada gesto, y permisos. */
@Composable
fun OnboardingScreen(vm: MainViewModel) {
    val saved by vm.canaryName.collectAsStateWithLifecycle()
    val vibrate by vm.vibrate.collectAsStateWithLifecycle()
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf(saved) }
    val reduce = LocalReduceMotion.current
    BackHandler(step > 0) { step-- }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.finishOnboarding(name)
    }
    fun finish() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else vm.finishOnboarding(name)
    }

    Column(Modifier.fillMaxSize().background(Paper).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(24.dp).semantics { contentDescription = "Paso ${step + 1} de 3" },
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) { repeat(3) { i -> StepBar(i <= step, Modifier.weight(1f)) } }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (reduce) EnterTransition.None togetherWith ExitTransition.None
                else {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(Motion.BASE, easing = Motion.EaseOut)) +
                        slideInHorizontally(tween(Motion.BASE, easing = Motion.EaseOut)) { dir * it / 12 }) togetherWith
                        fadeOut(tween(Motion.FAST))
                }
            },
            modifier = Modifier.weight(1f),
            label = "bienvenida"
        ) { s ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (s) {
                    0 -> {
                        Hero(Mood.TRANQUILO, name.ifBlank { "Piñón" }, vibrate)
                        Text(name.ifBlank { "Piñón" }.uppercase(), fontFamily = Pixel, fontSize = 18.sp, color = Ink)
                        Spacer(Modifier.height(16.dp))
                        Title("Te presento a tu canario")
                        Body(
                            "Antes, en las minas se llevaba un canario porque notaba el gas antes que las personas. " +
                                "Este vive en tu teléfono y siente lo que mide el sensor de tu cocina."
                        )
                        Spacer(Modifier.height(20.dp))
                        AppTextField(name, { name = it.take(14) }, "¿Cómo se llamará?", supporting = "Puedes cambiarlo después en Ajustes")
                    }
                    1 -> {
                        Title("Míralo y sabrás cómo está tu casa")
                        Spacer(Modifier.height(12.dp))
                        MoodExample(Mood.TRANQUILO, "Tranquilo", "El aire está limpio. No tienes que hacer nada.", vibrate)
                        MoodExample(Mood.INQUIETO, "Inquieto", "Hay un poco de gas. Revisa la cocina.", vibrate)
                        MoodExample(Mood.ALARMA, "Asustado", "Hay gas. Te dirá paso a paso qué hacer.", vibrate)
                        MoodExample(Mood.DURMIENDO, "Dormido", "No escucha al sensor. Revisa que esté enchufado.", vibrate)
                        Body("Si lo tocas, lo acaricias.")
                    }
                    else -> {
                        Hero(Mood.ALARMA, name, vibrate)
                        Title("Te avisaremos aunque no tengas la app abierta")
                        Body("Si hay gas, sonará una alerta en tu teléfono y en el de toda tu familia. Para eso necesitamos tu permiso.")
                        Spacer(Modifier.height(16.dp))
                        Panel {
                            SwitchRow("Vibrar con las alarmas", "Recomendado", vibrate, { vm.setVibrate(it) })
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }

        Column(Modifier.padding(24.dp)) {
            when (step) {
                0 -> AppButton("Continuar", { step = 1 }, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
                1 -> AppButton("Entendido", { step = 2 }, Modifier.fillMaxWidth())
                else -> AppButton("Activar avisos y empezar", { finish() }, Modifier.fillMaxWidth())
            }
            if (step > 0) {
                Spacer(Modifier.height(4.dp))
                AppButton("Atrás", { step-- }, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
            }
        }
    }
}

@Composable
private fun StepBar(active: Boolean, modifier: Modifier) {
    val c by animateColorAsState(if (active) Ink else Line, Motion.base(), label = "paso")
    val h by animateDpAsState(if (active) 6.dp else 4.dp, Motion.base(), label = "pasoH")
    Box(modifier.height(h).clip(CircleShape).background(c))
}

@Composable
private fun Hero(mood: Mood, name: String, vibrate: Boolean) {
    CanaryView(
        state = CanaryState(mood, false, null, null), name = name, phrase = "", vibrate = vibrate,
        onPet = {}, size = 200.dp
    )
}

@Composable
private fun Title(text: String) =
    Text(text, style = MaterialTheme.typography.headlineSmall, color = Ink, textAlign = TextAlign.Center)

@Composable
private fun Body(text: String) =
    Text(text, style = MaterialTheme.typography.bodyLarge, color = Ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))

@Composable
private fun MoodExample(mood: Mood, title: String, text: String, vibrate: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(MaterialTheme.shapes.large).background(Card).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(76.dp).clip(MaterialTheme.shapes.medium).background(mood.soft), contentAlignment = Alignment.Center) {
            CanaryView(CanaryState(mood, false, null, null), title, text, vibrate, onPet = {}, size = 68.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = mood.tone)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = Ink)
        }
    }
}
