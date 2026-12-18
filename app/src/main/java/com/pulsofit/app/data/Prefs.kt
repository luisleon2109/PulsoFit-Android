package com.pulsofit.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "pulsofit_prefs")

data class Ajustes(
    val alturaCm: Int = 170,
    val pesoKg: Float = 70f,
    val metaAguaMl: Int = 2000,
    val temaOscuro: Boolean = true,
    val vibracion: Boolean = true,
    val sonido: Boolean = true
)

class Prefs(private val context: Context) {
    private object K {
        val altura = intPreferencesKey("altura_cm")
        val peso = floatPreferencesKey("peso_kg")
        val meta = intPreferencesKey("meta_agua_ml")
        val tema = booleanPreferencesKey("tema_oscuro")
        val vibracion = booleanPreferencesKey("vibracion")
        val sonido = booleanPreferencesKey("sonido")
        val sembrado = booleanPreferencesKey("sembrado")
        val catalogo = intPreferencesKey("catalogo_version")
    }

    val ajustes: Flow<Ajustes> = context.dataStore.data.map { it.aAjustes() }

    private fun Preferences.aAjustes() = Ajustes(
        alturaCm = this[K.altura] ?: 170,
        pesoKg = this[K.peso] ?: 70f,
        metaAguaMl = this[K.meta] ?: 2000,
        temaOscuro = this[K.tema] ?: true,
        vibracion = this[K.vibracion] ?: true,
        sonido = this[K.sonido] ?: true
    )

    suspend fun actual(): Ajustes = ajustes.first()

    suspend fun guardarPerfil(alturaCm: Int, pesoKg: Float, metaAguaMl: Int) {
        context.dataStore.edit {
            it[K.altura] = alturaCm
            it[K.peso] = pesoKg
            it[K.meta] = metaAguaMl
        }
    }

    suspend fun setTemaOscuro(v: Boolean) = context.dataStore.edit { it[K.tema] = v }
    suspend fun setVibracion(v: Boolean) = context.dataStore.edit { it[K.vibracion] = v }
    suspend fun setSonido(v: Boolean) = context.dataStore.edit { it[K.sonido] = v }

    suspend fun yaSembrado(): Boolean = context.dataStore.data.first()[K.sembrado] ?: false
    suspend fun marcarSembrado() {
        context.dataStore.edit { it[K.sembrado] = true }
    }

    suspend fun catalogoVersion(): Int = context.dataStore.data.first()[K.catalogo] ?: 0
    suspend fun setCatalogoVersion(v: Int) {
        context.dataStore.edit { it[K.catalogo] = v }
    }

    suspend fun reiniciar() {
        context.dataStore.edit {
            it.clear()
            it[K.sembrado] = true
        }
    }
}
