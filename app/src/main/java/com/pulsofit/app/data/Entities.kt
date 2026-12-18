package com.pulsofit.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "Ejercicio")
data class Ejercicio(
    @PrimaryKey val id: String,
    val claveAnimacion: String,
    val nombre: String,
    val grupoMuscular: String,
    /** "reps" | "tiempo" */
    val tipo: String,
    val objetivoDefecto: Int,
    val descansoSegundos: Int,
    /** Pasos breves de ejecución, uno por línea. */
    val instrucciones: String,
    /** "Sin equipo", "Mancuernas", "Barra", "Banco" (puede combinar, separado por coma) */
    val equipo: String = "Sin equipo",
    /** Principiante | Intermedio | Avanzado */
    val nivel: String = "Principiante",
    val musculos: String = "",
    val seriesSugeridas: Int = 3
)

@Entity(tableName = "RutinaPlan")
data class RutinaPlan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val descripcion: String,
    val nivel: String,
    /** Días separados por coma, ej. "L,X,V" */
    val diasSemana: String
)

@Entity(
    tableName = "RutinaEjercicio",
    primaryKeys = ["rutinaId", "orden"],
    foreignKeys = [
        ForeignKey(
            entity = RutinaPlan::class,
            parentColumns = ["id"],
            childColumns = ["rutinaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("rutinaId"), Index("ejercicioId")]
)
data class RutinaEjercicio(
    val rutinaId: Long,
    val ejercicioId: String,
    val orden: Int,
    val series: Int,
    /** Repeticiones o segundos, según el tipo del ejercicio */
    val objetivo: Int
)

@Entity(tableName = "SesionCompletada")
data class SesionCompletada(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rutinaId: Long,
    val fechaMillis: Long,
    val duracionSegundos: Int,
    val caloriasEstimadas: Int
)

@Entity(tableName = "RegistroAgua")
data class RegistroAgua(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** yyyy-MM-dd */
    val fechaDia: String,
    val mililitros: Int
)

@Entity(tableName = "RegistroPeso")
data class RegistroPeso(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fechaMillis: Long,
    val pesoKg: Float
)
