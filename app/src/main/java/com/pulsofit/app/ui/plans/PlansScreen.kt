package com.pulsofit.app.ui.plans

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsofit.app.PulsoFitApp
import com.pulsofit.app.data.RutinaConItems
import com.pulsofit.app.ui.common.Tarjeta
import com.pulsofit.app.ui.common.VistaEjercicio
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlansViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as PulsoFitApp).repo

    val rutinas: StateFlow<List<RutinaConItems>> =
        repo.rutinas.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val claves: StateFlow<Map<String, String>> =
        repo.ejercicios.map { l -> l.associate { it.id to it.claveAnimacion } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val nombresEjercicios: StateFlow<Map<String, String>> =
        repo.ejercicios.map { l -> l.associate { it.id to it.nombre } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun eliminar(id: Long) {
        viewModelScope.launch { repo.eliminarRutina(id) }
    }
}

@Composable
fun PlansScreen(
    onComenzar: (Long) -> Unit,
    onEditar: (Long) -> Unit,
    onCrear: () -> Unit,
    vm: PlansViewModel = viewModel()
) {
    val rutinas by vm.rutinas.collectAsStateWithLifecycle()
    val nombres by vm.nombresEjercicios.collectAsStateWithLifecycle()
    val claves by vm.claves.collectAsStateWithLifecycle()
    var porEliminar by remember { mutableStateOf<RutinaConItems?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Planes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Rutinas listas para usar o crea las tuyas.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (rutinas.isEmpty()) {
                item {
                    Tarjeta(Modifier.fillMaxWidth()) {
                        Text("No tienes rutinas todavía. Toca + para crear una.")
                    }
                }
            }
            items(rutinas, key = { it.rutina.id }) { r ->
                Tarjeta(Modifier.fillMaxWidth()) {
                    VistaEjercicio(claves[r.items.firstOrNull()?.ejercicioId] ?: "generico", alto = 140.dp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.rutina.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "${r.items.size} ejercicios · ${r.rutina.diasSemana.replace(",", " ")}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        AssistChip(onClick = {}, label = { Text(r.rutina.nivel) })
                    }
                    if (r.rutina.descripcion.isNotBlank()) Text(r.rutina.descripcion, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        r.items.joinToString(" · ") { "${nombres[it.ejercicioId] ?: "?"} ${it.series}×${it.objetivo}" },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { onComenzar(r.rutina.id) },
                            enabled = r.items.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(4.dp))
                            Text("Comenzar")
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { onEditar(r.rutina.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar")
                        }
                        IconButton(onClick = { porEliminar = r }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onCrear,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Crear rutina")
        }
    }

    porEliminar?.let { r ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar rutina") },
            text = { Text("¿Eliminar \"${r.rutina.nombre}\"? Las sesiones ya completadas se conservan.") },
            confirmButton = {
                TextButton(onClick = { vm.eliminar(r.rutina.id); porEliminar = null }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}
