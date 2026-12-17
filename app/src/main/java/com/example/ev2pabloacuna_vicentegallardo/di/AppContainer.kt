package com.example.ev2pabloacuna_vicentegallardo.di

import android.content.Context
import com.example.ev2pabloacuna_vicentegallardo.data.local.AppDatabase
import com.example.ev2pabloacuna_vicentegallardo.data.remote.RetrofitClient
import com.example.ev2pabloacuna_vicentegallardo.data.repository.IndicadoresRepository
import com.example.ev2pabloacuna_vicentegallardo.data.repository.SolicitudRepository
import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.GestorEvidencias
import com.example.ev2pabloacuna_vicentegallardo.domain.Notificador
import com.example.ev2pabloacuna_vicentegallardo.domain.PermisoNotificaciones
import com.example.ev2pabloacuna_vicentegallardo.domain.ServicioUbicacion
import com.example.ev2pabloacuna_vicentegallardo.nativo.GestorEvidenciasAndroid
import com.example.ev2pabloacuna_vicentegallardo.nativo.NotificadorAndroid
import com.example.ev2pabloacuna_vicentegallardo.nativo.PermisoNotificacionesAndroid
import com.example.ev2pabloacuna_vicentegallardo.nativo.ServicioUbicacionAndroid
import com.example.ev2pabloacuna_vicentegallardo.ui.MensajesUi

/**
 * Inyección de dependencias manual: aquí se arma cada pieza UNA sola vez para toda la app
 * (Room → DAO, Retrofit → APIs, Repositories, sesión, recursos del dispositivo).
 * Los ViewModels reciben lo que necesitan por constructor, así no crean sus dependencias
 * y en las pruebas se pueden reemplazar por mocks.
 */
class AppContainer(context: Context) {

    private val baseDatos = AppDatabase.getDatabase(context)

    // ---- Sesión: la comparten todos los ViewModels y el cliente HTTP (encabezados X-Usuario-Id / X-Rol) ----
    val sesion = SesionManager()
    private val retrofit = RetrofitClient(sesion)

    // ---- Capa de datos ----
    val solicitudRepository = SolicitudRepository(retrofit.solicitudApi, baseDatos.solicitudDao())
    val usuarioRepository = UsuarioRepository(retrofit.usuarioApi, sesion)
    val indicadoresRepository = IndicadoresRepository(retrofit.indicadoresApi)

    // ---- Recursos del dispositivo (implementaciones Android de interfaces del dominio) ----
    val notificador: Notificador = NotificadorAndroid(context)
    val permisoNotificaciones: PermisoNotificaciones = PermisoNotificacionesAndroid(context)
    val gestorEvidencias: GestorEvidencias = GestorEvidenciasAndroid(context)
    val servicioUbicacion: ServicioUbicacion = ServicioUbicacionAndroid(context)

    // ---- Mensajes compartidos entre pantallas (Snackbar) ----
    val mensajesUi = MensajesUi()
}
