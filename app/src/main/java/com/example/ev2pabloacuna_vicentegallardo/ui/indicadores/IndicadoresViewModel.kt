package com.example.ev2pabloacuna_vicentegallardo.ui.indicadores

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ev2pabloacuna_vicentegallardo.data.repository.IndicadoresRepository
import com.example.ev2pabloacuna_vicentegallardo.domain.error.mensajeDeError
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Indicador
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class IndicadoresUiState(
    val cargando: Boolean = false,
    val indicadores: List<Indicador> = emptyList(),
    val error: String? = null
)

/** Consulta la API externa mindicador.cl apenas se abre la pantalla. */
class IndicadoresViewModel(private val repositorio: IndicadoresRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(IndicadoresUiState())
    val uiState: StateFlow<IndicadoresUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        if (_uiState.value.cargando) return
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                val lista = repositorio.obtener()
                _uiState.update {
                    it.copy(
                        cargando = false,
                        indicadores = lista,
                        error = if (lista.isEmpty()) "La API no devolvió indicadores" else null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, error = mensajeDeError(e)) }
            }
        }
    }
}
