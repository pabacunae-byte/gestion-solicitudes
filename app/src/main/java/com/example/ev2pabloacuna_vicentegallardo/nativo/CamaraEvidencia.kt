package com.example.ev2pabloacuna_vicentegallardo.nativo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.ev2pabloacuna_vicentegallardo.domain.GestorEvidencias
import java.io.File

/**
 * RECURSO NATIVO 1: CÁMARA
 *
 * Se usa el intent del sistema (ActivityResultContracts.TakePicture), por eso la app NO necesita
 * declarar ni pedir el permiso CAMERA: la foto la toma la app de cámara del teléfono y la escribe
 * en un archivo privado de esta app, compartido de forma temporal y segura con FileProvider
 * (android:exported="false" + grantUriPermissions).
 */

/**
 * Crea un archivo en filesDir/evidencias (persiste al reiniciar la app) y devuelve
 * su Uri por FileProvider, para que la app de cámara pueda escribir la foto ahí.
 */
fun crearUriEvidencia(context: Context): Uri {
    val carpeta = File(context.filesDir, "evidencias").apply { mkdirs() }
    val archivo = File(carpeta, "evidencia_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
}

/** Borra el archivo creado si el usuario canceló la captura (evita dejar archivos vacíos). */
fun descartarEvidencia(context: Context, uriTexto: String) {
    runCatching { context.contentResolver.delete(Uri.parse(uriTexto), null, null) }
}

/**
 * Lee la foto guardada con submuestreo (para no saturar la memoria) y la endereza según la
 * orientación EXIF que deja la cámara. Hace lectura de disco: llamarla fuera del hilo principal.
 */
fun cargarEvidencia(context: Context, uriTexto: String): Bitmap? = runCatching<Bitmap?> {
    val uri = Uri.parse(uriTexto)
    val resolver = context.contentResolver

    val bitmap = resolver.openInputStream(uri)?.use { flujo ->
        BitmapFactory.decodeStream(flujo, null, BitmapFactory.Options().apply { inSampleSize = 4 })
    } ?: return@runCatching null

    val grados = resolver.openInputStream(uri)?.use { flujo ->
        when (ExifInterface(flujo).getAttributeInt(
            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
        )) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    } ?: 0f

    if (grados == 0f) {
        bitmap
    } else {
        val rotacion = Matrix().apply { postRotate(grados) }
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, rotacion, true)
    }
}.getOrNull()

/**
 * Implementación real de GestorEvidencias que usa el SolicitudFormViewModel.
 * Guarda el applicationContext (no una Activity) para no provocar fugas de memoria.
 */
class GestorEvidenciasAndroid(context: Context) : GestorEvidencias {

    private val appContext = context.applicationContext

    override fun crearDestinoFoto(): String = crearUriEvidencia(appContext).toString()

    override fun descartar(uri: String) = descartarEvidencia(appContext, uri)
}
