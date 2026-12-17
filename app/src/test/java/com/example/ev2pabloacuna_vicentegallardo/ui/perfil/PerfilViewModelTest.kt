package com.example.ev2pabloacuna_vicentegallardo.ui.perfil

import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_CONEXION
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import com.example.ev2pabloacuna_vicentegallardo.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Pruebas de "Mi perfil": datos personales y cambio de clave. */
class PerfilViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = mockk<UsuarioRepository>()
    private val sesion = SesionManager().apply { iniciar(DatosDePrueba.usuario) }

    private fun crearViewModel() = PerfilViewModel(repositorio, sesion)

    @Test
    fun cargaLosDatosDeLaSesion() {
        val estado = crearViewModel().uiState.value

        assertEquals("Alumno Demo", estado.nombre)
        assertEquals("alumno@demo.cl", estado.correo)
        assertEquals("Solicitante", estado.rol)
        assertFalse(estado.hayCambios)
    }

    @Test
    fun sinSesionQuedaVacio() {
        sesion.cerrar()

        assertEquals("", crearViewModel().uiState.value.nombre)
    }

    // ---------------- Datos personales ----------------

    @Test
    fun sinCambiosNoSeLlamaAlServidor() {
        val viewModel = crearViewModel()

        viewModel.guardarDatos()

        coVerify(exactly = 0) { repositorio.actualizarPerfil(any(), any()) }
    }

    @Test
    fun cambiarSoloMayusculasDelCorreoNoCuentaComoCambio() {
        val viewModel = crearViewModel()

        viewModel.onCorreoChange("ALUMNO@demo.cl ")

        assertFalse(viewModel.uiState.value.hayCambios)
    }

    @Test
    fun datosInvalidosMuestranErroresPorCampo() {
        val viewModel = crearViewModel()
        viewModel.onNombreChange("A1")
        viewModel.onCorreoChange("malo")

        viewModel.guardarDatos()

        assertNotNull(viewModel.uiState.value.nombreError)
        assertNotNull(viewModel.uiState.value.correoError)
        assertEquals(1, viewModel.uiState.value.intentosFallidos)
        coVerify(exactly = 0) { repositorio.actualizarPerfil(any(), any()) }
    }

    @Test
    fun guardarDatosCorrectoActualizaLoOriginalYAvisa() {
        coEvery { repositorio.actualizarPerfil("Ana Soto", "alumno@demo.cl") } returns DatosDePrueba.usuario.copy(nombre = "Ana Soto")
        val viewModel = crearViewModel()
        viewModel.onNombreChange("Ana Soto")
        assertTrue(viewModel.uiState.value.hayCambios)

        viewModel.guardarDatos()

        val estado = viewModel.uiState.value
        assertEquals("Ana Soto", estado.nombreOriginal)
        assertFalse(estado.hayCambios)
        assertEquals(PerfilViewModel.MENSAJE_PERFIL_ACTUALIZADO, estado.mensaje)

        viewModel.onMensajeMostrado()
        assertNull(viewModel.uiState.value.mensaje)
    }

    @Test
    fun correoDeOtraCuentaSeMarcaEnElCampo() {
        coEvery { repositorio.actualizarPerfil(any(), any()) } throws ErrorDominio.Conflicto("Ese correo ya está registrado")
        val viewModel = crearViewModel()
        viewModel.onCorreoChange("tecnico@demo.cl")

        viewModel.guardarDatos()

        assertEquals(PerfilViewModel.MENSAJE_CORREO_DUPLICADO, viewModel.uiState.value.correoError)
        assertFalse(viewModel.uiState.value.guardandoDatos)
    }

    @Test
    fun errorDeRedAlGuardarVaAlSnackbar() {
        coEvery { repositorio.actualizarPerfil(any(), any()) } throws ErrorDominio.SinConexion()
        val viewModel = crearViewModel()
        viewModel.onNombreChange("Ana Soto")

        viewModel.guardarDatos()

        assertEquals(MENSAJE_SIN_CONEXION, viewModel.uiState.value.mensaje)
    }

    // ---------------- Cambio de clave ----------------

    private fun PerfilViewModel.escribirClaves(actual: String = "demo123", nueva: String = "nueva123", repetir: String = nueva) {
        onClaveActualChange(actual)
        onClaveNuevaChange(nueva)
        onConfirmacionChange(repetir)
    }

    @Test
    fun cambioDeClaveInvalidoNoLlamaAlServidor() {
        val viewModel = crearViewModel()
        viewModel.escribirClaves(actual = "", nueva = "abc", repetir = "xyz")

        viewModel.cambiarClave()

        val estado = viewModel.uiState.value
        assertNotNull(estado.claveActualError)
        assertNotNull(estado.claveNuevaError)
        assertNotNull(estado.confirmacionError)
        coVerify(exactly = 0) { repositorio.cambiarClave(any(), any()) }
    }

    @Test
    fun cambioDeClaveCorrectoLimpiaLosCampos() {
        coEvery { repositorio.cambiarClave("demo123", "nueva123") } returns Unit
        val viewModel = crearViewModel()
        viewModel.escribirClaves()

        viewModel.cambiarClave()

        val estado = viewModel.uiState.value
        assertEquals("", estado.claveActual)
        assertEquals("", estado.claveNueva)
        assertEquals(PerfilViewModel.MENSAJE_CLAVE_ACTUALIZADA, estado.mensaje)
    }

    @Test
    fun claveActualIncorrectaSeMarcaEnEseCampo() {
        coEvery { repositorio.cambiarClave(any(), any()) } throws ErrorDominio.Conflicto("La clave actual no es correcta")
        val viewModel = crearViewModel()
        viewModel.escribirClaves(actual = "otra123")

        viewModel.cambiarClave()

        assertEquals("La clave actual no es correcta", viewModel.uiState.value.claveActualError)
        assertFalse(viewModel.uiState.value.cambiandoClave)
    }

    @Test
    fun errorDeRedAlCambiarClaveVaAlSnackbar() {
        coEvery { repositorio.cambiarClave(any(), any()) } throws ErrorDominio.SinConexion()
        val viewModel = crearViewModel()
        viewModel.escribirClaves()

        viewModel.cambiarClave()

        assertEquals(MENSAJE_SIN_CONEXION, viewModel.uiState.value.mensaje)
    }

    @Test
    fun escribirLimpiaLosErroresDeCadaCampo() {
        val viewModel = crearViewModel()
        viewModel.escribirClaves(actual = "", nueva = "", repetir = "x")
        viewModel.cambiarClave()

        viewModel.escribirClaves()

        assertNull(viewModel.uiState.value.claveActualError)
        assertNull(viewModel.uiState.value.claveNuevaError)
        assertNull(viewModel.uiState.value.confirmacionError)
    }
}
