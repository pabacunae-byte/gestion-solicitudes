package com.example.ev2pabloacuna_vicentegallardo.ui.registro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.mensajeDeError
import com.example.ev2pabloacuna_vicentegallardo.domain.validation.RegistroValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistroUiState(
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val confirmacion: String = "",
    val nombreError: String? = null,
    val correoError: String? = null,
    val claveError: String? = null,
    val confirmacionError: String? = null,
    val errorServidor: String? = null,
    val cargando: Boolean = false,
    /** Correo de la cuenta creada; cuando no es null, la pantalla vuelve al login. */
    val correoRegistrado: String? = null,
    val intentosFallidos: Int = 0
)

/** Lógica de "Crear cuenta": valida y envía POST /api/usuarios al microservicio de usuarios. */
class RegistroViewModel(private val repositorio: UsuarioRepository) : ViewModel() {

    companion object {
        const val MENSAJE_CORREO_DUPLICADO = "Ese correo ya está registrado"
    }

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    fun onNombreChange(valor: String) = _uiState.update { it.copy(nombre = valor, nombreError = null) }

    fun onCorreoChange(valor: String) = _uiState.update {
        it.copy(correo = valor, correoError = null, errorServidor = null)
    }

    fun onClaveChange(valor: String) = _uiState.update { it.copy(clave = valor, claveError = null) }

    fun onConfirmacionChange(valor: String) = _uiState.update {
        it.copy(confirmacion = valor, confirmacionError = null)
    }

    fun onRegistroConsumido() = _uiState.update { it.copy(correoRegistrado = null) }

    fun registrar() {
        val actual = _uiState.value
        if (actual.cargando) return

        val errores = RegistroValidator.validar(actual.nombre, actual.correo, actual.clave, actual.confirmacion)
        if (errores.hayErrores) {
            _uiState.update {
                it.copy(
                    nombreError = errores.nombre,
                    correoError = errores.correo,
                    claveError = errores.clave,
                    confirmacionError = errores.confirmacion,
                    intentosFallidos = it.intentosFallidos + 1
                )
            }
            return
        }

        _uiState.update { it.copy(cargando = true, errorServidor = null) }
        viewModelScope.launch {
            try {
                val creado = repositorio.registrar(actual.nombre, actual.correo, actual.clave)
                _uiState.update { it.copy(cargando = false, correoRegistrado = creado.correo) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        cargando = false,
                        errorServidor = if (e is ErrorDominio.Conflicto) MENSAJE_CORREO_DUPLICADO else mensajeDeError(e),
                        intentosFallidos = it.intentosFallidos + 1
                    )
                }
            }
        }
    }
}
