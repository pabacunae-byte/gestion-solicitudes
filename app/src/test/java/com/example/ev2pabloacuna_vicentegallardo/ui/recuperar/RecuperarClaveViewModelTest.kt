package com.example.ev2pabloacuna_vicentegallardo.ui.recuperar

import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.domain.Notificador
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_CONEXION
import com.example.ev2pabloacuna_vicentegallardo.domain.model.CodigoRecuperacion
import com.example.ev2pabloacuna_vicentegallardo.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Pruebas de "¿Olvidaste tu clave?" (repositorio y notificador mockeados). */
class RecuperarClaveViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = mockk<UsuarioRepository>()
    private val notificador = mockk<Notificador>()

    private fun crearViewModel(correo: String? = "alumno@demo.cl") =
        RecuperarClaveViewModel(repositorio, notificador, correo)

    /** Deja el ViewModel en el paso 2 (código ya enviado). */
    private fun enPasoCodigo(): RecuperarClaveViewModel {
        coEvery { repositorio.solicitarRecuperacion(any()) } returns CodigoRecuperacion("123456", 15)
        every { notificador.codigoRecuperacion(any(), any()) } returns true
        return crearViewModel().apply { enviarCodigo() }
    }

    // ---------------- Paso 1: pedir el código ----------------

    @Test
    fun partePrellenadoConElCorreoDelLogin() {
        assertEquals("alumno@demo.cl", crearViewModel().uiState.value.correo)
        assertEquals("", crearViewModel(null).uiState.value.correo)
    }

    @Test
    fun correoInvalidoNoLlamaAlServidor() {
        val viewModel = crearViewModel("")

        viewModel.enviarCodigo()

        assertNotNull(viewModel.uiState.value.correoError)
        assertEquals(1, viewModel.uiState.value.intentosFallidos)
        coVerify(exactly = 0) { repositorio.solicitarRecuperacion(any()) }
    }

    @Test
    fun alEnviarElCodigoLlegaPorNotificacionYPasaAlPaso2() {
        val viewModel = enPasoCodigo()

        val estado = viewModel.uiState.value
        assertEquals(PasoRecuperacion.CODIGO, estado.paso)
        assertTrue(estado.aviso!!.contains("notificación"))
        verify { notificador.codigoRecuperacion("123456", 15) }
    }

    @Test
    fun sinNotificacionesElCodigoSeMuestraEnPantalla() {
        coEvery { repositorio.solicitarRecuperacion(any()) } returns CodigoRecuperacion("654321", 15)
        every { notificador.codigoRecuperacion(any(), any()) } returns false
        val viewModel = crearViewModel()

        viewModel.enviarCodigo()

        assertTrue(viewModel.uiState.value.aviso!!.contains("654321"))
    }

    @Test
    fun correoSinCuentaSeMarcaEnElCampo() {
        coEvery { repositorio.solicitarRecuperacion(any()) } throws ErrorDominio.NoEncontrado("No existe")
        val viewModel = crearViewModel("nadie@demo.cl")

        viewModel.enviarCodigo()

        assertEquals(RecuperarClaveViewModel.MENSAJE_CUENTA_INEXISTENTE, viewModel.uiState.value.correoError)
        assertEquals(PasoRecuperacion.CORREO, viewModel.uiState.value.paso)
    }

    @Test
    fun sinConexionMuestraElErrorGeneral() {
        coEvery { repositorio.solicitarRecuperacion(any()) } throws ErrorDominio.SinConexion()
        val viewModel = crearViewModel()

        viewModel.enviarCodigo()

        assertEquals(MENSAJE_SIN_CONEXION, viewModel.uiState.value.errorServidor)
        assertFalse(viewModel.uiState.value.cargando)
    }

    @Test
    fun noSePideDosVecesMientrasEspera() {
        val pendiente = CompletableDeferred<CodigoRecuperacion>()
        coEvery { repositorio.solicitarRecuperacion(any()) } coAnswers { pendiente.await() }
        every { notificador.codigoRecuperacion(any(), any()) } returns true
        val viewModel = crearViewModel()

        viewModel.enviarCodigo()
        viewModel.enviarCodigo()
        pendiente.complete(CodigoRecuperacion("123456", 15))

        coVerify(exactly = 1) { repositorio.solicitarRecuperacion(any()) }
    }

    // ---------------- Paso 2: código + clave nueva ----------------

    @Test
    fun elCodigoSoloAceptaSeisDigitos() {
        val viewModel = crearViewModel()

        viewModel.onCodigoChange("12a3-45678")

        assertEquals("123456", viewModel.uiState.value.codigo)
    }

    @Test
    fun restablecerConDatosInvalidosMuestraErroresPorCampo() {
        val viewModel = enPasoCodigo()

        viewModel.restablecer()

        val estado = viewModel.uiState.value
        assertNotNull(estado.codigoError)
        assertNotNull(estado.claveError)
        assertNotNull(estado.confirmacionError)
        coVerify(exactly = 0) { repositorio.restablecerClave(any(), any(), any()) }
    }

    @Test
    fun restablecerCorrectoAvisaParaVolverAlLogin() {
        coEvery { repositorio.restablecerClave("alumno@demo.cl", "123456", "nueva123") } returns Unit
        val viewModel = enPasoCodigo()
        viewModel.onCodigoChange("123456")
        viewModel.onClaveChange("nueva123")
        viewModel.onConfirmacionChange("nueva123")

        viewModel.restablecer()
        assertTrue(viewModel.uiState.value.claveRestablecida)

        viewModel.onRestablecimientoConsumido()
        assertFalse(viewModel.uiState.value.claveRestablecida)
    }

    @Test
    fun codigoVencidoSeMarcaEnElCampoDelCodigo() {
        coEvery { repositorio.restablecerClave(any(), any(), any()) } throws
            ErrorDominio.Conflicto("El código no es válido o ya venció")
        val viewModel = enPasoCodigo()
        viewModel.onCodigoChange("111111")
        viewModel.onClaveChange("nueva123")
        viewModel.onConfirmacionChange("nueva123")

        viewModel.restablecer()

        assertEquals("El código no es válido o ya venció", viewModel.uiState.value.codigoError)
        assertFalse(viewModel.uiState.value.claveRestablecida)
    }

    @Test
    fun errorDeRedAlRestablecerVaAlBanner() {
        coEvery { repositorio.restablecerClave(any(), any(), any()) } throws ErrorDominio.SinConexion()
        val viewModel = enPasoCodigo()
        viewModel.onCodigoChange("123456")
        viewModel.onClaveChange("nueva123")
        viewModel.onConfirmacionChange("nueva123")

        viewModel.restablecer()

        assertEquals(MENSAJE_SIN_CONEXION, viewModel.uiState.value.errorServidor)
    }

    @Test
    fun usarOtroCorreoVuelveAlPaso1ConservandoElCorreo() {
        val viewModel = enPasoCodigo()
        viewModel.onClaveChange("abc")

        viewModel.onCambiarCorreo()

        val estado = viewModel.uiState.value
        assertEquals(PasoRecuperacion.CORREO, estado.paso)
        assertEquals("alumno@demo.cl", estado.correo)
        assertEquals("", estado.clave)
        assertNull(estado.aviso)
    }

    @Test
    fun escribirLimpiaLosErrores() {
        val viewModel = crearViewModel("")
        viewModel.enviarCodigo()

        viewModel.onCorreoChange("a@demo.cl")
        viewModel.onConfirmacionChange("x")

        assertNull(viewModel.uiState.value.correoError)
        assertNull(viewModel.uiState.value.confirmacionError)
    }
}
