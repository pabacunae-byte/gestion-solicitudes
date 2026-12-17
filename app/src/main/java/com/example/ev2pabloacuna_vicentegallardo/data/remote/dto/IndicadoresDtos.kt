package com.example.ev2pabloacuna_vicentegallardo.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Respuesta de la API externa https://mindicador.cl/api
 * La API trae muchos indicadores; solo se mapean los que muestra la app.
 */
data class IndicadoresResponseDto(
    val fecha: String?,
    val uf: IndicadorDto?,
    val dolar: IndicadorDto?,
    val euro: IndicadorDto?,
    val utm: IndicadorDto?,
    val ipc: IndicadorDto?
)

data class IndicadorDto(
    val codigo: String?,
    val nombre: String?,
    // En el JSON se llama "unidad_medida"; @SerializedName lo une con el nombre en Kotlin
    @SerializedName("unidad_medida") val unidadMedida: String?,
    val fecha: String?,
    val valor: Double?
)
