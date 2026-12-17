package com.example.ev2pabloacuna_vicentegallardo.ui.registro

import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_CONEXION
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import com.example.ev2pabloacuna_vicentegallardo.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Pruebas del ViewModel de creación de cuenta (repositorio mockeado con MockK). */
class RegistroViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = mockk<UsuarioRepository>()
    private val viewModel = RegistroViewModel(repositorio)

    private fun llenar(confirmacion: String = "clave123") {
        viewModel.onNombreChange("Ana Pérez")
        viewModel.onCorreoChange("ana@demo.cl")
        viewModel.onClaveChange("clave123")
        viewModel.onConfirmacionChange(confirmacion)
    }

    @Test
    fun conCamposVaciosMuestraTodosLosErrores() {
        viewModel.registrar()

        val estado = viewModel.uiState.value
        assertNotNull(estado.nombreError)
        assertNotNull(estado.correoError)
        assertNotNull(estado.claveError)
        assertNotNull(estado.confirmacionError)
        assertEquals(1, estado.intentosFallidos)
        coVerify(exactly = 0) { repositorio.registrar(any(), any(), any()) }
    }

    @Test
    fun clavesDistintasNoSeEnvian() {
        llenar(confirmacion = "otraClave")

        viewModel.registrar()

        assertEquals("Las claves no coinciden", viewModel.uiState.value.confirmacionError)
        coVerify(exactly = 0) { repositorio.registrar(any(), any(), any()) }
    }

    @Test
    fun registroCorrectoDevuelveElCorreoCreado() {
        coEvery { repositorio.registrar("Ana Pérez", "ana@demo.cl", "clave123") } returns
            DatosDePrueba.usuario.copy(id = 9L, correo = "ana@demo.cl")
        llenar()

        viewModel.registrar()

        assertEquals("ana@demo.cl", viewModel.uiState.value.correoRegistrado)
        assertFalse(viewModel.uiState.value.cargando)

        viewModel.onRegistroConsumido()
        assertNull(viewModel.uiState.value.correoRegistrado)
    }

    @Test
    fun correoYaRegistradoMuestraMensajeClaro() {
        coEvery { repositorio.registrar(any(), any(), any()) } throws ErrorDominio.Conflicto("Ese correo ya está registrado")
        llenar()

        viewModel.registrar()

        assertEquals(RegistroViewModel.MENSAJE_CORREO_DUPLICADO, viewModel.uiState.value.errorServidor)
        assertEquals(1, viewModel.uiState.value.intentosFallidos)
    }

    @Test
    fun sinConexionAvisaDelProblema() {
        coEvery { repositorio.registrar(any(), any(), any()) } throws ErrorDominio.SinConexion()
        llenar()

        viewModel.registrar()

        assertEquals(MENSAJE_SIN_CONEXION, viewModel.uiState.value.errorServidor)
    }

    @Test
    fun escribirLimpiaElErrorDeCadaCampo() {
        viewModel.registrar()
        llenar()

        val estado = viewModel.uiState.value
        assertNull(estado.nombreError)
        assertNull(estado.correoError)
        assertNull(estado.claveError)
        assertNull(estado.confirmacionError)
    }

    @Test
    fun noSeEnviaDosVecesMientrasEspera() {
        val pendiente = CompletableDeferred<com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario>()
        coEvery { repositorio.registrar(any(), any(), any()) } coAnswers { pendiente.await() }
        llenar()

        viewModel.registrar()
        assertTrue(viewModel.uiState.value.cargando)
        viewModel.registrar()
        pendiente.complete(DatosDePrueba.usuario)

        coVerify(exactly = 1) { repositorio.registrar(any(), any(), any()) }
    }
}
