package com.example.ev2pabloacuna_vicentegallardo.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

/*
 * Componentes de formulario reutilizables. Todos siguen el mismo patrón visual:
 *  - ícono a la izquierda que identifica el campo,
 *  - ícono de error (rojo) a la derecha cuando el campo no es válido,
 *  - mensaje de error bajo el campo que aparece/desaparece con animación.
 * Los mensajes vienen desde la lógica (validators + ViewModel); aquí solo se muestran.
 */

/** Mensaje de error que entra y sale con animación (fade + cambio de tamaño). */
@Composable
fun MensajeErrorAnimado(mensaje: String?, modifier: Modifier = Modifier) {
    AnimatedContent(targetState = mensaje, modifier = modifier, label = "mensajeError") { texto ->
        if (texto != null) Text(texto)
    }
}

@Composable
private fun IconoError() {
    Icon(
        imageVector = Icons.Filled.Error,
        contentDescription = "Campo con error",
        tint = MaterialTheme.colorScheme.error
    )
}

/** Campo de texto con ícono, retroalimentación de error y contador opcional de caracteres. */
@Composable
fun CampoTexto(
    valor: String,
    onValorChange: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    mensajeError: String?,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    largoMaximo: Int? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    accionExtra: (@Composable () -> Unit)? = null
) {
    val hayError = mensajeError != null

    OutlinedTextField(
        value = valor,
        onValueChange = onValorChange,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(imageVector = icono, contentDescription = null) },
        trailingIcon = if (hayError || accionExtra != null) {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hayError) IconoError()
                    accionExtra?.invoke()
                }
            }
        } else {
            null
        },
        isError = hayError,
        supportingText = {
            Row(modifier = Modifier.fillMaxWidth()) {
                MensajeErrorAnimado(mensaje = mensajeError, modifier = Modifier.weight(1f))
                if (largoMaximo != null) {
                    Text("${valor.length}/$largoMaximo")
                }
            }
        },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        modifier = modifier.fillMaxWidth()
    )
}

/** Lista desplegable de Material 3 con el mismo patrón visual que [CampoTexto]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoDesplegable(
    etiqueta: String,
    icono: ImageVector,
    valor: String,
    opciones: List<String>,
    mensajeError: String?,
    onSeleccion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandido by remember { mutableStateOf(false) }
    val hayError = mensajeError != null

    ExposedDropdownMenuBox(
        expanded = expandido,
        onExpandedChange = { expandido = it },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            leadingIcon = { Icon(imageVector = icono, contentDescription = null) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hayError) IconoError()
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido)
                }
            },
            isError = hayError,
            supportingText = { MensajeErrorAnimado(mensaje = mensajeError) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion) },
                    onClick = {
                        onSeleccion(opcion)
                        expandido = false
                    }
                )
            }
        }
    }
}

/** Banner de error general (por ejemplo, credenciales incorrectas) con entrada y salida animadas. */
@Composable
fun BannerError(mensaje: String?, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = mensaje,
        modifier = modifier.fillMaxWidth(),
        label = "bannerError"
    ) { texto ->
        if (texto != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Error, contentDescription = null)
                    Text(texto, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Banner informativo (por ejemplo "Cuenta creada") con entrada y salida animadas. */
@Composable
fun BannerAviso(mensaje: String?, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = mensaje,
        modifier = modifier.fillMaxWidth(),
        label = "bannerAviso"
    ) { texto ->
        if (texto != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Info, contentDescription = null)
                    Text(texto, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
