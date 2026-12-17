package com.example.ev2pabloacuna_vicentegallardo.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ev2pabloacuna_vicentegallardo.di.AppContainer
import com.example.ev2pabloacuna_vicentegallardo.ui.detalle.DetalleSolicitudScreen
import com.example.ev2pabloacuna_vicentegallardo.ui.detalle.DetalleSolicitudViewModel
import com.example.ev2pabloacuna_vicentegallardo.ui.fabricaDe
import com.example.ev2pabloacuna_vicentegallardo.ui.indicadores.IndicadoresScreen
import com.example.ev2pabloacuna_vicentegallardo.ui.indicadores.IndicadoresViewModel
import com.example.ev2pabloacuna_vicentegallardo.ui.login.LoginScreen
import com.example.ev2pabloacuna_vicentegallardo.ui.login.LoginViewModel
import com.example.ev2pabloacuna_vicentegallardo.ui.menu.MenuScreen
import com.example.ev2pabloacuna_vicentegallardo.ui.menu.MenuViewModel
import com.example.ev2pabloacuna_vicentegallardo.ui.perfil.PerfilScreen
import com.example.ev2pabloacuna_vicentegallardo.ui.perfil.PerfilViewModel
import com.example.ev2pabloacuna_vicentegallardo.ui.recuperar.RecuperarClaveScreen
import com.example.ev2pabloacuna_vicentegallardo.ui.recuperar.RecuperarClaveViewModel
import com.example.ev2pabloacuna_vicentegallardo.ui.registro.RegistroScreen
import com.example.ev2pabloacuna_vicentegallardo.ui.registro.RegistroViewModel
import com.example.ev2pabloacuna_vicentegallardo.ui.solicitud.ListaSolicitudesScreen
import com.example.ev2pabloacuna_vicentegallardo.ui.solicitud.ListaSolicitudesViewModel
import com.example.ev2pabloacuna_vicentegallardo.ui.solicitud.SolicitudFormScreen
import com.example.ev2pabloacuna_vicentegallardo.ui.solicitud.SolicitudFormViewModel
import com.example.ev2pabloacuna_vicentegallardo.ui.usuarios.AdminUsuariosScreen
import com.example.ev2pabloacuna_vicentegallardo.ui.usuarios.AdminUsuariosViewModel

/**
 * Secuencia:
 *   Login (↔ Registro, ↔ Recuperar clave) → Menú → Lista → Detalle → Formulario (editar)
 *                                                  → Lista → Formulario (nueva)
 *                                          → Indicadores (API externa)
 *                                          → Mi perfil
 *                                          → Gestionar usuarios (solo administrador)
 *
 * MVVM: cada pantalla tiene SU propio ViewModel, creado aquí con viewModel(factory = ...).
 * Ese ViewModel vive mientras su pantalla está en la pila de navegación y sobrevive a la rotación.
 * La navegación solo decide a qué pantalla ir; no toca repositorios ni la sesión.
 */
object Rutas {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val MENU = "menu"
    const val LISTA = "lista"
    const val INDICADORES = "indicadores"
    const val PERFIL = "perfil"
    const val USUARIOS = "usuarios"

    /** Recuperar clave, con el correo que el usuario ya había escrito en el login (opcional). */
    const val ARG_CORREO = "correo"
    const val RECUPERAR = "recuperar?$ARG_CORREO={$ARG_CORREO}"
    fun recuperar(correo: String) = "recuperar?$ARG_CORREO=${Uri.encode(correo)}"

    /** Detalle de una solicitud (id obligatorio). */
    const val DETALLE = "detalle/{id}"
    fun detalle(id: Long) = "detalle/$id"

    /** Formulario con argumento opcional: sin id = nueva solicitud; con id = editar esa solicitud. */
    const val ARG_ID = "id"
    const val FORM = "form?$ARG_ID={$ARG_ID}"
    fun formNueva() = "form"
    fun formEdicion(id: Long) = "form?$ARG_ID=$id"
}

/** Claves para devolverle al login el correo de la cuenta creada o de la clave recuperada. */
private const val CLAVE_CORREO_REGISTRADO = "correoRegistrado"
private const val CLAVE_CORREO_RECUPERADO = "correoRecuperado"

private const val DURACION_TRANSICION = 350

/** Vuelve atrás solo si la pantalla que lo pide sigue siendo la actual (evita dobles toques). */
private fun NavController.volverDesde(ruta: String) {
    if (currentDestination?.route == ruta) popBackStack()
}

@Composable
fun AppNavigation(contenedor: AppContainer) {
    val nav = rememberNavController()

    NavHost(
        navController = nav,
        startDestination = Rutas.LOGIN,
        // Animación de transición entre pantallas: desliza + fundido.
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(DURACION_TRANSICION)
            ) + fadeIn(animationSpec = tween(DURACION_TRANSICION))
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(DURACION_TRANSICION)
            ) + fadeOut(animationSpec = tween(DURACION_TRANSICION))
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(DURACION_TRANSICION)
            ) + fadeIn(animationSpec = tween(DURACION_TRANSICION))
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(DURACION_TRANSICION)
            ) + fadeOut(animationSpec = tween(DURACION_TRANSICION))
        }
    ) {
        composable(Rutas.LOGIN) { entrada ->
            val loginVm: LoginViewModel = viewModel(
                factory = fabricaDe { LoginViewModel(contenedor.usuarioRepository) }
            )

            // Si se vuelve desde "Crear cuenta", llega el correo registrado y se le avisa al ViewModel
            val correoRegistrado by entrada.savedStateHandle
                .getStateFlow<String?>(CLAVE_CORREO_REGISTRADO, null)
                .collectAsState()
            LaunchedEffect(correoRegistrado) {
                correoRegistrado?.let { correo ->
                    loginVm.onCuentaCreada(correo)
                    entrada.savedStateHandle[CLAVE_CORREO_REGISTRADO] = null
                }
            }
            // Si se vuelve desde "Recuperar clave" con la clave ya cambiada
            val correoRecuperado by entrada.savedStateHandle
                .getStateFlow<String?>(CLAVE_CORREO_RECUPERADO, null)
                .collectAsState()
            LaunchedEffect(correoRecuperado) {
                correoRecuperado?.let { correo ->
                    loginVm.onClaveRestablecida(correo)
                    entrada.savedStateHandle[CLAVE_CORREO_RECUPERADO] = null
                }
            }

            LoginScreen(
                viewModel = loginVm,
                onLoginExitoso = {
                    nav.navigate(Rutas.MENU) {
                        popUpTo(Rutas.LOGIN) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onCrearCuenta = { nav.navigate(Rutas.REGISTRO) { launchSingleTop = true } },
                onOlvideClave = { correo -> nav.navigate(Rutas.recuperar(correo)) { launchSingleTop = true } }
            )
        }

        composable(
            route = Rutas.RECUPERAR,
            arguments = listOf(
                navArgument(Rutas.ARG_CORREO) {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { entrada ->
            val correoInicial = entrada.arguments?.getString(Rutas.ARG_CORREO).orEmpty()
            val recuperarVm: RecuperarClaveViewModel = viewModel(
                factory = fabricaDe {
                    RecuperarClaveViewModel(contenedor.usuarioRepository, contenedor.notificador, correoInicial)
                }
            )
            RecuperarClaveScreen(
                viewModel = recuperarVm,
                onClaveRestablecida = { correo ->
                    nav.previousBackStackEntry?.savedStateHandle?.set(CLAVE_CORREO_RECUPERADO, correo)
                    nav.volverDesde(Rutas.RECUPERAR)
                },
                onVolver = { nav.volverDesde(Rutas.RECUPERAR) }
            )
        }

        composable(Rutas.REGISTRO) {
            val registroVm: RegistroViewModel = viewModel(
                factory = fabricaDe { RegistroViewModel(contenedor.usuarioRepository) }
            )
            RegistroScreen(
                viewModel = registroVm,
                onRegistrado = { correo ->
                    nav.previousBackStackEntry?.savedStateHandle?.set(CLAVE_CORREO_REGISTRADO, correo)
                    nav.volverDesde(Rutas.REGISTRO)
                },
                onVolver = { nav.volverDesde(Rutas.REGISTRO) }
            )
        }

        composable(Rutas.MENU) {
            val menuVm: MenuViewModel = viewModel(
                factory = fabricaDe {
                    MenuViewModel(
                        sesion = contenedor.sesion,
                        solicitudRepository = contenedor.solicitudRepository,
                        usuarioRepository = contenedor.usuarioRepository,
                        permisoNotificaciones = contenedor.permisoNotificaciones
                    )
                }
            )
            MenuScreen(
                viewModel = menuVm,
                onSolicitudes = { nav.navigate(Rutas.LISTA) { launchSingleTop = true } },
                onNuevaSolicitud = {
                    // Se pasa por la lista para que, al guardar, el usuario vuelva a ella y vea la confirmación.
                    nav.navigate(Rutas.LISTA) { launchSingleTop = true }
                    nav.navigate(Rutas.formNueva())
                },
                onIndicadores = { nav.navigate(Rutas.INDICADORES) { launchSingleTop = true } },
                onPerfil = { nav.navigate(Rutas.PERFIL) { launchSingleTop = true } },
                onUsuarios = { nav.navigate(Rutas.USUARIOS) { launchSingleTop = true } },
                onSesionCerrada = {
                    nav.navigate(Rutas.LOGIN) { popUpTo(Rutas.MENU) { inclusive = true } }
                }
            )
        }

        composable(Rutas.LISTA) {
            val listaVm: ListaSolicitudesViewModel = viewModel(
                factory = fabricaDe {
                    ListaSolicitudesViewModel(
                        repositorio = contenedor.solicitudRepository,
                        sesion = contenedor.sesion,
                        mensajesUi = contenedor.mensajesUi
                    )
                }
            )
            ListaSolicitudesScreen(
                viewModel = listaVm,
                onNueva = { nav.navigate(Rutas.formNueva()) },
                onSeleccionar = { id -> nav.navigate(Rutas.detalle(id)) },
                onVolver = { nav.volverDesde(Rutas.LISTA) }
            )
        }

        composable(
            route = Rutas.DETALLE,
            arguments = listOf(navArgument(Rutas.ARG_ID) { type = NavType.LongType })
        ) { entrada ->
            val idSolicitud = entrada.arguments?.getLong(Rutas.ARG_ID) ?: -1L
            val detalleVm: DetalleSolicitudViewModel = viewModel(
                factory = fabricaDe {
                    DetalleSolicitudViewModel(
                        repositorio = contenedor.solicitudRepository,
                        usuarioRepository = contenedor.usuarioRepository,
                        sesion = contenedor.sesion,
                        mensajesUi = contenedor.mensajesUi,
                        idSolicitud = idSolicitud
                    )
                }
            )
            DetalleSolicitudScreen(
                viewModel = detalleVm,
                onEditar = { id -> nav.navigate(Rutas.formEdicion(id)) },
                onCerrar = { nav.volverDesde(Rutas.DETALLE) },
                onVolver = { nav.volverDesde(Rutas.DETALLE) }
            )
        }

        composable(
            route = Rutas.FORM,
            arguments = listOf(
                navArgument(Rutas.ARG_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { entrada ->
            // -1 (o sin argumento) significa "solicitud nueva"
            val idSolicitud = entrada.arguments?.getLong(Rutas.ARG_ID)?.takeIf { it > 0 }
            val formVm: SolicitudFormViewModel = viewModel(
                factory = fabricaDe {
                    SolicitudFormViewModel(
                        repositorio = contenedor.solicitudRepository,
                        notificador = contenedor.notificador,
                        sesion = contenedor.sesion,
                        mensajesUi = contenedor.mensajesUi,
                        gestorEvidencias = contenedor.gestorEvidencias,
                        servicioUbicacion = contenedor.servicioUbicacion,
                        idSolicitud = idSolicitud
                    )
                }
            )
            SolicitudFormScreen(
                viewModel = formVm,
                onGuardado = { nav.volverDesde(Rutas.FORM) },
                onVolver = { nav.volverDesde(Rutas.FORM) }
            )
        }

        composable(Rutas.INDICADORES) {
            val indicadoresVm: IndicadoresViewModel = viewModel(
                factory = fabricaDe { IndicadoresViewModel(contenedor.indicadoresRepository) }
            )
            IndicadoresScreen(
                viewModel = indicadoresVm,
                onVolver = { nav.volverDesde(Rutas.INDICADORES) }
            )
        }

        composable(Rutas.PERFIL) {
            val perfilVm: PerfilViewModel = viewModel(
                factory = fabricaDe { PerfilViewModel(contenedor.usuarioRepository, contenedor.sesion) }
            )
            PerfilScreen(viewModel = perfilVm, onVolver = { nav.volverDesde(Rutas.PERFIL) })
        }

        composable(Rutas.USUARIOS) {
            val usuariosVm: AdminUsuariosViewModel = viewModel(
                factory = fabricaDe { AdminUsuariosViewModel(contenedor.usuarioRepository, contenedor.sesion) }
            )
            AdminUsuariosScreen(viewModel = usuariosVm, onVolver = { nav.volverDesde(Rutas.USUARIOS) })
        }
    }
}
