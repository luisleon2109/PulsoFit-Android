package com.pulsofit.app.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import com.pulsofit.app.ui.anim.EjercicioAnimado
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pulsofit.app.data.Ejercicio
import com.pulsofit.app.data.RutinaEjercicio

@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = contenido
        )
    }
}

@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    )
}

object Calorias {
    /** Estimación MET: kcal = MET × peso(kg) × horas. Se usa un MET medio de 5.5 para circuitos en casa. */
    fun estimar(pesoKg: Float, segundos: Int, met: Float = 5.5f): Int =
        (met * pesoKg * segundos / 3600f).toInt().coerceAtLeast(if (segundos > 0) 1 else 0)

    fun minutosEstimados(items: List<RutinaEjercicio>, ejercicios: Map<String, Ejercicio>): Int {
        var seg = 0
        for (i in items) {
            val ej = ejercicios[i.ejercicioId] ?: continue
            val trabajo = if (ej.tipo == "tiempo") i.objetivo else i.objetivo * 3
            seg += i.series * (trabajo + ej.descansoSegundos)
        }
        return (seg / 60).coerceAtLeast(1)
    }
}


/** Recuadro redondeado con degradado rojo/negro que muestra la animación del ejercicio. */
@Composable
fun VistaEjercicio(clave: String, modifier: Modifier = Modifier, alto: Dp = 150.dp, animar: Boolean = true) {
    val primario = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(alto)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(primario.copy(alpha = 0.20f), MaterialTheme.colorScheme.surfaceContainerHigh)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        EjercicioAnimado(clave, Modifier.padding(6.dp), animar)
    }
}

/** Etiqueta pequeña (grupo, nivel, equipo). */
@Composable
fun Insignia(texto: String, destacada: Boolean = false, modifier: Modifier = Modifier) {
    val fondo = if (destacada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
    val tinta = if (destacada) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(texto, color = tinta, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
