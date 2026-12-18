package com.pulsofit.app.ui.player

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsofit.app.ui.anim.EjercicioAnimado
import com.pulsofit.app.ui.common.Tarjeta
import com.pulsofit.app.util.Fechas

@Composable
fun PlayerScreen(rutinaId: Long, ejercicioId: String, onSalir: () -> Unit) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as Application
    val vm: PlayerViewModel = viewModel(key = "player_${rutinaId}_$ejercicioId", factory = PlayerViewModel.Factory(app, rutinaId, ejercicioId))
    val s by vm.estado.collectAsStateWithLifecycle()
    var confirmarSalida by remember { mutableStateOf(false) }

    // Mantener la pantalla encendida durante el entrenamiento
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    BackHandler(enabled = s.fase != Fase.FIN) { confirmarSalida = true }

    when {
        s.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Cargando…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        s.fase == Fase.FIN -> Resumen(s, vm, onSalir)
        else -> Reproductor(s, vm) { confirmarSalida = true }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Salir del entrenamiento?") },
            text = { Text("Se perderá el progreso de esta sesión.") },
            confirmButton = { TextButton(onClick = { confirmarSalida = false; onSalir() }) { Text("Salir") } },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Continuar") } }
        )
    }
}

@Composable
private fun Reproductor(s: PlayerState, vm: PlayerViewModel, onCerrar: () -> Unit) {
    val paso = s.actual ?: return
    val enDescanso = s.fase == Fase.DESCANSO
    // Durante el descanso se muestra el siguiente ejercicio como vista previa
    val mostrado = if (enDescanso) (s.proximo ?: paso) else paso
    val totalSeries = s.pasos.sumOf { it.series }
    val hechas = s.pasos.take(s.idx).sumOf { it.series } + (s.serie - 1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCerrar) { Icon(Icons.Filled.Close, contentDescription = "Cerrar") }
            Column(Modifier.weight(1f)) {
                Text(s.nombreRutina, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    "Ejercicio ${s.idx + 1} de ${s.pasos.size} · ${Fechas.mmSs(s.transcurrido)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        LinearProgressIndicator(
            progress = { if (totalSeries > 0) hechas.toFloat() / totalSeries else 0f },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )

        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 180.dp),
            contentAlignment = Alignment.Center
        ) {
            EjercicioAnimado(mostrado.ejercicio.claveAnimacion, Modifier.fillMaxSize())
        }

        if (enDescanso) {
            Text(
                "DESCANSO",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                Fechas.mmSs(s.restante),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 56.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Siguiente: ${mostrado.ejercicio.nombre} · serie ${s.proximaSerie} de ${mostrado.series}",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(onClick = { vm.masDescanso(15) }, modifier = Modifier.weight(1f)) { Text("+15s") }
                Button(onClick = vm::saltarDescanso, modifier = Modifier.weight(1f)) { Text("Saltar") }
            }
        } else {
            Text(
                paso.ejercicio.nombre,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Serie ${s.serie} de ${paso.series} · ${paso.ejercicio.grupoMuscular}",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (paso.ejercicio.tipo == "tiempo") {
                Text(
                    Fechas.mmSs(s.restante),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    "${paso.objetivo} repeticiones",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = vm::terminarSerie,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Serie hecha", fontWeight = FontWeight.Bold)
                }
            }
            Tarjeta(Modifier.fillMaxWidth().heightIn(max = 120.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        paso.ejercicio.instrucciones.lines().filter { it.isNotBlank() }
                            .mapIndexed { i, l -> "${i + 1}. $l" }.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = vm::anterior, enabled = s.idx > 0) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = null)
                Text("Anterior")
            }
            FilledIconButton(onClick = vm::alternarPausa, modifier = Modifier.size(60.dp)) {
                Icon(
                    if (s.pausado) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = if (s.pausado) "Reanudar" else "Pausar",
                    modifier = Modifier.size(32.dp)
                )
            }
            OutlinedButton(onClick = vm::siguiente) {
                Text(if (s.idx >= s.pasos.lastIndex) "Terminar" else "Siguiente")
                Icon(Icons.Filled.SkipNext, contentDescription = null)
            }
        }
        if (s.pausado) {
            Text(
                "En pausa",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun Resumen(s: PlayerState, vm: PlayerViewModel, onSalir: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.CheckCircle, contentDescription = null,
            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(84.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text("¡Entrenamiento completado!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(s.nombreRutina, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Tarjeta(Modifier.fillMaxWidth()) {
            FilaResumen("Duración", Fechas.duracionLarga(s.transcurrido) + " (${Fechas.mmSs(s.transcurrido)})")
            FilaResumen("Calorías estimadas", "${s.calorias} kcal")
            FilaResumen("Ejercicios", "${s.pasos.size}")
            FilaResumen("Series totales", "${s.pasos.sumOf { it.series }}")
        }
        Spacer(Modifier.height(20.dp))
        if (s.pasos.isNotEmpty()) {
            Button(
                onClick = { vm.guardarSesion(onSalir) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Guardar sesión", fontWeight = FontWeight.Bold) }
            TextButton(onClick = onSalir) { Text("Descartar") }
        } else {
            Text("Esta rutina no tiene ejercicios.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onSalir) { Text("Volver") }
        }
    }
}

@Composable
private fun FilaResumen(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etiqueta, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, fontWeight = FontWeight.Bold)
    }
}
