package com.example.ev2pabloacuna_vicentegallardo.nativo

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.ev2pabloacuna_vicentegallardo.MainActivity
import com.example.ev2pabloacuna_vicentegallardo.R
import com.example.ev2pabloacuna_vicentegallardo.domain.Notificador
import com.example.ev2pabloacuna_vicentegallardo.domain.PermisoNotificaciones
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Catalogos

/**
 * RECURSO NATIVO 2: NOTIFICACIONES DEL SISTEMA
 *
 * Se usa para: confirmar que una solicitud se guardó y "enviar" el código de recuperación de clave.
 * - Android 13+ (API 33) exige el permiso en tiempo de ejecución POST_NOTIFICATIONS.
 *   Se declara en el Manifest y se pide desde el Menú o desde "Recuperar clave".
 * - Si el usuario lo rechaza, la app sigue funcionando y ofrece abrir los Ajustes.
 * - Antes de notificar SIEMPRE se vuelve a comprobar el permiso (el usuario puede quitarlo en cualquier momento).
 */
object Notificaciones {

    const val CANAL_ID = "solicitudes"

    /** Android 8+ obliga a registrar un canal antes de mostrar notificaciones. */
    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ID,
                "Solicitudes",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos de solicitudes y códigos de recuperación de clave"
            }
            context.getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(canal)
        }
    }

    /** En versiones anteriores a Android 13 el permiso se concede al instalar. */
    fun tienePermiso(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    /** Permiso concedido y notificaciones no bloqueadas por el usuario en Ajustes. */
    fun permitidas(context: Context): Boolean =
        tienePermiso(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Intent a la pantalla de ajustes de notificaciones de esta app. */
    fun intentAjustes(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
        }
}

/** Implementación real de PermisoNotificaciones que usa el MenuViewModel. */
class PermisoNotificacionesAndroid(context: Context) : PermisoNotificaciones {

    private val appContext = context.applicationContext

    override fun estanPermitidas(): Boolean = Notificaciones.permitidas(appContext)
}

/**
 * Implementación real del [Notificador] que usan los ViewModels.
 * Antes de notificar SIEMPRE se vuelve a comprobar el permiso (el usuario puede quitarlo en cualquier momento).
 */
class NotificadorAndroid(context: Context) : Notificador {

    // Se guarda el applicationContext para no retener una Activity (evita fugas de memoria).
    private val appContext = context.applicationContext

    override fun solicitudGuardada(codigo: String, esNueva: Boolean) {
        mostrar(
            id = codigo.hashCode(),
            titulo = if (esNueva) "Solicitud registrada" else "Solicitud actualizada",
            texto = if (esNueva) "Tu solicitud $codigo quedó en estado ${Catalogos.ESTADO_INICIAL}."
            else "Se guardaron los cambios de la solicitud $codigo."
        )
    }

    override fun codigoRecuperacion(codigo: String, minutosVigencia: Int): Boolean =
        mostrar(
            id = ID_RECUPERACION,
            titulo = "Código para recuperar tu clave",
            texto = "Tu código es $codigo. Vence en $minutosVigencia minutos."
        )

    /** Devuelve true si la notificación se mostró. */
    private fun mostrar(id: Int, titulo: String, texto: String): Boolean {
        // Comprobación de permiso en el mismo método que notifica (requisito de seguridad de Android).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                appContext, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return false

        val gestor = NotificationManagerCompat.from(appContext)
        if (!gestor.areNotificationsEnabled()) return false

        // Al tocar la notificación se trae la app al frente (sin reiniciarla).
        val abrirApp = PendingIntent.getActivity(
            appContext,
            0,
            Intent(appContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notificacion = NotificationCompat.Builder(appContext, Notificaciones.CANAL_ID)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)
            .build()

        return try {
            gestor.notify(id, notificacion)
            true
        } catch (e: SecurityException) {
            // El permiso se revocó justo antes de notificar: no se muestra nada y la app sigue normal.
            false
        }
    }

    private companion object {
        const val ID_RECUPERACION = 9001
    }
}
