package com.example.ev2pabloacuna_vicentegallardo.domain

/**
 * Contrato para saber si la app puede mostrar notificaciones.
 * Lo usa el MenuViewModel; la implementación real (permisos de Android) está en "nativo".
 * Pedir el permiso en sí lo hace la pantalla, porque Android exige lanzarlo desde la UI.
 */
interface PermisoNotificaciones {
    fun estanPermitidas(): Boolean
}
