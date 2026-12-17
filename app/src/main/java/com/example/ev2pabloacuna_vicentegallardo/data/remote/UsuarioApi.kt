package com.example.ev2pabloacuna_vicentegallardo.data.remote

import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.CambioClaveRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.CambioRolRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.LoginRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.MensajeDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.PerfilRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RecuperacionResponseDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RecuperarRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RegistroRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RestablecerRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.UsuarioResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Servicio Retrofit del microservicio "usuarios-service" (puerto 8082). */
interface UsuarioApi {

    // ---- Públicos (sin sesión) ----

    /** 200 con el usuario y su rol, o 401 si el correo/clave no coinciden. */
    @POST("api/auth/login")
    suspend fun login(@Body datos: LoginRequestDto): UsuarioResponseDto

    /** 201 con el usuario creado (rol SOLICITANTE), o 409 si el correo ya existe. */
    @POST("api/usuarios")
    suspend fun registrar(@Body datos: RegistroRequestDto): UsuarioResponseDto

    /** 200 con el código de recuperación, o 404 si no existe la cuenta. */
    @POST("api/auth/recuperar")
    suspend fun recuperar(@Body datos: RecuperarRequestDto): RecuperacionResponseDto

    /** 200 si el código es válido; 409 si es incorrecto o venció. */
    @POST("api/auth/restablecer")
    suspend fun restablecer(@Body datos: RestablecerRequestDto): MensajeDto

    // ---- Con sesión (SesionInterceptor agrega X-Usuario-Id y X-Rol) ----

    /** Supervisor/admin. rol = "TECNICO" para listar solo técnicos; null para todos. */
    @GET("api/usuarios")
    suspend fun listar(@Query("rol") rol: String?): List<UsuarioResponseDto>

    @PUT("api/usuarios/{id}/perfil")
    suspend fun actualizarPerfil(@Path("id") id: Long, @Body datos: PerfilRequestDto): UsuarioResponseDto

    /** 204 sin cuerpo. */
    @PUT("api/usuarios/{id}/clave")
    suspend fun cambiarClave(@Path("id") id: Long, @Body datos: CambioClaveRequestDto): Response<Unit>

    /** Solo ADMIN. */
    @PUT("api/usuarios/{id}/rol")
    suspend fun cambiarRol(@Path("id") id: Long, @Body datos: CambioRolRequestDto): UsuarioResponseDto

    /** Solo ADMIN. 204 sin cuerpo. */
    @DELETE("api/usuarios/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
