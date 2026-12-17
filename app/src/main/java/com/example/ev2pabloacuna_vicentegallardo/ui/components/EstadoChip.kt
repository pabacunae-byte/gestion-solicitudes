package com.example.ev2pabloacuna_vicentegallardo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Catalogos
import com.example.ev2pabloacuna_vicentegallardo.ui.theme.VerdeResuelta
import com.example.ev2pabloacuna_vicentegallardo.ui.theme.VerdeResueltaOscuro

/** Color asociado a cada estado de la solicitud. */
@Composable
fun colorEstado(estado: String): Color {
    val esquema = MaterialTheme.colorScheme
    return when (estado) {
        Catalogos.ESTADO_EN_PROCESO -> esquema.tertiary
        Catalogos.ESTADO_RESUELTA -> if (isSystemInDarkTheme()) VerdeResueltaOscuro else VerdeResuelta
        Catalogos.ESTADO_CERRADA -> esquema.outline
        else -> esquema.primary
    }
}

/** Etiqueta del estado; cuando el estado cambia, el color transiciona con animación. */
@Composable
fun EstadoChip(estado: String, modifier: Modifier = Modifier) {
    val color by animateColorAsState(
        targetValue = colorEstado(estado),
        animationSpec = tween(durationMillis = 400),
        label = "colorEstado"
    )
    Surface(
        color = color.copy(alpha = 0.15f),
        contentColor = color,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = estado,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
