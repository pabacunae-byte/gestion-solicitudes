package com.example.ev2pabloacuna_vicentegallardo.ui.solicitud

import com.example.ev2pabloacuna_vicentegallardo.domain.model.Catalogos
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Ubicacion

/** Estado completo del formulario (crear / editar). La View solo lo observa y envía eventos. */
data class SolicitudUiState(
    val id: Long? = null,
    val codigo: String? = null,
    val titulo: String = "",
    val descripcion: String = "",
    val categoria: String = "",
    val servicio: String = "",
    val estado: String = Catalogos.ESTADO_INICIAL,
    val evidenciaUri: String? = null,
    val ubicacion: Ubicacion? = null,
    val fechaCreacion: String? = null,

    val tituloError: String? = null,
    val descripcionError: String? = null,
    val categoriaError: String? = null,
    val servicioError: String? = null,

    /** Tras el primer intento de guardar, los errores se recalculan mientras el usuario escribe. */
    val mostrarErrores: Boolean = false,
    /** Aumenta con cada intento inválido; la pantalla lo usa para vibrar y avisar. */
    val intentosFallidos: Int = 0,

    /**
     * Cámara: cuando el ViewModel prepara el archivo, deja aquí la URI y la pantalla abre la cámara
     * (Android exige lanzar ese intent desde la UI). Luego se vuelve a null.
     */
    val uriParaCamara: String? = null,
    /** Foto en curso (archivo creado, esperando el resultado de la cámara). */
    val fotoPendiente: String? = null,

    /** GPS: el ViewModel pide a la pantalla que solicite el permiso de ubicación. */
    val pedirPermisoUbicacion: Boolean = false,
    val buscandoUbicacion: Boolean = false,

    val cargando: Boolean = false,
    val guardando: Boolean = false,
    /** true cuando se guardó con éxito: la pantalla vuelve atrás. */
    val cerrarFormulario: Boolean = false,
    val errorGuardado: String? = null
) {
    val esEdicion: Boolean get() = id != null
}

/** Estado de la carga de la lista desde el microservicio. */
data class ListaUiState(
    val cargando: Boolean = false,
    val error: String? = null
)
