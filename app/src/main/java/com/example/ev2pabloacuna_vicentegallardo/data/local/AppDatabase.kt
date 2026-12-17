package com.example.ev2pabloacuna_vicentegallardo.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Base de datos local (caché offline de las solicitudes).
 * Versión 4 (EFT): se agregaron técnico asignado, nombre del solicitante y ubicación GPS.
 */
@Database(entities = [SolicitudEntity::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun solicitudDao(): SolicitudDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "solicitudes_database"
                )
                    // Es solo una caché: si cambia la versión se recrea y se vuelve a llenar desde el servidor
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
