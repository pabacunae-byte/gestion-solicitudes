package com.example.ev2pabloacuna_vicentegallardo.ui.solicitud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Catalogos
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Solicitud
import com.example.ev2pabloacuna_vicentegallardo.ui.components.BannerError
import com.example.ev2pabloacuna_vicentegallardo.ui.components.EstadoChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaSolicitudesScreen(
    viewModel: ListaSolicitudesViewModel,
    onNueva: () -> Unit,
    onSeleccionar: (Long) -> Unit,
    onVolver: () -> Unit
) {
    val solicitudes by viewModel.solicitudesFiltradas.collectAsState()
    val filtro by viewModel.filtroEstado.collectAsState()
    val estadoLista by viewModel.estadoLista.collectAsState()
    val configuracion by viewModel.configuracion.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Al abrir la pantalla se trae la lista actualizada desde el microservicio (GET)
    LaunchedEffect(Unit) {
        viewModel.refrescar()
    }

    // Confirmación visual después de guardar o eliminar (mensaje enviado por el ViewModel).
    LaunchedEffect(Unit) {
        viewModel.mensajes.collect { mensaje -> snackbarHostState.showSnackbar(mensaje) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                // "Mis solicitudes" / "Solicitudes asignadas" / "Todas las solicitudes" (según el rol)
                title = { Text(configuracion.titulo) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refrescar, enabled = !estadoLista.cargando) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar desde el servidor")
                    }
                }
            )
        },
        floatingActionButton = {
            // Solo el solicitante puede crear: para los demás roles el botón no existe
            if (configuracion.puedeCrear) {
                ExtendedFloatingActionButton(
                    onClick = onNueva,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Nueva") }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedVisibility(visible = estadoLista.cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Si el servidor no responde, se avisa pero se siguen mostrando los datos guardados localmente
            AnimatedVisibility(visible = estadoLista.error != null) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
                    BannerError(mensaje = estadoLista.error)
                    TextButton(
                        onClick = viewModel::refrescar,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Reintentar")
                    }
                }
            }

            FiltrosEstado(seleccionado = filtro, onSeleccion = viewModel::onFiltroChange)

            // Transición suave entre "lista vacía" y "lista con datos"
            Crossfade(targetState = solicitudes.isEmpty(), label = "listaVacia") { vacia ->
                if (vacia) {
                    EstadoVacio(hayFiltro = filtro != null, puedeCrear = configuracion.puedeCrear)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(solicitudes, key = { it.id }) { s ->
                            // animateItem: las tarjetas se desplazan/aparecen con animación al filtrar o agregar
                            SolicitudCard(
                                solicitud = s,
                                mostrarSolicitante = configuracion.mostrarSolicitante,
                                modifier = Modifier.animateItem(),
                                onClick = { onSeleccionar(s.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FiltrosEstado(seleccionado: String?, onSeleccion: (String?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = seleccionado == null,
            onClick = { onSeleccion(null) },
            label = { Text("Todas") }
        )
        Catalogos.estados.forEach { estado ->
            val activo = seleccionado == estado
            FilterChip(
                selected = activo,
                onClick = { onSeleccion(if (activo) null else estado) },
                label = { Text(estado) },
                leadingIcon = if (activo) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    }
                } else {
                    null
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SolicitudCard(
    solicitud: Solicitud,
    mostrarSolicitante: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ElevatedCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = solicitud.codigo,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                EstadoChip(estado = solicitud.estado)
            }
            Text(
                text = solicitud.titulo,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Category,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${solicitud.categoria} · ${solicitud.servicio}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Quién la pidió (para técnico/supervisor/admin) y quién la atiende
            val personas = listOfNotNull(
                solicitud.solicitanteNombre?.takeIf { mostrarSolicitante }?.let { "Pide: $it" },
                "Técnico: ${solicitud.tecnicoNombre ?: "sin asignar"}"
            ).joinToString(" · ")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = personas,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Actualizada: ${solicitud.fechaActualizacion}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (solicitud.ubicacion != null) {
                    Icon(
                        imageVector = Icons.Filled.Place,
                        contentDescription = "Tiene ubicación",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
                if (solicitud.evidenciaUri != null) {
                    Icon(
                        imageVector = Icons.Filled.PhotoCamera,
                        contentDescription = "Tiene foto de evidencia",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun EstadoVacio(hayFiltro: Boolean, puedeCrear: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.Inbox,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (hayFiltro) "No hay solicitudes con este estado" else "Aún no hay solicitudes",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = when {
                hayFiltro -> "Prueba con otro filtro."
                puedeCrear -> "Usa el botón \"Nueva\" para crear la primera."
                else -> "Cuando haya solicitudes para ti, aparecerán aquí."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
