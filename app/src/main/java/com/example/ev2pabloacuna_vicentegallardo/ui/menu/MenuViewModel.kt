package com.example.ev2pabloacuna_vicentegallardo.ui.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev2pabloacuna_vicentegallardo.data.repository.SolicitudRepository
import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.PermisoNotificaciones
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MenuUiState(
    val nombreUsuario: String = "",
    /** Nombre del rol ("Técnico", "Supervisor"...) para mostrarlo bajo el saludo. */
    val nombreRol: String = "",
    /** "Mis solicitudes", "Solicitudes asignadas" o "Todas las solicitudes", según el rol. */
    val tituloSolicitudes: String = "Solicitudes",
    val totalSolicitudes: Int = 0,
    /** Opciones que dependen del rol. */
    val puedeCrearSolicitudes: Boolean = false,
    val puedeGestionarUsuarios: Boolean = false,
    /** Las notificaciones están permitidas (permiso concedido y no bloqueadas en Ajustes). */
    val avisosActivos: Boolean = false,
    /** El usuario rechazó el permiso: la pantalla ofrece abrir Ajustes. */
    val permisoRechazado: Boolean = false,
    /** true cuando terminó de cerrar la sesión: la pantalla vuelve al login. */
    val sesionCerrada: Boolean = false
)

/**
 * ViewModel del menú principal. Las opciones que se muestran dependen del ROL del usuario.
 * La pantalla no toca la sesión ni los repositorios: todo sale de este uiState.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MenuViewModel(
    sesion: SesionManager,
    private val solicitudRepository: SolicitudRepository,
    private val usuarioRepository: UsuarioRepository,
    private val permisoNotificaciones: PermisoNotificaciones
) : ViewModel() {

    private class EstadoAvisos(val activos: Boolean, val rechazado: Boolean)

    private val avisos = MutableStateFlow(
        EstadoAvisos(activos = permisoNotificaciones.estanPermitidas(), rechazado = false)
    )
    private val sesionCerrada = MutableStateFlow(false)

    /** Cantidad de solicitudes que le corresponden al usuario según su rol (se actualiza sola desde Room). */
    private val totalSolicitudes = sesion.usuario.flatMapLatest { usuario ->
        if (usuario == null) flowOf(0) else solicitudRepository.observar(usuario).map { it.size }
    }

    val uiState: StateFlow<MenuUiState> =
        combine(sesion.usuario, totalSolicitudes, avisos, sesionCerrada) { usuario, total, estadoAvisos, cerrada ->
            MenuUiState(
                nombreUsuario = usuario?.nombre.orEmpty(),
                nombreRol = usuario?.rol?.nombre.orEmpty(),
                tituloSolicitudes = usuario?.rol?.tituloLista ?: "Solicitudes",
                totalSolicitudes = total,
                puedeCrearSolicitudes = usuario?.rol?.puedeCrearSolicitudes == true,
                puedeGestionarUsuarios = usuario?.rol?.puedeGestionarUsuarios == true,
                avisosActivos = estadoAvisos.activos,
                permisoRechazado = estadoAvisos.rechazado,
                sesionCerrada = cerrada
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, MenuUiState(avisosActivos = avisos.value.activos))

    init {
        // Trae las solicitudes al entrar, para que el contador esté al día. Si el servidor no
        // responde, el menú igual funciona (la lista mostrará el error y permitirá reintentar).
        viewModelScope.launch {
            try {
                solicitudRepository.refrescar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // sin conexión: el contador queda con lo que haya en la caché
            }
        }
    }

    /** La pantalla pidió el permiso de notificaciones y Android respondió. */
    fun onResultadoPermiso(concedido: Boolean) {
        avisos.value = EstadoAvisos(activos = permisoNotificaciones.estanPermitidas(), rechazado = !concedido)
    }

    /** El usuario volvió de la pantalla de Ajustes: se revisa de nuevo si activó las notificaciones. */
    fun onVueltaDeAjustes() {
        val activos = permisoNotificaciones.estanPermitidas()
        avisos.value = EstadoAvisos(activos = activos, rechazado = avisos.value.rechazado && !activos)
    }

    /** Borra la caché local (privacidad: el siguiente usuario no ve datos ajenos) y cierra la sesión. */
    fun cerrarSesion() {
        if (sesionCerrada.value) return
        viewModelScope.launch {
            try {
                solicitudRepository.limpiarCache()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // aunque falle la limpieza, la sesión se cierra igual
            }
            usuarioRepository.cerrarSesion()
            sesionCerrada.value = true
        }
    }

    fun onSesionCerradaConsumida() {
        sesionCerrada.value = false
    }
}
