package com.example.congreso.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Registro::class], version = 1, exportSchema = false)
abstract class CongresoDb : RoomDatabase() {
    abstract fun registros(): RegistroDao

    companion object {
        @Volatile
        private var instancia: CongresoDb? = null

        fun obtener(context: Context): CongresoDb =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    CongresoDb::class.java,
                    "congreso.db",
                ).build().also { instancia = it }
            }
    }
}
