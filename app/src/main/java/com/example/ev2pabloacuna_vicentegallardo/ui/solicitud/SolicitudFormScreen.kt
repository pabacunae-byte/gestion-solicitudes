package com.example.ev2pabloacuna_vicentegallardo.ui.solicitud

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Catalogos
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Ubicacion
import com.example.ev2pabloacuna_vicentegallardo.domain.validation.SolicitudValidator
import com.example.ev2pabloacuna_vicentegallardo.nativo.ServicioUbicacionAndroid
import com.example.ev2pabloacuna_vicentegallardo.ui.components.CampoDesplegable
import com.example.ev2pabloacuna_vicentegallardo.ui.components.CampoTexto
import com.example.ev2pabloacuna_vicentegallardo.ui.components.EstadoChip
import com.example.ev2pabloacuna_vicentegallardo.ui.components.EvidenciaPreview
import com.example.ev2pabloacuna_vicentegallardo.ui.components.TituloSeccion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolicitudFormScreen(
    viewModel: SolicitudFormViewModel,
    onGuardado: () -> Unit,
    onVolver: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    // ---- Recurso nativo 1: cámara ----
    // El ViewModel prepara el archivo y deja la URI en el estado; la pantalla solo abre la cámara
    // (Android exige lanzar ese intent desde la UI) y le devuelve el resultado al ViewModel.
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { exitoso ->
        viewModel.onResultadoFoto(exitoso)
    }
    LaunchedEffect(state.uriParaCamara) {
        state.uriParaCamara?.let { uri ->
            viewModel.onCamaraAbierta()
            try {
                camara.launch(Uri.parse(uri))
            } catch (e: ActivityNotFoundException) {
                viewModel.onCamaraNoDisponible()
            }
        }
    }

    // Al guardar o eliminar con éxito se vuelve a la lista (allí aparece el Snackbar de confirmación).
    LaunchedEffect(state.cerrarFormulario) {
        if (state.cerrarFormulario) {
            viewModel.onCerrarFormularioConsumido()
            onGuardado()
        }
    }

    // ---- Recurso nativo 3: GPS ----
    // Igual que con la cámara: el ViewModel decide cuándo hace falta el permiso y la pantalla lo pide.
    val pedirPermisoUbicacion = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado -> viewModel.onResultadoPermisoUbicacion(resultado.values.any { it }) }
    LaunchedEffect(state.pedirPermisoUbicacion) {
        if (state.pedirPermisoUbicacion) {
            viewModel.onPermisoUbicacionSolicitado()
            pedirPermisoUbicacion.launch(ServicioUbicacionAndroid.PERMISOS)
        }
    }

    // Intento de guardar con errores: vibración háptica + aviso.
    var ultimoIntentoAvisado by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(state.intentosFallidos) {
        if (state.intentosFallidos > ultimoIntentoAvisado) {
            ultimoIntentoAvisado = state.intentosFallidos
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            snackbarHostState.showSnackbar("Revisa los campos marcados en rojo")
        }
    }

    // Error al guardar en la base de datos
    LaunchedEffect(state.errorGuardado) {
        state.errorGuardado?.let { mensaje ->
            snackbarHostState.showSnackbar(mensaje)
            viewModel.onErrorGuardadoMostrado()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.esEdicion) "Editar solicitud" else "Nueva solicitud") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // safeDrawing incluye el teclado: el formulario se desplaza y no queda tapado.
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AnimatedVisibility(visible = state.cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            AnimatedVisibility(visible = state.esEdicion && state.codigo != null) {
                InfoSolicitud(
                    codigo = state.codigo.orEmpty(),
                    fechaCreacion = state.fechaCreacion,
                    estado = state.estado
                )
            }

            TituloSeccion("Datos de la solicitud")

            CampoTexto(
                valor = state.titulo,
                onValorChange = viewModel::onTituloChange,
                etiqueta = "Título",
                icono = Icons.Filled.Title,
                mensajeError = state.tituloError,
                largoMaximo = SolicitudValidator.MAX_TITULO,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )

            CampoTexto(
                valor = state.descripcion,
                onValorChange = viewModel::onDescripcionChange,
                etiqueta = "Descripción del problema o requerimiento",
                icono = Icons.Filled.Description,
                mensajeError = state.descripcionError,
                singleLine = false,
                minLines = 3,
                largoMaximo = SolicitudValidator.MAX_DESCRIPCION,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )

            CampoDesplegable(
                etiqueta = "Categoría",
                icono = Icons.Filled.Category,
                valor = state.categoria,
                opciones = Catalogos.categorias,
                mensajeError = state.categoriaError,
                onSeleccion = viewModel::onCategoriaChange
            )

            CampoDesplegable(
                etiqueta = "Servicio relacionado",
                icono = Icons.Filled.Language,
                valor = state.servicio,
                opciones = Catalogos.servicios,
                mensajeError = state.servicioError,
                onSeleccion = viewModel::onServicioChange
            )

            Spacer(Modifier.height(8.dp))
            TituloSeccion("Evidencia fotográfica (opcional)")

            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .padding(12.dp)
                        .animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val evidencia = state.evidenciaUri
                    if (evidencia != null) {
                        EvidenciaPreview(evidencia)
                    } else {
                        Text(
                            text = "Adjunta una foto del problema (pantalla con error, equipo, etc.).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = viewModel::onTomarFoto,
                        enabled = state.fotoPendiente == null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (evidencia == null) "Tomar foto de evidencia" else "Reemplazar foto")
                    }
                    if (evidencia != null) {
                        TextButton(
                            onClick = viewModel::onQuitarEvidencia,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Quitar foto")
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            TituloSeccion("Ubicación (opcional)")
            TarjetaUbicacion(
                ubicacion = state.ubicacion,
                buscando = state.buscandoUbicacion,
                onAgregar = viewModel::onAgregarUbicacion,
                onQuitar = viewModel::onQuitarUbicacion
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = viewModel::guardar,
                enabled = !state.guardando && !state.cargando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                // El contenido del botón cambia con animación mientras se guarda
                AnimatedContent(targetState = state.guardando, label = "botonGuardar") { guardando ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (guardando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = LocalContentColor.current
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Guardando…")
                        } else {
                            Icon(Icons.Filled.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.esEdicion) "Guardar cambios" else "Registrar solicitud")
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InfoSolicitud(codigo: String, fechaCreacion: String?, estado: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(codigo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (fechaCreacion != null) {
                    Text("Creada el $fechaCreacion", style = MaterialTheme.typography.bodySmall)
                }
            }
            EstadoChip(estado = estado)
        }
    }
}

/**
 * Tarjeta del GPS: muestra las coordenadas leídas o el botón para leerlas.
 * Mientras se busca la señal se ve un indicador de carga.
 */
@Composable
private fun TarjetaUbicacion(
    ubicacion: Ubicacion?,
    buscando: Boolean,
    onAgregar: () -> Unit,
    onQuitar: () -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (ubicacion != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ubicación agregada", style = MaterialTheme.typography.titleSmall)
                        Text(ubicacion.formatear(), style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = onQuitar) { Text("Quitar") }
                }
            } else {
                Text(
                    text = "Agrega dónde está el problema para que el técnico llegue más rápido.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onAgregar,
                enabled = !buscando,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (buscando) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Buscando señal GPS…")
                } else {
                    Icon(Icons.Filled.MyLocation, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (ubicacion == null) "Agregar mi ubicación" else "Actualizar ubicación")
                }
            }
        }
    }
}
