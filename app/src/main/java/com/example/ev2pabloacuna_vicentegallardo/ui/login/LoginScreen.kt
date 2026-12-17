package com.example.ev2pabloacuna_vicentegallardo.ui.login

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.ev2pabloacuna_vicentegallardo.R
import com.example.ev2pabloacuna_vicentegallardo.ui.components.AparicionAnimada
import com.example.ev2pabloacuna_vicentegallardo.ui.components.BannerAviso
import com.example.ev2pabloacuna_vicentegallardo.ui.components.BannerError
import com.example.ev2pabloacuna_vicentegallardo.ui.components.CampoTexto
import com.example.ev2pabloacuna_vicentegallardo.ui.components.iconoRol

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginExitoso: () -> Unit,
    onCrearCuenta: () -> Unit,
    onOlvideClave: (correo: String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    // Cuando el microservicio acepta las credenciales, se pasa al menú
    LaunchedEffect(state.loginExitoso) {
        if (state.loginExitoso) {
            viewModel.onLoginConsumido()
            onLoginExitoso()
        }
    }
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val sacudida = remember { Animatable(0f) }

    // Retroalimentación ante un intento fallido: vibración háptica + "sacudida" del formulario.
    // Se recuerda el último intento animado para no repetir la animación al girar el teléfono.
    var ultimoIntentoAnimado by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(state.intentosFallidos) {
        if (state.intentosFallidos > ultimoIntentoAnimado) {
            ultimoIntentoAnimado = state.intentosFallidos
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            for (desplazamiento in listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f)) {
                sacudida.animateTo(desplazamiento, animationSpec = tween(durationMillis = 45))
            }
        }
    }

    val intentarIngreso = {
        focusManager.clearFocus()
        viewModel.ingresar()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(24.dp))

        // Cabecera con entrada animada
        AparicionAnimada(indice = 0) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Logo propio de la app (res/drawable/logo_app.xml)
                Image(
                    painter = painterResource(R.drawable.logo_app),
                    contentDescription = "Logo de Gestión de Solicitudes",
                    modifier = Modifier.size(96.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Gestión de solicitudes",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Ingresa para registrar y revisar tus solicitudes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Formulario: se desplaza horizontalmente (sacudida) cuando hay un error
        AparicionAnimada(indice = 1) {
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = sacudida.value }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CampoTexto(
                        valor = state.usuario,
                        onValorChange = viewModel::onUsuarioChange,
                        etiqueta = "Correo",
                        icono = Icons.Filled.Person,
                        mensajeError = state.usuarioError,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        )
                    )
                    CampoTexto(
                        valor = state.clave,
                        onValorChange = viewModel::onClaveChange,
                        etiqueta = "Clave",
                        icono = Icons.Filled.Lock,
                        mensajeError = state.claveError,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { intentarIngreso() }),
                        visualTransformation = if (state.claveVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        accionExtra = {
                            IconButton(onClick = viewModel::onAlternarVisibilidadClave) {
                                Icon(
                                    imageVector = if (state.claveVisible) {
                                        Icons.Filled.VisibilityOff
                                    } else {
                                        Icons.Filled.Visibility
                                    },
                                    contentDescription = if (state.claveVisible) "Ocultar clave" else "Mostrar clave"
                                )
                            }
                        }
                    )

                    BannerAviso(mensaje = state.aviso)
                    BannerError(mensaje = state.errorCredenciales)

                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { intentarIngreso() },
                        enabled = !state.cargando,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        // Mientras se consulta al microservicio se muestra un indicador de carga
                        AnimatedContent(targetState = state.cargando, label = "botonIngresar") { cargando ->
                            if (cargando) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = LocalContentColor.current
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Verificando…")
                                }
                            } else {
                                Text("Ingresar")
                            }
                        }
                    }
                    TextButton(
                        onClick = { onOlvideClave(state.usuario.trim()) },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(Icons.Filled.LockReset, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("¿Olvidaste tu clave?")
                    }
                    TextButton(
                        onClick = onCrearCuenta,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("¿No tienes cuenta? Crear una")
                    }
                }
            }
        }

        // Cuentas de prueba (una por rol): al tocar una se llena el formulario
        AparicionAnimada(indice = 2) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Cuentas de prueba (toca una para usarla)", style = MaterialTheme.typography.labelLarge)
                    }
                    LoginViewModel.cuentasDemo.forEach { cuenta ->
                        CuentaDemoFila(cuenta = cuenta, onClick = { viewModel.onUsarCuentaDemo(cuenta) })
                    }
                }
            }
        }
    }
}

@Composable
private fun CuentaDemoFila(cuenta: CuentaDemo, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(iconoRol(cuenta.rol), contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(cuenta.rol, style = MaterialTheme.typography.labelLarge)
                Text(
                    text = "${cuenta.correo} · ${cuenta.clave}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
