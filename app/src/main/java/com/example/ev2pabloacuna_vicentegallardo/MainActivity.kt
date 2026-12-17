package com.example.ev2pabloacuna_vicentegallardo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ev2pabloacuna_vicentegallardo.ui.navigation.AppNavigation
import com.example.ev2pabloacuna_vicentegallardo.ui.theme.Ev2PabloAcunaVicenteGallardoTheme

/**
 * Única Activity de la app: solo aplica el tema y carga la navegación.
 * Las dependencias vienen del AppContainer creado en SolicitudesApp, y cada pantalla
 * crea su propio ViewModel en AppNavigation.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val contenedor = (application as SolicitudesApp).contenedor
        enableEdgeToEdge()
        setContent {
            Ev2PabloAcunaVicenteGallardoTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppNavigation(contenedor = contenedor)
                }
            }
        }
    }
}
