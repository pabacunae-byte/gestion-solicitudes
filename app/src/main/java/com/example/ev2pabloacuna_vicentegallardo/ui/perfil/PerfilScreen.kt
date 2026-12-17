package com.example.ev2pabloacuna_vicentegallardo.ui.perfil

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ev2pabloacuna_vicentegallardo.R
import com.example.ev2pabloacuna_vicentegallardo.domain.validation.RegistroValidator
import com.example.ev2pabloacuna_vicentegallardo.ui.components.AparicionAnimada
import com.example.ev2pabloacuna_vicentegallardo.ui.components.CampoTexto
import com.example.ev2pabloacuna_vicentegallardo.ui.components.RolChip
import com.example.ev2pabloacuna_vicentegallardo.ui.components.TituloSeccion

/** "Mi perfil": modificar datos personales y cambiar la clave (los 4 roles). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    viewModel: PerfilViewModel,
    onVolver: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    var clavesVisibles by rememberSaveable { mutableStateOf(false) }
    val transformacion = if (clavesVisibles) VisualTransformation.None else PasswordVisualTransformation()

    LaunchedEffect(state.mensaje) {
        state.mensaje?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMensajeMostrado()
        }
    }

    var ultimoIntentoAvisado by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(state.intentosFallidos) {
        if (state.intentosFallidos > ultimoIntentoAvisado) {
            ultimoIntentoAvisado = state.intentosFallidos
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi perfil") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AparicionAnimada(indice = 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.logo_app),
                        contentDescription = null,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(state.nombreOriginal, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        RolChip(nombreRol = state.rol)
                    }
                }
            }

            // ---- Datos personales ----
            AparicionAnimada(indice = 1) {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        TituloSeccion("Datos personales")
                        CampoTexto(
                            valor = state.nombre,
                            onValorChange = viewModel::onNombreChange,
                            etiqueta = "Nombre completo",
                            icono = Icons.Filled.Badge,
                            mensajeError = state.nombreError,
                            largoMaximo = RegistroValidator.MAX_NOMBRE,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            )
                        )
                        CampoTexto(
                            valor = state.correo,
                            onValorChange = viewModel::onCorreoChange,
                            etiqueta = "Correo",
                            icono = Icons.Filled.Email,
                            mensajeError = state.correoError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done)
                        )
                        BotonAccion(
                            texto = "Guardar cambios",
                            icono = Icons.Filled.Save,
                            enCurso = state.guardandoDatos,
                            habilitado = state.hayCambios,
                            tonal = false
                        ) {
                            focusManager.clearFocus()
                            viewModel.guardarDatos()
                        }
                    }
                }
            }

            // ---- Cambio de clave ----
            AparicionAnimada(indice = 2) {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TituloSeccion("Cambiar clave", modifier = Modifier.weight(1f))
                            IconButton(onClick = { clavesVisibles = !clavesVisibles }) {
                                Icon(
                                    imageVector = if (clavesVisibles) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (clavesVisibles) "Ocultar claves" else "Mostrar claves"
                                )
                            }
                        }
                        CampoTexto(
                            valor = state.claveActual,
                            onValorChange = viewModel::onClaveActualChange,
                            etiqueta = "Clave actual",
                            icono = Icons.Filled.Key,
                            mensajeError = state.claveActualError,
                            visualTransformation = transformacion,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next)
                        )
                        CampoTexto(
                            valor = state.claveNueva,
                            onValorChange = viewModel::onClaveNuevaChange,
                            etiqueta = "Clave nueva",
                            icono = Icons.Filled.Lock,
                            mensajeError = state.claveNuevaError,
                            visualTransformation = transformacion,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next)
                        )
                        CampoTexto(
                            valor = state.confirmacion,
                            onValorChange = viewModel::onConfirmacionChange,
                            etiqueta = "Repetir clave nueva",
                            icono = Icons.Filled.LockReset,
                            mensajeError = state.confirmacionError,
                            visualTransformation = transformacion,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
                        )
                        BotonAccion(
                            texto = "Cambiar clave",
                            icono = Icons.Filled.LockReset,
                            enCurso = state.cambiandoClave,
                            habilitado = true,
                            tonal = true
                        ) {
                            focusManager.clearFocus()
                            viewModel.cambiarClave()
                        }
                    }
                }
            }
        }
    }
}

/** Botón con indicador de carga animado (normal o tonal). */
@Composable
private fun BotonAccion(
    texto: String,
    icono: ImageVector,
    enCurso: Boolean,
    habilitado: Boolean,
    tonal: Boolean,
    onClick: () -> Unit
) {
    val contenido: @Composable () -> Unit = {
        AnimatedContent(targetState = enCurso, label = "botonPerfil") { cargando ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (cargando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                } else {
                    Icon(icono, contentDescription = null)
                }
                Spacer(Modifier.width(8.dp))
                Text(if (cargando) "Guardando…" else texto)
            }
        }
    }
    val modificador = Modifier
        .fillMaxWidth()
        .padding(top = 8.dp)
        .height(48.dp)
    if (tonal) {
        FilledTonalButton(onClick = onClick, enabled = habilitado && !enCurso, modifier = modificador) { contenido() }
    } else {
        Button(onClick = onClick, enabled = habilitado && !enCurso, modifier = modificador) { contenido() }
    }
}
