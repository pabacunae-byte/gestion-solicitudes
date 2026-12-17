package com.example.ev2pabloacuna_vicentegallardo.domain.model

/**
 * Código para restablecer la clave.
 * SIMULACIÓN: en un sistema real llegaría por correo; aquí lo devuelve el microservicio
 * y la app lo muestra como notificación del teléfono.
 */
data class CodigoRecuperacion(
    val codigo: String,
    val minutosVigencia: Int
)
