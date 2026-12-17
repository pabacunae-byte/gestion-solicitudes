package com.example.ev2pabloacuna_vicentegallardo.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.mensajeDeError
import com.example.ev2pabloacuna_vicentegallardo.domain.validation.LoginValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val usuario: String = "",
    val clave: String = "",
    val claveVisible: Boolean = false,
    val usuarioError: String? = null,
    val claveError: String? = null,
    val errorCredenciales: String? = null,
    /** Mensaje informativo (por ejemplo, después de crear una cuenta). */
    val aviso: String? = null,
    val cargando: Boolean = false,
    val loginExitoso: Boolean = false,
    /** Aumenta en cada intento fallido; la pantalla lo usa para disparar la animación de error. */
    val intentosFallidos: Int = 0
)

/** Cuenta de prueba que crea el microservicio de usuarios (una por rol). */
data class CuentaDemo(val rol: String, val correo: String, val clave: String)

/**
 * Lógica del inicio de sesión:
 *  1) valida el formato de cada campo con LoginValidator (sin ir al servidor),
 *  2) si está bien, consulta al microservicio de usuarios (POST /api/auth/login).
 */
class LoginViewModel(private val repositorio: UsuarioRepository) : ViewModel() {

    companion object {
        // Cuentas de prueba que el microservicio de usuarios crea al arrancar (DataLoader).
        const val USUARIO_DEMO = "alumno@demo.cl"
        const val CLAVE_DEMO = "demo123"
        const val MENSAJE_CREDENCIALES = "Correo o clave incorrectos"
        const val MENSAJE_CLAVE_RESTABLECIDA = "Clave actualizada. Ingresa con tu nueva clave."

        val cuentasDemo = listOf(
            CuentaDemo("Solicitante", USUARIO_DEMO, CLAVE_DEMO),
            CuentaDemo("Técnico", "tecnico@demo.cl", "tecnico123"),
            CuentaDemo("Supervisor", "supervisor@demo.cl", "super123"),
            CuentaDemo("Administrador", "admin@demo.cl", "admin123")
        )
    }

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onUsuarioChange(valor: String) = _uiState.update {
        it.copy(usuario = valor, usuarioError = null, errorCredenciales = null)
    }

    fun onClaveChange(valor: String) = _uiState.update {
        it.copy(clave = valor, claveError = null, errorCredenciales = null)
    }

    fun onAlternarVisibilidadClave() = _uiState.update { it.copy(claveVisible = !it.claveVisible) }

    /** Al volver de "Crear cuenta": deja el correo escrito y muestra un aviso. */
    fun onCuentaCreada(correo: String) = _uiState.update {
        it.copy(usuario = correo, clave = "", aviso = "Cuenta creada. Ahora ingresa con tu clave.")
    }

    /** Al volver de "¿Olvidaste tu clave?" con la clave ya cambiada. */
    fun onClaveRestablecida(correo: String) = _uiState.update {
        it.copy(usuario = correo, clave = "", aviso = MENSAJE_CLAVE_RESTABLECIDA, errorCredenciales = null)
    }

    /** Tocar una cuenta de prueba llena el formulario (útil para mostrar los 4 roles en la defensa). */
    fun onUsarCuentaDemo(cuenta: CuentaDemo) = _uiState.update {
        it.copy(
            usuario = cuenta.correo,
            clave = cuenta.clave,
            usuarioError = null,
            claveError = null,
            errorCredenciales = null,
            aviso = null
        )
    }

    fun onLoginConsumido() = _uiState.update { it.copy(loginExitoso = false) }

    fun ingresar() {
        val actual = _uiState.value
        if (actual.cargando) return

        val errores = LoginValidator.validar(actual.usuario, actual.clave)
        if (errores.hayErrores) {
            _uiState.update {
                it.copy(
                    usuarioError = errores.usuario,
                    claveError = errores.clave,
                    intentosFallidos = it.intentosFallidos + 1
                )
            }
            return
        }

        _uiState.update { it.copy(cargando = true, errorCredenciales = null, aviso = null) }
        viewModelScope.launch {
            try {
                repositorio.login(actual.usuario, actual.clave)
                _uiState.update { it.copy(cargando = false, loginExitoso = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        cargando = false,
                        errorCredenciales = if (e is ErrorDominio.NoAutorizado) MENSAJE_CREDENCIALES else mensajeDeError(e),
                        intentosFallidos = it.intentosFallidos + 1
                    )
                }
            }
        }
    }
}
