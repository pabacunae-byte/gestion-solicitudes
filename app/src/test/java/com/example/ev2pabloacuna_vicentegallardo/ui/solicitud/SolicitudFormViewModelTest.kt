package com.example.ev2pabloacuna_vicentegallardo.ui.solicitud

import com.example.ev2pabloacuna_vicentegallardo.data.repository.SolicitudRepository
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.GestorEvidencias
import com.example.ev2pabloacuna_vicentegallardo.domain.Notificador
import com.example.ev2pabloacuna_vicentegallardo.domain.ServicioUbicacion
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SESION_EXPIRADA
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_PERMISO
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Ubicacion
import com.example.ev2pabloacuna_vicentegallardo.domain.model.DatosSolicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Solicitud
import com.example.ev2pabloacuna_vicentegallardo.ui.MensajesUi
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import com.example.ev2pabloacuna_vicentegallardo.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas del ViewModel del formulario de solicitud.
 * Se mockean (MockK): el repositorio, el notificador, el gestor de fotos y el GPS.
 * Son reales: la sesión y el buzón de mensajes (clases simples en memoria).
 */
class SolicitudFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = mockk<SolicitudRepository>()
    private val notificador = mockk<Notificador>(relaxed = true)
    private val gestorEvidencias = mockk<GestorEvidencias>(relaxUnitFun = true)
    private val ubicacionGps = mockk<ServicioUbicacion>()
    private val sesion = SesionManager().apply { iniciar(DatosDePrueba.usuario) }
    private val mensajesUi = MensajesUi()

    private fun crearViewModel(id: Long? = null) =
        SolicitudFormViewModel(repositorio, notificador, sesion, mensajesUi, gestorEvidencias, ubicacionGps, id)

    private fun SolicitudFormViewModel.llenarValido() {
        onTituloChange("Sitio caído")
        onDescripcionChange("El sitio no carga desde ayer")
        onCategoriaChange("Incidente técnico")
        onServicioChange("Sitio web corporativo")
    }

    // ---------------- Abrir el formulario ----------------

    @Test
    fun sinIdEsUnaSolicitudNuevaEnBlanco() {
        val viewModel = crearViewModel()

        assertEquals(SolicitudUiState(), viewModel.uiState.value)
        assertFalse(viewModel.uiState.value.esEdicion)
    }

    @Test
    fun conIdCargaLaSolicitudDesdeLaCache() {
        coEvery { repositorio.obtener(5L) } returns DatosDePrueba.solicitud(id = 5L, estado = "En proceso")

        val viewModel = crearViewModel(5L)

        val estado = viewModel.uiState.value
        assertTrue(estado.esEdicion)
        assertEquals("REQ-ABC12345", estado.codigo)
        assertEquals("Sitio caído", estado.titulo)
        assertEquals("En proceso", estado.estado)
        assertFalse(estado.cargando)
    }

    @Test
    fun conIdInexistenteMuestraError() {
        coEvery { repositorio.obtener(9L) } returns null

        val viewModel = crearViewModel(9L)

        assertEquals(SolicitudFormViewModel.MENSAJE_NO_ENCONTRADA, viewModel.uiState.value.errorGuardado)
    }

    // ---------------- Validación ----------------

    @Test
    fun guardarConCamposInvalidosMuestraErroresYNoLlamaAlServidor() {
        val viewModel = crearViewModel()

        viewModel.guardar()

        val estado = viewModel.uiState.value
        assertNotNull(estado.tituloError)
        assertNotNull(estado.descripcionError)
        assertNotNull(estado.categoriaError)
        assertNotNull(estado.servicioError)
        assertTrue(estado.mostrarErrores)
        assertEquals(1, estado.intentosFallidos)
        coVerify(exactly = 0) { repositorio.crear(any()) }
    }

    @Test
    fun antesDelPrimerIntentoNoSeMuestranErroresAlEscribir() {
        val viewModel = crearViewModel()

        viewModel.onTituloChange("abc")

        assertNull(viewModel.uiState.value.tituloError)
    }

    @Test
    fun despuesDeUnIntentoFallidoLosErroresSeActualizanAlEscribir() {
        val viewModel = crearViewModel()
        viewModel.guardar()                                    // activa la validación en vivo

        viewModel.onTituloChange("Título válido")

        assertNull(viewModel.uiState.value.tituloError)
        assertNotNull(viewModel.uiState.value.descripcionError) // los demás siguen con error
    }

    @Test
    fun sinSesionNoSePuedeGuardar() {
        sesion.cerrar()
        val viewModel = crearViewModel()
        viewModel.llenarValido()

        viewModel.guardar()

        assertEquals(MENSAJE_SESION_EXPIRADA, viewModel.uiState.value.errorGuardado)
        coVerify(exactly = 0) { repositorio.crear(any()) }
    }

    // ---------------- Guardar ----------------

    @Test
    fun guardarNuevaCreaEnElServidorNotificaYDejaElMensaje() = runTest {
        val enviado = slot<DatosSolicitud>()
        coEvery { repositorio.crear(capture(enviado)) } returns DatosDePrueba.solicitud(codigo = "REQ-NUEVA001")
        val viewModel = crearViewModel()
        viewModel.llenarValido()

        viewModel.guardar()

        assertEquals("Alumno Demo", enviado.captured.solicitanteNombre)   // nombre de quien la pide
        assertNull(enviado.captured.ubicacion)
        verify { notificador.solicitudGuardada("REQ-NUEVA001", true) }
        assertTrue(viewModel.uiState.value.cerrarFormulario)
        assertFalse(viewModel.uiState.value.guardando)
        assertEquals("Solicitud REQ-NUEVA001 registrada", mensajesUi.mensajes.first())

        viewModel.onCerrarFormularioConsumido()
        assertFalse(viewModel.uiState.value.cerrarFormulario)
    }

    @Test
    fun guardarEdicionActualizaYConservaLaUbicacion() = runTest {
        coEvery { repositorio.obtener(5L) } returns DatosDePrueba.solicitud(id = 5L)
            .copy(ubicacion = Ubicacion(-33.4, -70.6))
        val enviado = slot<DatosSolicitud>()
        coEvery { repositorio.actualizar(5L, capture(enviado)) } returns DatosDePrueba.solicitud(id = 5L)
        val viewModel = crearViewModel(5L)

        viewModel.onTituloChange("Título corregido")
        viewModel.guardar()

        assertEquals("Título corregido", enviado.captured.titulo)
        assertEquals(Ubicacion(-33.4, -70.6), enviado.captured.ubicacion)
        verify { notificador.solicitudGuardada("REQ-ABC12345", false) }
        assertEquals("Solicitud REQ-ABC12345 actualizada", mensajesUi.mensajes.first())
    }

    @Test
    fun unRolQueNoCreaNoPuedeRegistrarUnaNueva() {
        sesion.iniciar(DatosDePrueba.tecnico)
        val viewModel = crearViewModel()
        viewModel.llenarValido()

        viewModel.guardar()

        assertEquals(MENSAJE_SIN_PERMISO, viewModel.uiState.value.errorGuardado)
        coVerify(exactly = 0) { repositorio.crear(any()) }
    }

    @Test
    fun siElServidorRechazaSeMuestraSuMensaje() {
        coEvery { repositorio.obtener(5L) } returns DatosDePrueba.solicitud(id = 5L, estado = "En proceso")
        coEvery { repositorio.actualizar(5L, any()) } throws
            ErrorDominio.Conflicto("Solo se puede editar una solicitud en estado Recibida")
        val viewModel = crearViewModel(5L)

        viewModel.guardar()

        assertEquals("Solo se puede editar una solicitud en estado Recibida", viewModel.uiState.value.errorGuardado)
        assertFalse(viewModel.uiState.value.guardando)
        assertFalse(viewModel.uiState.value.cerrarFormulario)

        viewModel.onErrorGuardadoMostrado()
        assertNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun noSePuedeGuardarDosVecesMientrasSeEnvia() {
        val pendiente = CompletableDeferred<Solicitud>()
        coEvery { repositorio.crear(any()) } coAnswers { pendiente.await() }
        val viewModel = crearViewModel()
        viewModel.llenarValido()

        viewModel.guardar()
        assertTrue(viewModel.uiState.value.guardando)
        viewModel.guardar()                        // segundo toque: se ignora
        pendiente.complete(DatosDePrueba.solicitud())

        coVerify(exactly = 1) { repositorio.crear(any()) }
    }

    // ---------------- Cámara ----------------

    @Test
    fun tomarFotoPreparaElArchivoYPideAbrirLaCamara() {
        every { gestorEvidencias.crearDestinoFoto() } returns "content://foto1.jpg"
        val viewModel = crearViewModel()

        viewModel.onTomarFoto()
        assertEquals("content://foto1.jpg", viewModel.uiState.value.uriParaCamara)

        viewModel.onCamaraAbierta()
        assertNull(viewModel.uiState.value.uriParaCamara)
        assertEquals("content://foto1.jpg", viewModel.uiState.value.fotoPendiente)
    }

    @Test
    fun fotoExitosaQuedaComoEvidencia() {
        every { gestorEvidencias.crearDestinoFoto() } returns "content://foto1.jpg"
        val viewModel = crearViewModel()
        viewModel.onTomarFoto()
        viewModel.onCamaraAbierta()

        viewModel.onResultadoFoto(exitoso = true)

        assertEquals("content://foto1.jpg", viewModel.uiState.value.evidenciaUri)
        assertNull(viewModel.uiState.value.fotoPendiente)

        viewModel.onQuitarEvidencia()
        assertNull(viewModel.uiState.value.evidenciaUri)
    }

    @Test
    fun fotoCanceladaBorraElArchivoVacio() {
        every { gestorEvidencias.crearDestinoFoto() } returns "content://foto1.jpg"
        val viewModel = crearViewModel()
        viewModel.onTomarFoto()

        viewModel.onResultadoFoto(exitoso = false)

        verify { gestorEvidencias.descartar("content://foto1.jpg") }
        assertNull(viewModel.uiState.value.evidenciaUri)
        assertNull(viewModel.uiState.value.fotoPendiente)
    }

    @Test
    fun sinAppDeCamaraSeAvisaYSeBorraElArchivo() {
        every { gestorEvidencias.crearDestinoFoto() } returns "content://foto1.jpg"
        val viewModel = crearViewModel()
        viewModel.onTomarFoto()

        viewModel.onCamaraNoDisponible()

        verify { gestorEvidencias.descartar("content://foto1.jpg") }
        assertEquals(SolicitudFormViewModel.MENSAJE_SIN_CAMARA, viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun siNoSePuedeCrearElArchivoSeAvisa() {
        every { gestorEvidencias.crearDestinoFoto() } throws IllegalStateException("sin espacio")
        val viewModel = crearViewModel()

        viewModel.onTomarFoto()

        assertEquals(SolicitudFormViewModel.MENSAJE_ERROR_FOTO, viewModel.uiState.value.errorGuardado)
        assertNull(viewModel.uiState.value.uriParaCamara)
    }

    @Test
    fun noSePreparaOtraFotoMientrasHayUnaPendiente() {
        every { gestorEvidencias.crearDestinoFoto() } returns "content://foto1.jpg"
        val viewModel = crearViewModel()

        viewModel.onTomarFoto()
        viewModel.onTomarFoto()                    // segundo toque: se ignora

        verify(exactly = 1) { gestorEvidencias.crearDestinoFoto() }
    }

    @Test
    fun unResultadoDeCamaraSinFotoPendienteSeIgnora() {
        val viewModel = crearViewModel()

        viewModel.onResultadoFoto(exitoso = true)

        assertNull(viewModel.uiState.value.evidenciaUri)
    }

    // ---------------- GPS ----------------

    @Test
    fun conPermisoLeeLaUbicacionAlTiro() {
        every { ubicacionGps.tienePermiso() } returns true
        coEvery { ubicacionGps.obtenerActual() } returns Ubicacion(-33.61, -70.57)
        val viewModel = crearViewModel()

        viewModel.onAgregarUbicacion()

        assertEquals(Ubicacion(-33.61, -70.57), viewModel.uiState.value.ubicacion)
        assertFalse(viewModel.uiState.value.buscandoUbicacion)
        assertFalse(viewModel.uiState.value.pedirPermisoUbicacion)
    }

    @Test
    fun sinPermisoLePideALaPantallaSolicitarlo() {
        every { ubicacionGps.tienePermiso() } returns false
        val viewModel = crearViewModel()

        viewModel.onAgregarUbicacion()
        assertTrue(viewModel.uiState.value.pedirPermisoUbicacion)

        viewModel.onPermisoUbicacionSolicitado()
        assertFalse(viewModel.uiState.value.pedirPermisoUbicacion)
        coVerify(exactly = 0) { ubicacionGps.obtenerActual() }
    }

    @Test
    fun siAceptaElPermisoSeLeeLaUbicacion() {
        coEvery { ubicacionGps.obtenerActual() } returns Ubicacion(-33.61, -70.57)
        val viewModel = crearViewModel()

        viewModel.onResultadoPermisoUbicacion(concedido = true)

        assertEquals(Ubicacion(-33.61, -70.57), viewModel.uiState.value.ubicacion)
    }

    @Test
    fun siRechazaElPermisoSeAvisaYSePuedeSeguirSinUbicacion() {
        val viewModel = crearViewModel()

        viewModel.onResultadoPermisoUbicacion(concedido = false)

        assertEquals(SolicitudFormViewModel.MENSAJE_PERMISO_UBICACION_RECHAZADO, viewModel.uiState.value.errorGuardado)
        assertNull(viewModel.uiState.value.ubicacion)
    }

    @Test
    fun siElGpsFallaSeMuestraElMotivo() {
        every { ubicacionGps.tienePermiso() } returns true
        coEvery { ubicacionGps.obtenerActual() } throws ErrorDominio.UbicacionNoDisponible("Activa la ubicación")
        val viewModel = crearViewModel()

        viewModel.onAgregarUbicacion()

        assertEquals("Activa la ubicación", viewModel.uiState.value.errorGuardado)
        assertFalse(viewModel.uiState.value.buscandoUbicacion)
    }

    @Test
    fun mientrasBuscaNoSeLanzaOtraLectura() {
        every { ubicacionGps.tienePermiso() } returns true
        val pendiente = CompletableDeferred<Ubicacion>()
        coEvery { ubicacionGps.obtenerActual() } coAnswers { pendiente.await() }
        val viewModel = crearViewModel()

        viewModel.onAgregarUbicacion()
        assertTrue(viewModel.uiState.value.buscandoUbicacion)
        viewModel.onAgregarUbicacion()             // segundo toque: se ignora
        pendiente.complete(Ubicacion(1.0, 2.0))

        coVerify(exactly = 1) { ubicacionGps.obtenerActual() }
    }

    @Test
    fun laUbicacionSeEnviaAlGuardarYSePuedeQuitar() = runTest {
        every { ubicacionGps.tienePermiso() } returns true
        coEvery { ubicacionGps.obtenerActual() } returns Ubicacion(-33.61, -70.57)
        val enviado = slot<DatosSolicitud>()
        coEvery { repositorio.crear(capture(enviado)) } returns DatosDePrueba.solicitud()
        val viewModel = crearViewModel()
        viewModel.llenarValido()

        viewModel.onAgregarUbicacion()
        viewModel.guardar()
        assertEquals(Ubicacion(-33.61, -70.57), enviado.captured.ubicacion)

        viewModel.onQuitarUbicacion()
        assertNull(viewModel.uiState.value.ubicacion)
    }
}
