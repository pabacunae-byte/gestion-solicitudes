package com.example.ev2pabloacuna_vicentegallardo.data.remote

import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.AsignacionDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.CambioEstadoDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.SolicitudRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.SolicitudResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Servicio Retrofit del microservicio "solicitudes-service" (puerto 8081).
 * Retrofit genera la implementación de esta interfaz: cada función es una petición HTTP.
 * Son "suspend" para ejecutarse en una corrutina sin bloquear la pantalla.
 * Quién hace la petición (id y rol) lo agrega SesionInterceptor en los encabezados.
 */
interface SolicitudApi {

    /** El servidor decide qué lista devolver según el rol (propias / asignadas / todas). */
    @GET("api/solicitudes")
    suspend fun listar(): List<SolicitudResponseDto>

    @GET("api/solicitudes/{id}")
    suspend fun obtener(@Path("id") id: Long): SolicitudResponseDto

    @POST("api/solicitudes")
    suspend fun crear(@Body solicitud: SolicitudRequestDto): SolicitudResponseDto

    @PUT("api/solicitudes/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body solicitud: SolicitudRequestDto): SolicitudResponseDto

    @PATCH("api/solicitudes/{id}/estado")
    suspend fun cambiarEstado(@Path("id") id: Long, @Body cambio: CambioEstadoDto): SolicitudResponseDto

    @PATCH("api/solicitudes/{id}/asignacion")
    suspend fun asignar(@Path("id") id: Long, @Body asignacion: AsignacionDto): SolicitudResponseDto

    /** Responde 204 (sin cuerpo); se usa Response para revisar el código HTTP. */
    @DELETE("api/solicitudes/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
