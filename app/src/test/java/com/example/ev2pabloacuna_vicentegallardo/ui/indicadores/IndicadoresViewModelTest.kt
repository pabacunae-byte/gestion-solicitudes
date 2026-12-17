package com.example.ev2pabloacuna_vicentegallardo.ui.indicadores

import com.example.ev2pabloacuna_vicentegallardo.data.repository.IndicadoresRepository
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_CONEXION
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Indicador
import com.example.ev2pabloacuna_vicentegallardo.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Pruebas del ViewModel de la API externa (el repositorio se mockea: no se llama a internet). */
class IndicadoresViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = mockk<IndicadoresRepository>()

    private val uf = Indicador("uf", "Unidad de fomento (UF)", "Pesos", 39123.45, "30/11/2026")

    @Test
    fun alAbrirCargaLosIndicadores() {
        coEvery { repositorio.obtener() } returns listOf(uf)

        val viewModel = IndicadoresViewModel(repositorio)

        assertEquals(listOf(uf), viewModel.uiState.value.indicadores)
        assertFalse(viewModel.uiState.value.cargando)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun sinConexionMuestraErrorYReintentarVuelveAConsultar() {
        coEvery { repositorio.obtener() } throws ErrorDominio.SinConexion() andThen listOf(uf)

        val viewModel = IndicadoresViewModel(repositorio)
        assertEquals(MENSAJE_SIN_CONEXION, viewModel.uiState.value.error)

        viewModel.cargar()

        assertEquals(listOf(uf), viewModel.uiState.value.indicadores)
        assertNull(viewModel.uiState.value.error)
        coVerify(exactly = 2) { repositorio.obtener() }
    }

    @Test
    fun siLaApiNoTraeDatosSeAvisa() {
        coEvery { repositorio.obtener() } returns emptyList()

        val viewModel = IndicadoresViewModel(repositorio)

        assertEquals("La API no devolvió indicadores", viewModel.uiState.value.error)
    }

    @Test
    fun noConsultaDosVecesMientrasCarga() {
        val pendiente = CompletableDeferred<List<Indicador>>()
        coEvery { repositorio.obtener() } coAnswers { pendiente.await() }

        val viewModel = IndicadoresViewModel(repositorio)
        assertTrue(viewModel.uiState.value.cargando)
        viewModel.cargar()                          // se ignora
        pendiente.complete(listOf(uf))

        coVerify(exactly = 1) { repositorio.obtener() }
    }
}
