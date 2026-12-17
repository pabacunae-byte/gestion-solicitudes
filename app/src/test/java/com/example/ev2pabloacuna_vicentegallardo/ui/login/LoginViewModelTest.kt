package com.example.ev2pabloacuna_vicentegallardo.ui.login

import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_ERROR_INESPERADO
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

/**
 * Pruebas del ViewModel de inicio de sesión.
 * El repositorio se mockea con MockK y lanza errores del dominio (ErrorDominio), igual que el real.
 */
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = mockk<UsuarioRepository>()
    private val viewModel = LoginViewModel(repositorio)

    private fun escribirCredenciales(correo: String = "alumno@demo.cl", clave: String = "demo123") {
        viewModel.onUsuarioChange(correo)
        viewModel.onClaveChange(clave)
    }

    @Test
    fun conCamposVaciosMuestraErroresYNoConsultaAlServidor() {
        viewModel.ingresar()

        val estado = viewModel.uiState.value
        assertNotNull(estado.usuarioError)
        assertNotNull(estado.claveError)
        assertEquals(1, estado.intentosFallidos)
        coVerify(exactly = 0) { repositorio.login(any(), any()) }
    }

    @Test
    fun loginCorrectoMarcaElIngresoExitoso() {
        coEvery { repositorio.login("alumno@demo.cl", "demo123") } returns DatosDePrueba.usuario
        escribirCredenciales()

        viewModel.ingresar()

        assertTrue(viewModel.uiState.value.loginExitoso)
        assertFalse(viewModel.uiState.value.cargando)

        viewModel.onLoginConsumido()
        assertFalse(viewModel.uiState.value.loginExitoso)
    }

    @Test
    fun credencialesIncorrectasMuestranMensajeYCuentanElIntento() {
        coEvery { repositorio.login(any(), any()) } throws ErrorDominio.NoAutorizado("Correo o clave incorrectos")
        escribirCredenciales(clave = "otraclave")

        viewModel.ingresar()

        val estado = viewModel.uiState.value
        assertEquals(LoginViewModel.MENSAJE_CREDENCIALES, estado.errorCredenciales)
        assertEquals(1, estado.intentosFallidos)
        assertFalse(estado.loginExitoso)
    }

    @Test
    fun sinConexionAvisaQueElServidorNoResponde() {
        coEvery { repositorio.login(any(), any()) } throws ErrorDominio.SinConexion()
        escribirCredenciales()

        viewModel.ingresar()

        assertEquals(MENSAJE_SIN_CONEXION, viewModel.uiState.value.errorCredenciales)
    }

    @Test
    fun unErrorInesperadoMuestraMensajeGenerico() {
        coEvery { repositorio.login(any(), any()) } throws IllegalStateException("algo raro")  // error no clasificado
        escribirCredenciales()

        viewModel.ingresar()

        assertEquals(MENSAJE_ERROR_INESPERADO, viewModel.uiState.value.errorCredenciales)
    }

    @Test
    fun escribirLimpiaLosErrores() {
        coEvery { repositorio.login(any(), any()) } throws ErrorDominio.NoAutorizado("Correo o clave incorrectos")
        viewModel.ingresar()                         // errores de formato
        escribirCredenciales()

        assertNull(viewModel.uiState.value.usuarioError)
        assertNull(viewModel.uiState.value.claveError)
        assertNull(viewModel.uiState.value.errorCredenciales)
    }

    @Test
    fun alternarVisibilidadDeLaClave() {
        assertFalse(viewModel.uiState.value.claveVisible)
        viewModel.onAlternarVisibilidadClave()
        assertTrue(viewModel.uiState.value.claveVisible)
    }

    @Test
    fun alVolverDeCrearCuentaDejaElCorreoYUnAviso() {
        viewModel.onCuentaCreada("ana@demo.cl")

        assertEquals("ana@demo.cl", viewModel.uiState.value.usuario)
        assertNotNull(viewModel.uiState.value.aviso)
    }

    @Test
    fun noSeEnviaDosVecesMientrasEspera() {
        val pendiente = CompletableDeferred<com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario>()
        coEvery { repositorio.login(any(), any()) } coAnswers { pendiente.await() }
        escribirCredenciales()

        viewModel.ingresar()
        assertTrue(viewModel.uiState.value.cargando)
        viewModel.ingresar()                         // se ignora
        pendiente.complete(DatosDePrueba.usuario)

        coVerify(exactly = 1) { repositorio.login(any(), any()) }
        assertTrue(viewModel.uiState.value.loginExitoso)
    }

    @Test
    fun alVolverDeRecuperarClaveDejaElCorreoYUnAviso() {
        viewModel.onClaveRestablecida("alumno@demo.cl")

        assertEquals("alumno@demo.cl", viewModel.uiState.value.usuario)
        assertEquals(LoginViewModel.MENSAJE_CLAVE_RESTABLECIDA, viewModel.uiState.value.aviso)
    }

    @Test
    fun hayUnaCuentaDePruebaPorCadaRol() {
        assertEquals(
            listOf("Solicitante", "Técnico", "Supervisor", "Administrador"),
            LoginViewModel.cuentasDemo.map { it.rol }
        )
    }

    @Test
    fun usarUnaCuentaDePruebaLlenaElFormularioYLimpiaErrores() {
        viewModel.ingresar()                                   // deja errores en los campos
        val tecnico = LoginViewModel.cuentasDemo[1]

        viewModel.onUsarCuentaDemo(tecnico)

        val estado = viewModel.uiState.value
        assertEquals("tecnico@demo.cl", estado.usuario)
        assertEquals("tecnico123", estado.clave)
        assertNull(estado.usuarioError)
        assertNull(estado.claveError)
    }
}
