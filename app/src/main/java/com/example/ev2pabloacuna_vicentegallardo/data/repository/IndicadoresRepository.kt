package com.example.ev2pabloacuna_vicentegallardo.data.repository

import com.example.ev2pabloacuna_vicentegallardo.data.remote.IndicadoresApi
import com.example.ev2pabloacuna_vicentegallardo.data.remote.llamadaRemota
import com.example.ev2pabloacuna_vicentegallardo.data.remote.toDomain
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Indicador

/**
 * Acceso a la API externa mindicador.cl. Va separado de los microservicios propios:
 * no se guarda en Room ni toca los datos de solicitudes (solo se consulta y se muestra).
 */
class IndicadoresRepository(private val api: IndicadoresApi) {

    suspend fun obtener(): List<Indicador> = llamadaRemota { api.obtenerIndicadores() }.toDomain()
}
