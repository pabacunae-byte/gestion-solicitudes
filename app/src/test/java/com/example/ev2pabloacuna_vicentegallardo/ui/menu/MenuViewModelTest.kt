package com.example.ev2pabloacuna_vicentegallardo.ui.menu

import com.example.ev2pabloacuna_vicentegallardo.data.repository.SolicitudRepository
import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.PermisoNotificaciones
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import com.example.ev2pabloacuna_vicentegallardo.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Pruebas del ViewModel del menú: opciones según el rol, contador, permisos y cierre de sesión. */
class MenuViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val solicitudRepository = mockk<SolicitudRepository>(relaxUnitFun = true)
    private val usuarioRepository = mockk<UsuarioRepository>(relaxUnitFun = true)
    private val permiso = mockk<PermisoNotificaciones>()
    private val sesion = SesionManager()

    private fun crearViewModel(avisosPermitidos: Boolean = false): MenuViewModel {
        every { permiso.estanPermitidas() } returns avisosPermitidos
        every { solicitudRepository.observar(any()) } returns flowOf(
            listOf(DatosDePrueba.solicitud(id = 5L), DatosDePrueba.solicitud(id = 6L))
        )
        return MenuViewModel(sesion, solicitudRepository, usuarioRepository, permiso)
    }

    // ---------------- Opciones según el rol ----------------

    @Test
    fun elSolicitanteVeSusSolicitudesYPuedeCrear() {
        sesion.iniciar(DatosDePrueba.usuario)

        val estado = crearViewModel().uiState.value

        assertEquals("Alumno Demo", estado.nombreUsuario)
        assertEquals("Solicitante", estado.nombreRol)
        assertEquals("Mis solicitudes", estado.tituloSolicitudes)
        assertEquals(2, estado.totalSolicitudes)
        assertTrue(estado.puedeCrearSolicitudes)
        assertFalse(estado.puedeGestionarUsuarios)
    }

    @Test
    fun elTecnicoVeLasAsignadasYNoPuedeCrear() {
        sesion.iniciar(DatosDePrueba.tecnico)

        val estado = crearViewModel().uiState.value

        assertEquals("Solicitudes asignadas", estado.tituloSolicitudes)
        assertFalse(estado.puedeCrearSolicitudes)
        assertFalse(estado.puedeGestionarUsuarios)
    }

    @Test
    fun soloElAdministradorVeGestionarUsuarios() {
        sesion.iniciar(DatosDePrueba.admin)

        val estado = crearViewModel().uiState.value

        assertEquals("Todas las solicitudes", estado.tituloSolicitudes)
        assertTrue(estado.puedeGestionarUsuarios)
        assertFalse(estado.puedeCrearSolicitudes)
    }

    @Test
    fun sinSesionNoHayNombreNiSolicitudes() {
        val estado = crearViewModel().uiState.value

        assertEquals("", estado.nombreUsuario)
        assertEquals("Solicitudes", estado.tituloSolicitudes)
        assertEquals(0, estado.totalSolicitudes)
    }

    // ---------------- Contador ----------------

    @Test
    fun alEntrarTraeLasSolicitudesDelServidor() {
        sesion.iniciar(DatosDePrueba.usuario)

        crearViewModel()

        coVerify { solicitudRepository.refrescar() }
    }

    @Test
    fun sinConexionElMenuIgualFunciona() {
        sesion.iniciar(DatosDePrueba.usuario)
        coEvery { solicitudRepository.refrescar() } throws ErrorDominio.SinConexion()

        val estado = crearViewModel().uiState.value

        assertEquals(2, estado.totalSolicitudes)     // queda lo que había en la caché
    }

    // ---------------- Cerrar sesión ----------------

    @Test
    fun cerrarSesionBorraLaCacheYLuegoCierraLaSesion() {
        sesion.iniciar(DatosDePrueba.usuario)
        val viewModel = crearViewModel()

        viewModel.cerrarSesion()

        coVerifyOrder {
            solicitudRepository.limpiarCache()
            usuarioRepository.cerrarSesion()
        }
        assertTrue(viewModel.uiState.value.sesionCerrada)

        viewModel.onSesionCerradaConsumida()
        assertFalse(viewModel.uiState.value.sesionCerrada)
    }

    @Test
    fun siFallaLaLimpiezaLaSesionSeCierraIgual() {
        coEvery { solicitudRepository.limpiarCache() } throws IllegalStateException("disco lleno")
        val viewModel = crearViewModel()

        viewModel.cerrarSesion()

        verify { usuarioRepository.cerrarSesion() }
        assertTrue(viewModel.uiState.value.sesionCerrada)
    }

    @Test
    fun cerrarSesionDosVecesNoRepiteElProceso() {
        val viewModel = crearViewModel()

        viewModel.cerrarSesion()
        viewModel.cerrarSesion()

        coVerify(exactly = 1) { solicitudRepository.limpiarCache() }
    }

    // ---------------- Permiso de notificaciones ----------------

    @Test
    fun estadoInicialDeLosAvisosSaleDelPermiso() {
        assertTrue(crearViewModel(avisosPermitidos = true).uiState.value.avisosActivos)
        assertFalse(crearViewModel(avisosPermitidos = false).uiState.value.avisosActivos)
    }

    @Test
    fun siElUsuarioRechazaElPermisoSeOfreceIrAAjustes() {
        val viewModel = crearViewModel()

        viewModel.onResultadoPermiso(concedido = false)

        assertFalse(viewModel.uiState.value.avisosActivos)
        assertTrue(viewModel.uiState.value.permisoRechazado)
    }

    @Test
    fun siElUsuarioAceptaElPermisoLosAvisosQuedanActivos() {
        val viewModel = crearViewModel()
        every { permiso.estanPermitidas() } returns true

        viewModel.onResultadoPermiso(concedido = true)

        assertTrue(viewModel.uiState.value.avisosActivos)
        assertFalse(viewModel.uiState.value.permisoRechazado)
    }

    @Test
    fun alVolverDeAjustesConLosAvisosActivadosSeQuitaElRechazo() {
        val viewModel = crearViewModel()
        viewModel.onResultadoPermiso(concedido = false)
        every { permiso.estanPermitidas() } returns true

        viewModel.onVueltaDeAjustes()

        assertTrue(viewModel.uiState.value.avisosActivos)
        assertFalse(viewModel.uiState.value.permisoRechazado)
    }

    @Test
    fun alVolverDeAjustesSinActivarlosSigueElRechazo() {
        val viewModel = crearViewModel()
        viewModel.onResultadoPermiso(concedido = false)

        viewModel.onVueltaDeAjustes()

        assertFalse(viewModel.uiState.value.avisosActivos)
        assertTrue(viewModel.uiState.value.permisoRechazado)
    }
}
