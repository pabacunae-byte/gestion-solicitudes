package com.example.ev2pabloacuna_vicentegallardo.domain.model

/** Usuario que inició sesión (viene del microservicio de usuarios; nunca incluye la clave). */
data class Usuario(
    val id: Long,
    val nombre: String,
    val correo: String,
    /** Define qué puede hacer en la app (ver [Rol]). */
    val rol: Rol
)
