package com.example.ev2pabloacuna_vicentegallardo.domain

/**
 * Contrato para avisar al usuario con notificaciones del sistema (recurso nativo 2).
 * Los ViewModels dependen de esta interfaz y no de Android, así se mantienen desacoplados
 * y testeables. La implementación real está en el paquete "nativo".
 */
interface Notificador {

    /** Aviso de que una solicitud se registró o actualizó. */
    fun solicitudGuardada(codigo: String, esNueva: Boolean)

    /**
     * "Correo simulado" con el código de recuperación de clave.
     * Devuelve false si no se pudo mostrar (por ejemplo, sin permiso de notificaciones):
     * en ese caso la pantalla muestra el código directamente.
     */
    fun codigoRecuperacion(codigo: String, minutosVigencia: Int): Boolean
}
