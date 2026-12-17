package com.example.ev2pabloacuna_vicentegallardo.domain

/**
 * Contrato para manejar los archivos de las fotos de evidencia.
 * El ViewModel usa esta interfaz (no Android); la implementación real con FileProvider
 * está en el paquete "nativo". En las pruebas se reemplaza por un mock.
 */
interface GestorEvidencias {

    /** Crea un archivo vacío donde la cámara guardará la foto y devuelve su URI (content://...). */
    fun crearDestinoFoto(): String

    /** Borra el archivo si la foto se canceló o no se pudo tomar. */
    fun descartar(uri: String)
}
