package com.example.ev2pabloacuna_vicentegallardo.data.remote

import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.IndicadoresResponseDto
import retrofit2.http.GET

/**
 * Servicio Retrofit de la API EXTERNA mindicador.cl (pública, sin clave).
 * GET https://mindicador.cl/api → valores del día de UF, dólar, euro, UTM, IPC...
 */
interface IndicadoresApi {

    @GET("api")
    suspend fun obtenerIndicadores(): IndicadoresResponseDto
}
