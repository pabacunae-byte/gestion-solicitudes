package com.example.ev2pabloacuna_vicentegallardo.domain.model

/**
 * ROLES DEL SISTEMA (POO: herencia + polimorfismo).
 *
 * Rol es una clase SELLADA (sealed): solo existen los roles declarados aquí.
 * Cada rol SOBRESCRIBE (override) las reglas que le corresponden, así el resto de la app
 * pregunta "¿puede este rol editar?" sin preguntar nunca "¿qué rol es?" (polimorfismo).
 *
 *            Rol (sealed, abstracta)
 *        ┌────────┼──────────────┐
 *   Solicitante  Tecnico     Gestor (abstracta: ve y gestiona TODAS)
 *                            ┌────┴────────┐
 *                       Supervisor    Administrador (+ gestiona usuarios y elimina)
 *
 * Las mismas reglas las aplica el microservicio (la app solo muestra/oculta botones;
 * el servidor es quien realmente autoriza).
 */
sealed class Rol(
    /** Valor que viaja al servidor (encabezado X-Rol) y se guarda en la base de datos. */
    val codigo: String,
    /** Nombre para mostrar en pantalla. */
    val nombre: String
) {

    /** Título de la lista de solicitudes de este rol. */
    abstract val tituloLista: String

    /** Qué solicitudes le corresponden a este rol (filtra la caché local igual que el servidor). */
    abstract fun puedeVer(solicitud: Solicitud, usuarioId: Long): Boolean

    open val puedeCrearSolicitudes: Boolean get() = false
    open val puedeAsignarTecnicos: Boolean get() = false
    open val puedeGestionarUsuarios: Boolean get() = false

    open fun puedeEditar(solicitud: Solicitud, usuarioId: Long): Boolean = false
    open fun puedeEliminar(solicitud: Solicitud, usuarioId: Long): Boolean = false

    /** Estados a los que este rol puede mover la solicitud (vacío = no puede cambiar el estado). */
    open fun estadosPermitidos(solicitud: Solicitud, usuarioId: Long): List<String> = emptyList()

    fun puedeCambiarEstado(solicitud: Solicitud, usuarioId: Long): Boolean =
        estadosPermitidos(solicitud, usuarioId).isNotEmpty()

    fun puedeAsignar(solicitud: Solicitud): Boolean =
        puedeAsignarTecnicos && solicitud.estado != Catalogos.ESTADO_CERRADA

    override fun toString(): String = nombre

    // ------------------------------------------------------------------ roles concretos

    /** Crea solicitudes y sigue las suyas. Solo edita/elimina mientras nadie las atiende. */
    object Solicitante : Rol("SOLICITANTE", "Solicitante") {
        override val tituloLista = "Mis solicitudes"
        override val puedeCrearSolicitudes get() = true

        override fun puedeVer(solicitud: Solicitud, usuarioId: Long) = solicitud.usuarioId == usuarioId

        override fun puedeEditar(solicitud: Solicitud, usuarioId: Long) =
            solicitud.usuarioId == usuarioId && solicitud.estado == Catalogos.ESTADO_RECIBIDA

        override fun puedeEliminar(solicitud: Solicitud, usuarioId: Long) = puedeEditar(solicitud, usuarioId)
    }

    /** Atiende las solicitudes que le asignan: las pasa a "En proceso" o "Resuelta" (no las cierra). */
    object Tecnico : Rol("TECNICO", "Técnico") {
        override val tituloLista = "Solicitudes asignadas"

        override fun puedeVer(solicitud: Solicitud, usuarioId: Long) = solicitud.tecnicoId == usuarioId

        override fun estadosPermitidos(solicitud: Solicitud, usuarioId: Long): List<String> =
            if (solicitud.tecnicoId != usuarioId || solicitud.estado == Catalogos.ESTADO_CERRADA) {
                emptyList()
            } else {
                listOf(Catalogos.ESTADO_EN_PROCESO, Catalogos.ESTADO_RESUELTA) - solicitud.estado
            }
    }

    /** Clase intermedia: lo que comparten Supervisor y Administrador (herencia de 2 niveles). */
    abstract class Gestor(codigo: String, nombre: String) : Rol(codigo, nombre) {
        override val tituloLista = "Todas las solicitudes"
        override val puedeAsignarTecnicos get() = true

        override fun puedeVer(solicitud: Solicitud, usuarioId: Long) = true

        /** Puede moverla a cualquier estado (incluido "Cerrada") mientras no esté cerrada. */
        override fun estadosPermitidos(solicitud: Solicitud, usuarioId: Long): List<String> =
            if (solicitud.estado == Catalogos.ESTADO_CERRADA) emptyList()
            else Catalogos.estados - solicitud.estado
    }

    object Supervisor : Gestor("SUPERVISOR", "Supervisor")

    /** Todo lo del supervisor + administra cuentas y puede eliminar cualquier solicitud. */
    object Administrador : Gestor("ADMIN", "Administrador") {
        override val puedeGestionarUsuarios get() = true

        override fun puedeEliminar(solicitud: Solicitud, usuarioId: Long) = true
    }

    companion object {
        /**
         * Se crea "by lazy" (la primera vez que se usa) a propósito: si se creara junto con la
         * clase Rol, los objetos Solicitante, Tecnico... todavía no existirían y la lista quedaría con nulls.
         */
        val todos: List<Rol> by lazy { listOf(Solicitante, Tecnico, Supervisor, Administrador) }

        /** Rol a partir del texto del servidor. Si llega algo desconocido, se asume el rol con menos permisos. */
        fun desdeCodigo(codigo: String?): Rol =
            todos.firstOrNull { it.codigo.equals(codigo?.trim(), ignoreCase = true) } ?: Solicitante
    }
}
