package com.example.ev2pabloacuna_vicentegallardo.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SolicitudValidatorTest {

    private val categoriaValida = "Hosting"
    private val servicioValido = "Hosting y dominio"

    @Test
    fun formularioCompletoEsValido() {
        val e = SolicitudValidator.validar("Sitio caído", "El sitio no carga desde ayer", categoriaValida, servicioValido)
        assertFalse(e.hayErrores)
    }

    @Test
    fun camposVaciosGeneranErrores() {
        val e = SolicitudValidator.validar("  ", "", "", "")
        assertTrue(e.titulo != null)
        assertTrue(e.descripcion != null)
        assertTrue(e.categoria != null)
        assertTrue(e.servicio != null)
        assertTrue(e.hayErrores)
    }

    @Test
    fun tituloBajoElMinimoEsInvalido() {
        val corto = "a".repeat(SolicitudValidator.MIN_TITULO - 1)
        assertEquals(
            "Mínimo ${SolicitudValidator.MIN_TITULO} caracteres",
            SolicitudValidator.validar(corto, "Descripción suficiente", categoriaValida, servicioValido).titulo
        )
    }

    @Test
    fun tituloSobreElMaximoEsInvalido() {
        val largo = "a".repeat(SolicitudValidator.MAX_TITULO + 1)
        assertEquals(
            "Máximo ${SolicitudValidator.MAX_TITULO} caracteres",
            SolicitudValidator.validar(largo, "Descripción suficiente", categoriaValida, servicioValido).titulo
        )
    }

    @Test
    fun espaciosAlrededorDelTituloNoCuentan() {
        // "   abc   " tiene 9 caracteres, pero solo 3 son texto real
        val e = SolicitudValidator.validar("   abc   ", "Descripción suficiente", categoriaValida, servicioValido)
        assertEquals("Mínimo ${SolicitudValidator.MIN_TITULO} caracteres", e.titulo)
    }

    @Test
    fun descripcionBajoElMinimoEsInvalida() {
        val corta = "a".repeat(SolicitudValidator.MIN_DESCRIPCION - 1)
        assertEquals(
            "Mínimo ${SolicitudValidator.MIN_DESCRIPCION} caracteres",
            SolicitudValidator.validar("Título válido", corta, categoriaValida, servicioValido).descripcion
        )
    }

    @Test
    fun descripcionEnElMinimoEsValida() {
        val justa = "a".repeat(SolicitudValidator.MIN_DESCRIPCION)
        assertNull(SolicitudValidator.validar("Título válido", justa, categoriaValida, servicioValido).descripcion)
    }

    @Test
    fun descripcionSobreElMaximoEsInvalida() {
        val larga = "a".repeat(SolicitudValidator.MAX_DESCRIPCION + 1)
        assertEquals(
            "Máximo ${SolicitudValidator.MAX_DESCRIPCION} caracteres",
            SolicitudValidator.validar("Título válido", larga, categoriaValida, servicioValido).descripcion
        )
    }

    @Test
    fun categoriaFueraDelCatalogoEsInvalida() {
        val e = SolicitudValidator.validar("Título válido", "Descripción suficiente", "Inventada", servicioValido)
        assertEquals("Categoría no válida", e.categoria)
    }

    @Test
    fun servicioFueraDelCatalogoEsInvalido() {
        val e = SolicitudValidator.validar("Título válido", "Descripción suficiente", categoriaValida, "Inventado")
        assertEquals("Servicio no válido", e.servicio)
    }
}
