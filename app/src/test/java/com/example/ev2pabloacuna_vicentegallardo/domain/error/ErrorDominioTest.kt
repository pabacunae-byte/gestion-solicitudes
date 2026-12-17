package com.example.ev2pabloacuna_vicentegallardo.domain.error

import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorDominioTest {

    @Test
    fun elMensajeParaElUsuarioSaleDelErrorDelDominio() {
        assertEquals("Ese correo ya está registrado", mensajeDeError(ErrorDominio.Conflicto("Ese correo ya está registrado")))
        assertEquals(MENSAJE_SIN_CONEXION, mensajeDeError(ErrorDominio.SinConexion()))
        assertEquals(MENSAJE_ERROR_INESPERADO, mensajeDeError(ErrorDominio.Desconocido()))
        assertEquals("Error 500", mensajeDeError(ErrorDominio.Servidor(500, "Error 500")))
        assertEquals("No existe", mensajeDeError(ErrorDominio.NoEncontrado("No existe")))
        assertEquals("No autorizado", mensajeDeError(ErrorDominio.NoAutorizado("No autorizado")))
        assertEquals(MENSAJE_SIN_PERMISO, mensajeDeError(ErrorDominio.SinPermiso()))
        assertEquals("GPS apagado", mensajeDeError(ErrorDominio.UbicacionNoDisponible("GPS apagado")))
    }

    @Test
    fun unErrorQueNoEsDelDominioDaElMensajeGenerico() {
        assertEquals(MENSAJE_ERROR_INESPERADO, mensajeDeError(RuntimeException("detalle técnico")))
    }
}
