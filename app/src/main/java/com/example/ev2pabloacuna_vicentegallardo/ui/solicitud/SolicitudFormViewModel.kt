package com.example.ev2pabloacuna_vicentegallardo.ui.solicitud

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev2pabloacuna_vicentegallardo.data.repository.SolicitudRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.GestorEvidencias
import com.example.ev2pabloacuna_vicentegallardo.domain.Notificador
import com.example.ev2pabloacuna_vicentegallardo.domain.ServicioUbicacion
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SESION_EXPIRADA
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_PERMISO
import com.example.ev2pabloacuna_vicentegallardo.domain.error.mensajeDeError
import com.example.ev2pabloacuna_vicentegallardo.domain.model.DatosSolicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.validation.SolicitudValidator
import com.example.ev2pabloacuna_vicentegallardo.ui.MensajesUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel del formulario de solicitud (crear o editar). Solo lo usa el SOLICITANTE:
 * los demás roles trabajan desde el detalle (cambiar estado, asignar técnico).
 *
 * Hay una instancia por cada vez que se abre el formulario (vive mientras esa pantalla
 * está en la pila de navegación y sobrevive a la rotación). Recibe el id a editar en el
 * constructor: si es null, el formulario es para una solicitud nueva.
 *
 * Dependencias por constructor (se reemplazan por mocks en las pruebas):
 *  - repositorio: datos (microservicio + caché Room)
 *  - notificador / gestorEvidencias / servicioUbicacion: recursos del dispositivo, vía interfaces del dominio
 *  - mensajesUi: buzón donde deja la confirmación que mostrará la pantalla anterior
 */
class SolicitudFormViewModel(
    private val repositorio: SolicitudRepository,
    private val notificador: Notificador,
    private val sesion: SesionManager,
    private val mensajesUi: MensajesUi,
    private val gestorEvidencias: GestorEvidencias,
    private val servicioUbicacion: ServicioUbicacion,
    idSolicitud: Long?
) : ViewModel() {

    companion object {
        const val MENSAJE_NO_ENCONTRADA = "No se encontró la solicitud"
        const val MENSAJE_SIN_CAMARA = "No se encontró una app de cámara en el dispositivo"
        const val MENSAJE_ERROR_FOTO = "No se pudo preparar la foto"
        const val MENSAJE_PERMISO_UBICACION_RECHAZADO =
            "Sin permiso de ubicación. Puedes registrar la solicitud igual, sin ubicación."
    }

    private val _uiState = MutableStateFlow(SolicitudUiState(id = idSolicitud, cargando = idSolicitud != null))
    val uiState: StateFlow<SolicitudUiState> = _uiState.asStateFlow()

    init {
        if (idSolicitud != null) cargar(idSolicitud)
    }

    /** Carga la solicitud desde la caché local para editarla. */
    private fun cargar(id: Long) {
        viewModelScope.launch {
            val solicitud = repositorio.obtener(id)
            _uiState.value = if (solicitud == null) {
                SolicitudUiState(errorGuardado = MENSAJE_NO_ENCONTRADA)
            } else {
                SolicitudUiState(
                    id = solicitud.id,
                    codigo = solicitud.codigo,
                    titulo = solicitud.titulo,
                    descripcion = solicitud.descripcion,
                    categoria = solicitud.categoria,
                    servicio = solicitud.servicio,
                    estado = solicitud.estado,
                    evidenciaUri = solicitud.evidenciaUri,
                    ubicacion = solicitud.ubicacion,
                    fechaCreacion = solicitud.fechaCreacion
                )
            }
        }
    }

    // ---------------- Eventos de los campos ----------------

    fun onTituloChange(valor: String) = actualizarCampos { it.copy(titulo = valor) }

    fun onDescripcionChange(valor: String) = actualizarCampos { it.copy(descripcion = valor) }

    fun onCategoriaChange(valor: String) = actualizarCampos { it.copy(categoria = valor) }

    fun onServicioChange(valor: String) = actualizarCampos { it.copy(servicio = valor) }

    fun onQuitarEvidencia() = _uiState.update { it.copy(evidenciaUri = null) }

    fun onCerrarFormularioConsumido() = _uiState.update { it.copy(cerrarFormulario = false) }

    fun onErrorGuardadoMostrado() = _uiState.update { it.copy(errorGuardado = null) }

    // ---------------- Recurso nativo 1: cámara ----------------
    // El ViewModel decide y maneja el archivo; la pantalla solo abre la cámara con la URI que recibe.

    /** 1) El usuario toca "Tomar foto": se crea el archivo destino y se pide a la pantalla abrir la cámara. */
    fun onTomarFoto() {
        if (_uiState.value.fotoPendiente != null) return
        try {
            val uri = gestorEvidencias.crearDestinoFoto()
            _uiState.update { it.copy(uriParaCamara = uri, fotoPendiente = uri) }
        } catch (e: Exception) {
            _uiState.update { it.copy(errorGuardado = MENSAJE_ERROR_FOTO) }
        }
    }

    /** 2) La pantalla ya abrió la cámara: se limpia la orden para no abrirla dos veces. */
    fun onCamaraAbierta() = _uiState.update { it.copy(uriParaCamara = null) }

    /** 3) La cámara terminó: si hubo foto queda como evidencia; si se canceló se borra el archivo vacío. */
    fun onResultadoFoto(exitoso: Boolean) {
        val pendiente = _uiState.value.fotoPendiente ?: return
        if (exitoso) {
            _uiState.update { it.copy(evidenciaUri = pendiente, fotoPendiente = null) }
        } else {
            gestorEvidencias.descartar(pendiente)
            _uiState.update { it.copy(fotoPendiente = null) }
        }
    }

    /** El teléfono no tiene app de cámara. */
    fun onCamaraNoDisponible() {
        _uiState.value.fotoPendiente?.let { gestorEvidencias.descartar(it) }
        _uiState.update { it.copy(uriParaCamara = null, fotoPendiente = null, errorGuardado = MENSAJE_SIN_CAMARA) }
    }

    // ---------------- Recurso nativo 3: ubicación GPS ----------------
    // Mismo patrón que la cámara: el ViewModel decide; la pantalla solo pide el permiso cuando se le indica.

    /** El usuario toca "Agregar mi ubicación". */
    fun onAgregarUbicacion() {
        if (_uiState.value.buscandoUbicacion) return
        if (servicioUbicacion.tienePermiso()) {
            leerUbicacion()
        } else {
            _uiState.update { it.copy(pedirPermisoUbicacion = true) }
        }
    }

    /** La pantalla ya mostró el diálogo de permiso del sistema. */
    fun onPermisoUbicacionSolicitado() = _uiState.update { it.copy(pedirPermisoUbicacion = false) }

    /** Android respondió el diálogo de permiso. */
    fun onResultadoPermisoUbicacion(concedido: Boolean) {
        if (concedido) {
            leerUbicacion()
        } else {
            _uiState.update { it.copy(errorGuardado = MENSAJE_PERMISO_UBICACION_RECHAZADO) }
        }
    }

    fun onQuitarUbicacion() = _uiState.update { it.copy(ubicacion = null) }

    private fun leerUbicacion() {
        _uiState.update { it.copy(buscandoUbicacion = true) }
        viewModelScope.launch {
            try {
                val ubicacion = servicioUbicacion.obtenerActual()
                _uiState.update { it.copy(buscandoUbicacion = false, ubicacion = ubicacion) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(buscandoUbicacion = false, errorGuardado = mensajeDeError(e)) }
            }
        }
    }

    // ---------------- Guardar ----------------

    /** Valida y luego crea (POST) o actualiza (PUT) en el microservicio. */
    fun guardar() {
        val actual = _uiState.value
        if (actual.guardando || actual.cargando) return

        val usuario = sesion.usuarioActual
        if (usuario == null) {
            _uiState.update { it.copy(errorGuardado = MENSAJE_SESION_EXPIRADA) }
            return
        }
        // Defensa en profundidad: el menú ya oculta "Nueva" a quien no puede crear, y el servidor también lo revisa.
        if (actual.id == null && !usuario.rol.puedeCrearSolicitudes) {
            _uiState.update { it.copy(errorGuardado = MENSAJE_SIN_PERMISO) }
            return
        }

        val errores = validar(actual)
        if (errores.hayErrores) {
            _uiState.update {
                it.conErrores(errores).copy(
                    mostrarErrores = true,
                    intentosFallidos = it.intentosFallidos + 1
                )
            }
            return
        }

        _uiState.update { it.copy(guardando = true) }
        viewModelScope.launch {
            try {
                val id = actual.id
                val datos = DatosSolicitud(
                    titulo = actual.titulo,
                    descripcion = actual.descripcion,
                    categoria = actual.categoria,
                    servicio = actual.servicio,
                    evidenciaUri = actual.evidenciaUri,
                    ubicacion = actual.ubicacion,
                    solicitanteNombre = usuario.nombre
                )
                val esNueva = id == null
                val guardada = if (id == null) repositorio.crear(datos) else repositorio.actualizar(id, datos)

                // Recurso nativo 2: notificación del sistema (si el usuario dio permiso).
                notificador.solicitudGuardada(guardada.codigo, esNueva)
                mensajesUi.enviar(
                    if (esNueva) "Solicitud ${guardada.codigo} registrada"
                    else "Solicitud ${guardada.codigo} actualizada"
                )
                _uiState.update { it.copy(guardando = false, cerrarFormulario = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(guardando = false, errorGuardado = mensajeDeError(e)) }
            }
        }
    }

    /**
     * Aplica un cambio de campo. Si el usuario ya intentó guardar, vuelve a validar al tiro
     * para que el mensaje de error desaparezca apenas el dato sea correcto.
     */
    private fun actualizarCampos(cambio: (SolicitudUiState) -> SolicitudUiState) {
        _uiState.update { actual ->
            val nuevo = cambio(actual)
            if (nuevo.mostrarErrores) nuevo.conErrores(validar(nuevo)) else nuevo
        }
    }

    private fun validar(s: SolicitudUiState): SolicitudValidator.Errores =
        SolicitudValidator.validar(s.titulo, s.descripcion, s.categoria, s.servicio)

    private fun SolicitudUiState.conErrores(errores: SolicitudValidator.Errores): SolicitudUiState = copy(
        tituloError = errores.titulo,
        descripcionError = errores.descripcion,
        categoriaError = errores.categoria,
        servicioError = errores.servicio
    )
}
