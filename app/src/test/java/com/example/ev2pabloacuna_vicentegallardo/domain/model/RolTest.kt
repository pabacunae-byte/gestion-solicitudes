package com.example.ev2pabloacuna_vicentegallardo.domain.model

import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de los permisos de cada rol (POO: cada subclase sobrescribe las reglas).
 * Solicitudes de ejemplo: del alumno (id 1), asignada al técnico (id 2).
 */
class RolTest {

    private val recibida = DatosDePrueba.solicitud(estado = Catalogos.ESTADO_RECIBIDA, usuarioId = 1L, tecnicoId = 2L)
    private val enProceso = DatosDePrueba.solicitud(estado = Catalogos.ESTADO_EN_PROCESO, usuarioId = 1L, tecnicoId = 2L)
    private val cerrada = DatosDePrueba.solicitud(estado = Catalogos.ESTADO_CERRADA, usuarioId = 1L, tecnicoId = 2L)
    private val ajena = DatosDePrueba.solicitud(usuarioId = 9L, tecnicoId = 8L)

    // ---------------- Polimorfismo: la misma pregunta, distinta respuesta según el rol ----------------

    @Test
    fun cadaRolVeLoQueLeCorresponde() {
        assertTrue(Rol.Solicitante.puedeVer(recibida, 1L))
        assertFalse(Rol.Solicitante.puedeVer(ajena, 1L))
        assertTrue(Rol.Tecnico.puedeVer(recibida, 2L))
        assertFalse(Rol.Tecnico.puedeVer(ajena, 2L))
        assertTrue(Rol.Supervisor.puedeVer(ajena, 3L))
        assertTrue(Rol.Administrador.puedeVer(ajena, 4L))
    }

    @Test
    fun cadaRolTieneSuTituloDeLista() {
        val titulos = Rol.todos.map { it.tituloLista }

        assertEquals(listOf("Mis solicitudes", "Solicitudes asignadas", "Todas las solicitudes", "Todas las solicitudes"), titulos)
    }

    @Test
    fun soloElSolicitanteCreaYSoloElAdminGestionaUsuarios() {
        assertEquals(listOf(true, false, false, false), Rol.todos.map { it.puedeCrearSolicitudes })
        assertEquals(listOf(false, false, false, true), Rol.todos.map { it.puedeGestionarUsuarios })
        assertEquals(listOf(false, false, true, true), Rol.todos.map { it.puedeAsignarTecnicos })
    }

    // ---------------- Solicitante ----------------

    @Test
    fun elSolicitanteEditaYEliminaLasSuyasSoloSiSiguenRecibidas() {
        assertTrue(Rol.Solicitante.puedeEditar(recibida, 1L))
        assertTrue(Rol.Solicitante.puedeEliminar(recibida, 1L))
        assertFalse(Rol.Solicitante.puedeEditar(enProceso, 1L))
        assertFalse(Rol.Solicitante.puedeEliminar(enProceso, 1L))
        assertFalse(Rol.Solicitante.puedeEditar(ajena, 1L))
        assertFalse(Rol.Solicitante.puedeCambiarEstado(recibida, 1L))
    }

    // ---------------- Técnico ----------------

    @Test
    fun elTecnicoMueveSusAsignadasAEnProcesoOResueltaPeroNoLasCierra() {
        assertEquals(listOf("En proceso", "Resuelta"), Rol.Tecnico.estadosPermitidos(recibida, 2L))
        assertEquals(listOf("Resuelta"), Rol.Tecnico.estadosPermitidos(enProceso, 2L))   // no ofrece el estado actual
        assertFalse(Rol.Tecnico.estadosPermitidos(enProceso, 2L).contains(Catalogos.ESTADO_CERRADA))
    }

    @Test
    fun elTecnicoNoTocaLasNoAsignadasNiLasCerradas() {
        assertFalse(Rol.Tecnico.puedeCambiarEstado(ajena, 2L))
        assertFalse(Rol.Tecnico.puedeCambiarEstado(cerrada, 2L))
        assertFalse(Rol.Tecnico.puedeEditar(recibida, 2L))
        assertFalse(Rol.Tecnico.puedeAsignar(recibida))
    }

    // ---------------- Gestores (herencia: Supervisor y Administrador comparten reglas) ----------------

    private fun esGestor(rol: Rol): Boolean = rol is Rol.Gestor

    @Test
    fun supervisorYAdminHeredanDeGestor() {
        assertEquals(listOf(false, false, true, true), Rol.todos.map { esGestor(it) })
    }

    @Test
    fun losGestoresPuedenLlevarlaACualquierOtroEstadoIncluidoCerrar() {
        assertEquals(listOf("Recibida", "Resuelta", "Cerrada"), Rol.Supervisor.estadosPermitidos(enProceso, 3L))
        assertTrue(Rol.Supervisor.estadosPermitidos(cerrada, 3L).isEmpty())
    }

    @Test
    fun losGestoresAsignanMientrasNoEsteCerrada() {
        assertTrue(Rol.Supervisor.puedeAsignar(enProceso))
        assertFalse(Rol.Administrador.puedeAsignar(cerrada))
    }

    @Test
    fun soloElAdminEliminaCualquieraYElSupervisorNo() {
        assertTrue(Rol.Administrador.puedeEliminar(cerrada, 4L))
        assertFalse(Rol.Supervisor.puedeEliminar(recibida, 3L))
        assertFalse(Rol.Supervisor.puedeEditar(recibida, 3L))
    }

    // ---------------- Conversión desde el servidor ----------------

    @Test
    fun desdeCodigoReconoceLosCuatroRolesSinImportarMayusculas() {
        assertEquals(Rol.Solicitante, Rol.desdeCodigo("SOLICITANTE"))
        assertEquals(Rol.Tecnico, Rol.desdeCodigo("tecnico"))
        assertEquals(Rol.Supervisor, Rol.desdeCodigo(" Supervisor "))
        assertEquals(Rol.Administrador, Rol.desdeCodigo("ADMIN"))
    }

    @Test
    fun unCodigoDesconocidoONuloEsElRolConMenosPermisos() {
        assertEquals(Rol.Solicitante, Rol.desdeCodigo("CLIENTE"))
        assertEquals(Rol.Solicitante, Rol.desdeCodigo(null))
    }

    @Test
    fun toStringMuestraElNombre() {
        assertEquals("Técnico", Rol.Tecnico.toString())
    }
}
