package com.example.ev2pabloacuna_vicentegallardo.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UbicacionTest {

    private val plazaDeArmas = Ubicacion(-33.4378, -70.6505)

    @Test
    fun formateaConCincoDecimalesYPuntoDecimal() {
        assertEquals("-33.43780, -70.65050", plazaDeArmas.formatear())
    }

    @Test
    fun uriDeMapaIncluyeCoordenadasYEtiquetaSinParentesis() {
        assertEquals("geo:-33.4378,-70.6505?q=-33.4378,-70.6505(REQ-1)", plazaDeArmas.uriMapa("(REQ-1)"))
    }

    @Test
    fun validaLosRangosDeLatitudYLongitud() {
        assertTrue(plazaDeArmas.esValida)
        assertFalse(Ubicacion(-91.0, 0.0).esValida)
        assertFalse(Ubicacion(0.0, 181.0).esValida)
    }
}
