package com.valeria.eventoscloud.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

/**
 * Única puerta de acceso a los datos. La app nunca habla directo con Firestore desde la interfaz.
 * Ruta de los documentos: organizaciones/{org}/eventos/{id}
 */
class EventosRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val organizacion: String = ORGANIZACION_DEMO,
) {
    private fun coleccion() = db.collection("organizaciones").document(organizacion).collection("eventos")

    val usuarioActual get() = auth.currentUser

    suspend fun iniciarSesion(correo: String, clave: String) {
        auth.signInWithEmailAndPassword(correo.trim(), clave).await()
    }

    suspend fun crearCuenta(correo: String, clave: String) {
        auth.createUserWithEmailAndPassword(correo.trim(), clave).await()
    }

    fun cerrarSesion() = auth.signOut()

    /**
     * Registra el evento. No espera la respuesta del servidor: la escritura queda primero en la caché
     * local (funciona sin conexión) y el SDK la sincroniza cuando hay red. El id se genera en el
     * dispositivo (UUID) para que un reintento nunca duplique el evento.
     */
    fun registrar(tipo: TipoEvento, titulo: String, descripcion: String, sede: String, critico: Boolean): String {
        val uid = requireNotNull(auth.currentUser?.uid) { "Sesión no iniciada" }
        val id = UUID.randomUUID().toString()
        val datos = mapOf(
            "tipo" to tipo.clave,
            "titulo" to titulo.trim(),
            "descripcion" to descripcion.trim(),
            "sede" to sede.trim(),
            "prioridad" to if (critico) "critica" else "normal",
            "creadoPor" to uid,
            "creadoEnDispositivo" to Timestamp(Date()),
            "creadoEnServidor" to FieldValue.serverTimestamp(),
            "version" to 1,
        )
        coleccion().document(id).set(datos)
        return id
    }

    /** Escucha en tiempo real los eventos del usuario, incluido su estado de sincronización. */
    fun observarMisEventos(): Flow<List<Evento>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList()); close(); return@callbackFlow
        }
        val registro = coleccion().whereEqualTo("creadoPor", uid)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val lista = snap?.documents.orEmpty().map { d ->
                    Evento(
                        id = d.id,
                        tipo = TipoEvento.desdeClave(d.getString("tipo")),
                        titulo = d.getString("titulo").orEmpty(),
                        descripcion = d.getString("descripcion").orEmpty(),
                        sede = d.getString("sede").orEmpty(),
                        critico = d.getString("prioridad") == "critica",
                        creadoEnDispositivo = d.getTimestamp("creadoEnDispositivo")?.toDate() ?: Date(0),
                        pendiente = d.metadata.hasPendingWrites(),
                    )
                }.sortedByDescending { it.creadoEnDispositivo }
                trySend(lista)
            }
        awaitClose { registro.remove() }
    }

    /** Simula la pérdida y recuperación de la conexión (útil para demostrar el modo sin conexión). */
    suspend fun cambiarRed(conectado: Boolean) {
        if (conectado) db.enableNetwork().await() else db.disableNetwork().await()
    }

    companion object {
        const val ORGANIZACION_DEMO = "org-demo"
    }
}
