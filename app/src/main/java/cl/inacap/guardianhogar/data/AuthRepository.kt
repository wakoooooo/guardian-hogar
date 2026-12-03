package cl.inacap.guardianhogar.data

import android.annotation.SuppressLint
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Autenticación con Firebase Authentication:
 *  - correo + contraseña (con verificación de correo obligatoria)
 *  - cuenta de Google (Credential Manager)
 * Las contraseñas nunca se guardan en el teléfono: Firebase las almacena con hash (scrypt) en la nube
 * y la sesión se mantiene con tokens que se renuevan automáticamente.
 */
class AuthRepository(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {

    val currentUser: FirebaseUser? get() = auth.currentUser

    fun userFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun isVerified(user: FirebaseUser): Boolean =
        user.isEmailVerified || user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }

    suspend fun signInEmail(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    suspend fun register(email: String, password: String, nombre: String) {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: return
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(nombre.trim()).build()).await()
        user.sendEmailVerification().await()
    }

    suspend fun resendVerification() {
        auth.currentUser?.sendEmailVerification()?.await()
    }

    /** Recarga el usuario para saber si ya verificó el correo. */
    suspend fun reload(): FirebaseUser? {
        auth.currentUser?.reload()?.await()
        // Forzar un token nuevo para que Firestore vea email_verified = true
        auth.currentUser?.getIdToken(true)?.await()
        return auth.currentUser
    }

    @SuppressLint("DiscouragedApi")
    suspend fun signInWithGoogle(activityContext: Context) {
        // default_web_client_id lo genera el plugin google-services cuando se habilita Google en Firebase
        val resId = activityContext.resources.getIdentifier(
            "default_web_client_id", "string", activityContext.packageName
        )
        check(resId != 0) {
            "Google no está habilitado: activa el proveedor Google en Firebase, registra la huella SHA-1 y descarga de nuevo google-services.json"
        }
        val option = GetSignInWithGoogleOption.Builder(activityContext.getString(resId)).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = CredentialManager.create(activityContext).getCredential(activityContext, request)
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val google = GoogleIdTokenCredential.createFrom(credential.data)
            auth.signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await()
        } else {
            error("Credencial de Google no reconocida")
        }
    }

    suspend fun signOut(context: Context) {
        auth.signOut()
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }
}
