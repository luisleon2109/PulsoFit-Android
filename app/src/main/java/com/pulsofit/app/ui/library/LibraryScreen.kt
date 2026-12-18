package com.pulsofit.app.ui.library

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsofit.app.PulsoFitApp
import com.pulsofit.app.data.Ejercicio
import com.pulsofit.app.data.RutinaPlan
import com.pulsofit.app.data.Seed
import com.pulsofit.app.ui.common.Insignia
import com.pulsofit.app.ui.common.Tarjeta
import com.pulsofit.app.ui.common.VistaEjercicio
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Normalizer

class LibraryViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as PulsoFitApp).repo

    val ejercicios: StateFlow<List<Ejercicio>> =
        repo.ejercicios.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rutinas: StateFlow<List<RutinaPlan>> =
        repo.rutinas.map { l -> l.map { it.rutina } }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun agregarARutina(rutinaId: Long, e: Ejercicio, alTerminar: () -> Unit) {
        viewModelScope.launch {
            repo.agregarEjercicioARutina(rutinaId, e)
            alTerminar()
        }
    }
}

private fun normalizar(s: String): String =
    Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(onIniciar: (String) -> Unit, vm: LibraryViewModel = viewModel()) {
    val todos by vm.ejercicios.collectAsStateWithLifecycle()
    val rutinas by vm.rutinas.collectAsStateWithLifecycle()
    val ctx = LocalContext.current

    var consulta by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf<String?>(null) }
    var equipo by rememberSaveable { mutableStateOf<String?>(null) }
    var nivel by rememberSaveable { mutableStateOf<String?>(null) }
    var enCuadricula by rememberSaveable { mutableStateOf(true) }
    var detalle by remember { mutableStateOf<Ejercicio?>(null) }
    var paraAgregar by remember { mutableStateOf<Ejercicio?>(null) }

    val filtrados = remember(todos, consulta, categoria, equipo, nivel) {
        val q = normalizar(consulta.trim())
        todos.filter { e ->
            (categoria == null || e.grupoMuscular == categoria) &&
                (equipo == null || e.equipo.contains(equipo!!)) &&
                (nivel == null || e.nivel == nivel) &&
                (q.isEmpty() || normalizar(e.nombre).contains(q) || normalizar(e.musculos).contains(q) ||
                    normalizar(e.grupoMuscular).contains(q))
        }.sortedWith(compareBy({ Seed.CATEGORIAS.indexOf(it.grupoMuscular).let { i -> if (i < 0) 99 else i } }, { it.nombre }))
    }

    val estado = rememberLazyGridState()
    val animar = !estado.isScrollInProgress

    LazyVerticalGrid(
        columns = if (enCuadricula) GridCells.Adaptive(165.dp) else GridCells.Fixed(1),
        state = estado,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "cabecera") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Ejercicios", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("${filtrados.size} de ${todos.size} ejercicios", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { enCuadricula = !enCuadricula }) {
                        Icon(
                            if (enCuadricula) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
                            contentDescription = if (enCuadricula) "Ver como lista" else "Ver en cuadrícula"
                        )
                    }
                }
                OutlinedTextField(
                    value = consulta, onValueChange = { consulta = it },
                    placeholder = { Text("Buscar ejercicio o músculo") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (consulta.isNotEmpty()) IconButton(onClick = { consulta = "" }) { Icon(Icons.Filled.Clear, "Borrar") }
                    },
                    singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                )
                FilaChips(Seed.CATEGORIAS, categoria) { categoria = it }
                FilaChips(Seed.EQUIPOS, equipo) { equipo = it }
                FilaChips(Seed.NIVELES, nivel) { nivel = it }
            }
        }
        if (filtrados.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "vacio") {
                Text("No hay ejercicios con esos filtros.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(filtrados, key = { it.id }) { e ->
            TarjetaEjercicio(
                e = e, ancha = !enCuadricula, animar = animar,
                onClick = { detalle = e },
                onIniciar = { onIniciar(e.id) },
                onAgregar = { paraAgregar = e }
            )
        }
    }

    detalle?.let { e ->
        ModalBottomSheet(onDismissRequest = { detalle = null }) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VistaEjercicio(e.claveAnimacion, alto = 240.dp)
                Text(e.nombre, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Insignia(e.grupoMuscular, destacada = true)
                    Insignia(e.nivel)
                    Insignia(e.equipo)
                }
                if (e.musculos.isNotBlank()) Text("Músculos: ${e.musculos}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Sugerido: ${e.seriesSugeridas} series × " +
                        if (e.tipo == "tiempo") "${e.objetivoDefecto} s" else "${e.objetivoDefecto} repeticiones",
                    fontWeight = FontWeight.SemiBold
                )
                Text("Ejecución", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                e.instrucciones.lines().filter { it.isNotBlank() }.forEachIndexed { i, paso ->
                    Text("${i + 1}. $paso")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { detalle = null; onIniciar(e.id) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.size(4.dp)); Text("Iniciar")
                    }
                    FilledTonalButton(onClick = { detalle = null; paraAgregar = e }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Add, null); Spacer(Modifier.size(4.dp)); Text("A mi rutina")
                    }
                }
            }
        }
    }

    paraAgregar?.let { e ->
        AlertDialog(
            onDismissRequest = { paraAgregar = null },
            title = { Text("Agregar a una rutina") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (rutinas.isEmpty()) Text("Primero crea una rutina en la pestaña Planes.")
                    rutinas.forEach { r ->
                        Text(
                            r.nombre,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm.agregarARutina(r.id, e) {
                                        Toast.makeText(ctx, "Agregado a ${r.nombre}", Toast.LENGTH_SHORT).show()
                                    }
                                    paraAgregar = null
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { paraAgregar = null }) { Text("Cerrar") } }
        )
    }
}

@Composable
private fun FilaChips(opciones: List<String>, seleccion: String?, alCambiar: (String?) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(opciones.size, key = { opciones[it] }) { i ->
            val o = opciones[i]
            FilterChip(selected = seleccion == o, onClick = { alCambiar(if (seleccion == o) null else o) }, label = { Text(o) })
        }
    }
}

/** Tarjeta de ejercicio: vista previa grande + nombre + insignias + acciones. */
@Composable
fun TarjetaEjercicio(
    e: Ejercicio, ancha: Boolean, animar: Boolean,
    onClick: () -> Unit, onIniciar: () -> Unit, onAgregar: () -> Unit
) {
    Tarjeta(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        VistaEjercicio(e.claveAnimacion, alto = if (ancha) 200.dp else 130.dp, animar = animar)
        Text(e.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, maxLines = 2, minLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Insignia(e.grupoMuscular, destacada = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Insignia(e.nivel)
            Insignia(if (e.equipo.length > 14) e.equipo.substringBefore(",") else e.equipo)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(onClick = onIniciar, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp)); Text("Iniciar")
            }
            IconButton(onClick = onAgregar) { Icon(Icons.Filled.Add, contentDescription = "Agregar a mi rutina") }
        }
    }
}
