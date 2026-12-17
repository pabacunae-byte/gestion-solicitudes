package com.example.ev2pabloacuna_vicentegallardo.ui.detalle

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Solicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario
import com.example.ev2pabloacuna_vicentegallardo.ui.components.EstadoChip
import com.example.ev2pabloacuna_vicentegallardo.ui.components.EvidenciaPreview
import com.example.ev2pabloacuna_vicentegallardo.ui.components.FilaDato
import com.example.ev2pabloacuna_vicentegallardo.ui.components.TituloSeccion
import kotlinx.coroutines.launch

/**
 * Detalle de una solicitud. Lo que se puede hacer depende del ROL (lo resuelve el ViewModel):
 * editar, eliminar, cambiar estado y/o asignar técnico.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetalleSolicitudScreen(
    viewModel: DetalleSolicitudViewModel,
    onEditar: (Long) -> Unit,
    onCerrar: () -> Unit,
    onVolver: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    var confirmarEliminar by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.mensaje) {
        state.mensaje?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMensajeMostrado()
        }
    }
    // Confirmación que deja el formulario al volver de editar
    LaunchedEffect(Unit) {
        viewModel.mensajes.collect { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(state.cerrar) {
        if (state.cerrar) {
            viewModel.onCerrarConsumido()
            onCerrar()
        }
    }

    val solicitud = state.solicitud

    if (confirmarEliminar && solicitud != null) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("¿Eliminar solicitud?") },
            text = { Text("Se eliminará ${solicitud.codigo} del servidor. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEliminar = false
                    viewModel.eliminar()
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") } }
        )
    }

    if (state.mostrarSelectorTecnico) {
        SelectorTecnico(
            cargando = state.cargandoTecnicos,
            tecnicos = state.tecnicos,
            tecnicoActual = solicitud?.tecnicoId,
            onElegir = viewModel::onAsignarTecnico,
            onCerrar = viewModel::onCerrarSelectorTecnico
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(solicitud?.codigo ?: "Solicitud") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (state.puedeEditar && solicitud != null) {
                        IconButton(onClick = { onEditar(solicitud.id) }, enabled = !state.procesando) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar solicitud")
                        }
                    }
                    if (state.puedeEliminar) {
                        IconButton(onClick = { confirmarEliminar = true }, enabled = !state.procesando) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar solicitud")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Crossfade(
            targetState = when {
                state.cargando -> 0
                solicitud == null -> 1
                else -> 2
            },
            modifier = Modifier.padding(padding),
            label = "detalle"
        ) { pantalla ->
            when (pantalla) {
                0 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                1 -> NoDisponible()
                else -> if (solicitud != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnimatedVisibility(visible = state.procesando) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        Cabecera(solicitud)
                        Datos(solicitud, mostrarSolicitante = state.mostrarSolicitante)

                        // ---- Acciones según el rol ----
                        if (state.estadosPermitidos.isNotEmpty()) {
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    TituloSeccion("Cambiar estado")
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        state.estadosPermitidos.forEach { estado ->
                                            AssistChip(
                                                onClick = { viewModel.onCambiarEstado(estado) },
                                                enabled = !state.procesando,
                                                label = { Text(estado) },
                                                leadingIcon = { Icon(Icons.Filled.Update, contentDescription = null) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (state.puedeAsignar) {
                            FilledTonalButton(
                                onClick = viewModel::onAbrirSelectorTecnico,
                                enabled = !state.procesando,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (solicitud.tecnicoId == null) "Asignar técnico" else "Reasignar técnico")
                            }
                        }

                        val ubicacion = solicitud.ubicacion
                        if (ubicacion != null) {
                            TituloSeccion("Ubicación")
                            OutlinedButton(
                                onClick = {
                                    // Abre la app de mapas del teléfono en ese punto
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(ubicacion.uriMapa(solicitud.codigo)))
                                        )
                                    } catch (e: ActivityNotFoundException) {
                                        alcance.launch { snackbarHostState.showSnackbar("No hay una app de mapas instalada") }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Map, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Ver en el mapa (${ubicacion.formatear()})")
                            }
                        }

                        val evidencia = solicitud.evidenciaUri
                        if (evidencia != null) {
                            TituloSeccion("Evidencia fotográfica")
                            EvidenciaPreview(evidencia)
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Cabecera(solicitud: Solicitud) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    solicitud.codigo,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                // El color del estado cambia con animación (animateColorAsState dentro de EstadoChip)
                EstadoChip(estado = solicitud.estado)
            }
            Spacer(Modifier.height(8.dp))
            Text(solicitud.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(solicitud.descripcion, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Datos(solicitud: Solicitud, mostrarSolicitante: Boolean) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .animateContentSize()
        ) {
            FilaDato(Icons.Filled.Category, "Categoría", solicitud.categoria)
            FilaDato(Icons.Filled.Language, "Servicio", solicitud.servicio)
            if (mostrarSolicitante) {
                FilaDato(Icons.Filled.Person, "Solicitante", solicitud.solicitanteNombre ?: "Usuario #${solicitud.usuarioId}")
            }
            FilaDato(Icons.Filled.Build, "Técnico asignado", solicitud.tecnicoNombre ?: "Sin asignar")
            FilaDato(Icons.Filled.Schedule, "Creada", solicitud.fechaCreacion)
            FilaDato(Icons.Filled.Update, "Última actualización", solicitud.fechaActualizacion)
            if (solicitud.ubicacion != null) {
                FilaDato(Icons.Filled.Place, "Coordenadas", solicitud.ubicacion.formatear())
            }
        }
    }
}

@Composable
private fun NoDisponible() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.SearchOff, contentDescription = null, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(16.dp))
        Text("Esta solicitud ya no está disponible", style = MaterialTheme.typography.titleMedium)
    }
}

/** Diálogo con los técnicos que entrega el microservicio de usuarios. */
@Composable
private fun SelectorTecnico(
    cargando: Boolean,
    tecnicos: List<Usuario>,
    tecnicoActual: Long?,
    onElegir: (Usuario) -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        icon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
        title = { Text("Asignar técnico") },
        text = {
            if (cargando) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                LazyColumn {
                    items(tecnicos, key = { it.id }) { tecnico ->
                        ListItem(
                            headlineContent = { Text(tecnico.nombre) },
                            supportingContent = { Text(tecnico.correo) },
                            leadingContent = { Icon(Icons.Filled.Build, contentDescription = null) },
                            trailingContent = if (tecnico.id == tecnicoActual) {
                                { Text("Actual", color = MaterialTheme.colorScheme.primary) }
                            } else {
                                null
                            },
                            // El técnico actual no se puede volver a elegir
                            modifier = Modifier.clickable(enabled = tecnico.id != tecnicoActual) { onElegir(tecnico) }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}
