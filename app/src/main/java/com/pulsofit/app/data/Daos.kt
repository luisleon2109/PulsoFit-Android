package com.pulsofit.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EjercicioDao {
    @Query("SELECT * FROM Ejercicio ORDER BY nombre")
    fun observarTodos(): Flow<List<Ejercicio>>

    @Query("SELECT * FROM Ejercicio ORDER BY nombre")
    suspend fun todos(): List<Ejercicio>

    @Query("SELECT * FROM Ejercicio WHERE id = :id")
    suspend fun porId(id: String): Ejercicio?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(ejercicio: Ejercicio)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(ejercicios: List<Ejercicio>)

    @Query("SELECT COUNT(*) FROM Ejercicio")
    suspend fun contar(): Int
}

@Dao
interface RutinaDao {
    @Query("SELECT * FROM RutinaPlan ORDER BY id")
    fun observarRutinas(): Flow<List<RutinaPlan>>

    @Query("SELECT * FROM RutinaPlan ORDER BY id")
    suspend fun rutinas(): List<RutinaPlan>

    @Query("SELECT * FROM RutinaEjercicio ORDER BY rutinaId, orden")
    fun observarTodosLosItems(): Flow<List<RutinaEjercicio>>

    @Query("SELECT * FROM RutinaEjercicio ORDER BY rutinaId, orden")
    suspend fun todosLosItems(): List<RutinaEjercicio>

    @Query("SELECT * FROM RutinaPlan WHERE id = :id")
    suspend fun rutina(id: Long): RutinaPlan?

    @Query("SELECT * FROM RutinaEjercicio WHERE rutinaId = :id ORDER BY orden")
    suspend fun itemsDeRutina(id: Long): List<RutinaEjercicio>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarRutina(rutina: RutinaPlan): Long

    @Update
    suspend fun actualizarRutina(rutina: RutinaPlan)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarItems(items: List<RutinaEjercicio>)

    @Query("DELETE FROM RutinaEjercicio WHERE rutinaId = :id")
    suspend fun borrarItemsDeRutina(id: Long)

    @Query("DELETE FROM RutinaPlan WHERE id = :id")
    suspend fun borrarRutina(id: Long)
}

@Dao
interface SesionDao {
    @Query("SELECT * FROM SesionCompletada ORDER BY fechaMillis DESC")
    fun observarTodas(): Flow<List<SesionCompletada>>

    @Query("SELECT * FROM SesionCompletada ORDER BY fechaMillis DESC")
    suspend fun todas(): List<SesionCompletada>

    @Insert
    suspend fun insertar(sesion: SesionCompletada): Long
}

@Dao
interface AguaDao {
    @Query("SELECT COALESCE(SUM(mililitros), 0) FROM RegistroAgua WHERE fechaDia = :dia")
    fun observarTotalDelDia(dia: String): Flow<Int>

    @Query("SELECT * FROM RegistroAgua ORDER BY fechaDia DESC, id DESC")
    fun observarTodos(): Flow<List<RegistroAgua>>

    @Query("SELECT * FROM RegistroAgua ORDER BY fechaDia, id")
    suspend fun todos(): List<RegistroAgua>

    @Insert
    suspend fun insertar(registro: RegistroAgua)
}

@Dao
interface PesoDao {
    @Query("SELECT * FROM RegistroPeso ORDER BY fechaMillis")
    fun observarTodos(): Flow<List<RegistroPeso>>

    @Query("SELECT * FROM RegistroPeso ORDER BY fechaMillis")
    suspend fun todos(): List<RegistroPeso>

    @Insert
    suspend fun insertar(registro: RegistroPeso)

    @Delete
    suspend fun borrar(registro: RegistroPeso)
}
