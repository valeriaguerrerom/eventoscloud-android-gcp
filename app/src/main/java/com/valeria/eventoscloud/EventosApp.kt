package com.valeria.eventoscloud

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

/**
 * Inicializa Firebase (proyecto de Google Cloud) al arrancar la aplicación.
 * Los datos del proyecto vienen de BuildConfig, así el mismo código sirve para el
 * proyecto real o para Firebase Emulator Suite en pruebas.
 */
class EventosApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (FirebaseApp.getApps(this).isEmpty()) {
            val opciones = FirebaseOptions.Builder()
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .build()
            FirebaseApp.initializeApp(this, opciones)
        }
        val db = FirebaseFirestore.getInstance()
        val auth = FirebaseAuth.getInstance()
        // Caché persistente: permite registrar y consultar eventos sin conexión.
        db.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
            .build()
        if (BuildConfig.USAR_EMULADOR) {
            // 10.0.2.2 es la máquina anfitriona vista desde el emulador de Android
            db.useEmulator(BuildConfig.HOST_EMULADOR, 8080)
            auth.useEmulator(BuildConfig.HOST_EMULADOR, 9099)
            Log.i("EventosCloud", "Usando Firebase Emulator Suite en ${BuildConfig.HOST_EMULADOR}")
        }
    }
}
