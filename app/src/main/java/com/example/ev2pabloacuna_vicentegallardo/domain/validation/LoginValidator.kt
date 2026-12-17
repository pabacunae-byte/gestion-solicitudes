package com.example.ev2pabloacuna_vicentegallardo.domain.validation

/**
 * Reglas de validación del inicio de sesión (sin dependencias de Android).
 * Las reglas de correo y clave se reutilizan en registro, perfil y recuperación de clave.
 */
object LoginValidator {

    const val MIN_CLAVE = 6

    // Se usa Regex de Kotlin (y no android.util.Patterns) para poder probarlo en tests unitarios.
    private val PATRON_CORREO = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    data class Errores(
        val usuario: String? = null,
        val clave: String? = null
    ) {
        val hayErrores: Boolean
            get() = usuario != null || clave != null
    }

    fun validar(usuario: String, clave: String): Errores = Errores(
        usuario = validarCorreo(usuario),
        clave = validarClave(clave)
    )

    /** null si el correo es válido; si no, el mensaje de error. */
    fun validarCorreo(correo: String): String? {
        val limpio = correo.trim()
        return when {
            limpio.isEmpty() -> "Ingrese su correo"
            !PATRON_CORREO.matches(limpio) -> "Formato de correo no válido"
            else -> null
        }
    }

    /** null si la clave cumple el largo mínimo; si no, el mensaje de error. */
    fun validarClave(clave: String, vacia: String = "Ingrese su clave"): String? = when {
        clave.isEmpty() -> vacia
        clave.length < MIN_CLAVE -> "Mínimo $MIN_CLAVE caracteres"
        else -> null
    }

    /** null si la confirmación coincide con la clave. */
    fun validarConfirmacion(clave: String, confirmacion: String): String? = when {
        confirmacion.isEmpty() -> "Repita la clave"
        confirmacion != clave -> "Las claves no coinciden"
        else -> null
    }
}
