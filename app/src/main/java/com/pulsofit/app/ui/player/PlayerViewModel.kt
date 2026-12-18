package com.pulsofit.app.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pulsofit.app.PulsoFitApp
import com.pulsofit.app.data.Ajustes
import com.pulsofit.app.data.Ejercicio
import com.pulsofit.app.data.SesionCompletada
import com.pulsofit.app.ui.common.Calorias
import com.pulsofit.app.util.Feedback
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Fase { TRABAJO, DESCANSO, FIN }

data class Paso(val ejercicio: Ejercicio, val series: Int, val objetivo: Int)

data class PlayerState(
    val cargando: Boolean = true,
    val nombreRutina: String = "",
    val pasos: List<Paso> = emptyList(),
    val idx: Int = 0,
    val serie: Int = 1,
    val fase: Fase = Fase.TRABAJO,
    /** Segundos restantes (ejercicio por tiempo o descanso). */
    val restante: Int = 0,
    val pausado: Boolean = false,
    val transcurrido: Int = 0,
    val proximoIdx: Int = 0,
    val proximaSerie: Int = 1,
    val calorias: Int = 0,
    val guardada: Boolean = false
) {
    val actual: Paso? get() = pasos.getOrNull(idx)
    val proximo: Paso? get() = pasos.getOrNull(proximoIdx)
}

class PlayerViewModel(app: Application, private val rutinaId: Long, private val ejercicioId: String = "") : AndroidViewModel(app) {
    private val repo = (app as PulsoFitApp).repo
    private val feedback = Feedback(app)
    private var ajustes = Ajustes()

    private val _estado = MutableStateFlow(PlayerState())
    val estado: StateFlow<PlayerState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            repo.prefs.ajustes.collect { ajustes = it }
        }
        viewModelScope.launch {
            val libre = if (ejercicioId.isNotBlank()) repo.ejercicio(ejercicioId) else null
            val r = if (libre == null) repo.rutina(rutinaId) else null
            val mapa = repo.ejercicios.first().associateBy { it.id }
            val pasos = if (libre != null) listOf(Paso(libre, libre.seriesSugeridas, libre.objetivoDefecto))
            else r?.items?.mapNotNull { i -> mapa[i.ejercicioId]?.let { Paso(it, i.series, i.objetivo) } }.orEmpty()
            _estado.value = if (pasos.isEmpty()) {
                PlayerState(cargando = false, nombreRutina = libre?.nombre ?: r?.rutina?.nombre.orEmpty(), fase = Fase.FIN)
            } else {
                PlayerState(
                    cargando = false,
                    nombreRutina = libre?.nombre ?: r!!.rutina.nombre,
                    pasos = pasos,
                    restante = if (pasos[0].ejercicio.tipo == "tiempo") pasos[0].objetivo else 0
                )
            }
            bucle()
        }
    }

    private suspend fun bucle() {
        while (true) {
            delay(1000)
            tick()
        }
    }

    private fun tick() {
        val s = _estado.value
        if (s.cargando || s.pausado || s.fase == Fase.FIN) return
        _estado.update { it.copy(transcurrido = it.transcurrido + 1) }
        val ej = s.actual?.ejercicio ?: return
        when (s.fase) {
            Fase.TRABAJO -> if (ej.tipo == "tiempo") descontar { terminarSerie() }
            Fase.DESCANSO -> descontar { terminarDescanso() }
            Fase.FIN -> Unit
        }
    }

    private inline fun descontar(alCero: () -> Unit) {
        val nuevo = _estado.value.restante - 1
        _estado.update { it.copy(restante = nuevo.coerceAtLeast(0)) }
        if (nuevo in 1..3) feedback.pitido(ajustes.sonido)
        if (nuevo <= 0) alCero()
    }

    /** Termina la serie actual (por tiempo agotado o botón "Hecho"). */
    fun terminarSerie() {
        val s = _estado.value
        val paso = s.actual ?: return
        feedback.vibrar(300, ajustes.vibracion)
        feedback.pitidoLargo(ajustes.sonido)
        val ultimaSerie = s.serie >= paso.series
        val ultimoEjercicio = s.idx >= s.pasos.lastIndex
        if (ultimaSerie && ultimoEjercicio) {
            finalizar()
            return
        }
        val (ni, ns) = if (ultimaSerie) (s.idx + 1) to 1 else s.idx to (s.serie + 1)
        _estado.update {
            it.copy(
                fase = Fase.DESCANSO,
                restante = paso.ejercicio.descansoSegundos.coerceAtLeast(1),
                proximoIdx = ni,
                proximaSerie = ns
            )
        }
    }

    private fun terminarDescanso() {
        feedback.vibrar(500, ajustes.vibracion)
        feedback.pitidoLargo(ajustes.sonido)
        _estado.update { s ->
            val p = s.pasos[s.proximoIdx]
            s.copy(
                idx = s.proximoIdx,
                serie = s.proximaSerie,
                fase = Fase.TRABAJO,
                restante = if (p.ejercicio.tipo == "tiempo") p.objetivo else 0
            )
        }
    }

    fun saltarDescanso() {
        if (_estado.value.fase == Fase.DESCANSO) terminarDescanso()
    }

    fun masDescanso(seg: Int = 15) {
        _estado.update { if (it.fase == Fase.DESCANSO) it.copy(restante = it.restante + seg) else it }
    }

    fun alternarPausa() {
        _estado.update { it.copy(pausado = !it.pausado) }
    }

    fun anterior() = irAEjercicio(_estado.value.idx - 1)

    fun siguiente() {
        val s = _estado.value
        if (s.idx >= s.pasos.lastIndex) finalizar() else irAEjercicio(s.idx + 1)
    }

    private fun irAEjercicio(i: Int) {
        _estado.update { s ->
            val idx = i.coerceIn(0, s.pasos.lastIndex)
            val p = s.pasos[idx]
            s.copy(
                idx = idx, serie = 1, fase = Fase.TRABAJO,
                restante = if (p.ejercicio.tipo == "tiempo") p.objetivo else 0
            )
        }
    }

    private fun finalizar() {
        feedback.vibrar(700, ajustes.vibracion)
        _estado.update { it.copy(fase = Fase.FIN, calorias = Calorias.estimar(ajustes.pesoKg, it.transcurrido)) }
    }

    fun guardarSesion(alTerminar: () -> Unit) {
        val s = _estado.value
        if (s.guardada) { alTerminar(); return }
        viewModelScope.launch {
            repo.guardarSesion(
                SesionCompletada(
                    rutinaId = rutinaId,
                    fechaMillis = System.currentTimeMillis(),
                    duracionSegundos = s.transcurrido,
                    caloriasEstimadas = s.calorias
                )
            )
            _estado.update { it.copy(guardada = true) }
            alTerminar()
        }
    }

    override fun onCleared() {
        feedback.liberar()
        super.onCleared()
    }

    class Factory(private val app: Application, private val id: Long, private val ejercicio: String = "") : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = PlayerViewModel(app, id, ejercicio) as T
    }
}
