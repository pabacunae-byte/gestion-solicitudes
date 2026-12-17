package com.example.ev2pabloacuna_vicentegallardo.data.repository

import com.example.ev2pabloacuna_vicentegallardo.data.local.SolicitudDao
import com.example.ev2pabloacuna_vicentegallardo.data.local.toDomain
import com.example.ev2pabloacuna_vicentegallardo.data.remote.SolicitudApi
import com.example.ev2pabloacuna_vicentegallardo.data.remote.aErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.AsignacionDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.CambioEstadoDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.SolicitudResponseDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.llamadaRemota
import com.example.ev2pabloacuna_vicentegallardo.data.remote.toDomain
import com.example.ev2pabloacuna_vicentegallardo.data.remote.toEntity
import com.example.ev2pabloacuna_vicentegallardo.data.remote.toRequestDto
import com.example.ev2pabloacuna_vicentegallardo.domain.error.ErrorDominio
import com.example.ev2pabloacuna_vicentegallardo.domain.model.DatosSolicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Solicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException

/**
 * Única puerta de acceso a los datos de solicitudes para los ViewModels.
 *
 * ALMACENAMIENTO LOCAL vs EXTERNO:
 *  - EXTERNO (MySQL del microservicio) = la fuente de verdad. Toda operación (crear, editar,
 *    cambiar estado, asignar, eliminar) se hace PRIMERO allá.
 *  - LOCAL (Room) = caché de lo que el servidor le mostró al usuario. Las pantallas OBSERVAN
 *    Room: se actualizan solas y siguen mostrando datos si se cae la conexión.
 *
 * Si el servidor falla, se lanza un ErrorDominio (SinConexion, SinPermiso, Conflicto...):
 * el ViewModel lo recibe sin saber nada de Retrofit ni de códigos HTTP.
 */
class SolicitudRepository(
    private val api: SolicitudApi,
    private val dao: SolicitudDao
) {

    /**
     * Solicitudes que le corresponden al usuario según su rol (propias / asignadas / todas).
     * El filtro es polimórfico: cada Rol decide con puedeVer(), igual que el servidor.
     */
    fun observar(usuario: Usuario): Flow<List<Solicitud>> =
        dao.observarTodas().map { lista ->
            lista.map { it.toDomain() }.filter { usuario.rol.puedeVer(it, usuario.id) }
        }

    /** Una solicitud (para el detalle). Emite null si se elimina. */
    fun observarPorId(id: Long): Flow<Solicitud?> = dao.observarPorId(id).map { it?.toDomain() }

    /** GET /api/solicitudes → reemplaza la caché local con lo que el servidor devuelve para este rol. */
    suspend fun refrescar() {
        val remotas = llamadaRemota { api.listar() }
        dao.reemplazarTodas(remotas.map { it.toEntity() })
    }

    /** Lee desde la caché local (para abrir el formulario de edición al instante). */
    suspend fun obtener(id: Long): Solicitud? = dao.obtenerPorId(id)?.toDomain()

    /** POST /api/solicitudes (solo SOLICITANTE). */
    suspend fun crear(datos: DatosSolicitud): Solicitud =
        guardarEnCache(llamadaRemota { api.crear(datos.toRequestDto()) })

    /** PUT /api/solicitudes/{id} (el solicitante, mientras está "Recibida"). */
    suspend fun actualizar(id: Long, datos: DatosSolicitud): Solicitud =
        guardarEnCache(llamadaRemota { api.actualizar(id, datos.toRequestDto()) })

    /** PATCH /api/solicitudes/{id}/estado (técnico asignado, supervisor o admin). */
    suspend fun cambiarEstado(id: Long, estado: String): Solicitud =
        guardarEnCache(llamadaRemota { api.cambiarEstado(id, CambioEstadoDto(estado)) })

    /** PATCH /api/solicitudes/{id}/asignacion (supervisor o admin). */
    suspend fun asignarTecnico(id: Long, tecnico: Usuario): Solicitud =
        guardarEnCache(llamadaRemota { api.asignar(id, AsignacionDto(tecnico.id, tecnico.nombre)) })

    /**
     * DELETE /api/solicitudes/{id} → solo si el servidor confirma, se borra de la caché.
     * Si el servidor dice que ya no existe (404), también se quita de la caché y se avisa.
     */
    suspend fun eliminar(id: Long) {
        try {
            val respuesta = llamadaRemota { api.eliminar(id) }
            if (!respuesta.isSuccessful) {
                throw HttpException(respuesta).aErrorDominio()
            }
            dao.eliminarPorId(id)
        } catch (e: ErrorDominio.NoEncontrado) {
            dao.eliminarPorId(id)
            throw e
        }
    }

    /** Al cerrar sesión se borra la caché: el siguiente usuario no debe ver datos ajenos. */
    suspend fun limpiarCache() {
        dao.eliminarTodas()
    }

    private suspend fun guardarEnCache(respuesta: SolicitudResponseDto): Solicitud {
        dao.guardar(respuesta.toEntity())
        return respuesta.toDomain()
    }
}
