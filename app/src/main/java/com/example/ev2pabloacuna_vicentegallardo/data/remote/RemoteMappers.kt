package com.example.ev2pabloacuna_vicentegallardo.data.remote

import com.example.ev2pabloacuna_vicentegallardo.data.local.SolicitudEntity
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.IndicadorDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.IndicadoresResponseDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RecuperacionResponseDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.SolicitudRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.SolicitudResponseDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.UsuarioResponseDto
import com.example.ev2pabloacuna_vicentegallardo.domain.formatearFechaIso
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Catalogos
import com.example.ev2pabloacuna_vicentegallardo.domain.model.CodigoRecuperacion
import com.example.ev2pabloacuna_vicentegallardo.domain.model.DatosSolicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Indicador
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Rol
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Solicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Ubicacion
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario

/*
 * Conversiones entre el JSON del servidor (DTO) y los modelos de la app.
 * Si al servidor le faltara algún campo, se usan valores seguros en vez de cerrar la app.
 */

/** DTO del servidor → fila de la caché local (Room). */
fun SolicitudResponseDto.toEntity(): SolicitudEntity = SolicitudEntity(
    id = id ?: 0L,
    codigo = codigo.orEmpty(),
    titulo = titulo.orEmpty(),
    descripcion = descripcion.orEmpty(),
    categoria = categoria.orEmpty(),
    servicio = servicio.orEmpty(),
    evidenciaUri = evidenciaUri,
    estado = estado ?: Catalogos.ESTADO_INICIAL,
    latitud = latitud,
    longitud = longitud,
    usuarioId = usuarioId ?: 0L,
    solicitanteNombre = solicitanteNombre,
    tecnicoId = tecnicoId,
    tecnicoNombre = tecnicoNombre,
    fechaCreacion = fechaCreacion.orEmpty(),
    fechaActualizacion = fechaActualizacion.orEmpty()
)

/** DTO del servidor → modelo de dominio. */
fun SolicitudResponseDto.toDomain(): Solicitud = Solicitud(
    id = id ?: 0L,
    codigo = codigo.orEmpty(),
    titulo = titulo.orEmpty(),
    descripcion = descripcion.orEmpty(),
    categoria = categoria.orEmpty(),
    servicio = servicio.orEmpty(),
    evidenciaUri = evidenciaUri,
    estado = estado ?: Catalogos.ESTADO_INICIAL,
    ubicacion = ubicacionDe(latitud, longitud),
    usuarioId = usuarioId ?: 0L,
    solicitanteNombre = solicitanteNombre,
    tecnicoId = tecnicoId,
    tecnicoNombre = tecnicoNombre,
    fechaCreacion = fechaCreacion.orEmpty(),
    fechaActualizacion = fechaActualizacion.orEmpty()
)

/** Solo hay ubicación si vienen las dos coordenadas. */
private fun ubicacionDe(latitud: Double?, longitud: Double?): Ubicacion? =
    if (latitud != null && longitud != null) Ubicacion(latitud, longitud) else null

/** Datos del formulario → JSON que se envía al servidor. */
fun DatosSolicitud.toRequestDto(): SolicitudRequestDto = SolicitudRequestDto(
    titulo = titulo.trim(),
    descripcion = descripcion.trim(),
    categoria = categoria,
    servicio = servicio,
    evidenciaUri = evidenciaUri,
    latitud = ubicacion?.latitud,
    longitud = ubicacion?.longitud,
    solicitanteNombre = solicitanteNombre?.trim()?.takeIf { it.isNotEmpty() }
)

/** El rol llega como texto ("TECNICO") y se convierte en el objeto Rol con sus permisos. */
fun UsuarioResponseDto.toDomain(): Usuario = Usuario(
    id = id ?: 0L,
    nombre = nombre.orEmpty(),
    correo = correo.orEmpty(),
    rol = Rol.desdeCodigo(rol)
)

fun RecuperacionResponseDto.toDomain(): CodigoRecuperacion = CodigoRecuperacion(
    codigo = codigo.orEmpty(),
    minutosVigencia = minutosVigencia ?: 0
)

/** Un indicador de la API externa → modelo. Devuelve null si le faltan datos esenciales. */
fun IndicadorDto.toDomain(): Indicador? {
    val valorSeguro = valor ?: return null
    return Indicador(
        codigo = codigo.orEmpty(),
        nombre = nombre ?: codigo.orEmpty(),
        unidad = unidadMedida.orEmpty(),
        valor = valorSeguro,
        fecha = formatearFechaIso(fecha)
    )
}

/** Respuesta completa de mindicador.cl → lista ordenada de los indicadores que muestra la app. */
fun IndicadoresResponseDto.toDomain(): List<Indicador> =
    listOfNotNull(uf, dolar, euro, utm, ipc).mapNotNull { it.toDomain() }
