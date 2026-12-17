package com.example.ev2pabloacuna_vicentegallardo

import android.app.Application
import com.example.ev2pabloacuna_vicentegallardo.di.AppContainer
import com.example.ev2pabloacuna_vicentegallardo.nativo.Notificaciones

/**
 * Clase Application: se crea una sola vez cuando arranca el proceso de la app,
 * antes que cualquier pantalla. Aquí vive el contenedor de dependencias, así no se
 * vuelve a crear al girar el teléfono (la Activity sí se recrea).
 */
class SolicitudesApp : Application() {

    lateinit var contenedor: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = AppContainer(this)
        // Canal de notificaciones (obligatorio desde Android 8 para poder notificar).
        Notificaciones.crearCanal(this)
    }
}
