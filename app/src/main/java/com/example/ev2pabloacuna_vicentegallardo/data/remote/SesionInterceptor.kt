package com.example.ev2pabloacuna_vicentegallardo.data.remote

import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Agrega a CADA petición quién la hace: X-Usuario-Id y X-Rol (si hay sesión iniciada).
 * Así los repositorios no tienen que pasar el usuario en cada llamada, y los microservicios
 * aplican los permisos de cada rol (403 si el rol no puede hacer esa acción).
 */
class SesionInterceptor(private val sesion: SesionManager) : Interceptor {

    companion object {
        const val ENCABEZADO_USUARIO = "X-Usuario-Id"
        const val ENCABEZADO_ROL = "X-Rol"
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val usuario = sesion.usuarioActual ?: return chain.proceed(chain.request())

        val conSesion = chain.request().newBuilder()
            .header(ENCABEZADO_USUARIO, usuario.id.toString())
            .header(ENCABEZADO_ROL, usuario.rol.codigo)
            .build()
        return chain.proceed(conSesion)
    }
}
