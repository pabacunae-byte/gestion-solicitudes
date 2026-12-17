package com.example.ev2pabloacuna_vicentegallardo.domain.model

/** Listas cerradas que usa la app (reglas de negocio). No dependen de Android. */
object Catalogos {

    /** Categorías sugeridas en el caso DSY1105 (validar con el docente). */
    val categorias = listOf(
        "Desarrollo web", "Mantenimiento web", "Incidente técnico", "Hosting",
        "Soporte de correo", "Marketing digital", "Solicitud de cambio",
        "Consulta", "Acceso o configuración", "Otro requerimiento"
    )

    /** Servicios de la empresa a los que puede relacionarse una solicitud. */
    val servicios = listOf(
        "Sitio web corporativo", "Correo electrónico", "Hosting y dominio",
        "Marketing digital", "Soporte técnico"
    )

    /** Ciclo de vida de una solicitud. Toda solicitud nueva parte como "Recibida". */
    const val ESTADO_RECIBIDA = "Recibida"
    const val ESTADO_EN_PROCESO = "En proceso"
    const val ESTADO_RESUELTA = "Resuelta"
    const val ESTADO_CERRADA = "Cerrada"
    const val ESTADO_INICIAL = ESTADO_RECIBIDA

    val estados = listOf(ESTADO_RECIBIDA, ESTADO_EN_PROCESO, ESTADO_RESUELTA, ESTADO_CERRADA)
}
