package com.valeria.eventoscloud.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valeria.eventoscloud.data.Evento
import com.valeria.eventoscloud.data.EventosRepository
import com.valeria.eventoscloud.data.TipoEvento
import com.valeria.eventoscloud.data.ValidadorEvento
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoUi(
    val sesionIniciada: Boolean = false,
    val correo: String = "",
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val sinConexion: Boolean = false,
    val eventos: List<Evento> = emptyList(),
)

class EventosViewModel(private val repo: EventosRepository = EventosRepository()) : ViewModel() {
    private val _estado = MutableStateFlow(
        EstadoUi(sesionIniciada = repo.usuarioActual != null, correo = repo.usuarioActual?.email.orEmpty())
    )
    val estado: StateFlow<EstadoUi> = _estado.asStateFlow()
    private var escucha: Job? = null

    init { if (repo.usuarioActual != null) escucharEventos() }

    fun entrar(correo: String, clave: String, crear: Boolean) {
        if (correo.isBlank() || clave.length < 6) {
            _estado.update { it.copy(mensaje = "Escribe un correo y una contraseña de al menos 6 caracteres") }
            return
        }
        _estado.update { it.copy(cargando = true, mensaje = null) }
        viewModelScope.launch {
            runCatching { if (crear) repo.crearCuenta(correo, clave) else repo.iniciarSesion(correo, clave) }
                .onSuccess {
                    _estado.update { it.copy(cargando = false, sesionIniciada = true, correo = correo.trim()) }
                    escucharEventos()
                }
                .onFailure { e -> _estado.update { it.copy(cargando = false, mensaje = e.localizedMessage ?: "No se pudo iniciar sesión") } }
        }
    }

    private fun escucharEventos() {
        escucha?.cancel()
        escucha = viewModelScope.launch {
            repo.observarMisEventos().collect { lista -> _estado.update { it.copy(eventos = lista) } }
        }
    }

    /** Devuelve true si el evento se registró (localmente o en la nube). */
    fun registrar(tipo: TipoEvento, titulo: String, descripcion: String, sede: String, critico: Boolean): Boolean {
        val error = ValidadorEvento.validar(titulo, descripcion, sede)
        if (error != null) { _estado.update { it.copy(mensaje = error) }; return false }
        repo.registrar(tipo, titulo, descripcion, sede, critico)
        _estado.update {
            it.copy(mensaje = if (it.sinConexion) "Guardado en el dispositivo. Se sincronizará al volver la conexión" else "Evento registrado")
        }
        return true
    }

    fun cambiarModoSinConexion(sinConexion: Boolean) {
        _estado.update { it.copy(sinConexion = sinConexion) }
        viewModelScope.launch { repo.cambiarRed(!sinConexion) }
    }

    fun limpiarMensaje() = _estado.update { it.copy(mensaje = null) }

    fun salir() {
        escucha?.cancel()
        repo.cerrarSesion()
        _estado.value = EstadoUi()
    }
}
