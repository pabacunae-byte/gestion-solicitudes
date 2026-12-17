package com.example.ev2pabloacuna_vicentegallardo.domain.validation

/** Reglas de la pantalla "Mi perfil": datos personales y cambio de clave. */
object PerfilValidator {

    data class ErroresDatos(
        val nombre: String? = null,
        val correo: String? = null
    ) {
        val hayErrores: Boolean get() = nombre != null || correo != null
    }

    data class ErroresClave(
        val actual: String? = null,
        val nueva: String? = null,
        val confirmacion: String? = null
    ) {
        val hayErrores: Boolean get() = actual != null || nueva != null || confirmacion != null
    }

    fun validarDatos(nombre: String, correo: String): ErroresDatos = ErroresDatos(
        nombre = RegistroValidator.validarNombre(nombre),
        correo = LoginValidator.validarCorreo(correo)
    )

    fun validarCambioClave(actual: String, nueva: String, confirmacion: String): ErroresClave = ErroresClave(
        actual = if (actual.isEmpty()) "Ingrese su clave actual" else null,
        nueva = LoginValidator.validarClave(nueva, vacia = "Ingrese la clave nueva")
            ?: if (nueva == actual) "Debe ser distinta a la actual" else null,
        confirmacion = LoginValidator.validarConfirmacion(nueva, confirmacion)
    )
}
