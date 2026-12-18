package com.pulsofit.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Ejercicio::class,
        RutinaPlan::class,
        RutinaEjercicio::class,
        SesionCompletada::class,
        RegistroAgua::class,
        RegistroPeso::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ejercicioDao(): EjercicioDao
    abstract fun rutinaDao(): RutinaDao
    abstract fun sesionDao(): SesionDao
    abstract fun aguaDao(): AguaDao
    abstract fun pesoDao(): PesoDao

    companion object {
        fun crear(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "pulsofit.db")
                .addMigrations(MIGRACION_1_2)
                .build()

        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Ejercicio ADD COLUMN equipo TEXT NOT NULL DEFAULT 'Sin equipo'")
                db.execSQL("ALTER TABLE Ejercicio ADD COLUMN nivel TEXT NOT NULL DEFAULT 'Principiante'")
                db.execSQL("ALTER TABLE Ejercicio ADD COLUMN musculos TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE Ejercicio ADD COLUMN seriesSugeridas INTEGER NOT NULL DEFAULT 3")
            }
        }
    }
}
