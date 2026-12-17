package com.example.ev2pabloacuna_vicentegallardo.ui.recuperar

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ev2pabloacuna_vicentegallardo.ui.components.BannerAviso
import com.example.ev2pabloacuna_vicentegallardo.ui.components.BannerError
import com.example.ev2pabloacuna_vicentegallardo.ui.components.CampoTexto

/**
 * "¿Olvidaste tu clave?" en dos pasos (correo → código + clave nueva).
 * El cambio de paso se anima deslizando el contenido.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecuperarClaveScreen(
    viewModel: RecuperarClaveViewModel,
    onClaveRestablecida: (correo: String) -> Unit,
    onVolver: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    // El código llega como notificación: en Android 13+ se pide el permiso antes de enviarlo.
    // Si el usuario lo rechaza igual se envía y el ViewModel muestra el código en pantalla.
    val pedirPermisoYEnviar = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.enviarCodigo() }
    val enviarCodigo = {
        focusManager.clearFocus()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pedirPermisoYEnviar.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.enviarCodigo()
        }
    }

    LaunchedEffect(state.claveRestablecida) {
        if (state.claveRestablecida) {
            viewModel.onRestablecimientoConsumido()
            onClaveRestablecida(state.correo.trim())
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
                title = { Text("Recuperar clave") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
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
            // Animación entre el paso 1 y el paso 2
            AnimatedContent(
                targetState = state.paso,
                transitionSpec = {
                    (slideInHorizontally { ancho -> ancho } + fadeIn()) togetherWith
                        (slideOutHorizontally { ancho -> -ancho } + fadeOut())
                },
                label = "pasoRecuperacion"
            ) { paso ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    when (paso) {
                        PasoRecuperacion.CORREO -> PasoCorreo(state, viewModel, enviarCodigo)
                        PasoRecuperacion.CODIGO -> PasoCodigo(state, viewModel, enviarCodigo) {
                            focusManager.clearFocus()
                            viewModel.restablecer()
                        }
                    }
                }
            }
            BannerError(mensaje = state.errorServidor)
        }
    }
}

@Composable
private fun PasoCorreo(
    state: RecuperarClaveUiState,
    viewModel: RecuperarClaveViewModel,
    enviarCodigo: () -> Unit
) {
    Text(
        text = "Escribe el correo de tu cuenta. Te enviaremos un código de 6 dígitos para crear una clave nueva.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    CampoTexto(
        valor = state.correo,
        onValorChange = viewModel::onCorreoChange,
        etiqueta = "Correo",
        icono = Icons.Filled.Email,
        mensajeError = state.correoError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { enviarCodigo() })
    )
    Spacer(Modifier.height(8.dp))
    BotonCarga(texto = "Enviar código", textoCargando = "Enviando…", cargando = state.cargando, onClick = enviarCodigo)
}

@Composable
private fun PasoCodigo(
    state: RecuperarClaveUiState,
    viewModel: RecuperarClaveViewModel,
    reenviar: () -> Unit,
    restablecer: () -> Unit
) {
    var claveVisible by rememberSaveable { mutableStateOf(false) }
    val transformacion = if (claveVisible) VisualTransformation.None else PasswordVisualTransformation()

    BannerAviso(mensaje = state.aviso)
    Text(
        text = "Cuenta: ${state.correo.trim()}",
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(vertical = 8.dp)
    )
    CampoTexto(
        valor = state.codigo,
        onValorChange = viewModel::onCodigoChange,
        etiqueta = "Código de 6 dígitos",
        icono = Icons.Filled.Pin,
        mensajeError = state.codigoError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next)
    )
    CampoTexto(
        valor = state.clave,
        onValorChange = viewModel::onClaveChange,
        etiqueta = "Clave nueva",
        icono = Icons.Filled.Lock,
        mensajeError = state.claveError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
        visualTransformation = transformacion,
        accionExtra = {
            IconButton(onClick = { claveVisible = !claveVisible }) {
                Icon(
                    imageVector = if (claveVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (claveVisible) "Ocultar clave" else "Mostrar clave"
                )
            }
        }
    )
    CampoTexto(
        valor = state.confirmacion,
        onValorChange = viewModel::onConfirmacionChange,
        etiqueta = "Repetir clave nueva",
        icono = Icons.Filled.LockReset,
        mensajeError = state.confirmacionError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { restablecer() }),
        visualTransformation = transformacion
    )
    Spacer(Modifier.height(8.dp))
    BotonCarga(texto = "Cambiar clave", textoCargando = "Guardando…", cargando = state.cargando, onClick = restablecer)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = viewModel::onCambiarCorreo, enabled = !state.cargando) { Text("Usar otro correo") }
        TextButton(onClick = reenviar, enabled = !state.cargando) { Text("Reenviar código") }
    }
}

@Composable
private fun BotonCarga(texto: String, textoCargando: String, cargando: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !cargando,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        AnimatedContent(targetState = cargando, label = "botonRecuperar") { enCurso ->
            if (enCurso) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(textoCargando)
                }
            } else {
                Text(texto)
            }
        }
    }
}
