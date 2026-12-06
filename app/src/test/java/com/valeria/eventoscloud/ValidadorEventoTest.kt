package com.valeria.eventoscloud

import com.valeria.eventoscloud.data.TipoEvento
import com.valeria.eventoscloud.data.ValidadorEvento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadorEventoTest {
    @Test fun eventoValidoNoTieneErrores() =
        assertNull(ValidadorEvento.validar("Fuga de agua en bodega", "Se detectó en la mañana", "Sede Pasto"))

    @Test fun tituloMuyCortoEsRechazado() =
        assertNotNull(ValidadorEvento.validar("ab", "", "Sede Pasto"))

    @Test fun tituloConEspaciosSeEvaluaSinEllos() =
        assertNotNull(ValidadorEvento.validar("   a   ", "", "Sede Pasto"))

    @Test fun tituloMuyLargoEsRechazado() =
        assertNotNull(ValidadorEvento.validar("x".repeat(121), "", "Sede Pasto"))

    @Test fun descripcionMuyLargaEsRechazada() =
        assertNotNull(ValidadorEvento.validar("Título válido", "x".repeat(2001), "Sede Pasto"))

    @Test fun sedeVaciaEsRechazada() =
        assertNotNull(ValidadorEvento.validar("Título válido", "", " "))

    @Test fun tipoDesconocidoSeConvierteEnNovedad() =
        assertEquals(TipoEvento.NOVEDAD, TipoEvento.desdeClave("otro"))

    @Test fun clavesCoincidenConLasReglasDeFirestore() =
        assertEquals(listOf("incidente", "visita", "mantenimiento", "novedad"), TipoEvento.entries.map { it.clave })
}
