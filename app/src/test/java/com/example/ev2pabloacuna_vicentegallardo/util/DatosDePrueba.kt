package com.example.ev2pabloacuna_vicentegallardo.util

import com.example.ev2pabloacuna_vicentegallardo.data.local.SolicitudEntity
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.SolicitudResponseDto
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Rol
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Solicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/**
 * Datos de ejemplo reutilizados por varias pruebas.
 * Mismos ids que las cuentas de prueba del microservicio: 1 alumno, 2 técnico, 3 supervisor, 4 admin.
 */
object DatosDePrueba {

    val usuario = Usuario(id = 1L, nombre = "Alumno Demo", correo = "alumno@demo.cl", rol = Rol.Solicitante)
    val tecnico = Usuario(id = 2L, nombre = "Técnico Demo", correo = "tecnico@demo.cl", rol = Rol.Tecnico)
    val supervisor = Usuario(id = 3L, nombre = "Supervisora Demo", correo = "supervisor@demo.cl", rol = Rol.Supervisor)
    val admin = Usuario(id = 4L, nombre = "Administrador", correo = "admin@demo.cl", rol = Rol.Administrador)

    fun dto(
        id: Long = 5L,
        codigo: String = "REQ-ABC12345",
        estado: String = "Recibida",
        usuarioId: Long = 1L,
        tecnicoId: Long? = null
    ) = SolicitudResponseDto(
        id = id,
        codigo = codigo,
        titulo = "Sitio caído",
        descripcion = "El sitio no carga desde ayer",
        categoria = "Incidente técnico",
        servicio = "Sitio web corporativo",
        estado = estado,
        evidenciaUri = null,
        latitud = -33.4378,
        longitud = -70.6505,
        usuarioId = usuarioId,
        solicitanteNombre = "Alumno Demo",
        tecnicoId = tecnicoId,
        tecnicoNombre = if (tecnicoId != null) "Técnico Demo" else null,
        fechaCreacion = "01/11/2026 10:00",
        fechaActualizacion = "01/11/2026 10:00"
    )

    fun entidad(id: Long = 5L, estado: String = "Recibida", usuarioId: Long = 1L, tecnicoId: Long? = null) =
        SolicitudEntity(
            id = id,
            codigo = "REQ-$id",
            titulo = "Sitio caído",
            descripcion = "El sitio no carga desde ayer",
            categoria = "Incidente técnico",
            servicio = "Sitio web corporativo",
            evidenciaUri = null,
            estado = estado,
            usuarioId = usuarioId,
            solicitanteNombre = "Alumno Demo",
            tecnicoId = tecnicoId,
            tecnicoNombre = if (tecnicoId != null) "Técnico Demo" else null,
            fechaCreacion = "01/11/2026 10:00",
            fechaActualizacion = "01/11/2026 10:00"
        )

    fun solicitud(
        id: Long = 5L,
        estado: String = "Recibida",
        codigo: String = "REQ-ABC12345",
        usuarioId: Long = 1L,
        tecnicoId: Long? = null
    ) = Solicitud(
        id = id,
        codigo = codigo,
        titulo = "Sitio caído",
        descripcion = "El sitio no carga desde ayer",
        categoria = "Incidente técnico",
        servicio = "Sitio web corporativo",
        evidenciaUri = null,
        estado = estado,
        usuarioId = usuarioId,
        solicitanteNombre = "Alumno Demo",
        tecnicoId = tecnicoId,
        tecnicoNombre = if (tecnicoId != null) "Técnico Demo" else null,
        fechaCreacion = "01/11/2026 10:00",
        fechaActualizacion = "01/11/2026 10:00"
    )

    /** Simula una respuesta de error del servidor (por ejemplo 401, 403, 404, 409) con un JSON opcional. */
    fun errorHttp(codigo: Int, json: String = "{}"): HttpException =
        HttpException(Response.error<Any>(codigo, json.toResponseBody("application/json".toMediaType())))

    /** Respuesta 204 (sin cuerpo) o de error para los endpoints que devuelven Response<Unit>. */
    fun respuestaVacia(codigo: Int = 204, json: String = "{}"): Response<Unit> =
        if (codigo in 200..299) Response.success(codigo, Unit)
        else Response.error(codigo, json.toResponseBody("application/json".toMediaType()))
}
