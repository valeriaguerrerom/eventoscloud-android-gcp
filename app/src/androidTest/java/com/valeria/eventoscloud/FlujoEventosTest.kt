package com.valeria.eventoscloud

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.auth.FirebaseAuth
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prueba de extremo a extremo contra Firebase Emulator Suite:
 * crear cuenta, registrar un evento en línea, registrar otro sin conexión y verificar la sincronización.
 * Guarda capturas en Descargas/EventosCloud para la documentación.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class FlujoEventosTest {
    @get:Rule val regla = createAndroidComposeRule<MainActivity>()

    @Before fun limpiarSesion() { FirebaseAuth.getInstance().signOut() }

    private fun cerrarTeclado() {
        try { Espresso.closeSoftKeyboard() } catch (e: Throwable) { }
        regla.waitForIdle()
    }

    private fun esperarTexto(tag: String, texto: String, msTope: Long) {
        irA(hasTestTag(tag))
        regla.waitUntil(msTope) {
            regla.onAllNodes(hasTestTag(tag) and hasText(texto, substring = true), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun captura(nombre: String) {
        cerrarTeclado()
        Thread.sleep(800)
        val inst = InstrumentationRegistry.getInstrumentation()
        val bmp: Bitmap = inst.uiAutomation.takeScreenshot() ?: return
        val resolver = inst.targetContext.contentResolver
        val valores = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, "$nombre.png")
            put(MediaStore.Downloads.MIME_TYPE, "image/png")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/EventosCloud")
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores) ?: return
        resolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun irA(nodo: SemanticsMatcher) {
        regla.onNodeWithTag("pantalla_eventos").performScrollToNode(nodo)
    }

    /** La lista es perezosa (LazyColumn): hay que desplazarse hasta la tarjeta para que exista en pantalla. */
    private fun esperarTarjeta(titulo: String, estado: String, msTope: Long) {
        val nodo = hasTestTag("evento_$titulo") and (hasText(estado) or hasAnyDescendant(hasText(estado)))
        regla.waitUntil(msTope) {
            try { irA(nodo); true } catch (e: Throwable) { false }
        }
    }

    private fun llenarYGuardar(titulo: String, descripcion: String, tipo: String, critico: Boolean = false) {
        irA(hasTestTag("campo_titulo"))
        regla.onNodeWithTag("tipo_$tipo").performClick()
        regla.onNodeWithTag("campo_titulo").performTextReplacement(titulo)
        regla.onNodeWithTag("campo_descripcion").performTextReplacement(descripcion)
        cerrarTeclado()
        irA(hasTestTag("boton_guardar"))
        if (critico) regla.onNodeWithTag("check_critico").performClick()
        regla.onNodeWithTag("boton_guardar").performClick()
    }

    @Test fun registrarSincronizarYTrabajarSinConexion() {
        val correo = "supervisor${System.currentTimeMillis()}@eventoscloud.test"
        regla.onNodeWithTag("campo_correo").performTextInput(correo)
        regla.onNodeWithTag("campo_clave").performTextInput("Clave.Segura2026")
        captura("01_inicio_sesion")
        regla.onNodeWithTag("boton_crear_cuenta").performClick()
        regla.waitUntilExactlyOneExists(hasTestTag("pantalla_eventos"), 30_000)
        captura("02_pantalla_principal")

        // 1. Eventos en línea: deben quedar sincronizados con Cloud Firestore
        llenarYGuardar("Fuga de agua en bodega 2", "Se detectó goteo en el techo de la bodega", "incidente", critico = true)
        esperarTarjeta("Fuga de agua en bodega 2", "Sincronizado", 30_000)
        llenarYGuardar("Mantenimiento preventivo UPS", "Cambio de baterías del cuarto de equipos", "mantenimiento")
        esperarTarjeta("Mantenimiento preventivo UPS", "Sincronizado", 30_000)
        irA(hasText("Mis eventos", substring = true))
        captura("03_eventos_sincronizados")

        // 2. Sin conexión: el evento se guarda en el dispositivo y queda pendiente
        irA(hasTestTag("switch_sin_conexion"))
        regla.onNodeWithTag("switch_sin_conexion").performClick()
        regla.waitUntil(10_000) {
            regla.onAllNodes(hasText("Sin conexión"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(2000)
        llenarYGuardar("Visita técnica sin señal", "Registrado en zona rural sin cobertura", "visita")
        captura("04a_guardado_sin_conexion")
        esperarTexto("contador_pendientes", "1 pendiente", 20_000)
        esperarTarjeta("Visita técnica sin señal", "Pendiente", 20_000)
        captura("04_evento_pendiente_sin_conexion")

        // 3. Al volver la conexión el SDK sincroniza solo
        irA(hasTestTag("switch_sin_conexion"))
        regla.onNodeWithTag("switch_sin_conexion").performClick()
        esperarTexto("contador_pendientes", "0 pendiente", 40_000)
        esperarTarjeta("Visita técnica sin señal", "Sincronizado", 40_000)
        captura("05_sincronizado_al_volver_conexion")
    }
}

private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllNodesWithTextCount(texto: String): Int =
    onAllNodes(hasText(texto), useUnmergedTree = true).fetchSemanticsNodes().size
