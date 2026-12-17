package com.example.ev2pabloacuna_vicentegallardo.ui.detalle

import com.example.ev2pabloacuna_vicentegallardo.data.repository.SolicitudRepository
import com.example.ev2pabloacuna_vicentegallardo.data.repository.UsuarioRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_CONEXION
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Solicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario
import com.example.ev2pabloacuna_vicentegallardo.ui.MensajesUi
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import com.example.ev2pabloacuna_vicentegallardo.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas del detalle: qué acciones ve cada rol y qué pasa al ejecutarlas.
 * La caché (Room) se simula con un MutableStateFlow: el repositorio "actualiza" la caché igual que el real.
 */
class DetalleSolicitudViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = mockk<SolicitudRepository>()
    private val usuarioRepository = mockk<UsuarioRepository>()
    private val sesion = SesionManager()
    private val mensajesUi = MensajesUi()

    /** Solicitud del alumno (id 1) asignada al técnico (id 2), en estado Recibida. */
    private val cache = MutableStateFlow<Solicitud?>(DatosDePrueba.solicitud(id = 5L, usuarioId = 1L, tecnicoId = 2L))

    private fun crearViewModel(usuario: Usuario?): DetalleSolicitudViewModel {
        usuario?.let { sesion.iniciar(it) }
        every { repositorio.observarPorId(5L) } returns cache
        return DetalleSolicitudViewModel(repositorio, usuarioRepository, sesion, mensajesUi, 5L)
    }

    // ---------------- Acciones visibles según el rol ----------------

    @Test
    fun elSolicitanteDuenoPuedeEditarYEliminarPeroNoCambiarEstado() {
        val estado = crearViewModel(DatosDePrueba.usuario).uiState.value

        assertEquals(5L, estado.solicitud?.id)
        assertTrue(estado.puedeEditar)
        assertTrue(estado.puedeEliminar)
        assertFalse(estado.puedeAsignar)
        assertTrue(estado.estadosPermitidos.isEmpty())
        assertFalse(estado.mostrarSolicitante)
    }

    @Test
    fun elTecnicoAsignadoSoloCambiaElEstado() {
        val estado = crearViewModel(DatosDePrueba.tecnico).uiState.value

        assertFalse(estado.puedeEditar)
        assertFalse(estado.puedeEliminar)
        assertFalse(estado.puedeAsignar)
        assertEquals(listOf("En proceso", "Resuelta"), estado.estadosPermitidos)
        assertTrue(estado.mostrarSolicitante)
    }

    @Test
    fun elSupervisorAsignaYCambiaEstadoPeroNoElimina() {
        val estado = crearViewModel(DatosDePrueba.supervisor).uiState.value

        assertTrue(estado.puedeAsignar)
        assertTrue(estado.estadosPermitidos.contains("Cerrada"))
        assertFalse(estado.puedeEliminar)
    }

    @Test
    fun elAdministradorTambienPuedeEliminar() {
        assertTrue(crearViewModel(DatosDePrueba.admin).uiState.value.puedeEliminar)
    }

    @Test
    fun sinSesionNoHayAcciones() {
        val estado = crearViewModel(null).uiState.value

        assertFalse(estado.puedeEditar)
        assertTrue(estado.estadosPermitidos.isEmpty())
    }

    @Test
    fun siLaSolicitudNoEstaSeMuestraNoDisponible() {
        cache.value = null

        val estado = crearViewModel(DatosDePrueba.usuario).uiState.value

        assertTrue(estado.noEncontrada)
        assertFalse(estado.cargando)
    }

    // ---------------- Cambiar estado ----------------

    @Test
    fun cambiarEstadoActualizaYAvisa() {
        coEvery { repositorio.cambiarEstado(5L, "Resuelta") } coAnswers {
            DatosDePrueba.solicitud(id = 5L, estado = "Resuelta", tecnicoId = 2L).also { cache.value = it }
        }
        val viewModel = crearViewModel(DatosDePrueba.tecnico)

        viewModel.onCambiarEstado("Resuelta")

        val estado = viewModel.uiState.value
        assertEquals("Resuelta", estado.solicitud?.estado)
        assertEquals("Estado cambiado a \"Resuelta\"", estado.mensaje)
        assertEquals(listOf("En proceso"), estado.estadosPermitidos)   // se recalcula con el estado nuevo
        assertFalse(estado.procesando)

        viewModel.onMensajeMostrado()
        assertNull(viewModel.uiState.value.mensaje)
    }

    @Test
    fun sinPermisoParaCambiarEstadoSeMuestraElMensajeDelServidor() {
        coEvery { repositorio.cambiarEstado(any(), any()) } throws ErrorDominio.SinPermiso("Solo un supervisor puede cerrar una solicitud")
        val viewModel = crearViewModel(DatosDePrueba.tecnico)

        viewModel.onCambiarEstado("Cerrada")

        assertEquals("Solo un supervisor puede cerrar una solicitud", viewModel.uiState.value.mensaje)
        assertFalse(viewModel.uiState.value.procesando)
    }

    @Test
    fun noSeEnviaOtroCambioMientrasSeProcesaUno() {
        val pendiente = CompletableDeferred<Solicitud>()
        coEvery { repositorio.cambiarEstado(any(), any()) } coAnswers { pendiente.await() }
        val viewModel = crearViewModel(DatosDePrueba.supervisor)

        viewModel.onCambiarEstado("En proceso")
        assertTrue(viewModel.uiState.value.procesando)
        viewModel.onCambiarEstado("Cerrada")
        pendiente.complete(DatosDePrueba.solicitud(id = 5L))

        coVerify(exactly = 1) { repositorio.cambiarEstado(any(), any()) }
    }

    // ---------------- Asignar técnico ----------------

    @Test
    fun abrirElSelectorCargaLosTecnicosUnaSolaVez() {
        coEvery { usuarioRepository.listarTecnicos() } returns listOf(DatosDePrueba.tecnico)
        val viewModel = crearViewModel(DatosDePrueba.supervisor)

        viewModel.onAbrirSelectorTecnico()
        assertTrue(viewModel.uiState.value.mostrarSelectorTecnico)
        assertEquals(listOf(DatosDePrueba.tecnico), viewModel.uiState.value.tecnicos)

        viewModel.onCerrarSelectorTecnico()
        viewModel.onAbrirSelectorTecnico()

        coVerify(exactly = 1) { usuarioRepository.listarTecnicos() }
    }

    @Test
    fun sinTecnicosRegistradosSeAvisa() {
        coEvery { usuarioRepository.listarTecnicos() } returns emptyList()
        val viewModel = crearViewModel(DatosDePrueba.supervisor)

        viewModel.onAbrirSelectorTecnico()

        assertFalse(viewModel.uiState.value.mostrarSelectorTecnico)
        assertEquals(DetalleSolicitudViewModel.MENSAJE_SIN_TECNICOS, viewModel.uiState.value.mensaje)
    }

    @Test
    fun siNoSeCarganLosTecnicosSeCierraElSelectorConElError() {
        coEvery { usuarioRepository.listarTecnicos() } throws ErrorDominio.SinConexion()
        val viewModel = crearViewModel(DatosDePrueba.supervisor)

        viewModel.onAbrirSelectorTecnico()

        assertFalse(viewModel.uiState.value.mostrarSelectorTecnico)
        assertEquals(MENSAJE_SIN_CONEXION, viewModel.uiState.value.mensaje)
    }

    @Test
    fun asignarTecnicoCierraElSelectorYAvisa() {
        coEvery { repositorio.asignarTecnico(5L, DatosDePrueba.tecnico) } returns DatosDePrueba.solicitud(id = 5L, tecnicoId = 2L)
        val viewModel = crearViewModel(DatosDePrueba.supervisor)

        viewModel.onAsignarTecnico(DatosDePrueba.tecnico)

        assertFalse(viewModel.uiState.value.mostrarSelectorTecnico)
        assertEquals("Asignada a Técnico Demo", viewModel.uiState.value.mensaje)
    }

    @Test
    fun errorAlAsignarSeMuestra() {
        coEvery { repositorio.asignarTecnico(any(), any()) } throws ErrorDominio.Conflicto("Una solicitud cerrada no se puede reasignar")
        val viewModel = crearViewModel(DatosDePrueba.supervisor)

        viewModel.onAsignarTecnico(DatosDePrueba.tecnico)

        assertEquals("Una solicitud cerrada no se puede reasignar", viewModel.uiState.value.mensaje)
    }

    // ---------------- Eliminar ----------------

    @Test
    fun eliminarDejaElMensajeYCierraSinMostrarNoDisponible() = runTest {
        coEvery { repositorio.eliminar(5L) } coAnswers { cache.value = null }
        val viewModel = crearViewModel(DatosDePrueba.usuario)

        viewModel.eliminar()

        assertTrue(viewModel.uiState.value.cerrar)
        assertFalse(viewModel.uiState.value.noEncontrada)     // se borró a propósito
        assertEquals("Solicitud REQ-ABC12345 eliminada", mensajesUi.mensajes.first())

        viewModel.onCerrarConsumido()
        assertFalse(viewModel.uiState.value.cerrar)
    }

    @Test
    fun siYaNoExistiaEnElServidorTambienSeCierra() = runTest {
        coEvery { repositorio.eliminar(5L) } throws ErrorDominio.NoEncontrado("No existe")
        val viewModel = crearViewModel(DatosDePrueba.admin)

        viewModel.eliminar()

        assertTrue(viewModel.uiState.value.cerrar)
        assertEquals("La solicitud ya no existía en el servidor", mensajesUi.mensajes.first())
    }

    @Test
    fun siElServidorRechazaLaEliminacionSeQuedaEnElDetalle() {
        coEvery { repositorio.eliminar(5L) } throws ErrorDominio.Conflicto("Solo se puede eliminar una solicitud en estado Recibida")
        val viewModel = crearViewModel(DatosDePrueba.usuario)

        viewModel.eliminar()

        val estado = viewModel.uiState.value
        assertFalse(estado.cerrar)
        assertFalse(estado.procesando)
        assertEquals("Solo se puede eliminar una solicitud en estado Recibida", estado.mensaje)
    }

    @Test
    fun muestraLosMensajesQueDejaElFormulario() = runTest {
        val viewModel = crearViewModel(DatosDePrueba.usuario)
        mensajesUi.enviar("Solicitud REQ-1 actualizada")

        assertEquals("Solicitud REQ-1 actualizada", viewModel.mensajes.first())
    }
}
