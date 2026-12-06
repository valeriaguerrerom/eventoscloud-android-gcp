package com.valeria.eventoscloud.data

import java.util.Date

/** Tipos de evento permitidos (deben coincidir con firestore.rules). */
enum class TipoEvento(val clave: String, val etiqueta: String) {
    INCIDENTE("incidente", "Incidente"),
    VISITA("visita", "Visita"),
    MANTENIMIENTO("mantenimiento", "Mantenimiento"),
    NOVEDAD("novedad", "Novedad");

    companion object {
        fun desdeClave(clave: String?) = entries.firstOrNull { it.clave == clave } ?: NOVEDAD
    }
}

/** Evento tal como se muestra en la app. pendiente = aún no confirmado por la nube. */
data class Evento(
    val id: String,
    val tipo: TipoEvento,
    val titulo: String,
    val descripcion: String,
    val sede: String,
    val critico: Boolean,
    val creadoEnDispositivo: Date,
    val pendiente: Boolean,
)

/** Reglas de negocio del registro, verificadas antes de escribir (y de nuevo en el servidor). */
object ValidadorEvento {
    const val TITULO_MIN = 3
    const val TITULO_MAX = 120
    const val DESCRIPCION_MAX = 2000

    fun validar(titulo: String, descripcion: String, sede: String): String? = when {
        titulo.trim().length < TITULO_MIN -> "El título debe tener al menos $TITULO_MIN caracteres"
        titulo.trim().length > TITULO_MAX -> "El título no puede superar $TITULO_MAX caracteres"
        descripcion.length > DESCRIPCION_MAX -> "La descripción no puede superar $DESCRIPCION_MAX caracteres"
        sede.isBlank() -> "Indica la sede"
        else -> null
    }
}
