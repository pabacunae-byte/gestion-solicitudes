package com.example.ev2pabloacuna_vicentegallardo.ui

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * "Buzón" de mensajes de un solo uso (Snackbar) compartido entre ViewModels.
 * El formulario deja aquí "Solicitud REQ-... registrada" y la lista lo muestra al volver.
 * Así cada pantalla tiene su propio ViewModel y no necesitan conocerse entre ellas.
 */
class MensajesUi {

    private val canal = Channel<String>(Channel.BUFFERED)

    /** Cada mensaje se entrega una sola vez (no se repite al girar el teléfono). */
    val mensajes: Flow<String> = canal.receiveAsFlow()

    fun enviar(mensaje: String) {
        canal.trySend(mensaje)
    }
}
