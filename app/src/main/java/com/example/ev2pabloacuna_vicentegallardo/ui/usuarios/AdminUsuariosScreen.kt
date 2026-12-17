package com.example.ev2pabloacuna_vicentegallardo.ui.usuarios

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Rol
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario
import com.example.ev2pabloacuna_vicentegallardo.ui.components.BannerError
import com.example.ev2pabloacuna_vicentegallardo.ui.components.iconoRol

/** "Gestionar usuarios" (solo ADMINISTRADOR): cambiar el rol de cada cuenta o eliminarla. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminUsuariosScreen(
    viewModel: AdminUsuariosViewModel,
    onVolver: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var porEliminar by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(state.mensaje) {
        state.mensaje?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMensajeMostrado()
        }
    }

    state.usuarios.firstOrNull { it.id == porEliminar }?.let { usuario ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            icon = { Icon(Icons.Filled.PersonRemove, contentDescription = null) },
            title = { Text("¿Eliminar cuenta?") },
            text = { Text("Se eliminará la cuenta de ${usuario.nombre} (${usuario.correo}).") },
            confirmButton = {
                TextButton(onClick = {
                    porEliminar = null
                    viewModel.onEliminar(usuario)
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestionar usuarios") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::cargar, enabled = !state.cargando) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedVisibility(visible = state.cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            AnimatedVisibility(visible = state.error != null) {
                Column(modifier = Modifier.padding(16.dp)) {
                    BannerError(mensaje = state.error)
                    TextButton(onClick = viewModel::cargar, modifier = Modifier.align(Alignment.End)) {
                        Text("Reintentar")
                    }
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.usuarios, key = { it.id }) { usuario ->
                    FilaUsuario(
                        usuario = usuario,
                        roles = viewModel.roles,
                        esPropio = usuario.id == state.idPropio,
                        procesando = state.procesandoId == usuario.id,
                        bloqueado = state.procesandoId != null,
                        onCambiarRol = { rol -> viewModel.onCambiarRol(usuario, rol) },
                        onEliminar = { porEliminar = usuario.id },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaUsuario(
    usuario: Usuario,
    roles: List<Rol>,
    esPropio: Boolean,
    procesando: Boolean,
    bloqueado: Boolean,
    onCambiarRol: (Rol) -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuAbierto by remember { mutableStateOf(false) }

    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(iconoRol(usuario.rol.nombre), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (esPropio) "${usuario.nombre} (tú)" else usuario.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    usuario.correo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Selector de rol: el administrador no puede cambiarse el suyo
                Box {
                    AssistChip(
                        onClick = { menuAbierto = true },
                        enabled = !esPropio && !bloqueado,
                        label = { Text(usuario.rol.nombre) },
                        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = "Cambiar rol") }
                    )
                    DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                        roles.forEach { rol ->
                            DropdownMenuItem(
                                text = { Text(rol.nombre) },
                                leadingIcon = { Icon(iconoRol(rol.nombre), contentDescription = null) },
                                onClick = {
                                    menuAbierto = false
                                    onCambiarRol(rol)
                                }
                            )
                        }
                    }
                }
            }
            if (procesando) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else if (!esPropio) {
                IconButton(onClick = onEliminar, enabled = !bloqueado) {
                    Icon(Icons.Filled.Delete, contentDescription = "Eliminar cuenta")
                }
            }
        }
    }
}
