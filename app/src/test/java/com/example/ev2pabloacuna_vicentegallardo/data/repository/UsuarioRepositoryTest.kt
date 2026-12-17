package com.example.ev2pabloacuna_vicentegallardo.data.repository

import com.example.ev2pabloacuna_vicentegallardo.data.remote.UsuarioApi
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.CambioClaveRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.CambioRolRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.LoginRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.MensajeDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.PerfilRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RecuperacionResponseDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RecuperarRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RegistroRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RestablecerRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.UsuarioResponseDto
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SESION_EXPIRADA
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Rol
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

/** Pruebas del repositorio de usuarios: sesión, recuperación, perfil y administración (API mockeada). */
class UsuarioRepositoryTest {

    private val api = mockk<UsuarioApi>()
    private val sesion = SesionManager()
    private val repositorio = UsuarioRepository(api, sesion)

    private val respuesta = UsuarioResponseDto(id = 1L, nombre = "Alumno Demo", correo = "alumno@demo.cl", rol = "SOLICITANTE")

    // ---------------- Sesión ----------------

    @Test
    fun loginCorrectoIniciaLaSesionConElRol() = runTest {
        coEvery { api.login(LoginRequestDto("alumno@demo.cl", "demo123")) } returns respuesta

        val usuario = repositorio.login("  alumno@demo.cl ", "demo123")   // el correo se envía sin espacios

        assertEquals(1L, usuario.id)
        assertEquals(Rol.Solicitante, usuario.rol)
        assertEquals(usuario, sesion.usuarioActual)
    }

    @Test
    fun loginRechazadoNoIniciaSesion() = runTest {
        coEvery { api.login(any()) } throws DatosDePrueba.errorHttp(401)

        try {
            repositorio.login("alumno@demo.cl", "mala")
            fail("Debió lanzar ErrorDominio.NoAutorizado")
        } catch (e: ErrorDominio.NoAutorizado) {
            // esperado: el 401 del servidor llega como error del dominio
        }
        assertNull(sesion.usuarioActual)
    }

    @Test
    fun registrarEnviaLosDatosYNoIniciaSesion() = runTest {
        coEvery { api.registrar(any()) } returns respuesta.copy(id = 7L, nombre = "Ana", correo = "ana@demo.cl")

        val creado = repositorio.registrar(" Ana ", " ana@demo.cl ", "clave123")

        assertEquals(7L, creado.id)
        coVerify { api.registrar(RegistroRequestDto("Ana", "ana@demo.cl", "clave123")) }
        assertNull(sesion.usuarioActual)
    }

    @Test
    fun registrarConCorreoRepetidoEsConflicto() = runTest {
        coEvery { api.registrar(any()) } throws DatosDePrueba.errorHttp(409, "{\"mensaje\":\"Ese correo ya está registrado\"}")

        try {
            repositorio.registrar("Ana", "alumno@demo.cl", "clave123")
            fail("Debió lanzar ErrorDominio.Conflicto")
        } catch (e: ErrorDominio.Conflicto) {
            assertEquals("Ese correo ya está registrado", e.message)
        }
    }

    @Test
    fun cerrarSesionLimpiaElUsuario() = runTest {
        sesion.iniciar(DatosDePrueba.usuario)

        repositorio.cerrarSesion()

        assertNull(sesion.usuarioActual)
        assertNull(sesion.usuario.value)
    }

    // ---------------- Recuperación de clave ----------------

    @Test
    fun solicitarRecuperacionDevuelveElCodigo() = runTest {
        coEvery { api.recuperar(RecuperarRequestDto("alumno@demo.cl")) } returns RecuperacionResponseDto("ok", "123456", 15)

        val codigo = repositorio.solicitarRecuperacion(" alumno@demo.cl ")

        assertEquals("123456", codigo.codigo)
        assertEquals(15, codigo.minutosVigencia)
    }

    @Test
    fun restablecerEnviaCorreoCodigoYClaveNueva() = runTest {
        coEvery { api.restablecer(any()) } returns MensajeDto("Clave actualizada")

        repositorio.restablecerClave(" alumno@demo.cl", " 123456 ", "nueva123")

        coVerify { api.restablecer(RestablecerRequestDto("alumno@demo.cl", "123456", "nueva123")) }
    }

    @Test
    fun restablecerConCodigoVencidoEsConflicto() = runTest {
        coEvery { api.restablecer(any()) } throws DatosDePrueba.errorHttp(409, "{\"mensaje\":\"El código no es válido o ya venció\"}")

        try {
            repositorio.restablecerClave("alumno@demo.cl", "123456", "nueva123")
            fail("Debió lanzar Conflicto")
        } catch (e: ErrorDominio.Conflicto) {
            assertEquals("El código no es válido o ya venció", e.message)
        }
    }

    // ---------------- Perfil ----------------

    @Test
    fun actualizarPerfilUsaElIdDeLaSesionYLaActualiza() = runTest {
        sesion.iniciar(DatosDePrueba.usuario)
        coEvery { api.actualizarPerfil(1L, PerfilRequestDto("Ana Soto", "ana@demo.cl")) } returns
            respuesta.copy(nombre = "Ana Soto", correo = "ana@demo.cl")

        val actualizado = repositorio.actualizarPerfil(" Ana Soto ", " ana@demo.cl ")

        assertEquals("Ana Soto", actualizado.nombre)
        assertEquals("Ana Soto", sesion.usuarioActual?.nombre)    // el menú ve el nombre nuevo
    }

    @Test
    fun sinSesionNoSePuedeEditarElPerfil() = runTest {
        try {
            repositorio.actualizarPerfil("Ana", "ana@demo.cl")
            fail("Debió lanzar NoAutorizado")
        } catch (e: ErrorDominio.NoAutorizado) {
            assertEquals(MENSAJE_SESION_EXPIRADA, e.message)
        }
    }

    @Test
    fun cambiarClaveCorrectaNoLanzaNada() = runTest {
        sesion.iniciar(DatosDePrueba.usuario)
        coEvery { api.cambiarClave(1L, CambioClaveRequestDto("demo123", "nueva123")) } returns DatosDePrueba.respuestaVacia(204)

        repositorio.cambiarClave("demo123", "nueva123")

        coVerify { api.cambiarClave(1L, any()) }
    }

    @Test
    fun cambiarClaveConLaActualIncorrectaEsConflicto() = runTest {
        sesion.iniciar(DatosDePrueba.usuario)
        coEvery { api.cambiarClave(any(), any()) } returns
            DatosDePrueba.respuestaVacia(409, "{\"mensaje\":\"La clave actual no es correcta\"}")

        try {
            repositorio.cambiarClave("mala", "nueva123")
            fail("Debió lanzar Conflicto")
        } catch (e: ErrorDominio.Conflicto) {
            assertEquals("La clave actual no es correcta", e.message)
        }
    }

    // ---------------- Administración ----------------

    @Test
    fun listarTecnicosPideSoloElRolTecnico() = runTest {
        coEvery { api.listar("TECNICO") } returns listOf(UsuarioResponseDto(2L, "Técnico Demo", "tecnico@demo.cl", "TECNICO"))

        val tecnicos = repositorio.listarTecnicos()

        assertEquals(Rol.Tecnico, tecnicos.single().rol)
    }

    @Test
    fun listarUsuariosPideTodos() = runTest {
        coEvery { api.listar(null) } returns listOf(respuesta, UsuarioResponseDto(4L, "Admin", "admin@demo.cl", "ADMIN"))

        assertEquals(2, repositorio.listarUsuarios().size)
    }

    @Test
    fun cambiarRolEnviaElCodigoDelRol() = runTest {
        coEvery { api.cambiarRol(1L, CambioRolRequestDto("SUPERVISOR")) } returns respuesta.copy(rol = "SUPERVISOR")

        assertEquals(Rol.Supervisor, repositorio.cambiarRol(1L, Rol.Supervisor).rol)
    }

    @Test
    fun eliminarUsuarioSinPermisoEsSinPermiso() = runTest {
        coEvery { api.eliminar(1L) } returns DatosDePrueba.respuestaVacia(403)

        try {
            repositorio.eliminarUsuario(1L)
            fail("Debió lanzar SinPermiso")
        } catch (e: ErrorDominio.SinPermiso) {
            // esperado
        }
    }

    @Test
    fun eliminarUsuarioConfirmado() = runTest {
        coEvery { api.eliminar(1L) } returns DatosDePrueba.respuestaVacia(204)

        repositorio.eliminarUsuario(1L)

        coVerify { api.eliminar(1L) }
    }
}
