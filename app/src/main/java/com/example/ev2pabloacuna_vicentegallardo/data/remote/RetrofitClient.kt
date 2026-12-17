package com.example.ev2pabloacuna_vicentegallardo.data.remote

import com.example.ev2pabloacuna_vicentegallardo.BuildConfig
import com.example.ev2pabloacuna_vicentegallardo.data.session.SesionManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea los clientes Retrofit. Hay uno por servidor porque cada uno tiene su URL base:
 *  - solicitudes-service (microservicio propio)  → con los encabezados de sesión
 *  - usuarios-service    (microservicio propio)  → con los encabezados de sesión
 *  - mindicador.cl       (API externa)            → SIN datos del usuario (no se le envían)
 * "by lazy" hace que cada cliente se cree recién la primera vez que se usa.
 */
class RetrofitClient(sesion: SesionManager) {

    // Muestra en Logcat cada petición y respuesta (útil para la defensa: filtrar por "OkHttp")
    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    /** Cliente para la API externa: no lleva datos de la sesión. */
    private val clienteBase = OkHttpClient.Builder()
        .addInterceptor(logging)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    /** Cliente para los microservicios propios: agrega X-Usuario-Id y X-Rol. */
    private val clienteMicroservicios = clienteBase.newBuilder()
        .addInterceptor(SesionInterceptor(sesion))
        .build()

    private fun crear(urlBase: String, cliente: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(urlBase)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    val solicitudApi: SolicitudApi by lazy {
        crear(BuildConfig.API_SOLICITUDES_URL, clienteMicroservicios).create(SolicitudApi::class.java)
    }

    val usuarioApi: UsuarioApi by lazy {
        crear(BuildConfig.API_USUARIOS_URL, clienteMicroservicios).create(UsuarioApi::class.java)
    }

    val indicadoresApi: IndicadoresApi by lazy {
        crear(BuildConfig.API_INDICADORES_URL, clienteBase).create(IndicadoresApi::class.java)
    }
}
