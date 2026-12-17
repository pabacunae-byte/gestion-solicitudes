package com.example.ev2pabloacuna_vicentegallardo.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pruebas del formato chileno de los indicadores económicos. */
class FormatoIndicadoresTest {

    @Test
    fun pesosConSeparadorDeMilesYDecimales() {
        assertEquals("$39.123,45", formatearValorIndicador(39123.45, "Pesos"))
    }

    @Test
    fun porcentajeConUnDecimal() {
        assertEquals("0,4%", formatearValorIndicador(0.4, "Porcentaje"))
    }

    @Test
    fun dolarConPrefijo() {
        assertEquals("US$ 95.000,00", formatearValorIndicador(95000.0, "Dólar"))
        assertEquals("US$ 1,50", formatearValorIndicador(1.5, "dolar"))
    }

    @Test
    fun unidadDesconocidaSoloElNumero() {
        assertEquals("10,00", formatearValorIndicador(10.0, "Otra"))
    }

    @Test
    fun fechaIsoAFormatoChileno() {
        assertEquals("30/11/2026", formatearFechaIso("2026-11-30T03:00:00.000Z"))
        assertEquals("-", formatearFechaIso(null))
        assertEquals("-", formatearFechaIso("2026"))
        assertEquals("-", formatearFechaIso("20261130xxxx"))
    }
}
