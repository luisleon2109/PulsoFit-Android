package com.pulsofit.app.ui.plans

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsofit.app.PulsoFitApp
import com.pulsofit.app.data.Ejercicio
import com.pulsofit.app.data.RutinaEjercicio
import com.pulsofit.app.data.RutinaPlan
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

val NIVELES = listOf("Principiante", "Intermedio", "Avanzado")
val DIAS = listOf("L", "M", "X", "J", "V", "S", "D")

class EditorViewModel(app: Application, private val rutinaId: Long) : AndroidViewModel(app) {
    private val repo = (app as PulsoFitApp).repo

    var nombre by mutableStateOf("")
    var descripcion by mutableStateOf("")
    var nivel by mutableStateOf(NIVELES[0])
    val dias = mutableStateListOf<String>()
    val items = mutableStateListOf<RutinaEjercicio>()
    var cargado by mutableStateOf(rutinaId == 0L)

    val ejercicios: StateFlow<List<Ejercicio>> =
        repo.ejercicios.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        if (rutinaId != 0L) {
            viewModelScope.launch {
                repo.rutina(rutinaId)?.let { r ->
                    nombre = r.rutina.nombre
                    descripcion = r.rutina.descripcion
                    nivel = r.rutina.nivel
                    dias.clear(); dias.addAll(r.rutina.diasSemana.split(",").filter { it.isNotBlank() })
                    items.clear(); items.addAll(r.items)
                }
                cargado = true
            }
        }
    }

    fun agregar(e: Ejercicio) {
        items.add(RutinaEjercicio(rutinaId, e.id, items.size, series = 3, objetivo = e.objetivoDefecto))
    }

    fun mover(i: Int, delta: Int) {
        val j = i + delta
        if (j !in items.indices) return
        val a = items[i]; items[i] = items[j]; items[j] = a
    }

    fun crearEjercicio(nombre: String, grupo: String, tipo: String, objetivo: Int, descanso: Int, instrucciones: String) {
        val e = Ejercicio(
            id = "custom_" + UUID.randomUUID().toString().take(8),
            claveAnimacion = "generico",
            nombre = nombre.trim(),
            grupoMuscular = grupo.trim().ifBlank { "General" },
            tipo = tipo,
            objetivoDefecto = objetivo,
            descansoSegundos = descanso,
            instrucciones = instrucciones.trim().ifBlank { "Realiza el ejercicio de forma controlada y con buena técnica." }
        )
        viewModelScope.launch {
            repo.crearEjercicio(e)
            agregar(e)
        }
    }

    fun guardar(alTerminar: () -> Unit) {
        val plan = RutinaPlan(
            id = rutinaId,
            nombre = nombre.trim(),
            descripcion = descripcion.trim(),
            nivel = nivel,
            diasSemana = DIAS.filter { it in dias }.joinToString(",")
        )
        viewModelScope.launch {
            repo.guardarRutina(plan, items.toList())
            alTerminar()
        }
    }

    class Factory(private val app: Application, private val id: Long) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
            EditorViewModel(app, id) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(rutinaId: Long, onVolver: () -> Unit) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as Application
    val vm: EditorViewModel = viewModel(key = "editor_$rutinaId", factory = EditorViewModel.Factory(app, rutinaId))
    val biblioteca by vm.ejercicios.collectAsStateWithLifecycle()
    val porId = remember(biblioteca) { biblioteca.associateBy { it.id } }
    var mostrarSelector by remember { mutableStateOf(false) }
    var mostrarCrear by remember { mutableStateOf(false) }
    val puedeGuardar = vm.nombre.isNotBlank() && vm.items.isNotEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (rutinaId == 0L) "Nueva rutina" else "Editar rutina") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                actions = {
                    TextButton(onClick = { vm.guardar(onVolver) }, enabled = puedeGuardar) { Text("Guardar") }
                }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = vm.nombre, onValueChange = { vm.nombre = it },
                label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = vm.descripcion, onValueChange = { vm.descripcion = it },
                label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth()
            )
            Text("Nivel", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NIVELES.forEach { n ->
                    FilterChip(selected = vm.nivel == n, onClick = { vm.nivel = n }, label = { Text(n) })
                }
            }
            Text("Días de la semana", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DIAS.forEach { d ->
                    FilterChip(
                        selected = d in vm.dias,
                        onClick = { if (d in vm.dias) vm.dias.remove(d) else vm.dias.add(d) },
                        label = { Text(d) }
                    )
                }
            }
            HorizontalDivider()
            Text("Ejercicios (${vm.items.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            vm.items.forEachIndexed { i, it ->
                val ej = porId[it.ejercicioId]
                val porTiempo = ej?.tipo == "tiempo"
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}. ${ej?.nombre ?: it.ejercicioId}", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { vm.mover(i, -1) }, enabled = i > 0) { Icon(Icons.Filled.ArrowUpward, "Subir") }
                        IconButton(onClick = { vm.mover(i, 1) }, enabled = i < vm.items.lastIndex) { Icon(Icons.Filled.ArrowDownward, "Bajar") }
                        IconButton(onClick = { vm.items.removeAt(i) }) { Icon(Icons.Filled.Close, "Quitar") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Stepper("Series", it.series, 1, 10, 1) { v -> vm.items[i] = it.copy(series = v) }
                        Stepper(if (porTiempo) "Segundos" else "Reps", it.objetivo, 1, 600, if (porTiempo) 5 else 1) { v ->
                            vm.items[i] = it.copy(objetivo = v)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            OutlinedButton(onClick = { mostrarSelector = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Agregar ejercicio")
            }
            Button(
                onClick = { vm.guardar(onVolver) },
                enabled = puedeGuardar,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Guardar rutina") }
            if (!puedeGuardar) {
                Text(
                    "Ponle nombre y agrega al menos un ejercicio.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    if (mostrarSelector) {
        AlertDialog(
            onDismissRequest = { mostrarSelector = false },
            title = { Text("Agregar ejercicio") },
            text = {
                LazyColumn(Modifier.heightIn(max = 380.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(biblioteca, key = { it.id }) { e ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.agregar(e); mostrarSelector = false }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(e.nombre, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${e.grupoMuscular} · ${if (e.tipo == "tiempo") "${e.objetivoDefecto} s" else "${e.objetivoDefecto} reps"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarSelector = false; mostrarCrear = true }) { Text("Crear nuevo") }
            },
            dismissButton = { TextButton(onClick = { mostrarSelector = false }) { Text("Cerrar") } }
        )
    }

    if (mostrarCrear) {
        DialogoNuevoEjercicio(
            onCancelar = { mostrarCrear = false },
            onCrear = { n, g, t, o, d, ins ->
                vm.crearEjercicio(n, g, t, o, d, ins)
                mostrarCrear = false
            }
        )
    }
}

@Composable
private fun Stepper(etiqueta: String, valor: Int, min: Int, max: Int, paso: Int, cambio: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$etiqueta:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        IconButton(onClick = { cambio((valor - paso).coerceAtLeast(min)) }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.Remove, "Menos")
        }
        Text("$valor", fontWeight = FontWeight.Bold)
        IconButton(onClick = { cambio((valor + paso).coerceAtMost(max)) }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.Add, "Más")
        }
    }
}

@Composable
private fun DialogoNuevoEjercicio(
    onCancelar: () -> Unit,
    onCrear: (String, String, String, Int, Int, String) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var grupo by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("reps") }
    var objetivo by remember { mutableStateOf("12") }
    var descanso by remember { mutableStateOf("30") }
    var instrucciones by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Nuevo ejercicio") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(grupo, { grupo = it }, label = { Text("Grupo muscular") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tipo == "reps", onClick = { tipo = "reps" }, label = { Text("Repeticiones") })
                    FilterChip(selected = tipo == "tiempo", onClick = { tipo = "tiempo" }, label = { Text("Tiempo") })
                }
                OutlinedTextField(
                    objetivo, { objetivo = it.filter(Char::isDigit).take(3) },
                    label = { Text(if (tipo == "tiempo") "Segundos por serie" else "Repeticiones por serie") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    descanso, { descanso = it.filter(Char::isDigit).take(3) },
                    label = { Text("Descanso (s)") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(instrucciones, { instrucciones = it }, label = { Text("Instrucciones") })
            }
        },
        confirmButton = {
            TextButton(
                enabled = nombre.isNotBlank(),
                onClick = {
                    onCrear(
                        nombre, grupo, tipo,
                        (objetivo.toIntOrNull() ?: 12).coerceAtLeast(1),
                        (descanso.toIntOrNull() ?: 30),
                        instrucciones
                    )
                }
            ) { Text("Crear y agregar") }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}
