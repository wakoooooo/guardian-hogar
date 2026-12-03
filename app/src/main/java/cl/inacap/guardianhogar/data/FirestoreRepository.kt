package cl.inacap.guardianhogar.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore como base de datos en la nube.
 * La persistencia offline de Firestore actúa como almacenamiento temporal en el teléfono:
 * si no hay internet, las escrituras quedan en la caché local (SQLite interno del SDK)
 * y se sincronizan solas cuando vuelve la conexión.
 *
 * Colecciones:
 *  miembros/{email}  -> { nombre, rol: "admin" | "observador" }      (control de acceso)
 *  lecturas/{src_seq}-> { gas, temp, hum, ext, alarm, ts, src, seq }  (historial del sensor)
 *  eventos/{auto}    -> { tipo, detalle, autorNombre, autorEmail, tsMs, creado } (auditoría)
 */
class FirestoreRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    fun memberFlow(email: String): Flow<MemberState> = callbackFlow {
        val reg = db.collection("miembros").document(email.lowercase())
            .addSnapshotListener { snap, err ->
                when {
                    err != null -> trySend(MemberState.Denied(email, "Sin permiso: ${err.message}"))
                    snap == null || !snap.exists() -> trySend(
                        MemberState.Denied(email, "Tu cuenta no está autorizada en este hogar. Pide al administrador que te agregue.")
                    )
                    else -> {
                        val role = if (snap.getString("rol")?.trim()?.lowercase() == "admin") Role.ADMIN else Role.OBSERVADOR
                        trySend(MemberState.Ok(Member(email, snap.getString("nombre") ?: email, role)))
                    }
                }
            }
        awaitClose { reg.remove() }
    }

    fun membersFlow(): Flow<List<Member>> = callbackFlow {
        val reg = db.collection("miembros").addSnapshotListener { snap, _ ->
            trySend(snap?.documents?.map {
                Member(it.id, it.getString("nombre") ?: it.id,
                    if (it.getString("rol")?.trim()?.lowercase() == "admin") Role.ADMIN else Role.OBSERVADOR)
            } ?: emptyList())
        }
        awaitClose { reg.remove() }
    }

    fun historialFlow(limit: Long = 60): Flow<HistorialState> = callbackFlow {
        val reg = db.collection("lecturas")
            .orderBy("ts", Query.Direction.DESCENDING)
            .limit(limit)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val items = snap.documents.map {
                    Lectura(
                        id = it.id,
                        gas = (it.getLong("gas") ?: 0).toInt(),
                        temp = it.getDouble("temp") ?: 0.0,
                        hum = it.getDouble("hum") ?: 0.0,
                        ext = it.getBoolean("ext") ?: false,
                        alarm = it.getBoolean("alarm") ?: false,
                        ts = it.getLong("ts") ?: 0
                    )
                }
                trySend(HistorialState(items, snap.metadata.hasPendingWrites()))
            }
        awaitClose { reg.remove() }
    }

    fun eventosFlow(limit: Long = 40): Flow<List<Evento>> = callbackFlow {
        val reg = db.collection("eventos")
            .orderBy("tsMs", Query.Direction.DESCENDING)
            .limit(limit)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.map {
                    Evento(
                        id = it.id,
                        tipo = it.getString("tipo") ?: "",
                        detalle = it.getString("detalle") ?: "",
                        autorNombre = it.getString("autorNombre") ?: "",
                        autorEmail = it.getString("autorEmail") ?: "",
                        tsMs = it.getLong("tsMs") ?: 0
                    )
                } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    /** Escritura idempotente: el id es origen+seq, así dos teléfonos no duplican la misma lectura. */
    fun saveLectura(t: Telemetry) {
        if (t.ts <= 0) return
        val data = hashMapOf(
            "gas" to t.gas,
            "temp" to t.temp,
            "hum" to t.hum,
            "ext" to t.extractor,
            "alarm" to t.alarm,
            "ts" to t.ts,
            "src" to t.src,
            "seq" to t.seq
        )
        db.collection("lecturas").document("${t.src}_${t.seq}").set(data)
            .addOnFailureListener { Log.w(TAG, "No se guardó la lectura", it) }
    }

    fun logEvento(tipo: String, detalle: String, member: Member) {
        val data = hashMapOf(
            "tipo" to tipo,
            "detalle" to detalle,
            "autorNombre" to member.nombre,
            "autorEmail" to member.email.lowercase(),
            "tsMs" to System.currentTimeMillis(),
            "creado" to FieldValue.serverTimestamp()
        )
        db.collection("eventos").add(data)
            .addOnFailureListener { Log.w(TAG, "No se registró el evento", it) }
    }

    suspend fun addMember(email: String, nombre: String, role: Role) {
        val data = hashMapOf("nombre" to nombre, "rol" to if (role == Role.ADMIN) "admin" else "observador")
        db.collection("miembros").document(email.trim().lowercase()).set(data).await()
    }

    companion object { private const val TAG = "FirestoreRepo" }
}
