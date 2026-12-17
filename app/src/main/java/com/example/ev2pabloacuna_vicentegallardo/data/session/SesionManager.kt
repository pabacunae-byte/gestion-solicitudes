package com.example.ev2pabloacuna_vicentegallardo.data.session

import com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Guarda en memoria quién inició sesión. Hay una sola instancia para toda la app (AppContainer),
 * así todos los ViewModels ven el mismo usuario. Se pierde al cerrar la app (hay que volver a entrar).
 */
class SesionManager {

    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    val usuarioActual: Usuario?
        get() = _usuario.value

    /** Inicia la sesión o, si ya había una, actualiza sus datos (por ejemplo, tras editar el perfil). */
    fun iniciar(usuario: Usuario) {
        _usuario.value = usuario
    }

    fun cerrar() {
        _usuario.value = null
    }
}
