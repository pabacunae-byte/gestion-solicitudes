package com.example.ev2pabloacuna_vicentegallardo.data.remote

import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_PERMISO
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

/**
 * Traduce los errores técnicos de la red (Retrofit / OkHttp) a errores del dominio.
 * Es la ÚNICA parte de la app que conoce HttpException; el resto trabaja con ErrorDominio.
 *
 *  401 → NoAutorizado · 403 → SinPermiso · 404 → NoEncontrado · 409 → Conflicto · otro → Servidor
 *  IOException (sin red / servidor apagado / timeout) → SinConexion
 *
 * Si el microservicio envía {"mensaje": "..."} en el cuerpo, se usa ese texto.
 */
fun Throwable.aErrorDominio(): ErrorDominio = when (this) {
    is ErrorDominio -> this
    is HttpException -> {
        val mensaje = mensajeDelServidor(this)
        when (code()) {
            401 -> ErrorDominio.NoAutorizado(mensaje ?: "No autorizado")
            403 -> ErrorDominio.SinPermiso(mensaje ?: MENSAJE_SIN_PERMISO)
            404 -> ErrorDominio.NoEncontrado(mensaje ?: "No se encontró el recurso solicitado")
            409 -> ErrorDominio.Conflicto(mensaje ?: "Los datos no cumplen una regla del sistema")
            else -> ErrorDominio.Servidor(code(), mensaje ?: "Error del servidor (${code()})")
        }
    }
    is IOException -> ErrorDominio.SinConexion()
    else -> ErrorDominio.Desconocido()
}

/**
 * Ejecuta una llamada a la red y, si falla, lanza el error ya traducido al dominio.
 * Uso en un repositorio:  val lista = llamadaRemota { api.listar(id) }
 */
suspend fun <T> llamadaRemota(bloque: suspend () -> T): T =
    try {
        bloque()
    } catch (e: CancellationException) {
        throw e   // la cancelación de corrutinas no es un error: se deja pasar
    } catch (e: Exception) {
        throw e.aErrorDominio()
    }

/** Lee {"mensaje": "..."} del cuerpo de la respuesta de error, si viene. */
private fun mensajeDelServidor(error: HttpException): String? =
    try {
        val cuerpo = error.response()?.errorBody()?.string()
        if (cuerpo.isNullOrBlank()) {
            null
        } else {
            val json = JsonParser.parseString(cuerpo)
            if (json.isJsonObject && json.asJsonObject.has("mensaje")) {
                json.asJsonObject.get("mensaje").asString
            } else {
                null
            }
        }
    } catch (e: Exception) {
        null
    }
