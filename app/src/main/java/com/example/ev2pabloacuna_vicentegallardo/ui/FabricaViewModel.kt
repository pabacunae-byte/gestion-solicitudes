package com.example.ev2pabloacuna_vicentegallardo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * Crea un ViewModel que recibe parámetros en el constructor (repositorios, sesión...).
 * Android no sabe crearlos solo, por eso se le entrega esta "fábrica".
 *
 * Uso:  viewModel(factory = fabricaDe { LoginViewModel(contenedor.usuarioRepository) })
 */
fun <VM : ViewModel> fabricaDe(crear: () -> VM): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return crear() as T
        }
    }
