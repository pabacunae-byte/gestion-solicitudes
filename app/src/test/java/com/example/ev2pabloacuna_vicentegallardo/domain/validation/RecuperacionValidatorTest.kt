package com.example.ev2pabloacuna_vicentegallardo.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class RecuperacionValidatorTest {

    @Test
    fun correoUsaLaReglaDelLogin() {
        assertNull(RecuperacionValidator.validarCorreo("alumno@demo.cl"))
        assertEquals("Ingrese su correo", RecuperacionValidator.validarCorreo(" "))
    }

    @Test
    fun restablecimientoValido() {
        assertFalse(RecuperacionValidator.validarRestablecimiento("123456", "nueva123", "nueva123").hayErrores)
    }

    @Test
    fun elCodigoTieneSeisDigitos() {
        assertEquals("Ingrese el código", RecuperacionValidator.validarRestablecimiento("", "nueva123", "nueva123").codigo)
        assertEquals("El código tiene 6 dígitos", RecuperacionValidator.validarRestablecimiento("123", "nueva123", "nueva123").codigo)
        assertEquals("El código tiene 6 dígitos", RecuperacionValidator.validarRestablecimiento("12345a", "nueva123", "nueva123").codigo)
    }

    @Test
    fun claveNuevaYConfirmacion() {
        val errores = RecuperacionValidator.validarRestablecimiento("123456", "", "x")

        assertEquals("Ingrese la clave nueva", errores.clave)
        assertEquals("Las claves no coinciden", errores.confirmacion)
    }
}
