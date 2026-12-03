package cl.inacap.guardianhogar

import android.app.Application
import cl.inacap.guardianhogar.notify.AlertNotifier
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class GuardianApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AlertNotifier.createChannel(this)
        // Caché persistente de Firestore (almacenamiento temporal offline) de 50 MB
        runCatching {
            FirebaseFirestore.getInstance().firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().setSizeBytes(50L * 1024 * 1024).build())
                .build()
        }
    }
}
