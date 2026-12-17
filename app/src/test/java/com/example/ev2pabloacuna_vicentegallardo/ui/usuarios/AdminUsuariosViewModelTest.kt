package com.example.ev2pabloacuna_vicentegallardo.ui.usuarios

import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_CONEXION
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Rol
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import com.example.ev2pabloacuna_vicentegallardo.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** Pruebas de "Gestionar usuarios" (solo administrador). */
class AdminUsuariosViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = mockk<UsuarioRepository>()
    private val sesion = SesionManager().apply { iniciar(DatosDePrueba.admin) }
    private val todos = listOf(DatosDePrueba.usuario, DatosDePrueba.tecnico, DatosDePrueba.admin)

    private fun crearViewModel(): AdminUsuariosViewModel {
        coEvery { repositorio.listarUsuarios() } returns todos
        return AdminUsuariosViewModel(repositorio, sesion)
    }

    @Test
    fun alAbrirCargaLosUsuariosYSabeQuienEsElAdmin() {
        val estado = crearViewModel().uiState.value

        assertEquals(3, estado.usuarios.size)
        assertEquals(4L, estado.idPropio)
        assertFalse(estado.cargando)
    }

    @Test
    fun ofreceLosCuatroRoles() {
        assertEquals(Rol.todos, crearViewModel().roles)
    }

    @Test
    fun siNoCargaSeMuestraElErrorYSePuedeReintentar() {
        coEvery { repositorio.listarUsuarios() } throws ErrorDominio.SinConexion()
        val viewModel = AdminUsuariosViewModel(repositorio, sesion)
        assertEquals(MENSAJE_SIN_CONEXION, viewModel.uiState.value.error)

        coEvery { repositorio.listarUsuarios() } returns todos
        viewModel.cargar()

        assertNull(viewModel.uiState.value.error)
        assertEquals(3, viewModel.uiState.value.usuarios.size)
    }

    @Test
    fun noRecargaMientrasYaEstaCargando() {
        val pendiente = CompletableDeferred<List<com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario>>()
        coEvery { repositorio.listarUsuarios() } coAnswers { pendiente.await() }
        val viewModel = AdminUsuariosViewModel(repositorio, sesion)

        viewModel.cargar()
        pendiente.complete(todos)

        coVerify(exactly = 1) { repositorio.listarUsuarios() }
    }

    @Test
    fun cambiarRolReemplazaAlUsuarioEnLaLista() {
        coEvery { repositorio.cambiarRol(1L, Rol.Supervisor) } returns DatosDePrueba.usuario.copy(rol = Rol.Supervisor)
        val viewModel = crearViewModel()

        viewModel.onCambiarRol(DatosDePrueba.usuario, Rol.Supervisor)

        val estado = viewModel.uiState.value
        assertEquals(Rol.Supervisor, estado.usuarios.first { it.id == 1L }.rol)
        assertEquals("Alumno Demo ahora es Supervisor", estado.mensaje)
        assertNull(estado.procesandoId)

        viewModel.onMensajeMostrado()
        assertNull(viewModel.uiState.value.mensaje)
    }

    @Test
    fun elegirElMismoRolNoLlamaAlServidor() {
        val viewModel = crearViewModel()

        viewModel.onCambiarRol(DatosDePrueba.usuario, Rol.Solicitante)

        coVerify(exactly = 0) { repositorio.cambiarRol(any(), any()) }
    }

    @Test
    fun errorAlCambiarRolSeMuestraYNoCambiaLaLista() {
        coEvery { repositorio.cambiarRol(any(), any()) } throws ErrorDominio.Conflicto("No puedes cambiar tu propio rol")
        val viewModel = crearViewModel()

        viewModel.onCambiarRol(DatosDePrueba.admin, Rol.Tecnico)

        assertEquals("No puedes cambiar tu propio rol", viewModel.uiState.value.mensaje)
        assertEquals(Rol.Administrador, viewModel.uiState.value.usuarios.first { it.id == 4L }.rol)
    }

    @Test
    fun eliminarQuitaAlUsuarioDeLaLista() {
        coEvery { repositorio.eliminarUsuario(2L) } returns Unit
        val viewModel = crearViewModel()

        viewModel.onEliminar(DatosDePrueba.tecnico)

        assertEquals(listOf(1L, 4L), viewModel.uiState.value.usuarios.map { it.id })
        assertEquals("Cuenta de Técnico Demo eliminada", viewModel.uiState.value.mensaje)
    }

    @Test
    fun errorAlEliminarSeMuestra() {
        coEvery { repositorio.eliminarUsuario(any()) } throws ErrorDominio.SinPermiso()
        val viewModel = crearViewModel()

        viewModel.onEliminar(DatosDePrueba.tecnico)

        assertEquals(3, viewModel.uiState.value.usuarios.size)
        assertNull(viewModel.uiState.value.procesandoId)
    }

    @Test
    fun noSeProcesanDosCambiosALaVez() {
        val pendiente = CompletableDeferred<Unit>()
        coEvery { repositorio.eliminarUsuario(any()) } coAnswers { pendiente.await() }
        val viewModel = crearViewModel()

        viewModel.onEliminar(DatosDePrueba.tecnico)
        viewModel.onEliminar(DatosDePrueba.usuario)
        viewModel.onCambiarRol(DatosDePrueba.usuario, Rol.Tecnico)
        pendiente.complete(Unit)

        coVerify(exactly = 1) { repositorio.eliminarUsuario(any()) }
        coVerify(exactly = 0) { repositorio.cambiarRol(any(), any()) }
    }
}
