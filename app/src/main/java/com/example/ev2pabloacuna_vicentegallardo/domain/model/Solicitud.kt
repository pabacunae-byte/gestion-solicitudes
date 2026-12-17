package com.example.ev2pabloacuna_vicentegallardo.domain.model

/**
 * Modelo de dominio que usan los ViewModels y las pantallas.
 * Es independiente de Room y de Retrofit: la UI nunca ve la entidad de base de datos ni el DTO.
 * El id, el código, el estado, el técnico y las fechas los asigna el microservicio.
 */
data class Solicitud(
    val id: Long,
    val codigo: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val servicio: String,
    val evidenciaUri: String? = null,
    val estado: String = Catalogos.ESTADO_INICIAL,
    /** Dónde se registró (GPS); null si el solicitante no la agregó. */
    val ubicacion: Ubicacion? = null,
    /** Solicitante que la creó. */
    val usuarioId: Long,
    val solicitanteNombre: String? = null,
    /** Técnico asignado por el supervisor (null = sin asignar). */
    val tecnicoId: Long? = null,
    val tecnicoNombre: String? = null,
    val fechaCreacion: String,
    val fechaActualizacion: String
)

/** Lo que el solicitante llena en el formulario (crear o editar). */
data class DatosSolicitud(
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val servicio: String,
    val evidenciaUri: String?,
    val ubicacion: Ubicacion?,
    /** Se guarda junto a la solicitud para que supervisor y técnico vean quién la pidió. */
    val solicitanteNombre: String?
)
