package com.example.ev2pabloacuna_vicentegallardo.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistroValidatorTest {

    @Test
    fun datosCompletosSonValidos() {
        assertFalse(RegistroValidator.validar("Ana Pérez", "ana@demo.cl", "clave123", "clave123").hayErrores)
    }

    @Test
    fun camposVaciosGeneranErrores() {
        val e = RegistroValidator.validar("", "", "", "")
        assertEquals("Ingrese su nombre", e.nombre)
        assertEquals("Ingrese su correo", e.correo)
        assertEquals("Ingrese su clave", e.clave)
        assertEquals("Repita la clave", e.confirmacion)
        assertTrue(e.hayErrores)
    }

    @Test
    fun nombreCortoLargoOConNumeros() {
        assertEquals("Mínimo 3 caracteres", RegistroValidator.validar("Al", "a@b.cl", "clave123", "clave123").nombre)
        assertEquals(
            "Máximo 60 caracteres",
            RegistroValidator.validar("a".repeat(61), "a@b.cl", "clave123", "clave123").nombre
        )
        assertEquals(
            "El nombre no puede tener números",
            RegistroValidator.validar("Ana 2", "a@b.cl", "clave123", "clave123").nombre
        )
    }

    @Test
    fun clavesQueNoCoinciden() {
        val e = RegistroValidator.validar("Ana Pérez", "ana@demo.cl", "clave123", "clave124")
        assertEquals("Las claves no coinciden", e.confirmacion)
        assertNull(e.clave)
    }

    @Test
    fun reutilizaLasReglasDeCorreoDelLogin() {
        assertEquals(
            "Formato de correo no válido",
            RegistroValidator.validar("Ana Pérez", "ana@demo", "clave123", "clave123").correo
        )
    }
}
