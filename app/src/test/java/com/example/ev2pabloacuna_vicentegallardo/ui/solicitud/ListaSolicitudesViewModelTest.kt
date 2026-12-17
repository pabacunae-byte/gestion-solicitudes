package com.example.ev2pabloacuna_vicentegallardo.ui.solicitud

import com.example.ev2pabloacuna_vicentegallardo.data.repository.SolicitudRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_CONEXION
import com.example.ev2pabloacuna_vicentegallardo.ui.MensajesUi
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import com.example.ev2pabloacuna_vicentegallardo.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas del ViewModel de la lista. La misma pantalla sirve a los 4 roles.
 * El repositorio se mockea con MockK; la sesión y el buzón de mensajes son reales (clases simples).
 */
class ListaSolicitudesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = mockk<SolicitudRepository>()
    private val sesion = SesionManager()
    private val mensajesUi = MensajesUi()
    private lateinit var viewModel: ListaSolicitudesViewModel

    @Before
    fun setUp() {
        every { repositorio.observar(any()) } returns flowOf(
            listOf(
                DatosDePrueba.solicitud(id = 1L, estado = "Recibida"),
                DatosDePrueba.solicitud(id = 2L, estado = "Resuelta")
            )
        )
        viewModel = ListaSolicitudesViewModel(repositorio, sesion, mensajesUi)
    }

    @Test
    fun sinSesionLaListaEstaVaciaYNoSeConsultaLaCache() {
        assertTrue(viewModel.solicitudesFiltradas.value.isEmpty())
        verify(exactly = 0) { repositorio.observar(any()) }
    }

    @Test
    fun conSesionMuestraLasSolicitudesQueLeCorrespondenAlUsuario() {
        sesion.iniciar(DatosDePrueba.usuario)

        assertEquals(2, viewModel.solicitudesFiltradas.value.size)
        verify { repositorio.observar(DatosDePrueba.usuario) }
    }

    @Test
    fun alCerrarSesionLaListaVuelveAQuedarVacia() {
        sesion.iniciar(DatosDePrueba.usuario)

        sesion.cerrar()

        assertTrue(viewModel.solicitudesFiltradas.value.isEmpty())
    }

    @Test
    fun elFiltroMuestraSoloElEstadoElegido() {
        sesion.iniciar(DatosDePrueba.usuario)

        viewModel.onFiltroChange("Resuelta")
        assertEquals(listOf(2L), viewModel.solicitudesFiltradas.value.map { it.id })
        assertEquals("Resuelta", viewModel.filtroEstado.value)

        viewModel.onFiltroChange(null)
        assertEquals(2, viewModel.solicitudesFiltradas.value.size)
    }

    // ---------------- Configuración según el rol ----------------

    @Test
    fun elSolicitantePuedeCrearYNoNecesitaVerQuienLaPidio() {
        sesion.iniciar(DatosDePrueba.usuario)

        val config = viewModel.configuracion.value
        assertEquals("Mis solicitudes", config.titulo)
        assertTrue(config.puedeCrear)
        assertFalse(config.mostrarSolicitante)
    }

    @Test
    fun elSupervisorVeTodasConElSolicitanteYSinBotonNueva() {
        sesion.iniciar(DatosDePrueba.supervisor)

        val config = viewModel.configuracion.value
        assertEquals("Todas las solicitudes", config.titulo)
        assertFalse(config.puedeCrear)
        assertTrue(config.mostrarSolicitante)
    }

    @Test
    fun sinSesionLaConfiguracionEsNeutra() {
        assertEquals(ConfiguracionLista(), viewModel.configuracion.value)
    }

    // ---------------- Refrescar desde el servidor ----------------

    @Test
    fun refrescarCorrectoTerminaSinError() {
        sesion.iniciar(DatosDePrueba.usuario)
        coEvery { repositorio.refrescar() } returns Unit

        viewModel.refrescar()

        assertEquals(ListaUiState(), viewModel.estadoLista.value)
        coVerify { repositorio.refrescar() }
    }

    @Test
    fun refrescarSinConexionMuestraElErrorYMantieneLosDatos() {
        sesion.iniciar(DatosDePrueba.usuario)
        coEvery { repositorio.refrescar() } throws ErrorDominio.SinConexion()

        viewModel.refrescar()

        assertEquals(MENSAJE_SIN_CONEXION, viewModel.estadoLista.value.error)
        assertFalse(viewModel.estadoLista.value.cargando)
        assertEquals(2, viewModel.solicitudesFiltradas.value.size)    // la caché sigue visible
    }

    @Test
    fun refrescarSinSesionNoLlamaAlServidor() {
        viewModel.refrescar()

        coVerify(exactly = 0) { repositorio.refrescar() }
    }

    @Test
    fun refrescarMientrasYaCargaNoRepiteLaPeticion() {
        sesion.iniciar(DatosDePrueba.usuario)
        val respuesta = CompletableDeferred<Unit>()
        coEvery { repositorio.refrescar() } coAnswers { respuesta.await() }

        viewModel.refrescar()
        assertTrue(viewModel.estadoLista.value.cargando)
        viewModel.refrescar()                // segundo toque mientras carga
        respuesta.complete(Unit)

        coVerify(exactly = 1) { repositorio.refrescar() }
        assertFalse(viewModel.estadoLista.value.cargando)
    }

    @Test
    fun muestraLosMensajesQueDejaElFormulario() = runTest {
        mensajesUi.enviar("Solicitud REQ-1 registrada")

        assertEquals("Solicitud REQ-1 registrada", viewModel.mensajes.first())
    }
}
