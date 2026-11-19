package com.example.congreso.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "registros")
data class Registro(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombres: String,
    val apellidos: String,
    val departamento: String,
    val provincia: String,
    val distrito: String,
    val direccion: String,
    val grupoSanguineo: String,
    val tipo: String,
)

@Dao
interface RegistroDao {
    @Insert
    suspend fun insertar(registro: Registro): Long

    @Query("SELECT * FROM registros WHERE id = :id")
    suspend fun porId(id: Long): Registro?
}
