package com.pulsofit.app.ui.home

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsofit.app.PulsoFitApp
import com.pulsofit.app.data.Ejercicio
import com.pulsofit.app.data.RutinaConItems
import com.pulsofit.app.ui.anim.EjercicioAnimado
import com.pulsofit.app.ui.common.Calorias
import com.pulsofit.app.ui.common.Insignia
import com.pulsofit.app.ui.common.Tarjeta
import com.pulsofit.app.ui.common.VistaEjercicio
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.pulsofit.app.data.Seed
import com.pulsofit.app.util.Fechas
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeState(
    val cargado: Boolean = false,
    val racha: Int = 0,
    val caloriasHoy: Int = 0,
    val aguaMl: Int = 0,
    val metaAguaMl: Int = 2000,
    val recomendada: RutinaConItems? = null,
    val ejercicios: Map<String, Ejercicio> = emptyMap(),
    val rutinas: List<RutinaConItems> = emptyList()
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as PulsoFitApp).repo

    val estado: StateFlow<HomeState> = combine(
        repo.sesiones,
        repo.aguaDelDia(Fechas.diaString()),
        repo.prefs.ajustes,
        repo.rutinas,
        repo.ejercicios
    ) { sesiones, agua, ajustes, rutinas, ejercicios ->
        val hoy = Fechas.hoy()
        val dias = sesiones.map { Fechas.aDia(it.fechaMillis) }.toSet()
        var cursor: LocalDate = if (hoy in dias) hoy else hoy.minusDays(1)
        var racha = 0
        while (cursor in dias) {
            racha++
            cursor = cursor.minusDays(1)
        }
        val calorias = sesiones.filter { Fechas.aDia(it.fechaMillis) == hoy }.sumOf { it.caloriasEstimadas }
        HomeState(
            cargado = true,
            racha = racha,
            caloriasHoy = calorias,
            aguaMl = agua,
            metaAguaMl = ajustes.metaAguaMl,
            recomendada = elegirRutina(rutinas, hoy),
            ejercicios = ejercicios.associateBy { it.id },
            rutinas = rutinas
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeState())

    private fun elegirRutina(rutinas: List<RutinaConItems>, hoy: LocalDate): RutinaConItems? {
        if (rutinas.isEmpty()) return null
        val letra = when (hoy.dayOfWeek.value) {
            1 -> "L"; 2 -> "M"; 3 -> "X"; 4 -> "J"; 5 -> "V"; 6 -> "S"; else -> "D"
        }
        return rutinas.firstOrNull { r -> r.items.isNotEmpty() && r.rutina.diasSemana.split(",").any { it.trim() == letra } }
            ?: rutinas.filter { it.items.isNotEmpty() }.let { l ->
                if (l.isEmpty()) null else l[(hoy.toEpochDay() % l.size).toInt()]
            }
    }

    fun agregarAgua(ml: Int) {
        viewModelScope.launch { repo.agregarAgua(ml) }
    }
}

@Composable
fun HomeScreen(onComenzar: (Long) -> Unit, vm: HomeViewModel = viewModel()) {
    val s by vm.estado.collectAsStateWithLifecycle()
    val hoy = Fechas.hoy()
    val dia = hoy.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.forLanguageTag("es-ES"))
        .replaceFirstChar { it.uppercase() }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Hoy", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "$dia, ${hoy.dayOfMonth} de ${Fechas.mesAnio(hoy).substringBefore(" ").lowercase()}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Estadistica(
                    modifier = Modifier.weight(1f),
                    icono = Icons.Filled.LocalFireDepartment,
                    valor = "${s.racha}",
                    etiqueta = if (s.racha == 1) "día de racha" else "días de racha"
                )
                Estadistica(
                    modifier = Modifier.weight(1f),
                    icono = Icons.Filled.LocalFireDepartment,
                    valor = "${s.caloriasHoy}",
                    etiqueta = "kcal hoy"
                )
            }
        }
        item { RutinaDelDia(s, onComenzar) }
        item { WidgetAgua(s.aguaMl, s.metaAguaMl, vm::agregarAgua) }
        item { SeccionEntrenamientos(s, onComenzar) }
    }
}

@Composable
private fun Estadistica(modifier: Modifier, icono: ImageVector, valor: String, etiqueta: String) {
    Tarjeta(modifier) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
        Text(valor, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(etiqueta, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun RutinaDelDia(s: HomeState, onComenzar: (Long) -> Unit) {
    val r = s.recomendada
    Tarjeta(Modifier.fillMaxWidth()) {
        Text(
            "RUTINA RECOMENDADA",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        if (r == null) {
            Text("Aún no hay rutinas. Crea una en la pestaña Planes.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Tarjeta
        }
        val primero = s.ejercicios[r.items.firstOrNull()?.ejercicioId]
        VistaEjercicio(primero?.claveAnimacion ?: "generico", alto = 190.dp)
        Text(r.rutina.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "${r.rutina.nivel} · ${r.items.size} ejercicios · ~${Calorias.minutosEstimados(r.items, s.ejercicios)} min",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(r.rutina.descripcion, style = MaterialTheme.typography.bodyMedium)
        Button(
            onClick = { onComenzar(r.rutina.id) },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.size(6.dp))
            Text("Comenzar", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun WidgetAgua(actual: Int, meta: Int, agregar: (Int) -> Unit) {
    val progreso = if (meta > 0) (actual.toFloat() / meta).coerceIn(0f, 1f) else 0f
    Tarjeta(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.size(8.dp))
            Text("Agua", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("$actual / $meta ml", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(
            progress = { progreso },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
        if (actual >= meta && meta > 0) {
            Text("¡Meta diaria alcanzada!", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = { agregar(250) }, modifier = Modifier.weight(1f)) { Text("+250 ml") }
            FilledTonalButton(onClick = { agregar(500) }, modifier = Modifier.weight(1f)) { Text("+500 ml") }
        }
    }
}


@Composable
private fun SeccionEntrenamientos(s: HomeState, onComenzar: (Long) -> Unit) {
    var filtro by rememberSaveable { mutableStateOf<String?>(null) }
    val filtros = Seed.CATEGORIAS + Seed.EQUIPOS
    val lista = remember(s.rutinas, s.ejercicios, filtro) {
        s.rutinas.filter { r ->
            r.items.isNotEmpty() && (filtro == null || r.items.any { i ->
                val e = s.ejercicios[i.ejercicioId]
                e != null && (e.grupoMuscular == filtro || (filtro in Seed.EQUIPOS && e.equipo.contains(filtro!!)))
            })
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Entrenamientos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtros, key = { it }) { f ->
                FilterChip(selected = filtro == f, onClick = { filtro = if (filtro == f) null else f }, label = { Text(f) })
            }
        }
        if (lista.isEmpty()) {
            Text("Ninguna rutina coincide con el filtro.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(lista, key = { it.rutina.id }) { r ->
                val primero = s.ejercicios[r.items.firstOrNull()?.ejercicioId]
                Tarjeta(Modifier.width(280.dp)) {
                    VistaEjercicio(primero?.claveAnimacion ?: "generico", alto = 150.dp)
                    Text(r.rutina.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Insignia(r.rutina.nivel, destacada = true)
                        Insignia("${r.items.size} ejercicios")
                        Insignia("~${Calorias.minutosEstimados(r.items, s.ejercicios)} min")
                    }
                    Button(
                        onClick = { onComenzar(r.rutina.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(4.dp))
                        Text("Comenzar")
                    }
                }
            }
        }
    }
}
