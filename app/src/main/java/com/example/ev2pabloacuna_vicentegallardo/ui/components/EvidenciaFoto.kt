package com.example.ev2pabloacuna_vicentegallardo.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ev2pabloacuna_vicentegallardo.nativo.cargarEvidencia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Estado de la carga de la foto guardada. */
private sealed interface CargaFoto {
    data object Cargando : CargaFoto
    data object Error : CargaFoto
    data class Lista(val imagen: ImageBitmap) : CargaFoto
}

/**
 * Muestra la foto de evidencia guardada en el teléfono; aparece con un fundido al terminar de cargar.
 * Decodificar la imagen para dibujarla es trabajo de presentación (igual que haría una librería
 * como Coil), por eso vive en la View; la RUTA de la foto la decide y guarda el ViewModel.
 * Si la solicitud se creó en otro teléfono, la foto no existe aquí y se muestra un aviso.
 */
@Composable
fun EvidenciaPreview(uriTexto: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val carga by produceState<CargaFoto>(initialValue = CargaFoto.Cargando, uriTexto) {
        val bitmap = withContext(Dispatchers.IO) { cargarEvidencia(context, uriTexto) }
        value = if (bitmap != null) CargaFoto.Lista(bitmap.asImageBitmap()) else CargaFoto.Error
    }

    Crossfade(targetState = carga, modifier = modifier, label = "evidencia") { estado ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            when (estado) {
                CargaFoto.Cargando -> CircularProgressIndicator()
                CargaFoto.Error -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.BrokenImage, contentDescription = null)
                    Text(
                        "La foto no está disponible en este teléfono",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                is CargaFoto.Lista -> Image(
                    bitmap = estado.imagen,
                    contentDescription = "Foto de evidencia",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
