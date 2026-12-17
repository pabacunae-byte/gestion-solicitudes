package com.example.ev2pabloacuna_vicentegallardo.ui.solicitud

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev2pabloacuna_vicentegallardo.data.repository.SolicitudRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.error.mensajeDeError
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Solicitud
import com.example.ev2pabloacuna_vicentegallardo.ui.MensajesUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lo que cambia en la pantalla de lista según el rol del usuario conectado. */
data class ConfiguracionLista(
    val titulo: String = "Solicitudes",
    /** Solo el solicitante ve el botón "Nueva". */
    val puedeCrear: Boolean = false,
    /** Técnico, supervisor y admin ven en cada tarjeta quién la pidió. */
    val mostrarSolicitante: Boolean = false
)

/**
 * ViewModel de la lista de solicitudes. La MISMA pantalla sirve a los 4 roles:
 * el Rol decide qué solicitudes se ven (propias / asignadas / todas) y si se pueden crear.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ListaSolicitudesViewModel(
    private val repositorio: SolicitudRepository,
    private val sesion: SesionManager,
    mensajesUi: MensajesUi
) : ViewModel() {

    /**
     * Solicitudes del usuario conectado, leídas de Room y filtradas por su rol. Si cambia el
     * usuario (login/logout), flatMapLatest cambia automáticamente a la lista del nuevo usuario.
     */
    private val solicitudes: StateFlow<List<Solicitud>> = sesion.usuario
        .flatMapLatest { usuario ->
            if (usuario == null) flowOf(emptyList()) else repositorio.observar(usuario)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val configuracion: StateFlow<ConfiguracionLista> = sesion.usuario
        .map { usuario ->
            val rol = usuario?.rol
            ConfiguracionLista(
                titulo = rol?.tituloLista ?: "Solicitudes",
                puedeCrear = rol?.puedeCrearSolicitudes == true,
                mostrarSolicitante = rol != null && !rol.puedeCrearSolicitudes
            )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ConfiguracionLista())

    private val _filtroEstado = MutableStateFlow<String?>(null)
    val filtroEstado: StateFlow<String?> = _filtroEstado.asStateFlow()

    /** Lista que ve la pantalla, según el filtro de estado elegido (null = todas). */
    val solicitudesFiltradas: StateFlow<List<Solicitud>> =
        combine(solicitudes, _filtroEstado) { lista, filtro ->
            if (filtro == null) lista else lista.filter { it.estado == filtro }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _estadoLista = MutableStateFlow(ListaUiState())
    val estadoLista: StateFlow<ListaUiState> = _estadoLista.asStateFlow()

    /** Confirmaciones de un solo uso ("Solicitud REQ-... registrada") para el Snackbar. */
    val mensajes: Flow<String> = mensajesUi.mensajes

    fun onFiltroChange(estado: String?) {
        _filtroEstado.value = estado
    }

    /** Trae la lista actualizada desde el microservicio (GET) y refresca la caché. */
    fun refrescar() {
        if (sesion.usuarioActual == null) return
        if (_estadoLista.value.cargando) return

        _estadoLista.value = ListaUiState(cargando = true)
        viewModelScope.launch {
            try {
                repositorio.refrescar()
                _estadoLista.value = ListaUiState()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Los datos que ya estaban en la caché siguen visibles; solo se avisa del error
                _estadoLista.value = ListaUiState(error = mensajeDeError(e))
            }
        }
    }
}
