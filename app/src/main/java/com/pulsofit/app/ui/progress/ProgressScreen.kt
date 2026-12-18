package com.pulsofit.app.ui.progress

import android.app.Application
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsofit.app.PulsoFitApp
import com.pulsofit.app.data.RegistroPeso
import com.pulsofit.app.data.SesionCompletada
import com.pulsofit.app.ui.common.Tarjeta
import com.pulsofit.app.ui.common.TituloSeccion
import com.pulsofit.app.util.Fechas
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class ProgresoState(
    val sesiones: List<SesionCompletada> = emptyList(),
    val nombresRutinas: Map<Long, String> = emptyMap(),
    val pesos: List<RegistroPeso> = emptyList(),
    val totalEntrenamientos: Int = 0,
    val tiempoTotalSeg: Int = 0,
    val promedioAguaMl: Int = 0
)

class ProgresoViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as PulsoFitApp).repo

    val estado: StateFlow<ProgresoState> = combine(
        repo.sesiones, repo.pesos, repo.registrosAgua, repo.rutinas
    ) { sesiones, pesos, agua, rutinas ->
        val hoy = Fechas.hoy()
        val dias = (0..6).map { Fechas.diaString(hoy.minusDays(it.toLong())) }.toSet()
        val totalSemana = agua.filter { it.fechaDia in dias }.sumOf { it.mililitros }
        ProgresoState(
            sesiones = sesiones,
            nombresRutinas = rutinas.associate { it.rutina.id to it.rutina.nombre },
            pesos = pesos,
            totalEntrenamientos = sesiones.size,
            tiempoTotalSeg = sesiones.sumOf { it.duracionSegundos },
            promedioAguaMl = totalSemana / 7
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProgresoState())

    fun registrarPeso(kg: Float) {
        viewModelScope.launch { repo.agregarPeso(kg) }
    }

    fun borrarPeso(r: RegistroPeso) {
        viewModelScope.launch { repo.borrarPeso(r) }
    }
}

@Composable
fun ProgressScreen(vm: ProgresoViewModel = viewModel()) {
    val s by vm.estado.collectAsStateWithLifecycle()
    var mes by remember { mutableStateOf(YearMonth.now()) }
    var textoPeso by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("Progreso", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }

        // Estadísticas globales
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Dato(Modifier.weight(1f), "${s.totalEntrenamientos}", "entrenamientos")
                Dato(Modifier.weight(1f), Fechas.duracionLarga(s.tiempoTotalSeg), "tiempo total")
                Dato(Modifier.weight(1f), "${s.promedioAguaMl} ml", "agua/día (7 d)")
            }
        }

        // Calendario
        item {
            val dias = remember(s.sesiones) { s.sesiones.map { Fechas.aDia(it.fechaMillis) }.toSet() }
            Tarjeta(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { mes = mes.minusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior")
                    }
                    Text(
                        Fechas.mesAnio(mes.atDay(1)),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { mes = mes.plusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente")
                    }
                }
                Calendario(mes, dias)
            }
        }

        // Peso
        item {
            Tarjeta(Modifier.fillMaxWidth()) {
                TituloSeccion("Peso corporal")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = textoPeso,
                        onValueChange = { v -> textoPeso = v.filter { it.isDigit() || it == '.' || it == ',' }.take(6) },
                        label = { Text("Peso (kg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            textoPeso.replace(',', '.').toFloatOrNull()?.takeIf { it in 20f..400f }?.let {
                                vm.registrarPeso(it); textoPeso = ""
                            }
                        },
                        enabled = textoPeso.replace(',', '.').toFloatOrNull()?.let { it in 20f..400f } == true
                    ) { Text("Registrar") }
                }
                if (s.pesos.size >= 2) {
                    GraficaPeso(s.pesos, Modifier.fillMaxWidth().height(170.dp))
                    val ult = s.pesos.last().pesoKg
                    val primero = s.pesos.first().pesoKg
                    val dif = ult - primero
                    Text(
                        "Actual: %.1f kg · Cambio total: %+.1f kg".format(ult, dif),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text(
                        "Registra al menos dos pesos para ver la gráfica.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                s.pesos.takeLast(5).reversed().forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(Fechas.fechaCorta(p.fechaMillis), modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("%.1f kg".format(p.pesoKg), fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { vm.borrarPeso(p) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Borrar registro", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Historial
        item {
            Tarjeta(Modifier.fillMaxWidth()) {
                TituloSeccion("Historial de sesiones")
                if (s.sesiones.isEmpty()) {
                    Text("Aún no has completado entrenamientos.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                s.sesiones.take(20).forEach { ses ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.nombresRutinas[ses.rutinaId] ?: if (ses.rutinaId == 0L) "Ejercicio libre" else "Rutina eliminada", fontWeight = FontWeight.SemiBold)
                            Text(
                                Fechas.fechaHora(ses.fechaMillis),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "${Fechas.duracionLarga(ses.duracionSegundos)} · ${ses.caloriasEstimadas} kcal",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Dato(modifier: Modifier, valor: String, etiqueta: String) {
    Tarjeta(modifier) {
        Text(valor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Calendario(mes: YearMonth, diasConSesion: Set<LocalDate>) {
    val hoy = Fechas.hoy()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            listOf("L", "M", "X", "J", "V", "S", "D").forEach {
                Text(
                    it, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val offset = mes.atDay(1).dayOfWeek.value - 1
        val total = offset + mes.lengthOfMonth()
        val filas = (total + 6) / 7
        for (f in 0 until filas) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val n = f * 7 + c - offset + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                        if (n in 1..mes.lengthOfMonth()) {
                            val fecha = mes.atDay(n)
                            val entreno = fecha in diasConSesion
                            val esHoy = fecha == hoy
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            entreno -> MaterialTheme.colorScheme.primary
                                            esHoy -> MaterialTheme.colorScheme.surfaceContainerHighest
                                            else -> androidx.compose.ui.graphics.Color.Transparent
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "$n",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (entreno || esHoy) FontWeight.Bold else FontWeight.Normal,
                                    color = if (entreno) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GraficaPeso(pesos: List<RegistroPeso>, modifier: Modifier) {
    val verde = MaterialTheme.colorScheme.primary
    val rejilla = MaterialTheme.colorScheme.outlineVariant
    val texto = MaterialTheme.colorScheme.onSurfaceVariant
    val datos = pesos.takeLast(30)
    val min = datos.minOf { it.pesoKg }
    val max = datos.maxOf { it.pesoKg }
    val margen = ((max - min) * 0.15f).coerceAtLeast(0.5f)
    val lo = min - margen
    val hi = max + margen

    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("%.1f".format(hi), style = MaterialTheme.typography.labelSmall, color = texto)
            Text("kg", style = MaterialTheme.typography.labelSmall, color = texto)
        }
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            val w = size.width
            val h = size.height
            for (i in 0..3) {
                val y = h * i / 3f
                drawLine(rejilla, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }
            val n = datos.size
            fun punto(i: Int): Offset {
                val x = if (n == 1) w / 2 else w * i / (n - 1).toFloat()
                val y = h - (datos[i].pesoKg - lo) / (hi - lo) * h
                return Offset(x, y)
            }
            val path = Path()
            for (i in 0 until n) {
                val p = punto(i)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(path, verde, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            for (i in 0 until n) {
                drawCircle(verde, radius = 4.5.dp.toPx(), center = punto(i))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("%.1f".format(lo), style = MaterialTheme.typography.labelSmall, color = texto)
            Text(
                "${Fechas.fechaCorta(datos.first().fechaMillis)} → ${Fechas.fechaCorta(datos.last().fechaMillis)}",
                style = MaterialTheme.typography.labelSmall, color = texto
            )
        }
    }
}
