package com.example.ev2pabloacuna_vicentegallardo.data.remote

import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** El interceptor debe agregar quién hace la petición solo cuando hay sesión. */
class SesionInterceptorTest {

    private val sesion = SesionManager()
    private val interceptor = SesionInterceptor(sesion)
    private val cadena = mockk<Interceptor.Chain>()
    private val enviada = slot<Request>()

    init {
        every { cadena.request() } returns Request.Builder().url("http://10.0.2.2:8081/api/solicitudes").build()
        every { cadena.proceed(capture(enviada)) } returns mockk<Response>()
    }

    @Test
    fun conSesionAgregaIdYRol() {
        sesion.iniciar(DatosDePrueba.tecnico)

        interceptor.intercept(cadena)

        assertEquals("2", enviada.captured.header(SesionInterceptor.ENCABEZADO_USUARIO))
        assertEquals("TECNICO", enviada.captured.header(SesionInterceptor.ENCABEZADO_ROL))
    }

    @Test
    fun sinSesionLaPeticionVaSinEncabezados() {
        interceptor.intercept(cadena)

        assertNull(enviada.captured.header(SesionInterceptor.ENCABEZADO_USUARIO))
        assertNull(enviada.captured.header(SesionInterceptor.ENCABEZADO_ROL))
    }
}
