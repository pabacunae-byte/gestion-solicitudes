package com.example.ev2pabloacuna_vicentegallardo.domain.validation

/** Reglas del formulario de creación de cuenta (sin dependencias de Android). */
object RegistroValidator {

    const val MIN_NOMBRE = 3
    const val MAX_NOMBRE = 60

    data class Errores(
        val nombre: String? = null,
        val correo: String? = null,
        val clave: String? = null,
        val confirmacion: String? = null
    ) {
        val hayErrores: Boolean
            get() = nombre != null || correo != null || clave != null || confirmacion != null
    }

    fun validar(nombre: String, correo: String, clave: String, confirmacion: String): Errores = Errores(
        nombre = validarNombre(nombre),
        // Correo y clave reutilizan exactamente las mismas reglas del login
        correo = LoginValidator.validarCorreo(correo),
        clave = LoginValidator.validarClave(clave),
        confirmacion = LoginValidator.validarConfirmacion(clave, confirmacion)
    )

    /** También la usa el perfil (mismas reglas para el nombre). */
    fun validarNombre(nombre: String): String? {
        val limpio = nombre.trim()
        return when {
            limpio.isEmpty() -> "Ingrese su nombre"
            limpio.length < MIN_NOMBRE -> "Mínimo $MIN_NOMBRE caracteres"
            limpio.length > MAX_NOMBRE -> "Máximo $MAX_NOMBRE caracteres"
            limpio.any { it.isDigit() } -> "El nombre no puede tener números"
            else -> null
        }
    }
}
