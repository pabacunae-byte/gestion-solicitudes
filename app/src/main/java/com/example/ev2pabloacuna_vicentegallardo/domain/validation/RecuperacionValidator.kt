package com.example.ev2pabloacuna_vicentegallardo.domain.validation

/** Reglas de "¿Olvidaste tu clave?" (paso 1: correo · paso 2: código + clave nueva). */
object RecuperacionValidator {

    const val LARGO_CODIGO = 6

    data class Errores(
        val codigo: String? = null,
        val clave: String? = null,
        val confirmacion: String? = null
    ) {
        val hayErrores: Boolean get() = codigo != null || clave != null || confirmacion != null
    }

    fun validarCorreo(correo: String): String? = LoginValidator.validarCorreo(correo)

    fun validarRestablecimiento(codigo: String, clave: String, confirmacion: String): Errores {
        val codigoLimpio = codigo.trim()
        return Errores(
            codigo = when {
                codigoLimpio.isEmpty() -> "Ingrese el código"
                codigoLimpio.length != LARGO_CODIGO || !codigoLimpio.all { it.isDigit() } ->
                    "El código tiene $LARGO_CODIGO dígitos"
                else -> null
            },
            clave = LoginValidator.validarClave(clave, vacia = "Ingrese la clave nueva"),
            confirmacion = LoginValidator.validarConfirmacion(clave, confirmacion)
        )
    }
}
