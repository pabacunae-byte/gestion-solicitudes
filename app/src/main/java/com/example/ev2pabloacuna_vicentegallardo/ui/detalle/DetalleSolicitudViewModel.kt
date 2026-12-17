package com.example.ev2pabloacuna_vicentegallardo.ui.detalle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev2pabloacuna_vicentegallardo.data.repository.SolicitudRepository
import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.mensajeDeError
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Solicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario
import com.example.ev2pabloacuna_vicentegallardo.ui.MensajesUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la pantalla de detalle. Los permisos ya vienen resueltos según el rol. */
data class DetalleUiState(
    val cargando: Boolean = true,
    val solicitud: Solicitud? = null,
    /** La solicitud ya no está (se eliminó o el usuario no tiene acceso). */
    val noEncontrada: Boolean = false,

    val puedeEditar: Boolean = false,
    val puedeEliminar: Boolean = false,
    val puedeAsignar: Boolean = false,
    val estadosPermitidos: List<String> = emptyList(),
    /** Supervisor/técnico/admin ven quién la pidió; el solicitante no lo necesita. */
    val mostrarSolicitante: Boolean = false,

    val procesando: Boolean = false,
    val mostrarSelectorTecnico: Boolean = false,
    val cargandoTecnicos: Boolean = false,
    val tecnicos: List<Usuario> = emptyList(),
    /** Mensaje de un solo uso para el Snackbar. */
    val mensaje: String? = null,
    /** true tras eliminar: la pantalla vuelve a la lista. */
    val cerrar: Boolean = false
)

/** Lo que cambia por acciones del usuario (separado de lo que llega de Room y de la sesión). */
private data class EstadoAcciones(
    val procesando: Boolean = false,
    val mostrarSelectorTecnico: Boolean = false,
    val cargandoTecnicos: Boolean = false,
    val tecnicos: List<Usuario> = emptyList(),
    val mensaje: String? = null,
    val cerrar: Boolean = false,
    val eliminada: Boolean = false
)

/**
 * Detalle de una solicitud + acciones según el ROL del usuario conectado:
 *  - Solicitante: editar / eliminar (si sigue "Recibida").
 *  - Técnico: cambiar el estado de las que tiene asignadas.
 *  - Supervisor: cambiar estado (incluso cerrar) y asignar técnico.
 *  - Administrador: lo del supervisor + eliminar cualquiera.
 *
 * Qué botones aparecen lo decide el objeto Rol (polimorfismo), no un "if" por cada rol.
 * La solicitud se OBSERVA desde Room: si cambia (por ejemplo, al volver de editarla) se actualiza sola.
 */
class DetalleSolicitudViewModel(
    private val repositorio: SolicitudRepository,
    private val usuarioRepository: UsuarioRepository,
    sesion: SesionManager,
    private val mensajesUi: MensajesUi,
    private val idSolicitud: Long
) : ViewModel() {

    companion object {
        const val MENSAJE_SIN_TECNICOS = "No hay técnicos registrados"
    }

    private val acciones = MutableStateFlow(EstadoAcciones())

    val uiState: StateFlow<DetalleUiState> =
        combine(repositorio.observarPorId(idSolicitud), sesion.usuario, acciones) { solicitud, usuario, acc ->
            val rol = usuario?.rol
            val uid = usuario?.id ?: -1L
            DetalleUiState(
                cargando = false,
                solicitud = solicitud,
                noEncontrada = solicitud == null && !acc.eliminada,
                puedeEditar = solicitud != null && rol?.puedeEditar(solicitud, uid) == true,
                puedeEliminar = solicitud != null && rol?.puedeEliminar(solicitud, uid) == true,
                puedeAsignar = solicitud != null && rol?.puedeAsignar(solicitud) == true,
                estadosPermitidos = if (solicitud != null && rol != null) rol.estadosPermitidos(solicitud, uid) else emptyList(),
                mostrarSolicitante = rol != null && !rol.puedeCrearSolicitudes,
                procesando = acc.procesando,
                mostrarSelectorTecnico = acc.mostrarSelectorTecnico,
                cargandoTecnicos = acc.cargandoTecnicos,
                tecnicos = acc.tecnicos,
                mensaje = acc.mensaje,
                cerrar = acc.cerrar
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, DetalleUiState())

    /** Confirmaciones que deja el formulario al editar ("Solicitud REQ-... actualizada"). */
    val mensajes: Flow<String> = mensajesUi.mensajes

    fun onMensajeMostrado() = acciones.update { it.copy(mensaje = null) }

    fun onCerrarConsumido() = acciones.update { it.copy(cerrar = false) }

    /** PATCH estado: técnico asignado, supervisor o admin. */
    fun onCambiarEstado(estado: String) {
        if (acciones.value.procesando) return
        acciones.update { it.copy(procesando = true) }
        viewModelScope.launch {
            try {
                val actualizada = repositorio.cambiarEstado(idSolicitud, estado)
                acciones.update {
                    it.copy(procesando = false, mensaje = "Estado cambiado a \"${actualizada.estado}\"")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                acciones.update { it.copy(procesando = false, mensaje = mensajeDeError(e)) }
            }
        }
    }

    /** Abre el diálogo para elegir técnico; la primera vez trae la lista del microservicio de usuarios. */
    fun onAbrirSelectorTecnico() {
        acciones.update { it.copy(mostrarSelectorTecnico = true) }
        if (acciones.value.tecnicos.isNotEmpty() || acciones.value.cargandoTecnicos) return

        acciones.update { it.copy(cargandoTecnicos = true) }
        viewModelScope.launch {
            try {
                val tecnicos = usuarioRepository.listarTecnicos()
                acciones.update {
                    it.copy(
                        cargandoTecnicos = false,
                        tecnicos = tecnicos,
                        mostrarSelectorTecnico = tecnicos.isNotEmpty(),
                        mensaje = if (tecnicos.isEmpty()) MENSAJE_SIN_TECNICOS else null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                acciones.update {
                    it.copy(cargandoTecnicos = false, mostrarSelectorTecnico = false, mensaje = mensajeDeError(e))
                }
            }
        }
    }

    fun onCerrarSelectorTecnico() = acciones.update { it.copy(mostrarSelectorTecnico = false) }

    /** PATCH asignación: supervisor o admin. */
    fun onAsignarTecnico(tecnico: Usuario) {
        if (acciones.value.procesando) return
        acciones.update { it.copy(procesando = true, mostrarSelectorTecnico = false) }
        viewModelScope.launch {
            try {
                repositorio.asignarTecnico(idSolicitud, tecnico)
                acciones.update { it.copy(procesando = false, mensaje = "Asignada a ${tecnico.nombre}") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                acciones.update { it.copy(procesando = false, mensaje = mensajeDeError(e)) }
            }
        }
    }

    /** DELETE: el solicitante (si sigue "Recibida") o el admin. */
    fun eliminar() {
        val codigo = uiState.value.solicitud?.codigo.orEmpty()
        if (acciones.value.procesando) return
        acciones.update { it.copy(procesando = true, eliminada = true) }
        viewModelScope.launch {
            try {
                repositorio.eliminar(idSolicitud)
                mensajesUi.enviar("Solicitud $codigo eliminada")
                acciones.update { it.copy(procesando = false, cerrar = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is ErrorDominio.NoEncontrado) {
                    // Ya no existía en el servidor: el repositorio la quitó de la caché, se vuelve a la lista.
                    mensajesUi.enviar("La solicitud ya no existía en el servidor")
                    acciones.update { it.copy(procesando = false, cerrar = true) }
                } else {
                    acciones.update { it.copy(procesando = false, eliminada = false, mensaje = mensajeDeError(e)) }
                }
            }
        }
    }
}
