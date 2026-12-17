package com.example.ev2pabloacuna_vicentegallardo.data.session

import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SesionManagerTest {

    @Test
    fun iniciarYCerrarSesion() {
        val sesion = SesionManager()
        assertNull(sesion.usuarioActual)

        sesion.iniciar(DatosDePrueba.usuario)
        assertEquals(DatosDePrueba.usuario, sesion.usuarioActual)
        assertEquals(DatosDePrueba.usuario, sesion.usuario.value)

        sesion.cerrar()
        assertNull(sesion.usuarioActual)
    }
}
