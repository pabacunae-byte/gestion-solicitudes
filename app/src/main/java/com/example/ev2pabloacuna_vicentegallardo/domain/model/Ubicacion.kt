package com.example.ev2pabloacuna_vicentegallardo.domain.model

import java.util.Locale

/** Coordenadas GPS (recurso nativo 3) en grados decimales. */
data class Ubicacion(
    val latitud: Double,
    val longitud: Double
) {
    /** Texto corto para mostrar: "-33.43780, -70.65050". */
    fun formatear(): String = String.format(Locale.US, "%.5f, %.5f", latitud, longitud)

    /** URI "geo:" que entienden Google Maps y otras apps de mapas. */
    fun uriMapa(etiqueta: String): String =
        "geo:$latitud,$longitud?q=$latitud,$longitud(${etiqueta.replace("(", "").replace(")", "")})"

    /** Coordenadas válidas en la Tierra (el servidor valida lo mismo). */
    val esValida: Boolean
        get() = latitud in -90.0..90.0 && longitud in -180.0..180.0
}
