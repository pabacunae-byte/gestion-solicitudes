package com.example.ev2pabloacuna_vicentegallardo.domain

import com.example.ev2pabloacuna_vicentegallardo.domain.model.Ubicacion

/**
 * Contrato para leer la ubicación GPS (recurso nativo 3).
 * Lo usa el SolicitudFormViewModel; la implementación real (FusedLocationProvider) está en "nativo".
 * Pedir el permiso lo hace la pantalla, porque Android exige lanzarlo desde la UI.
 */
interface ServicioUbicacion {

    fun tienePermiso(): Boolean

    /**
     * Lee la ubicación actual.
     * @throws com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio.UbicacionNoDisponible
     */
    suspend fun obtenerActual(): Ubicacion
}
