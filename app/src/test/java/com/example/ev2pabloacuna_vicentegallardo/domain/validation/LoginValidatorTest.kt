package com.example.ev2pabloacuna_vicentegallardo.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginValidatorTest {

    @Test
    fun correoYClaveConFormatoValido() {
        assertFalse(LoginValidator.validar("alumno@demo.cl", "demo123").hayErrores)
    }

    @Test
    fun camposVaciosGeneranErrores() {
        val e = LoginValidator.validar("", "")
        assertEquals("Ingrese su correo", e.usuario)
        assertEquals("Ingrese su clave", e.clave)
        assertTrue(e.hayErrores)
    }

    @Test
    fun correoSinArrobaEsInvalido() {
        assertEquals("Formato de correo no válido", LoginValidator.validar("alumno.demo.cl", "demo123").usuario)
    }

    @Test
    fun correoSinDominioEsInvalido() {
        assertEquals("Formato de correo no válido", LoginValidator.validar("alumno@demo", "demo123").usuario)
    }

    @Test
    fun espaciosAlrededorDelCorreoSeIgnoran() {
        assertNull(LoginValidator.validar("  alumno@demo.cl  ", "demo123").usuario)
    }

    @Test
    fun claveBajoElMinimoEsInvalida() {
        val corta = "a".repeat(LoginValidator.MIN_CLAVE - 1)
        assertEquals("Mínimo ${LoginValidator.MIN_CLAVE} caracteres", LoginValidator.validar("alumno@demo.cl", corta).clave)
    }
}
