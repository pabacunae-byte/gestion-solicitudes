package com.example.ev2pabloacuna_vicentegallardo.data.remote.dto

/** JSON de POST /api/auth/login */
data class LoginRequestDto(
    val correo: String,
    val clave: String
)

/** JSON de POST /api/usuarios (crear cuenta) */
data class RegistroRequestDto(
    val nombre: String,
    val correo: String,
    val clave: String
)

/** JSON que responde el microservicio de usuarios (nunca trae la clave). */
data class UsuarioResponseDto(
    val id: Long?,
    val nombre: String?,
    val correo: String?,
    val rol: String?
)

/** JSON de PUT /api/usuarios/{id}/perfil */
data class PerfilRequestDto(
    val nombre: String,
    val correo: String
)

/** JSON de PUT /api/usuarios/{id}/clave */
data class CambioClaveRequestDto(
    val claveActual: String,
    val claveNueva: String
)

/** JSON de PUT /api/usuarios/{id}/rol */
data class CambioRolRequestDto(val rol: String)

/** JSON de POST /api/auth/recuperar */
data class RecuperarRequestDto(val correo: String)

/** Respuesta de POST /api/auth/recuperar (el código viaja aquí porque el correo es simulado). */
data class RecuperacionResponseDto(
    val mensaje: String?,
    val codigo: String?,
    val minutosVigencia: Int?
)

/** JSON de POST /api/auth/restablecer */
data class RestablecerRequestDto(
    val correo: String,
    val codigo: String,
    val claveNueva: String
)

/** Respuesta simple {"mensaje": "..."} */
data class MensajeDto(val mensaje: String?)
