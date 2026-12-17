package com.example.ev2pabloacuna_vicentegallardo.data.repository

import com.example.ev2pabloacuna_vicentegallardo.data.local.SolicitudDao
import com.example.ev2pabloacuna_vicentegallardo.data.local.SolicitudEntity
import com.example.ev2pabloacuna_vicentegallardo.data.remote.SolicitudApi
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.AsignacionDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.CambioEstadoDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.SolicitudRequestDto
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.model.DatosSolicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Ubicacion
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

/**
 * Pruebas del repositorio de solicitudes: la API (Retrofit) y el DAO (Room) son mocks de MockK.
 * Se prueba la estrategia "servidor primero, luego caché local" y el filtro por rol.
 */
class SolicitudRepositoryTest {

    private val api = mockk<SolicitudApi>()
    private val dao = mockk<SolicitudDao>(relaxUnitFun = true)
    private val repositorio = SolicitudRepository(api, dao)

    private val datos = DatosSolicitud(
        titulo = "Sitio caído",
        descripcion = "El sitio no carga desde ayer",
        categoria = "Incidente técnico",
        servicio = "Sitio web corporativo",
        evidenciaUri = null,
        ubicacion = Ubicacion(-33.4378, -70.6505),
        solicitanteNombre = "Alumno Demo"
    )

    /** Caché con: una del alumno sin técnico, una del alumno asignada al técnico 2 y una de otro usuario. */
    private val cache = listOf(
        DatosDePrueba.entidad(id = 1L, usuarioId = 1L),
        DatosDePrueba.entidad(id = 2L, usuarioId = 1L, tecnicoId = 2L),
        DatosDePrueba.entidad(id = 3L, usuarioId = 9L)
    )

    // ---------------- Observar (filtro polimórfico por rol) ----------------

    @Test
    fun elSolicitanteSoloVeLasSuyas() = runTest {
        every { dao.observarTodas() } returns flowOf(cache)

        val vistas = repositorio.observar(DatosDePrueba.usuario).first()

        assertEquals(listOf(1L, 2L), vistas.map { it.id })
    }

    @Test
    fun elTecnicoSoloVeLasAsignadas() = runTest {
        every { dao.observarTodas() } returns flowOf(cache)

        assertEquals(listOf(2L), repositorio.observar(DatosDePrueba.tecnico).first().map { it.id })
    }

    @Test
    fun supervisorYAdminVenTodas() = runTest {
        every { dao.observarTodas() } returns flowOf(cache)

        assertEquals(3, repositorio.observar(DatosDePrueba.supervisor).first().size)
        assertEquals(3, repositorio.observar(DatosDePrueba.admin).first().size)
    }

    @Test
    fun observarPorIdConvierteONulo() = runTest {
        every { dao.observarPorId(1L) } returns flowOf(cache[0])
        every { dao.observarPorId(9L) } returns flowOf(null)

        assertEquals(1L, repositorio.observarPorId(1L).first()?.id)
        assertNull(repositorio.observarPorId(9L).first())
    }

    // ---------------- Refrescar ----------------

    @Test
    fun refrescarReemplazaLaCacheConLoQueDevuelveElServidor() = runTest {
        coEvery { api.listar() } returns listOf(DatosDePrueba.dto(id = 10L), DatosDePrueba.dto(id = 11L))
        val guardadas = slot<List<SolicitudEntity>>()
        coEvery { dao.reemplazarTodas(capture(guardadas)) } returns Unit

        repositorio.refrescar()

        assertEquals(listOf(10L, 11L), guardadas.captured.map { it.id })
    }

    @Test
    fun siElServidorNoRespondeNoSeTocaLaCache() = runTest {
        coEvery { api.listar() } throws IOException("sin red")

        try {
            repositorio.refrescar()
            fail("Debió lanzar SinConexion")
        } catch (e: ErrorDominio.SinConexion) {
            // esperado
        }
        coVerify(exactly = 0) { dao.reemplazarTodas(any()) }
    }

    @Test
    fun obtenerLeeDeLaCache() = runTest {
        coEvery { dao.obtenerPorId(1L) } returns cache[0]
        coEvery { dao.obtenerPorId(99L) } returns null

        assertEquals(1L, repositorio.obtener(1L)?.id)
        assertNull(repositorio.obtener(99L))
    }

    // ---------------- Escrituras: primero el servidor, luego la caché ----------------

    @Test
    fun crearEnviaLosDatosYGuardaLaRespuestaEnLaCache() = runTest {
        val enviado = slot<SolicitudRequestDto>()
        coEvery { api.crear(capture(enviado)) } returns DatosDePrueba.dto(id = 20L, codigo = "REQ-NUEVA001")

        val creada = repositorio.crear(datos)

        assertEquals("REQ-NUEVA001", creada.codigo)
        assertEquals(-33.4378, enviado.captured.latitud!!, 0.0)
        assertEquals("Alumno Demo", enviado.captured.solicitanteNombre)
        coVerify { dao.guardar(match { it.id == 20L }) }
    }

    @Test
    fun actualizarUsaPutYActualizaLaCache() = runTest {
        coEvery { api.actualizar(5L, any()) } returns DatosDePrueba.dto(id = 5L)

        repositorio.actualizar(5L, datos)

        coVerify { dao.guardar(match { it.id == 5L }) }
    }

    @Test
    fun cambiarEstadoEnviaElEstadoYActualizaLaCache() = runTest {
        coEvery { api.cambiarEstado(5L, CambioEstadoDto("Resuelta")) } returns DatosDePrueba.dto(estado = "Resuelta")

        val actualizada = repositorio.cambiarEstado(5L, "Resuelta")

        assertEquals("Resuelta", actualizada.estado)
        coVerify { dao.guardar(match { it.estado == "Resuelta" }) }
    }

    @Test
    fun asignarEnviaIdYNombreDelTecnico() = runTest {
        coEvery { api.asignar(5L, AsignacionDto(2L, "Técnico Demo")) } returns DatosDePrueba.dto(tecnicoId = 2L)

        val asignada = repositorio.asignarTecnico(5L, DatosDePrueba.tecnico)

        assertEquals(2L, asignada.tecnicoId)
        coVerify { dao.guardar(match { it.tecnicoId == 2L }) }
    }

    @Test
    fun sinPermisoNoSeGuardaNadaEnLaCache() = runTest {
        coEvery { api.cambiarEstado(any(), any()) } throws DatosDePrueba.errorHttp(403)

        try {
            repositorio.cambiarEstado(5L, "Cerrada")
            fail("Debió lanzar SinPermiso")
        } catch (e: ErrorDominio.SinPermiso) {
            // esperado
        }
        coVerify(exactly = 0) { dao.guardar(any()) }
    }

    @Test
    fun eliminarConfirmadoBorraDeLaCache() = runTest {
        coEvery { api.eliminar(5L) } returns DatosDePrueba.respuestaVacia(204)

        repositorio.eliminar(5L)

        coVerify { dao.eliminarPorId(5L) }
    }

    @Test
    fun eliminarRechazadoNoBorraDeLaCache() = runTest {
        coEvery { api.eliminar(5L) } returns DatosDePrueba.respuestaVacia(409, "{\"mensaje\":\"Solo se puede eliminar una solicitud en estado Recibida\"}")

        try {
            repositorio.eliminar(5L)
            fail("Debió lanzar Conflicto")
        } catch (e: ErrorDominio.Conflicto) {
            assertEquals("Solo se puede eliminar una solicitud en estado Recibida", e.message)
        }
        coVerify(exactly = 0) { dao.eliminarPorId(any()) }
    }

    @Test
    fun siYaNoExistiaEnElServidorTambienSeQuitaDeLaCache() = runTest {
        coEvery { api.eliminar(5L) } returns DatosDePrueba.respuestaVacia(404)

        try {
            repositorio.eliminar(5L)
            fail("Debió lanzar NoEncontrado")
        } catch (e: ErrorDominio.NoEncontrado) {
            assertTrue(e.message.isNotBlank())
        }
        coVerify { dao.eliminarPorId(5L) }
    }

    @Test
    fun limpiarCacheBorraTodo() = runTest {
        repositorio.limpiarCache()

        coVerify { dao.eliminarTodas() }
    }
}
