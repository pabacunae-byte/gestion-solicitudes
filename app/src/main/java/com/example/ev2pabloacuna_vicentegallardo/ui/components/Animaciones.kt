package com.example.ev2pabloacuna_vicentegallardo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Hace aparecer su contenido con fade + desplazamiento hacia arriba.
 * Con [indice] se escalonan varios elementos (uno tras otro) para dar sensación de fluidez.
 */
@Composable
fun AparicionAnimada(
    indice: Int = 0,
    content: @Composable () -> Unit
) {
    val estado = remember { MutableTransitionState(false).apply { targetState = true } }
    val retraso = indice * 90

    AnimatedVisibility(
        visibleState = estado,
        enter = fadeIn(animationSpec = tween(durationMillis = 400, delayMillis = retraso)) +
            slideInVertically(animationSpec = tween(durationMillis = 400, delayMillis = retraso)) { altura ->
                altura / 3
            }
    ) {
        content()
    }
}
