package com.example.ev2pabloacuna_vicentegallardo.data.remote.dto

/*
 * DTO = Data Transfer Object: la forma exacta del JSON que viaja entre la app y el microservicio.
 * Gson convierte automáticamente JSON <-> estas clases. Se usan solo en la capa de red.
 */

/**
 * JSON que se ENVÍA en POST/PUT /api/solicitudes.
 * No lleva el usuario: el servidor lo toma del encabezado X-Usuario-Id (ver SesionInterceptor).
 */
data class SolicitudRequestDto(
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val servicio: String,
    val evidenciaUri: String?,
    val latitud: Double?,
    val longitud: Double?,
    val solicitanteNombre: String?
)

/** JSON de PATCH /api/solicitudes/{id}/estado */
data class CambioEstadoDto(val estado: String)

/** JSON de PATCH /api/solicitudes/{id}/asignacion */
data class AsignacionDto(val tecnicoId: Long, val tecnicoNombre: String)

/**
 * JSON que se RECIBE del microservicio. Los campos son opcionales (?) porque Gson no respeta
 * la nulabilidad de Kotlin: si el servidor omite un campo, quedaría null aunque se declare no nulo.
 */
data class SolicitudResponseDto(
    val id: Long?,
    val codigo: String?,
    val titulo: String?,
    val descripcion: String?,
    val categoria: String?,
    val servicio: String?,
    val estado: String?,
    val evidenciaUri: String?,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val usuarioId: Long?,
    val solicitanteNombre: String? = null,
    val tecnicoId: Long? = null,
    val tecnicoNombre: String? = null,
    val fechaCreacion: String?,
    val fechaActualizacion: String?
)
