package com.example.ev2pabloacuna_vicentegallardo.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerfilValidatorTest {

    @Test
    fun datosValidosNoTienenErrores() {
        assertFalse(PerfilValidator.validarDatos("Ana Soto", "ana@demo.cl").hayErrores)
    }

    @Test
    fun nombreYCorreoUsanLasMismasReglasQueElRegistro() {
        val errores = PerfilValidator.validarDatos("A1", "no-es-correo")

        assertEquals("Mínimo 3 caracteres", errores.nombre)
        assertEquals("Formato de correo no válido", errores.correo)
        assertTrue(errores.hayErrores)
    }

    @Test
    fun cambioDeClaveValido() {
        assertFalse(PerfilValidator.validarCambioClave("demo123", "nueva123", "nueva123").hayErrores)
    }

    @Test
    fun cambioDeClaveConCamposVacios() {
        val errores = PerfilValidator.validarCambioClave("", "", "")

        assertEquals("Ingrese su clave actual", errores.actual)
        assertEquals("Ingrese la clave nueva", errores.nueva)
        assertEquals("Repita la clave", errores.confirmacion)
    }

    @Test
    fun laClaveNuevaDebeSerDistintaYCoincidir() {
        assertEquals("Debe ser distinta a la actual", PerfilValidator.validarCambioClave("demo123", "demo123", "demo123").nueva)
        assertEquals("Mínimo 6 caracteres", PerfilValidator.validarCambioClave("demo123", "abc", "abc").nueva)
        assertEquals("Las claves no coinciden", PerfilValidator.validarCambioClave("demo123", "nueva123", "otra123").confirmacion)
        assertNull(PerfilValidator.validarCambioClave("demo123", "nueva123", "otra123").nueva)
    }
}
