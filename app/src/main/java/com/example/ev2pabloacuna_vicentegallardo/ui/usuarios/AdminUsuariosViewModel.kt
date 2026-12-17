package com.example.ev2pabloacuna_vicentegallardo.ui.usuarios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.error.mensajeDeError
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Rol
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUsuariosUiState(
    val cargando: Boolean = false,
    val usuarios: List<Usuario> = emptyList(),
    /** Error al cargar la lista (se muestra como banner con "Reintentar"). */
    val error: String? = null,
    /** Usuario sobre el que se está aplicando un cambio (muestra un indicador en su fila). */
    val procesandoId: Long? = null,
    /** El administrador conectado: no puede cambiarse el rol ni eliminarse a sí mismo. */
    val idPropio: Long = -1L,
    /** Mensaje de un solo uso para el Snackbar. */
    val mensaje: String? = null
)

/** Pantalla exclusiva del ADMINISTRADOR: ver cuentas, cambiar su rol y eliminarlas. */
class AdminUsuariosViewModel(
    private val repositorio: UsuarioRepository,
    sesion: SesionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUsuariosUiState(idPropio = sesion.usuarioActual?.id ?: -1L))
    val uiState: StateFlow<AdminUsuariosUiState> = _uiState.asStateFlow()

    /** Roles que se ofrecen en el selector (los 4 del sistema). */
    val roles: List<Rol> = Rol.todos

    init {
        cargar()
    }

    fun cargar() {
        if (_uiState.value.cargando) return
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                val usuarios = repositorio.listarUsuarios()
                _uiState.update { it.copy(cargando = false, usuarios = usuarios) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, error = mensajeDeError(e)) }
            }
        }
    }

    fun onCambiarRol(usuario: Usuario, rol: Rol) {
        if (usuario.rol == rol || _uiState.value.procesandoId != null) return
        _uiState.update { it.copy(procesandoId = usuario.id) }
        viewModelScope.launch {
            try {
                val actualizado = repositorio.cambiarRol(usuario.id, rol)
                _uiState.update { estado ->
                    estado.copy(
                        procesandoId = null,
                        usuarios = estado.usuarios.map { if (it.id == actualizado.id) actualizado else it },
                        mensaje = "${actualizado.nombre} ahora es ${actualizado.rol.nombre}"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(procesandoId = null, mensaje = mensajeDeError(e)) }
            }
        }
    }

    fun onEliminar(usuario: Usuario) {
        if (_uiState.value.procesandoId != null) return
        _uiState.update { it.copy(procesandoId = usuario.id) }
        viewModelScope.launch {
            try {
                repositorio.eliminarUsuario(usuario.id)
                _uiState.update { estado ->
                    estado.copy(
                        procesandoId = null,
                        usuarios = estado.usuarios.filterNot { it.id == usuario.id },
                        mensaje = "Cuenta de ${usuario.nombre} eliminada"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(procesandoId = null, mensaje = mensajeDeError(e)) }
            }
        }
    }

    fun onMensajeMostrado() = _uiState.update { it.copy(mensaje = null) }
}
