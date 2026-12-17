package com.example.ev2pabloacuna_vicentegallardo.data.repository

import com.example.ev2pabloacuna_vicentegallardo.data.remote.UsuarioApi
import com.example.ev2pabloacuna_vicentegallardo.data.remote.aErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.CambioClaveRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.CambioRolRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.LoginRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.PerfilRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RecuperarRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RegistroRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RestablecerRequestDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.llamadaRemota
import com.example.ev2pabloacuna_vicentegallardo.data.remote.toDomain
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.error.MENSAJE_SESION_EXPIRADA
import com.example.ev2pabloacuna_vicentegallardo.domain.model.CodigoRecuperacion
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Rol
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario
import retrofit2.HttpException
import retrofit2.Response

/**
 * Acceso al microservicio de usuarios + manejo de la sesión activa.
 * Los errores de red se entregan como ErrorDominio (ej. NoAutorizado si la clave es incorrecta).
 */
class UsuarioRepository(
    private val api: UsuarioApi,
    private val sesion: SesionManager
) {

    // ------------------------------------------------------------------ sesión

    /** POST /api/auth/login. Si el servidor acepta, deja al usuario (con su rol) como sesión activa. */
    suspend fun login(correo: String, clave: String): Usuario {
        val usuario = llamadaRemota { api.login(LoginRequestDto(correo.trim(), clave)) }.toDomain()
        sesion.iniciar(usuario)
        return usuario
    }

    /** POST /api/usuarios. Crea la cuenta como SOLICITANTE (no inicia sesión automáticamente). */
    suspend fun registrar(nombre: String, correo: String, clave: String): Usuario =
        llamadaRemota { api.registrar(RegistroRequestDto(nombre.trim(), correo.trim(), clave)) }.toDomain()

    fun cerrarSesion() {
        sesion.cerrar()
    }

    // ------------------------------------------------------------------ recuperación de clave

    /** POST /api/auth/recuperar → código de 6 dígitos (simulación del correo). */
    suspend fun solicitarRecuperacion(correo: String): CodigoRecuperacion =
        llamadaRemota { api.recuperar(RecuperarRequestDto(correo.trim())) }.toDomain()

    /** POST /api/auth/restablecer → cambia la clave si el código es correcto y no venció. */
    suspend fun restablecerClave(correo: String, codigo: String, claveNueva: String) {
        llamadaRemota { api.restablecer(RestablecerRequestDto(correo.trim(), codigo.trim(), claveNueva)) }
    }

    // ------------------------------------------------------------------ perfil (usuario conectado)

    /** PUT /api/usuarios/{id}/perfil → también actualiza los datos de la sesión. */
    suspend fun actualizarPerfil(nombre: String, correo: String): Usuario {
        val actual = usuarioActual()
        val actualizado = llamadaRemota {
            api.actualizarPerfil(actual.id, PerfilRequestDto(nombre.trim(), correo.trim()))
        }.toDomain()
        sesion.iniciar(actualizado)
        return actualizado
    }

    /** PUT /api/usuarios/{id}/clave (204). */
    suspend fun cambiarClave(claveActual: String, claveNueva: String) {
        val actual = usuarioActual()
        exigirExito(llamadaRemota { api.cambiarClave(actual.id, CambioClaveRequestDto(claveActual, claveNueva)) })
    }

    // ------------------------------------------------------------------ supervisor / administrador

    /** Todos los usuarios (pantalla de administración, solo ADMIN). */
    suspend fun listarUsuarios(): List<Usuario> =
        llamadaRemota { api.listar(null) }.map { it.toDomain() }

    /** Técnicos disponibles para asignar (SUPERVISOR o ADMIN). */
    suspend fun listarTecnicos(): List<Usuario> =
        llamadaRemota { api.listar(Rol.Tecnico.codigo) }.map { it.toDomain() }

    suspend fun cambiarRol(idUsuario: Long, rol: Rol): Usuario =
        llamadaRemota { api.cambiarRol(idUsuario, CambioRolRequestDto(rol.codigo)) }.toDomain()

    suspend fun eliminarUsuario(idUsuario: Long) {
        exigirExito(llamadaRemota { api.eliminar(idUsuario) })
    }

    // ------------------------------------------------------------------ apoyo

    private fun usuarioActual(): Usuario =
        sesion.usuarioActual ?: throw ErrorDominio.NoAutorizado(MENSAJE_SESION_EXPIRADA)

    /** Para respuestas 204 sin cuerpo: si el código no es 2xx se lanza el error del dominio. */
    private fun exigirExito(respuesta: Response<Unit>) {
        if (!respuesta.isSuccessful) throw HttpException(respuesta).aErrorDominio()
    }
}
