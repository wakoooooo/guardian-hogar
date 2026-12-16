package cl.inacap.guardianhogar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.inacap.guardianhogar.ui.AppRoot
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.theme.GuardianTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // El permiso de notificaciones se pide en el paso 3 de la bienvenida, con contexto
        setContent {
            GuardianTheme { AppRoot(vm) }
        }
    }
}
