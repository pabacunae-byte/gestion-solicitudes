package com.example.ev2pabloacuna_vicentegallardo.ui.menu

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.ev2pabloacuna_vicentegallardo.R
import com.example.ev2pabloacuna_vicentegallardo.nativo.Notificaciones
import com.example.ev2pabloacuna_vicentegallardo.ui.components.AparicionAnimada
import com.example.ev2pabloacuna_vicentegallardo.ui.components.RolChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    viewModel: MenuViewModel,
    onSolicitudes: () -> Unit,
    onNuevaSolicitud: () -> Unit,
    onIndicadores: () -> Unit,
    onPerfil: () -> Unit,
    onUsuarios: () -> Unit,
    onSesionCerrada: () -> Unit
) {
    // Todo lo que se muestra sale del ViewModel; la pantalla no toca sesión ni repositorios.
    // Las opciones visibles dependen del ROL (lo decide el ViewModel con el objeto Rol).
    val state by viewModel.uiState.collectAsState()
    val nombreUsuario = state.nombreUsuario
    val totalSolicitudes = state.totalSolicitudes
    val onCerrarSesion: () -> Unit = { viewModel.cerrarSesion() }

    // El ViewModel avisa cuando terminó de cerrar la sesión (borró la caché local) → volver al login
    LaunchedEffect(state.sesionCerrada) {
        if (state.sesionCerrada) {
            viewModel.onSesionCerradaConsumida()
            onSesionCerrada()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Menú principal") },
                actions = {
                    IconButton(onClick = onCerrarSesion) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Cerrar sesión"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.logo_app),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (nombreUsuario.isBlank()) "¡Hola!" else "¡Hola, $nombreUsuario!",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (state.nombreRol.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        RolChip(nombreRol = state.nombreRol)
                    }
                }
            }
            Text(
                text = "¿Qué necesitas hacer hoy?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Las tarjetas aparecen una tras otra (animación escalonada)
            AparicionAnimada(indice = 0) {
                OpcionMenu(
                    icono = Icons.Filled.Inbox,
                    titulo = state.tituloSolicitudes,
                    descripcion = when (totalSolicitudes) {
                        0 -> "No hay solicitudes por ahora"
                        1 -> "1 solicitud"
                        else -> "$totalSolicitudes solicitudes"
                    },
                    onClick = onSolicitudes
                )
            }
            // Solo el SOLICITANTE crea solicitudes
            if (state.puedeCrearSolicitudes) {
                AparicionAnimada(indice = 1) {
                    OpcionMenu(
                        icono = Icons.Filled.AddCircle,
                        titulo = "Nueva solicitud",
                        descripcion = "Registra un requerimiento con foto y ubicación",
                        onClick = onNuevaSolicitud
                    )
                }
            }
            // Solo el ADMINISTRADOR gestiona cuentas y roles
            if (state.puedeGestionarUsuarios) {
                AparicionAnimada(indice = 1) {
                    OpcionMenu(
                        icono = Icons.Filled.ManageAccounts,
                        titulo = "Gestionar usuarios",
                        descripcion = "Cambia roles y elimina cuentas",
                        onClick = onUsuarios
                    )
                }
            }
            // API externa (mindicador.cl)
            AparicionAnimada(indice = 2) {
                OpcionMenu(
                    icono = Icons.AutoMirrored.Filled.TrendingUp,
                    titulo = "Indicadores del día",
                    descripcion = "UF, dólar, euro y UTM para cotizar servicios",
                    onClick = onIndicadores
                )
            }
            AparicionAnimada(indice = 3) {
                OpcionMenu(
                    icono = Icons.Filled.AccountCircle,
                    titulo = "Mi perfil",
                    descripcion = "Modifica tus datos o cambia tu clave",
                    onClick = onPerfil
                )
            }
            AparicionAnimada(indice = 4) {
                TarjetaNotificaciones(
                    avisosActivos = state.avisosActivos,
                    permisoRechazado = state.permisoRechazado,
                    onResultadoPermiso = viewModel::onResultadoPermiso,
                    onVueltaDeAjustes = viewModel::onVueltaDeAjustes
                )
            }
            AparicionAnimada(indice = 5) {
                OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth()) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Cerrar sesión")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpcionMenu(
    icono: ImageVector,
    titulo: String,
    descripcion: String,
    onClick: () -> Unit
) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null
            )
        }
    }
}

/**
 * Tarjeta del RECURSO NATIVO 2 (notificaciones).
 * El estado (activos / rechazado) lo decide el MenuViewModel. La pantalla solo lanza el pedido
 * de permiso y la pantalla de Ajustes, porque Android exige hacerlo desde la UI, y le avisa
 * el resultado al ViewModel.
 */
@Composable
private fun TarjetaNotificaciones(
    avisosActivos: Boolean,
    permisoRechazado: Boolean,
    onResultadoPermiso: (Boolean) -> Unit,
    onVueltaDeAjustes: () -> Unit
) {
    val context = LocalContext.current
    val permitidas = avisosActivos
    val rechazado = permisoRechazado

    val pedirPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido -> onResultadoPermiso(concedido) }

    // Al volver de Ajustes el ViewModel revisa de nuevo si el usuario activó las notificaciones.
    val abrirAjustes = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { onVueltaDeAjustes() }

    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (permitidas) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                    contentDescription = null,
                    tint = if (permitidas) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Avisos de solicitudes", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (permitidas) {
                            "Activados: te avisaremos al guardar una solicitud"
                        } else {
                            "Desactivados"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!permitidas) {
                if (rechazado) {
                    Text(
                        text = "Rechazaste el permiso. Puedes activarlo manualmente en los ajustes de la app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = { abrirAjustes.launch(Notificaciones.intentAjustes(context)) }) {
                        Text("Abrir ajustes")
                    }
                } else {
                    Button(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            // Antes de Android 13 no existe el permiso: solo pueden estar bloqueadas en Ajustes.
                            abrirAjustes.launch(Notificaciones.intentAjustes(context))
                        }
                    }) {
                        Text("Activar avisos")
                    }
                }
            }
        }
    }
}
