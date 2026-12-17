package com.example.ev2pabloacuna_vicentegallardo.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "solicitudes" de Room: copia local (caché) de lo que el microservicio le mostró
 * al usuario conectado. El id NO se autogenera: es el mismo id que asigna el servidor.
 */
@Entity(
    tableName = "solicitudes",
    indices = [Index(value = ["codigo"], unique = true), Index(value = ["usuarioId"]), Index(value = ["tecnicoId"])]
)
data class SolicitudEntity(
    @PrimaryKey val id: Long,
    val codigo: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val servicio: String,
    val evidenciaUri: String? = null,
    val estado: String,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val usuarioId: Long,
    val solicitanteNombre: String? = null,
    val tecnicoId: Long? = null,
    val tecnicoNombre: String? = null,
    val fechaCreacion: String,
    val fechaActualizacion: String
)
