package com.example.ev2pabloacuna_vicentegallardo.data.repository

import com.example.ev2pabloacuna_vicentegallardo.data.remote.IndicadoresApi
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.IndicadorDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.IndicadoresResponseDto
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

/** Pruebas del repositorio de la API externa mindicador.cl (API mockeada). */
class IndicadoresRepositoryTest {

    private val api = mockk<IndicadoresApi>()
    private val repositorio = IndicadoresRepository(api)

    private fun indicador(codigo: String, valor: Double?, unidad: String = "Pesos") =
        IndicadorDto(codigo, codigo.uppercase(), unidad, "2026-11-30T03:00:00.000Z", valor)

    @Test
    fun devuelveLosIndicadoresEnOrdenYSinLosIncompletos() = runTest {
        coEvery { api.obtenerIndicadores() } returns IndicadoresResponseDto(
            fecha = "2026-11-30T03:00:00.000Z",
            uf = indicador("uf", 39123.45),
            dolar = indicador("dolar", 950.5),
            euro = indicador("euro", null),          // sin valor → se descarta
            utm = null,                              // no vino → se ignora
            ipc = indicador("ipc", 0.4, "Porcentaje")
        )

        val lista = repositorio.obtener()

        assertEquals(listOf("uf", "dolar", "ipc"), lista.map { it.codigo })
        assertEquals("30/11/2026", lista[0].fecha)
        assertEquals("Porcentaje", lista[2].unidad)
    }

    @Test
    fun sinInternetLanzaErrorDelDominio() = runTest {
        coEvery { api.obtenerIndicadores() } throws java.io.IOException("sin red")

        try {
            repositorio.obtener()
            fail("Debió lanzar ErrorDominio.SinConexion")
        } catch (e: ErrorDominio.SinConexion) {
            // esperado
        }
    }
}
