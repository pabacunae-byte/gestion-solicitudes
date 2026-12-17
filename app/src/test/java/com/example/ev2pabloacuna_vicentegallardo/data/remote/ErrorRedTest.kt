package com.example.ev2pabloacuna_vicentegallardo.data.remote

import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_PERMISO
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_ERROR_INESPERADO
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SIN_CONEXION
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

/** Pruebas de la traducción de errores de red (Retrofit) a errores del dominio. */
class ErrorRedTest {

    @Test
    fun codigo401SeTraduceANoAutorizadoConElMensajeDelServidor() {
        val error = DatosDePrueba.errorHttp(401, "{\"mensaje\":\"Correo o clave incorrectos\"}").aErrorDominio()

        assertTrue(error is ErrorDominio.NoAutorizado)
        assertEquals("Correo o clave incorrectos", error.message)
    }

    @Test
    fun codigo403SeTraduceASinPermiso() {
        val conMensaje = DatosDePrueba.errorHttp(403, "{\"mensaje\":\"Solo un supervisor puede cerrar una solicitud\"}").aErrorDominio()
        val sinMensaje = DatosDePrueba.errorHttp(403).aErrorDominio()

        assertTrue(conMensaje is ErrorDominio.SinPermiso)
        assertEquals("Solo un supervisor puede cerrar una solicitud", conMensaje.message)
        assertEquals(MENSAJE_SIN_PERMISO, sinMensaje.message)
    }

    @Test
    fun codigo404Y409TienenSuPropioTipo() {
        assertTrue(DatosDePrueba.errorHttp(404).aErrorDominio() is ErrorDominio.NoEncontrado)

        val conflicto = DatosDePrueba.errorHttp(409, "{\"mensaje\":\"Una solicitud cerrada no se puede modificar\"}")
            .aErrorDominio()
        assertTrue(conflicto is ErrorDominio.Conflicto)
        assertEquals("Una solicitud cerrada no se puede modificar", conflicto.message)
    }

    @Test
    fun sinMensajeDelServidorSeUsaUnTextoPorDefecto() {
        assertEquals("No autorizado", DatosDePrueba.errorHttp(401, "").aErrorDominio().message)
        assertEquals("No se encontró el recurso solicitado", DatosDePrueba.errorHttp(404, "[1,2]").aErrorDominio().message)
        assertEquals("Los datos no cumplen una regla del sistema", DatosDePrueba.errorHttp(409, "no es json").aErrorDominio().message)
    }

    @Test
    fun otrosCodigosSonErrorDeServidorConSuCodigo() {
        val error = DatosDePrueba.errorHttp(500, "{}").aErrorDominio()

        assertTrue(error is ErrorDominio.Servidor)
        assertEquals(500, (error as ErrorDominio.Servidor).codigo)
        assertEquals("Error del servidor (500)", error.message)
    }

    @Test
    fun sinRedOTiempoAgotadoEsSinConexion() {
        assertTrue(IOException("sin red").aErrorDominio() is ErrorDominio.SinConexion)
        assertEquals(MENSAJE_SIN_CONEXION, SocketTimeoutException().aErrorDominio().message)
    }

    @Test
    fun unErrorDelDominioSeMantieneYCualquierOtroEsDesconocido() {
        val original = ErrorDominio.Conflicto("x")
        assertSame(original, original.aErrorDominio())
        assertEquals(MENSAJE_ERROR_INESPERADO, IllegalStateException().aErrorDominio().message)
    }

    @Test
    fun llamadaRemotaDevuelveElResultadoSiTodoSaleBien() = runTest {
        assertEquals(5, llamadaRemota { 5 })
    }

    @Test
    fun llamadaRemotaTraduceLosErrores() = runTest {
        try {
            llamadaRemota<Unit> { throw IOException("sin red") }
            fail("Debió lanzar ErrorDominio")
        } catch (e: ErrorDominio.SinConexion) {
            // esperado
        }
    }

    @Test
    fun llamadaRemotaNoTraduceLaCancelacion() = runTest {
        try {
            llamadaRemota<Unit> { throw CancellationException("cancelada") }
            fail("Debió lanzar CancellationException")
        } catch (e: CancellationException) {
            assertEquals("cancelada", e.message)
        }
    }
}
