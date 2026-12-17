package com.example.ev2pabloacuna_vicentegallardo.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.mensajeDeError
import com.example.ev2pabloacuna_vicentegallardo.domain.validation.PerfilValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUiState(
    // ---- Datos personales ----
    val nombre: String = "",
    val correo: String = "",
    val nombreOriginal: String = "",
    val correoOriginal: String = "",
    val rol: String = "",
    val nombreError: String? = null,
    val correoError: String? = null,
    val guardandoDatos: Boolean = false,

    // ---- Cambio de clave ----
    val claveActual: String = "",
    val claveNueva: String = "",
    val confirmacion: String = "",
    val claveActualError: String? = null,
    val claveNuevaError: String? = null,
    val confirmacionError: String? = null,
    val cambiandoClave: Boolean = false,

    /** Mensaje de un solo uso para el Snackbar ("Perfil actualizado", errores de red...). */
    val mensaje: String? = null,
    val intentosFallidos: Int = 0
) {
    /** El botón "Guardar cambios" solo se habilita si el usuario cambió algo. */
    val hayCambios: Boolean
        get() = nombre.trim() != nombreOriginal || !correo.trim().equals(correoOriginal, ignoreCase = true)
}

/**
 * "Mi perfil": modificar nombre y correo (PUT /api/usuarios/{id}/perfil) y cambiar la clave
 * (PUT /api/usuarios/{id}/clave). Lo pueden usar los 4 roles.
 */
class PerfilViewModel(
    private val repositorio: UsuarioRepository,
    sesion: SesionManager
) : ViewModel() {

    companion object {
        const val MENSAJE_PERFIL_ACTUALIZADO = "Perfil actualizado"
        const val MENSAJE_CLAVE_ACTUALIZADA = "Clave actualizada"
        const val MENSAJE_CORREO_DUPLICADO = "Ese correo ya está registrado"
    }

    private val _uiState = MutableStateFlow(
        sesion.usuarioActual.let { u ->
            PerfilUiState(
                nombre = u?.nombre.orEmpty(),
                correo = u?.correo.orEmpty(),
                nombreOriginal = u?.nombre.orEmpty(),
                correoOriginal = u?.correo.orEmpty(),
                rol = u?.rol?.nombre.orEmpty()
            )
        }
    )
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    fun onNombreChange(valor: String) = _uiState.update { it.copy(nombre = valor, nombreError = null) }

    fun onCorreoChange(valor: String) = _uiState.update { it.copy(correo = valor, correoError = null) }

    fun onClaveActualChange(valor: String) = _uiState.update { it.copy(claveActual = valor, claveActualError = null) }

    fun onClaveNuevaChange(valor: String) = _uiState.update { it.copy(claveNueva = valor, claveNuevaError = null) }

    fun onConfirmacionChange(valor: String) = _uiState.update {
        it.copy(confirmacion = valor, confirmacionError = null)
    }

    fun onMensajeMostrado() = _uiState.update { it.copy(mensaje = null) }

    /** Guarda nombre y correo. La sesión se actualiza, así el menú muestra el nombre nuevo. */
    fun guardarDatos() {
        val actual = _uiState.value
        if (actual.guardandoDatos || !actual.hayCambios) return

        val errores = PerfilValidator.validarDatos(actual.nombre, actual.correo)
        if (errores.hayErrores) {
            _uiState.update {
                it.copy(nombreError = errores.nombre, correoError = errores.correo, intentosFallidos = it.intentosFallidos + 1)
            }
            return
        }

        _uiState.update { it.copy(guardandoDatos = true) }
        viewModelScope.launch {
            try {
                val actualizado = repositorio.actualizarPerfil(actual.nombre, actual.correo)
                _uiState.update {
                    it.copy(
                        guardandoDatos = false,
                        nombre = actualizado.nombre,
                        correo = actualizado.correo,
                        nombreOriginal = actualizado.nombre,
                        correoOriginal = actualizado.correo,
                        mensaje = MENSAJE_PERFIL_ACTUALIZADO
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    if (e is ErrorDominio.Conflicto) {
                        it.copy(guardandoDatos = false, correoError = MENSAJE_CORREO_DUPLICADO, intentosFallidos = it.intentosFallidos + 1)
                    } else {
                        it.copy(guardandoDatos = false, mensaje = mensajeDeError(e))
                    }
                }
            }
        }
    }

    /** Cambia la clave verificando la actual. Si sale bien, se limpian los tres campos. */
    fun cambiarClave() {
        val actual = _uiState.value
        if (actual.cambiandoClave) return

        val errores = PerfilValidator.validarCambioClave(actual.claveActual, actual.claveNueva, actual.confirmacion)
        if (errores.hayErrores) {
            _uiState.update {
                it.copy(
                    claveActualError = errores.actual,
                    claveNuevaError = errores.nueva,
                    confirmacionError = errores.confirmacion,
                    intentosFallidos = it.intentosFallidos + 1
                )
            }
            return
        }

        _uiState.update { it.copy(cambiandoClave = true) }
        viewModelScope.launch {
            try {
                repositorio.cambiarClave(actual.claveActual, actual.claveNueva)
                _uiState.update {
                    it.copy(
                        cambiandoClave = false,
                        claveActual = "",
                        claveNueva = "",
                        confirmacion = "",
                        mensaje = MENSAJE_CLAVE_ACTUALIZADA
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    if (e is ErrorDominio.Conflicto) {
                        // "La clave actual no es correcta" (mensaje del servidor) va bajo ese campo
                        it.copy(cambiandoClave = false, claveActualError = e.message, intentosFallidos = it.intentosFallidos + 1)
                    } else {
                        it.copy(cambiandoClave = false, mensaje = mensajeDeError(e))
                    }
                }
            }
        }
    }
}
