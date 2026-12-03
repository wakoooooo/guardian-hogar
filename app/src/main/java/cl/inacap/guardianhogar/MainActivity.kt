package cl.inacap.guardianhogar

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import cl.inacap.guardianhogar.ui.AppRoot
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.theme.GuardianTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    // Permiso en tiempo de ejecución para notificaciones (Android 13+)
    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            GuardianTheme { AppRoot(vm) }
        }
    }
}
