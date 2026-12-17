package com.example.ev2pabloacuna_vicentegallardo.nativo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.ev2pabloacuna_vicentegallardo.domain.ServicioUbicacion
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Ubicacion
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * RECURSO NATIVO 3: UBICACIÓN GPS
 *
 * - Permisos ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION: se declaran en el Manifest y se
 *   piden en tiempo de ejecución desde el formulario, solo cuando el usuario toca "Agregar ubicación".
 * - Se usa FusedLocationProviderClient (Google Play Services): combina GPS, Wi-Fi y red para
 *   obtener la posición actual gastando poca batería.
 * - Antes de leer se vuelve a comprobar el permiso y que la ubicación del teléfono esté encendida.
 *
 * En el emulador: botón "⋮" (Extended controls) → Location → elegir un punto → "Set location".
 */
class ServicioUbicacionAndroid(context: Context) : ServicioUbicacion {

    companion object {
        const val MENSAJE_SIN_PERMISO = "Sin permiso de ubicación"
        const val MENSAJE_GPS_APAGADO = "Activa la ubicación (GPS) del teléfono e intenta de nuevo"
        const val MENSAJE_SIN_SENAL = "No se pudo obtener tu ubicación. Intenta de nuevo."

        val PERMISOS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

    private val appContext = context.applicationContext
    private val cliente = LocationServices.getFusedLocationProviderClient(appContext)

    /** Basta con la ubicación aproximada (el usuario puede elegir "aproximada" en Android 12+). */
    override fun tienePermiso(): Boolean = PERMISOS.any { permiso ->
        ContextCompat.checkSelfPermission(appContext, permiso) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission") // el permiso se comprueba en la primera línea
    override suspend fun obtenerActual(): Ubicacion {
        if (!tienePermiso()) throw ErrorDominio.UbicacionNoDisponible(MENSAJE_SIN_PERMISO)

        val gestor = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (gestor != null && !LocationManagerCompat.isLocationEnabled(gestor)) {
            throw ErrorDominio.UbicacionNoDisponible(MENSAJE_GPS_APAGADO)
        }

        val cancelacion = CancellationTokenSource()
        val posicion: Location? = suspendCancellableCoroutine { continuacion ->
            cliente.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancelacion.token)
                .addOnSuccessListener { ubicacion -> continuacion.resume(ubicacion) }
                .addOnFailureListener { continuacion.resume(null) }
            // Si el usuario sale de la pantalla, se cancela la lectura del GPS.
            continuacion.invokeOnCancellation { cancelacion.cancel() }
        }

        return posicion?.let { Ubicacion(it.latitude, it.longitude) }
            ?: throw ErrorDominio.UbicacionNoDisponible(MENSAJE_SIN_SENAL)
    }
}
