package com.example.ev2pabloacuna_vicentegallardo.domain.model

/** Indicador económico del día (UF, dólar, euro, UTM...) obtenido de la API externa mindicador.cl. */
data class Indicador(
    val codigo: String,
    val nombre: String,
    /** "Pesos", "Porcentaje" o "Dólar", tal como lo entrega la API. */
    val unidad: String,
    val valor: Double,
    /** Fecha del valor en formato dd/MM/yyyy. */
    val fecha: String
)
