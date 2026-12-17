package com.example.ev2pabloacuna_vicentegallardo.domain.error

const val MENSAJE_SIN_CONEXION =
    "No se pudo conectar con el servidor. Revisa tu conexión y que los microservicios estén encendidos."
const val MENSAJE_ERROR_INESPERADO = "Ocurrió un error inesperado. Intenta nuevamente."
const val MENSAJE_SESION_EXPIRADA = "Tu sesión expiró. Vuelve a iniciar sesión."
const val MENSAJE_SIN_PERMISO = "No tienes permisos para realizar esta acción"

/**
 * Errores con significado para la app, independientes de la tecnología de red (POO: herencia).
 * Todos heredan de ErrorDominio (que hereda de Exception); los repositorios traducen los errores
 * de Retrofit/HTTP a estos tipos y así los ViewModels no conocen Retrofit ni códigos HTTP.
 *
 * "message" ya trae un texto listo para mostrarle al usuario.
 */
sealed class ErrorDominio(override val message: String) : Exception(message) {

    /** El servidor no responde o no hay internet. */
    class SinConexion : ErrorDominio(MENSAJE_SIN_CONEXION)

    /** Credenciales inválidas o sesión no iniciada (HTTP 401). */
    class NoAutorizado(mensaje: String) : ErrorDominio(mensaje)

    /** El rol del usuario no permite esa acción (HTTP 403). */
    class SinPermiso(mensaje: String = MENSAJE_SIN_PERMISO) : ErrorDominio(mensaje)

    /** El recurso no existe (HTTP 404). */
    class NoEncontrado(mensaje: String) : ErrorDominio(mensaje)

    /** Los datos chocan con una regla del negocio (HTTP 409), ej. correo repetido o solicitud cerrada. */
    class Conflicto(mensaje: String) : ErrorDominio(mensaje)

    /** Cualquier otra respuesta de error del servidor (400, 500...). */
    class Servidor(val codigo: Int, mensaje: String) : ErrorDominio(mensaje)

    /** No se pudo leer el GPS (sin permiso, ubicación apagada, sin señal). */
    class UbicacionNoDisponible(mensaje: String) : ErrorDominio(mensaje)

    /** Error que no se sabe clasificar. */
    class Desconocido : ErrorDominio(MENSAJE_ERROR_INESPERADO)
}

/** Texto para el usuario a partir de cualquier error. */
fun mensajeDeError(error: Throwable): String =
    if (error is ErrorDominio) error.message else MENSAJE_ERROR_INESPERADO
