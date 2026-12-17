package com.example.ev2pabloacuna_vicentegallardo.data.local

import com.example.ev2pabloacuna_vicentegallardo.domain.model.Solicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Ubicacion

/** Conversión entre la tabla de Room y el modelo de dominio. */

fun SolicitudEntity.toDomain(): Solicitud = Solicitud(
    id = id,
    codigo = codigo,
    titulo = titulo,
    descripcion = descripcion,
    categoria = categoria,
    servicio = servicio,
    evidenciaUri = evidenciaUri,
    estado = estado,
    ubicacion = if (latitud != null && longitud != null) Ubicacion(latitud, longitud) else null,
    usuarioId = usuarioId,
    solicitanteNombre = solicitanteNombre,
    tecnicoId = tecnicoId,
    tecnicoNombre = tecnicoNombre,
    fechaCreacion = fechaCreacion,
    fechaActualizacion = fechaActualizacion
)
