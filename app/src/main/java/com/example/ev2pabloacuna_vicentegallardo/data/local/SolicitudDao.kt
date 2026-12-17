package com.example.ev2pabloacuna_vicentegallardo.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Consultas a la tabla local. Es una clase abstracta (y no una interfaz) para poder tener
 * el método reemplazarTodas con @Transaction: borra y vuelve a insertar en un solo paso.
 */
@Dao
abstract class SolicitudDao {

    /** Las pantallas observan este Flow: Room emite de nuevo cada vez que cambia la tabla. */
    @Query("SELECT * FROM solicitudes ORDER BY id DESC")
    abstract fun observarTodas(): Flow<List<SolicitudEntity>>

    /** Para el detalle: se actualiza solo cuando la solicitud cambia (o emite null si se borra). */
    @Query("SELECT * FROM solicitudes WHERE id = :id")
    abstract fun observarPorId(id: Long): Flow<SolicitudEntity?>

    @Query("SELECT * FROM solicitudes WHERE id = :id")
    abstract suspend fun obtenerPorId(id: Long): SolicitudEntity?

    /** Inserta o, si ya existe ese id, actualiza. */
    @Upsert
    abstract suspend fun guardar(solicitud: SolicitudEntity)

    @Upsert
    abstract suspend fun guardarTodas(solicitudes: List<SolicitudEntity>)

    @Query("DELETE FROM solicitudes WHERE id = :id")
    abstract suspend fun eliminarPorId(id: Long)

    @Query("DELETE FROM solicitudes")
    abstract suspend fun eliminarTodas()

    /** Deja la caché igual a lo que respondió el servidor (lo borrado allá también se borra acá). */
    @Transaction
    open suspend fun reemplazarTodas(solicitudes: List<SolicitudEntity>) {
        eliminarTodas()
        guardarTodas(solicitudes)
    }
}
