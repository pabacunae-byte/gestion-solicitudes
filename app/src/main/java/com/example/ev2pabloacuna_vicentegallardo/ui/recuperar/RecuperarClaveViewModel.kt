package com.example.ev2pabloacuna_vicentegallardo.ui.recuperar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.domain.Notificador
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.mensajeDeError
import com.example.ev2pabloacuna_vicentegallardo.domain.validation.RecuperacionValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Los dos pasos de la recuperación. */
enum class PasoRecuperacion { CORREO, CODIGO }

data class RecuperarClaveUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.CORREO,
    val correo: String = "",
    val codigo: String = "",
    val clave: String = "",
    val confirmacion: String = "",
    val correoError: String? = null,
    val codigoError: String? = null,
    val claveError: String? = null,
    val confirmacionError: String? = null,
    val errorServidor: String? = null,
    /** Indica dónde quedó el código ("revisa la notificación" o el código mismo). */
    val aviso: String? = null,
    val cargando: Boolean = false,
    /** true cuando la clave se cambió: la pantalla vuelve al login. */
    val claveRestablecida: Boolean = false,
    val intentosFallidos: Int = 0
)

/**
 * "¿Olvidaste tu clave?"
 *  Paso 1: el usuario escribe su correo → POST /api/auth/recuperar → llega un código de 6 dígitos.
 *  Paso 2: escribe el código + clave nueva → POST /api/auth/restablecer.
 *
 * SIMULACIÓN DEL CORREO: el proyecto no tiene servidor de correo, así que el código se muestra
 * como notificación del teléfono. Si las notificaciones no están permitidas, se muestra en pantalla.
 */
class RecuperarClaveViewModel(
    private val repositorio: UsuarioRepository,
    private val notificador: Notificador,
    correoInicial: String? = null
) : ViewModel() {

    companion object {
        const val MENSAJE_CUENTA_INEXISTENTE = "No existe una cuenta con ese correo"
    }

    private val _uiState = MutableStateFlow(RecuperarClaveUiState(correo = correoInicial.orEmpty()))
    val uiState: StateFlow<RecuperarClaveUiState> = _uiState.asStateFlow()

    fun onCorreoChange(valor: String) = _uiState.update {
        it.copy(correo = valor, correoError = null, errorServidor = null)
    }

    /** Solo acepta dígitos y como máximo 6. */
    fun onCodigoChange(valor: String) = _uiState.update {
        it.copy(
            codigo = valor.filter { c -> c.isDigit() }.take(RecuperacionValidator.LARGO_CODIGO),
            codigoError = null,
            errorServidor = null
        )
    }

    fun onClaveChange(valor: String) = _uiState.update { it.copy(clave = valor, claveError = null) }

    fun onConfirmacionChange(valor: String) = _uiState.update {
        it.copy(confirmacion = valor, confirmacionError = null)
    }

    /** "Usar otro correo": vuelve al paso 1. */
    fun onCambiarCorreo() = _uiState.update {
        RecuperarClaveUiState(correo = it.correo)
    }

    fun onRestablecimientoConsumido() = _uiState.update { it.copy(claveRestablecida = false) }

    /** Paso 1 (también sirve para "Reenviar código"). */
    fun enviarCodigo() {
        val actual = _uiState.value
        if (actual.cargando) return

        val errorCorreo = RecuperacionValidator.validarCorreo(actual.correo)
        if (errorCorreo != null) {
            _uiState.update { it.copy(correoError = errorCorreo, intentosFallidos = it.intentosFallidos + 1) }
            return
        }

        _uiState.update { it.copy(cargando = true, errorServidor = null) }
        viewModelScope.launch {
            try {
                val recuperacion = repositorio.solicitarRecuperacion(actual.correo)
                // Recurso nativo: la notificación hace de "correo" con el código.
                val notificado = notificador.codigoRecuperacion(recuperacion.codigo, recuperacion.minutosVigencia)
                val aviso = if (notificado) {
                    "Te enviamos un código por notificación (simula el correo). Vence en ${recuperacion.minutosVigencia} minutos."
                } else {
                    "Las notificaciones están desactivadas. Tu código (simulación del correo) es ${recuperacion.codigo}"
                }
                _uiState.update {
                    it.copy(cargando = false, paso = PasoRecuperacion.CODIGO, aviso = aviso, codigo = "")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    if (e is ErrorDominio.NoEncontrado) {
                        it.copy(cargando = false, correoError = MENSAJE_CUENTA_INEXISTENTE, intentosFallidos = it.intentosFallidos + 1)
                    } else {
                        it.copy(cargando = false, errorServidor = mensajeDeError(e), intentosFallidos = it.intentosFallidos + 1)
                    }
                }
            }
        }
    }

    /** Paso 2: valida y envía el código con la clave nueva. */
    fun restablecer() {
        val actual = _uiState.value
        if (actual.cargando) return

        val errores = RecuperacionValidator.validarRestablecimiento(actual.codigo, actual.clave, actual.confirmacion)
        if (errores.hayErrores) {
            _uiState.update {
                it.copy(
                    codigoError = errores.codigo,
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
                repositorio.restablecerClave(actual.correo, actual.codigo, actual.clave)
                _uiState.update { it.copy(cargando = false, claveRestablecida = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    if (e is ErrorDominio.Conflicto) {
                        // "El código no es válido o ya venció" (mensaje del servidor) va bajo el campo del código
                        it.copy(cargando = false, codigoError = e.message, intentosFallidos = it.intentosFallidos + 1)
                    } else {
                        it.copy(cargando = false, errorServidor = mensajeDeError(e), intentosFallidos = it.intentosFallidos + 1)
                    }
                }
            }
        }
    }
}
