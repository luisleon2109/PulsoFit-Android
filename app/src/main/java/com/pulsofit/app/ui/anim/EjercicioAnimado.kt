package com.pulsofit.app.ui.anim

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.util.lerp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Figura articulada que ejecuta en bucle el movimiento del ejercicio.
 *
 * - Si existe `res/raw/<ejercicioId>.json` se usa Lottie con prioridad.
 * - Si no, se dibuja la animación procedural con Canvas.
 * - Claves desconocidas (ejercicios creados por el usuario) muestran una animación genérica.
 *
 * [animar] = false dibuja un fotograma fijo (útil en listas mientras se hace scroll).
 */
@Composable
fun EjercicioAnimado(ejercicioId: String, modifier: Modifier = Modifier, animar: Boolean = true) {
    val context = LocalContext.current
    val rawId = remember(ejercicioId) {
        context.resources.getIdentifier(ejercicioId.lowercase(), "raw", context.packageName)
    }
    if (rawId != 0) {
        val composition = rememberLottieComposition(LottieCompositionSpec.RawRes(rawId))
        LottieAnimation(
            composition = composition.value,
            iterations = LottieConstants.IterateForever,
            isPlaying = animar,
            modifier = modifier
        )
    } else {
        FiguraCanvas(ejercicioId, modifier, animar)
    }
}

// ---------------------------------------------------------------------------------------------
// Render
// ---------------------------------------------------------------------------------------------

@Composable
private fun FiguraCanvas(ejercicioId: String, modifier: Modifier, animar: Boolean) {
    val anim = remember(ejercicioId) { animacionPara(ejercicioId) }
    val color = MaterialTheme.colorScheme.primary
    val tinta = MaterialTheme.colorScheme.onSurface
    val fase: androidx.compose.runtime.State<Float> = if (animar) {
        rememberInfiniteTransition(label = "ejercicio").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(anim.duracionMs, easing = LinearEasing), RepeatMode.Restart),
            label = "fase"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.5f) }
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val t = fase.value
        val s = min(size.width / 1.4f, size.height / 1.0f) * anim.zoom
        fun m(o: Offset) = Offset(size.width / 2f + o.x * s, size.height / 2f + (o.y - 0.5f) * s)

        if (anim.halo) {
            val e = ola(t)
            drawCircle(
                color = color.copy(alpha = 0.07f + 0.07f * e),
                radius = (0.40f + 0.04f * e) * s,
                center = m(Offset(0f, 0.50f))
            )
        }
        if (anim.suelo) {
            drawLine(
                color = tinta.copy(alpha = 0.18f),
                start = m(Offset(-0.66f, SUELO + 0.021f)),
                end = m(Offset(0.66f, SUELO + 0.021f)),
                strokeWidth = 0.012f * s,
                cap = StrokeCap.Round
            )
        }
        for (l in anim.props) {
            drawLine(tinta.copy(alpha = 0.32f), m(Offset(l.x0, l.y0)), m(Offset(l.x1, l.y1)), strokeWidth = l.grosor * s, cap = StrokeCap.Round)
        }
        dibujarFigura(anim.pose(t), color, tinta, anim.pesas, 0.042f * s, s, ::m)
    }
}

private fun DrawScope.dibujarFigura(
    p: Pose, color: Color, tinta: Color, pesas: Boolean, trazo: Float, escala: Float, m: (Offset) -> Offset
) {
    val hombro = p.hombro
    val manos = ArrayList<Offset>(2)

    fun limbo(raiz: Offset, objetivo: Offset, flex: Float, dedo: Offset, alpha: Float, esMano: Boolean) {
        val (medio, fin) = ik(raiz, objetivo, if (esMano) BRAZO else PIERNA, if (esMano) BRAZO else PIERNA, flex)
        val path = Path().apply {
            val a = m(raiz); val b = m(medio); val c = m(fin)
            moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y)
            if (dedo != Offset.Zero) { val d = m(fin + dedo); lineTo(d.x, d.y) }
        }
        drawPath(path, color.copy(alpha = alpha), style = Stroke(width = trazo, cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (esMano) manos.add(fin)
    }

    val dedo = Offset(p.punta, p.puntaDy)
    // Lejanos (más tenues)
    limbo(p.cadera, p.pieF, p.flexPiernaF ?: p.flexPierna, dedo, p.alphaLejano, false)
    limbo(hombro, p.manoF, p.flexBrazo, Offset.Zero, p.alphaLejano, true)

    // Tronco y cabeza
    drawLine(color, m(p.cadera), m(hombro), strokeWidth = trazo * 1.5f, cap = StrokeCap.Round)
    val dir = rotar(normalizar(hombro - p.cadera), p.inclinaCabeza)
    drawCircle(color, radius = RADIO_CABEZA * escala, center = m(hombro + dir * (CUELLO + RADIO_CABEZA)))

    // Cercanos
    limbo(p.cadera, p.pieN, p.flexPierna, dedo, 1f, false)
    limbo(hombro, p.manoN, p.flexBrazo, Offset.Zero, 1f, true)

    if (pesas) {
        for (mano in manos) {
            val a = m(mano + Offset(-0.045f, 0f)); val b = m(mano + Offset(0.045f, 0f))
            drawLine(tinta.copy(alpha = 0.9f), a, b, strokeWidth = 0.02f * escala, cap = StrokeCap.Round)
            drawCircle(tinta.copy(alpha = 0.9f), 0.026f * escala, a)
            drawCircle(tinta.copy(alpha = 0.9f), 0.026f * escala, b)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Modelo de pose y cinemática
// ---------------------------------------------------------------------------------------------

internal const val SUELO = 0.92f
internal const val TORSO = 0.30f
internal const val BRAZO = 0.15f
internal const val PIERNA = 0.21f
internal const val RADIO_CABEZA = 0.06f
internal const val CUELLO = 0.03f
internal const val LARGO_PIERNA = 0.415f

/** Pose vista de lado (cara a la derecha). Cadera + ángulo del tronco; manos y pies se resuelven con IK. */
internal data class Pose(
    val cadera: Offset,
    /** Inclinación del tronco respecto a la vertical, en grados. Positivo = hombro adelante (derecha). */
    val angulo: Float,
    val manoN: Offset,
    val manoF: Offset,
    val pieN: Offset,
    val pieF: Offset,
    val punta: Float = 0.035f,
    val puntaDy: Float = 0f,
    val alphaLejano: Float = 0.5f,
    val inclinaCabeza: Float = 0f,
    val flexBrazo: Float = -1f,
    val flexPierna: Float = 1f,
    val flexPiernaF: Float? = null
) {
    val hombro: Offset get() = hombroDe(cadera, angulo)
}

internal fun lerp(a: Pose, b: Pose, t: Float) = Pose(
    cadera = lerp(a.cadera, b.cadera, t),
    angulo = lerp(a.angulo, b.angulo, t),
    manoN = lerp(a.manoN, b.manoN, t),
    manoF = lerp(a.manoF, b.manoF, t),
    pieN = lerp(a.pieN, b.pieN, t),
    pieF = lerp(a.pieF, b.pieF, t),
    punta = lerp(a.punta, b.punta, t),
    puntaDy = lerp(a.puntaDy, b.puntaDy, t),
    alphaLejano = lerp(a.alphaLejano, b.alphaLejano, t),
    inclinaCabeza = lerp(a.inclinaCabeza, b.inclinaCabeza, t),
    flexBrazo = a.flexBrazo,
    flexPierna = a.flexPierna,
    flexPiernaF = a.flexPiernaF
)

internal fun O(x: Float, y: Float) = Offset(x, y)
internal fun rad(d: Float) = d * (PI.toFloat() / 180f)
internal fun deg(r: Float) = r * (180f / PI.toFloat())
internal fun hombroDe(c: Offset, a: Float) = c + O(sin(rad(a)), -cos(rad(a))) * TORSO
internal fun caderaDe(h: Offset, a: Float) = h - O(sin(rad(a)), -cos(rad(a))) * TORSO
internal fun cabezaDe(c: Offset, a: Float): Offset {
    val h = hombroDe(c, a)
    return h + normalizar(h - c) * (CUELLO + RADIO_CABEZA)
}

/** 0 → 1 → 0 suave a lo largo de un ciclo t en [0,1). */
internal fun ola(t: Float): Float = 0.5f - 0.5f * cos(2f * PI.toFloat() * t)

internal fun suave(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

internal fun normalizar(o: Offset): Offset {
    val d = o.getDistance()
    return if (d < 1e-5f) Offset(0f, -1f) else o / d
}

internal fun rotar(o: Offset, grados: Float): Offset {
    if (grados == 0f) return o
    val r = rad(grados)
    return Offset(o.x * cos(r) - o.y * sin(r), o.x * sin(r) + o.y * cos(r))
}

/** IK de dos segmentos. Devuelve (articulación media, extremo). */
internal fun ik(raiz: Offset, objetivo: Offset, l1: Float, l2: Float, flex: Float): Pair<Offset, Offset> {
    val d = objetivo - raiz
    val dist = d.getDistance()
    val dir = if (dist < 1e-5f) Offset(0f, 1f) else d / dist
    val c = dist.coerceIn(kotlin.math.abs(l1 - l2) + 0.002f, l1 + l2 - 0.001f)
    val a = (l1 * l1 - l2 * l2 + c * c) / (2f * c)
    val h = sqrt(max(0f, l1 * l1 - a * a))
    val perp = Offset(dir.y, -dir.x) * flex
    return (raiz + dir * a + perp * h) to (raiz + dir * c)
}

internal class Linea(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val grosor: Float = 0.016f)

internal fun banco(x0: Float, x1: Float, top: Float) = listOf(
    Linea(x0, top + 0.012f, x1, top + 0.012f, 0.03f),
    Linea(x0 + 0.03f, top, x0 + 0.03f, SUELO + 0.02f),
    Linea(x1 - 0.03f, top, x1 - 0.03f, SUELO + 0.02f)
)

internal class Anim(
    val duracionMs: Int,
    val props: List<Linea> = emptyList(),
    val halo: Boolean = false,
    val pesas: Boolean = false,
    val zoom: Float = 1f,
    val suelo: Boolean = true,
    val pose: (Float) -> Pose
)

internal fun animacionPara(id: String): Anim = when (id) {
    // ---- Pecho
    "flexiones" -> Anim(2200) { t -> poseFlexion(lerp(0.31f, 0.09f, ola(t))) }
    "flexiones_diamante" -> Anim(2600) { t -> poseFlexion(lerp(0.31f, 0.08f, ola(t)), 0.2f) }
    "flexiones_inclinadas" -> Anim(2200, banco(-0.04f, 0.18f, SUELO - 0.22f)) { t ->
        poseFlexionVar(lerp(0.30f, 0.09f, ola(t)), alzaMano = 0.22f, manoX = 0.05f)
    }
    "flexiones_declinadas" -> Anim(2400, banco(-0.62f, -0.34f, SUELO - 0.22f)) { t ->
        poseFlexionVar(lerp(0.29f, 0.09f, ola(t)), alzaPie = 0.22f, manoX = 0.25f)
    }
    "flexiones_rodillas" -> Anim(2200) { t -> poseFlexionVar(lerp(0.27f, 0.08f, ola(t)), rodillas = true, manoX = 0.1f) }
    "aperturas" -> Anim(2600, pesas = true) { t -> poseAperturas(ola(t)) }
    "press_plano" -> Anim(2600, pesas = true) { t -> posePressPlano(ola(t)) }
    "press_inclinado" -> Anim(2600, pesas = true, props = listOf(
        Linea(-0.05f, 0.80f, -0.25f, 0.50f, 0.03f), Linea(-0.07f, 0.82f, 0.10f, 0.82f, 0.03f)
    )) { t -> posePressInclinado(ola(t)) }
    // ---- Espalda
    "remo_mancuerna" -> Anim(2400, pesas = true) { t -> poseRemo(ola(t)) }
    "dominadas" -> Anim(2800, props = listOf(Linea(-0.30f, 0.02f, 0.30f, 0.02f, 0.02f)), zoom = 0.8f, suelo = false) { t ->
        poseDominada(ola(t))
    }
    "superman" -> Anim(2600) { t -> poseSuperman(ola(t), soloTronco = false) }
    "extension_lumbar" -> Anim(2600) { t -> poseSuperman(ola(t), soloTronco = true) }
    "pullover" -> Anim(3000, pesas = true) { t -> posePullover(ola(t)) }
    "buenos_dias" -> Anim(2800) { t -> poseBuenosDias(ola(t)) }
    // ---- Piernas y glúteos
    "sentadillas" -> Anim(2600) { t -> poseSentadilla(ola(t)) }
    "sentadilla_goblet" -> Anim(2600, pesas = true) { t -> poseSentadilla(ola(t), pecho = true) }
    "sentadilla_sumo" -> Anim(2800) { t -> poseSumo(ola(t)) }
    "sentadilla_profunda" -> Anim(3600) { t -> poseSentadilla(0.7f + 0.3f * ola(t), pecho = true, oracion = true) }
    "sentadilla_salto" -> Anim(2200) { t -> keyframes(KF_SENTADILLA_SALTO, t) }
    "sentadilla_bulgara" -> Anim(2800, banco(-0.52f, -0.26f, 0.66f)) { t -> poseBulgara(ola(t)) }
    "zancadas" -> Anim(3200) { t -> poseZancada(ola(t)) }
    "zancada_lateral" -> Anim(3000) { t -> poseZancadaLateral(ola(t)) }
    "peso_muerto_rumano" -> Anim(2800, pesas = true) { t -> posePesoMuerto(ola(t)) }
    "elevacion_talones" -> Anim(1800) { t -> poseTalones(ola(t)) }
    "wall_sit" -> Anim(3000, listOf(Linea(-0.31f, 0.05f, -0.31f, SUELO, 0.03f))) { t -> poseWallSit(t) }
    "puente_gluteo" -> Anim(2800) { t -> posePuente(ola(t)) }
    "puente_una_pierna" -> Anim(3000) { t -> posePuente(ola(t), unaPierna = true) }
    "hip_thrust" -> Anim(2800, banco(-0.52f, -0.22f, 0.67f)) { t -> poseHipThrust(ola(t)) }
    "patada_gluteo" -> Anim(2200) { t -> poseCuadrupedo(kick = ola(t)) }
    // ---- Hombros
    "press_militar" -> Anim(2600, pesas = true) { t -> pose(hombrosPress(ola(t))) }
    "elevaciones_laterales" -> Anim(2600, pesas = true) { t -> poseElevLateral(ola(t)) }
    "elevaciones_frontales" -> Anim(2600, pesas = true) { t -> poseElevFrontal(ola(t)) }
    "pajaros" -> Anim(2600, pesas = true) { t -> posePajaros(ola(t)) }
    "flexiones_pike" -> Anim(2600) { t -> posePike(ola(t)) }
    // ---- Brazos
    "curl_alterno" -> Anim(3600, pesas = true) { t -> poseCurl(t, alterno = true) }
    "curl_doble" -> Anim(2600, pesas = true) { t -> poseCurl(t, alterno = false) }
    "fondos_triceps" -> Anim(2200, banco(-0.47f, -0.17f, 0.67f)) { t -> poseFondo(ola(t)) }
    "extension_triceps" -> Anim(2800, pesas = true) { t -> poseExtensionTriceps(ola(t)) }
    "patada_triceps" -> Anim(2400, pesas = true) { t -> posePatadaTriceps(ola(t)) }
    // ---- Core
    "plancha" -> Anim(4000) { t -> posePlancha(ola(t)) }
    "plancha_lateral" -> Anim(4000) { t -> posePlancha(ola(t), lateral = true) }
    "abdominales" -> Anim(2200) { t -> poseAbdominal(ola(t)) }
    "situps" -> Anim(2800) { t -> poseAbdominal(ola(t), -8f) }
    "bicicleta" -> Anim(1800) { t -> poseBicicleta(ola(t)) }
    "elevaciones_piernas" -> Anim(2600) { t -> poseElevPiernas(ola(t)) }
    "tijeras" -> Anim(800) { t -> poseTijeras(ola(t)) }
    "russian_twist" -> Anim(2200) { t -> poseRussian(t) }
    "dead_bug" -> Anim(3600) { t -> poseDeadBug(ola(t)) }
    "bird_dog" -> Anim(4000) { t -> poseCuadrupedo(aves = t) }
    // ---- Cardio / HIIT
    "jumping_jacks" -> Anim(1000) { t -> poseJumpingJack(ola(t)) }
    "burpees" -> Anim(4400) { t -> keyframes(KF_BURPEE, t) }
    "escaladores" -> Anim(760) { t -> poseEscalador(ola(t)) }
    "rodillas_altas" -> Anim(700) { t -> poseRodillasAltas(ola(t), atras = false) }
    "talones_gluteo" -> Anim(700) { t -> poseRodillasAltas(ola(t), atras = true) }
    "boxeo" -> Anim(900) { t -> poseBoxeo(ola(t)) }
    "salto_cuerda" -> Anim(600) { t -> poseCuerda(t) }
    "salto_tijera" -> Anim(1700) { t -> poseSaltoTijera(t) }
    // ---- Movilidad
    "circulos_brazos" -> Anim(3000) { t -> poseCirculosBrazos(t) }
    "circulos_cadera" -> Anim(3600) { t -> poseCirculosCadera(t) }
    "gato_camello" -> Anim(4000) { t -> poseCuadrupedo(gato = ola(t)) }
    "cobra" -> Anim(4000) { t -> poseCobra(ola(t)) }
    "estiramiento_cuadriceps" -> Anim(4000) { t -> poseEstCuadriceps(ola(t)) }
    "forward_fold" -> Anim(4400) { t -> poseForwardFold(ola(t)) }
    "estiramiento_pecho" -> Anim(3600) { t -> poseEstPecho(ola(t)) }
    "rodillas_pecho" -> Anim(3600) { t -> poseRodillasPecho(ola(t)) }
    else -> Anim(3200, halo = true) { t -> poseGenerica(ola(t)) }
}

// ---------------------------------------------------------------------------------------------
// Poses
// ---------------------------------------------------------------------------------------------

private val CAD_PIE = O(0f, SUELO - LARGO_PIERNA)
private val CAD_SUELO = O(0f, SUELO - 0.03f)
private val PIE_N = O(0.03f, SUELO)
private val PIE_F = O(-0.03f, SUELO)

private fun poseDePie(): Pose {
    val h = hombroDe(CAD_PIE, 0f)
    return Pose(CAD_PIE, 0f, h + O(0.02f, 0.285f), h + O(-0.02f, 0.285f), PIE_N, PIE_F)
}

/** De pie con manos relativas al hombro (útil para ejercicios de hombro/brazo). */
private fun pose(manos: Pair<Offset, Offset>, ang: Float = 0f, cadera: Offset = CAD_PIE): Pose {
    val h = hombroDe(cadera, ang)
    return Pose(cadera, ang, h + manos.first, h + manos.second, PIE_N, PIE_F)
}

private fun poseFlexion(h: Float, manoX: Float = 0.22f) = poseFlexionVar(h, manoX = manoX)

private fun poseFlexionVar(
    h: Float, alzaMano: Float = 0f, alzaPie: Float = 0f, rodillas: Boolean = false, manoX: Float = 0.22f
): Pose {
    val pieX = -0.45f
    val largo = if (rodillas) 0.51f else 0.72f
    val frac = if (rodillas) 0.21f / 0.51f else 0.42f / 0.72f
    val yMano = SUELO - alzaMano
    val yPie = SUELO - alzaPie
    val yHombro = yMano - h
    val dy = yPie - yHombro
    val dx = sqrt(max(0.01f, largo * largo - dy * dy))
    val hombro = O(pieX + dx, yHombro)
    val pie = O(pieX, yPie)
    val cadera = pie + (hombro - pie) * frac
    val pieObj = if (rodillas) pie + O(-0.19f, -0.09f) else pie
    return Pose(
        cadera, deg(atan2(dx, dy)),
        manoN = O(manoX, yMano), manoF = O(manoX + 0.03f, yMano),
        pieN = pieObj, pieF = pieObj + O(0.02f, 0f), punta = 0f, inclinaCabeza = 12f
    )
}

private fun posePike(e: Float): Pose {
    val cadera = O(-0.10f, SUELO - 0.38f)
    return Pose(
        cadera, lerp(120f, 155f, e),
        manoN = O(0.25f, SUELO), manoF = O(0.28f, SUELO),
        pieN = O(-0.30f, SUELO), pieF = O(-0.27f, SUELO), punta = 0f, inclinaCabeza = 20f
    )
}

private fun poseSentadilla(e: Float, pecho: Boolean = false, oracion: Boolean = false): Pose {
    val cadera = O(lerp(0f, -0.17f, e), lerp(SUELO - LARGO_PIERNA, SUELO - 0.25f, e))
    val ang = lerp(0f, 40f, e)
    val h = hombroDe(cadera, ang)
    val mano = when {
        oracion -> h + O(0.12f, 0.12f)
        pecho -> h + O(0.10f, 0.11f)
        else -> lerp(h + O(0.02f, 0.285f), h + O(0.28f, 0f), e)
    }
    return Pose(cadera, ang, mano, mano + O(0f, 0.02f), PIE_N, PIE_F)
}

private fun poseSumo(e: Float): Pose {
    val cadera = O(0f, lerp(0.57f, 0.70f, e))
    val h = hombroDe(cadera, 0f)
    return Pose(
        cadera, 0f,
        manoN = h + O(0.05f, 0.12f), manoF = h + O(-0.05f, 0.12f),
        pieN = O(0.20f, SUELO), pieF = O(-0.20f, SUELO),
        punta = 0f, alphaLejano = 1f, flexPierna = 1f, flexPiernaF = -1f
    )
}

private fun poseBulgara(e: Float): Pose {
    val cadera = O(0f, lerp(0.56f, 0.70f, e))
    val ang = lerp(0f, 12f, e)
    val h = hombroDe(cadera, ang)
    return Pose(cadera, ang, h + O(0.13f, 0.10f), h + O(0.15f, 0.08f), O(0.20f, SUELO), O(-0.30f, 0.65f), alphaLejano = 0.6f)
}

private fun poseZancada(e: Float): Pose {
    val paso = suave(min(1f, e / 0.4f))
    val bajar = suave(max(0f, (e - 0.4f) / 0.6f))
    val sep = lerp(0.04f, 0.25f, paso)
    val alto = sqrt(max(0.01f, LARGO_PIERNA * LARGO_PIERNA - sep * sep))
    val cadera = O(0f, SUELO - alto + bajar * 0.15f)
    val h = hombroDe(cadera, 4f)
    return Pose(cadera, 4f, h + O(0.13f, 0.09f), h + O(0.15f, 0.07f), O(sep, SUELO), O(-sep, SUELO), alphaLejano = 0.6f)
}

private fun poseZancadaLateral(e: Float): Pose {
    val cadera = O(lerp(0f, 0.17f, e), lerp(SUELO - LARGO_PIERNA, 0.62f, e))
    val h = hombroDe(cadera, 0f)
    return Pose(
        cadera, 0f, h + O(0.05f, 0.12f), h + O(-0.05f, 0.12f),
        pieN = O(lerp(0.05f, 0.32f, e), SUELO), pieF = O(lerp(-0.05f, -0.12f, e), SUELO),
        punta = 0f, alphaLejano = 1f, flexPierna = 1f, flexPiernaF = -1f
    )
}

private fun posePesoMuerto(e: Float): Pose {
    val cadera = O(lerp(0f, -0.12f, e), SUELO - 0.40f)
    val ang = lerp(0f, 78f, e)
    val h = hombroDe(cadera, ang)
    return Pose(cadera, ang, h + O(0.02f, 0.285f), h + O(-0.01f, 0.285f), PIE_N, PIE_F)
}

private fun poseBuenosDias(e: Float): Pose {
    val cadera = O(lerp(0f, -0.12f, e), SUELO - 0.40f)
    val ang = lerp(0f, 72f, e)
    val cab = cabezaDe(cadera, ang)
    return Pose(cadera, ang, cab + O(0f, 0.02f), cab + O(-0.02f, 0.03f), PIE_N, PIE_F)
}

private fun poseTalones(e: Float): Pose {
    val y = SUELO - 0.045f * e
    val cadera = O(0f, y - LARGO_PIERNA)
    val h = hombroDe(cadera, 0f)
    return Pose(
        cadera, 0f, h + O(0.02f, 0.285f), h + O(-0.02f, 0.285f),
        pieN = O(0.03f, y), pieF = O(-0.03f, y), punta = 0.035f, puntaDy = 0.045f * e
    )
}

private fun poseWallSit(t: Float): Pose {
    val temblor = 0.003f * sin(8f * PI.toFloat() * t)
    val cadera = O(-0.24f, SUELO - 0.21f + temblor)
    return Pose(cadera, 0f, cadera + O(0.15f, -0.03f), cadera + O(0.13f, -0.02f), O(-0.03f, SUELO), O(0.0f, SUELO), alphaLejano = 0.6f)
}

private fun posePlancha(resp: Float, lateral: Boolean = false): Pose {
    val h = 0.155f + 0.008f * resp
    val pieX = -0.45f
    val largo = 0.72f
    val dx = sqrt(largo * largo - h * h)
    val hombro = O(pieX + dx, SUELO - h)
    val pie = O(pieX, SUELO)
    val cadera = pie + (hombro - pie) * (0.42f / largo) + O(0f, -0.004f * resp)
    return Pose(
        cadera, deg(atan2(dx, h)),
        manoN = O(hombro.x + 0.15f, SUELO),
        manoF = if (lateral) hombro + O(0.0f, -0.29f) else O(hombro.x + 0.17f, SUELO),
        pieN = pie, pieF = O(pieX + 0.02f, SUELO), punta = 0f, inclinaCabeza = 8f
    )
}

private fun posePuente(e: Float, unaPierna: Boolean = false) = poseTendidoPuente(O(-0.30f, SUELO - 0.03f), lerp(0f, 40f, e), unaPierna)

private fun poseTendidoPuente(hombro: Offset, betaDeg: Float, unaPierna: Boolean): Pose {
    val b = rad(betaDeg)
    val cadera = hombro + O(cos(b), -sin(b)) * TORSO
    val pieF = if (unaPierna) cadera + O(0.82f, -0.57f) * 0.41f else O(0.31f, SUELO)
    return Pose(
        cadera, -(90f + betaDeg),
        manoN = hombro + O(0.27f, 0f), manoF = hombro + O(0.25f, 0.01f),
        pieN = O(0.27f, SUELO), pieF = pieF, punta = 0f
    )
}

private fun poseHipThrust(e: Float): Pose {
    val hombro = O(-0.30f, 0.645f)
    val p = poseTendidoPuente(hombro, lerp(-45f, 0f, e), false)
    return p.copy(manoN = p.cadera + O(0.02f, -0.03f), manoF = p.cadera + O(0.04f, -0.02f))
}

private fun poseAbdominal(e: Float, anguloMax: Float = -42f): Pose {
    val ang = lerp(-90f, anguloMax, e)
    val cab = cabezaDe(CAD_SUELO, ang)
    return Pose(
        CAD_SUELO, ang, cab + O(0.02f, 0.01f), cab + O(0f, 0.03f),
        O(0.30f, SUELO), O(0.34f, SUELO), punta = 0f, alphaLejano = 0.55f
    )
}

private fun poseBicicleta(e: Float): Pose {
    val ang = -62f
    val cab = cabezaDe(CAD_SUELO, ang)
    val ext = CAD_SUELO + O(0.40f, -0.10f)
    val tuck = CAD_SUELO + O(0.12f, -0.23f)
    return Pose(
        CAD_SUELO, ang, cab + O(0.01f, 0.02f), cab + O(0f, 0.03f),
        pieN = lerp(ext, tuck, e), pieF = lerp(tuck, ext, e), punta = 0f, alphaLejano = 0.8f
    )
}

private fun poseElevPiernas(e: Float): Pose {
    val phi = rad(lerp(8f, 85f, e))
    val pie = CAD_SUELO + O(cos(phi), -sin(phi)) * 0.41f
    val h = hombroDe(CAD_SUELO, -90f)
    return Pose(CAD_SUELO, -90f, h + O(0.27f, 0f), h + O(0.25f, 0.01f), pie, pie + O(0.02f, 0f), punta = 0f)
}

private fun poseTijeras(e: Float): Pose {
    val h = hombroDe(CAD_SUELO, -78f)
    fun pie(u: Float): Offset { val p = rad(lerp(10f, 34f, u)); return CAD_SUELO + O(cos(p), -sin(p)) * 0.41f }
    return Pose(CAD_SUELO, -78f, h + O(0.15f, 0.1f), h + O(0.15f, 0.1f), pie(e), pie(1f - e), punta = 0f, alphaLejano = 0.8f)
}

private fun poseRussian(t: Float): Pose {
    val cadera = O(0f, SUELO - 0.03f)
    val h = hombroDe(cadera, -35f)
    val mano = h + O(0.20f + 0.12f * sin(2f * PI.toFloat() * t), 0.10f + 0.03f * cos(2f * PI.toFloat() * t))
    return Pose(cadera, -35f, mano, mano + O(0.01f, 0.01f), cadera + O(0.33f, -0.25f), cadera + O(0.35f, -0.24f), punta = 0f)
}

private fun poseDeadBug(e: Float): Pose {
    val h = hombroDe(CAD_SUELO, -90f)
    val arriba = h + O(0.02f, -0.285f)
    val atras = h + O(-0.27f, -0.05f)
    val tab = CAD_SUELO + O(0.21f, -0.21f)
    val ext = CAD_SUELO + O(0.41f, -0.03f)
    return Pose(
        CAD_SUELO, -90f,
        manoN = lerp(arriba, atras, e), manoF = lerp(atras, arriba, e),
        pieN = lerp(ext, tab, e), pieF = lerp(tab, ext, e), punta = 0f, alphaLejano = 0.8f
    )
}

private fun poseCuadrupedo(kick: Float? = null, aves: Float? = null, gato: Float? = null): Pose {
    var cadera = O(-0.12f, SUELO - 0.22f)
    var ang = 90f
    var cabeza = 0f
    var manoN = O(0.20f, SUELO)
    var manoF = O(0.23f, SUELO)
    var pieN = O(-0.33f, SUELO)
    var pieF = O(-0.31f, SUELO)
    if (kick != null) {
        pieN = lerp(O(-0.33f, SUELO), O(cadera.x - 0.21f, cadera.y - 0.21f), kick)
    }
    if (aves != null) {
        val u = ola((aves * 2f) % 1f)
        val hS = hombroDe(cadera, ang)
        val manoExt = hS + O(0.29f, 0f)
        val pieExt = O(cadera.x - 0.42f, cadera.y)
        if (aves < 0.5f) { manoN = lerp(manoN, manoExt, u); pieF = lerp(pieF, pieExt, u) }
        else { manoF = lerp(manoF, manoExt, u); pieN = lerp(pieN, pieExt, u) }
    }
    if (gato != null) {
        ang = lerp(100f, 80f, gato)
        cabeza = lerp(-25f, 30f, gato)
    }
    return Pose(cadera, ang, manoN, manoF, pieN, pieF, punta = 0f, inclinaCabeza = cabeza, alphaLejano = 0.6f)
}

private fun poseSuperman(e: Float, soloTronco: Boolean): Pose {
    val cadera = O(0f, SUELO - 0.03f)
    val ang = lerp(90f, if (soloTronco) 62f else 78f, e)
    val h = hombroDe(cadera, ang)
    return if (soloTronco) {
        val cab = cabezaDe(cadera, ang)
        Pose(cadera, ang, cab + O(0.01f, 0.01f), cab + O(0f, 0.03f), O(-0.41f, SUELO - 0.03f), O(-0.43f, SUELO - 0.03f), punta = 0f, inclinaCabeza = -10f)
    } else {
        Pose(
            cadera, ang, h + O(0.27f, lerp(0f, -0.08f, e)), h + O(0.25f, lerp(0f, -0.08f, e)),
            O(-0.41f, SUELO - 0.03f - 0.12f * e), O(-0.39f, SUELO - 0.03f - 0.12f * e), punta = 0f, inclinaCabeza = -12f
        )
    }
}

private fun poseAperturas(e: Float): Pose {
    val h = hombroDe(CAD_SUELO + O(0f, 0f), -90f)
    val phi = rad(lerp(0f, 80f, e))
    val mano = h + O(0.05f + 0.1f * sin(phi), -0.28f * cos(phi))
    return Pose(CAD_SUELO, -90f, mano, mano + O(0.01f, 0f), O(0.30f, SUELO), O(0.34f, SUELO), punta = 0f)
}

private fun posePressPlano(e: Float): Pose {
    val h = hombroDe(CAD_SUELO, -90f)
    val mano = h + O(0.04f, lerp(-0.29f, -0.08f, e))
    return Pose(CAD_SUELO, -90f, mano, mano + O(0.01f, 0f), O(0.30f, SUELO), O(0.34f, SUELO), punta = 0f)
}

private fun posePressInclinado(e: Float): Pose {
    val cadera = O(0f, SUELO - 0.16f)
    val h = hombroDe(cadera, -38f)
    val mano = h + lerp(O(0.15f, -0.28f), O(0.10f, -0.05f), e)
    return Pose(cadera, -38f, mano, mano + O(0.01f, 0f), O(0.26f, SUELO), O(0.30f, SUELO), punta = 0f)
}

private fun poseRemo(e: Float): Pose {
    val cadera = O(-0.12f, SUELO - 0.41f)
    val h = hombroDe(cadera, 70f)
    val mano = h + lerp(O(0f, 0.285f), O(-0.12f, 0.10f), e)
    return Pose(cadera, 70f, mano, mano + O(0.01f, 0f), PIE_N, PIE_F)
}

private fun poseDominada(e: Float): Pose {
    val hombro = O(0f, lerp(0.02f + 0.29f, 0.02f + 0.09f, e))
    val cadera = hombro + O(0f, TORSO)
    return Pose(
        cadera, 0f, manoN = O(0.04f, 0.02f), manoF = O(-0.03f, 0.02f),
        pieN = cadera + O(-0.14f, 0.32f), pieF = cadera + O(-0.18f, 0.30f), punta = 0f, alphaLejano = 0.7f
    )
}

private fun posePullover(e: Float): Pose {
    val h = hombroDe(CAD_SUELO, -90f)
    val phi = rad(lerp(0f, 88f, e))
    val mano = h + O(-sin(phi), -cos(phi)) * 0.285f
    return Pose(CAD_SUELO, -90f, mano, mano + O(0f, 0.01f), O(0.30f, SUELO), O(0.34f, SUELO), punta = 0f)
}

private fun hombrosPress(e: Float): Pair<Offset, Offset> {
    val m = lerp(O(0.08f, 0.02f), O(0.02f, -0.285f), e)
    return m to m + O(-0.02f, 0f)
}

private fun poseElevLateral(e: Float): Pose {
    val h = hombroDe(CAD_PIE, 0f)
    val a = rad(lerp(8f, 90f, e))
    return Pose(
        CAD_PIE, 0f, h + O(sin(a), cos(a)) * 0.28f, h + O(-sin(a), cos(a)) * 0.28f,
        O(0.06f, SUELO), O(-0.06f, SUELO), punta = 0f, alphaLejano = 1f
    )
}

private fun poseElevFrontal(e: Float): Pose {
    val h = hombroDe(CAD_PIE, 0f)
    val a = rad(lerp(5f, 90f, e))
    val m = h + O(sin(a), cos(a)) * 0.285f
    return Pose(CAD_PIE, 0f, m, m + O(0f, 0.01f), PIE_N, PIE_F)
}

private fun posePajaros(e: Float): Pose {
    val cadera = O(-0.10f, SUELO - 0.405f)
    val h = hombroDe(cadera, 65f)
    val phi = rad(lerp(0f, 75f, e))
    val m = h + O(-0.10f * sin(phi), 0.285f * cos(phi))
    return Pose(cadera, 65f, m, m + O(0.02f, 0f), PIE_N, PIE_F)
}

private fun poseCurl(t: Float, alterno: Boolean): Pose {
    val h = hombroDe(CAD_PIE, 0f)
    val codo = h + O(0f, 0.15f)
    fun mano(u: Float): Offset { val p = rad(lerp(0f, 150f, u)); return codo + O(sin(p), cos(p)) * 0.15f }
    val uN = ola(t)
    val uF = if (alterno) ola((t + 0.5f) % 1f) else uN
    return Pose(CAD_PIE, 0f, mano(uN), mano(uF), PIE_N, PIE_F)
}

private fun poseExtensionTriceps(e: Float): Pose {
    val h = hombroDe(CAD_PIE, 0f)
    val codo = h + O(0f, -0.15f)
    val p = rad(lerp(0f, 150f, e))
    val m = codo + O(-sin(p), -cos(p)) * 0.15f
    return Pose(CAD_PIE, 0f, m, m + O(0.01f, 0f), PIE_N, PIE_F)
}

private fun posePatadaTriceps(e: Float): Pose {
    val cadera = O(-0.10f, SUELO - 0.405f)
    val h = hombroDe(cadera, 65f)
    val codo = h + O(-0.15f, 0.0f)
    val p = rad(lerp(0f, 90f, e))
    val m = codo + O(-sin(p), cos(p)) * 0.15f
    return Pose(cadera, 65f, m, m + O(0.01f, 0f), PIE_N, PIE_F)
}

private fun poseFondo(e: Float): Pose {
    val hombro = O(-0.20f, lerp(0.38f, 0.52f, e))
    val ang = -12f
    return Pose(
        caderaDe(hombro, ang), ang, manoN = O(-0.24f, 0.67f), manoF = O(-0.27f, 0.67f),
        pieN = O(0.20f, SUELO), pieF = O(0.23f, SUELO), alphaLejano = 0.55f
    )
}

private fun poseJumpingJack(e: Float): Pose {
    val sep = lerp(0.045f, 0.24f, e)
    val salto = 0.05f * sin(PI.toFloat() * e)
    val alto = sqrt(LARGO_PIERNA * LARGO_PIERNA - sep * sep)
    val cadera = O(0f, SUELO - salto - alto)
    val hombro = cadera + O(0f, -TORSO)
    val ang = rad(lerp(6f, 160f, e))
    return Pose(
        cadera, 0f,
        manoN = hombro + O(sin(ang), cos(ang)) * 0.296f, manoF = hombro + O(-sin(ang), cos(ang)) * 0.296f,
        pieN = O(sep, SUELO - salto), pieF = O(-sep, SUELO - salto), punta = 0f, alphaLejano = 1f
    )
}

private fun poseEscalador(u: Float): Pose {
    val base = poseFlexion(0.30f)
    fun pie(v: Float) = O(lerp(-0.45f, -0.04f, v), SUELO - 0.10f * sin(PI.toFloat() * v))
    return base.copy(pieN = pie(u), pieF = pie(1f - u), alphaLejano = 0.6f)
}

private fun poseRodillasAltas(u: Float, atras: Boolean): Pose {
    val rebote = 0.01f * sin(2f * PI.toFloat() * u)
    val cadera = O(0f, SUELO - LARGO_PIERNA + rebote)
    val h = hombroDe(cadera, 0f)
    val arriba = if (atras) O(-0.14f, SUELO - 0.26f) else O(0.14f, SUELO - 0.22f)
    val a = rad(lerp(-35f, 45f, u)); val b = rad(lerp(45f, -35f, u))
    return Pose(
        cadera, 0f, h + O(sin(a), cos(a)) * 0.27f, h + O(sin(b), cos(b)) * 0.27f,
        pieN = lerp(PIE_N, arriba, u), pieF = lerp(PIE_F, arriba, 1f - u)
    )
}

private fun poseBoxeo(u: Float): Pose {
    val cadera = O(0f, SUELO - LARGO_PIERNA + 0.005f)
    val h = hombroDe(cadera, 6f)
    val guardia = h + O(0.11f, 0.03f)
    val golpe = h + O(0.285f, 0.0f)
    return Pose(cadera, 6f, lerp(guardia, golpe, u), lerp(golpe, guardia, u), O(0.13f, SUELO), O(-0.13f, SUELO), alphaLejano = 0.7f)
}

private fun poseCuerda(t: Float): Pose {
    val salto = 0.035f * max(0f, sin(2f * PI.toFloat() * t))
    val cadera = O(0f, SUELO - LARGO_PIERNA - salto)
    val h = hombroDe(cadera, 0f)
    val g = 2f * PI.toFloat() * t
    val mN = cadera + O(0.13f + 0.02f * cos(g), -0.02f + 0.04f * sin(g))
    val mF = cadera + O(-0.13f - 0.02f * cos(g), -0.02f + 0.04f * sin(g))
    return Pose(cadera, 0f, mN, mF, O(0.03f, SUELO - salto), O(-0.03f, SUELO - salto), punta = 0f, alphaLejano = 1f)
        .let { it.copy(manoN = it.manoN.coerceAlcance(h)) }
}

private fun Offset.coerceAlcance(desde: Offset): Offset {
    val d = this - desde
    val l = d.getDistance()
    return if (l > 0.29f) desde + d / l * 0.29f else this
}

private fun poseSaltoTijera(t: Float): Pose {
    val signo = if (t < 0.5f) 1f else -1f
    val u = 1f - ola((t * 2f) % 1f)
    val sep = lerp(0.22f, 0.0f, u)
    val lift = 0.12f * u
    val cadera = O(0f, SUELO - lift - sqrt(max(0.01f, LARGO_PIERNA * LARGO_PIERNA - sep * sep)) + 0.15f * (1f - u))
    val h = hombroDe(cadera, 0f)
    val a = lerp(25f, 150f, u).let { rad(it) }
    return Pose(
        cadera, 0f, h + O(sin(a), cos(a)) * 0.28f, h + O(-sin(a), cos(a)) * 0.28f,
        pieN = O(signo * sep, SUELO - lift), pieF = O(-signo * sep, SUELO - lift), punta = 0f, alphaLejano = 1f
    )
}

private fun poseCirculosBrazos(t: Float): Pose {
    val h = hombroDe(CAD_PIE, 0f)
    val g = 2f * PI.toFloat() * t
    return Pose(
        CAD_PIE, 0f, h + O(cos(g), sin(g)) * 0.28f, h + O(-cos(g), sin(g)) * 0.28f,
        O(0.06f, SUELO), O(-0.06f, SUELO), punta = 0f, alphaLejano = 1f
    )
}

private fun poseCirculosCadera(t: Float): Pose {
    val g = 2f * PI.toFloat() * t
    val cadera = O(0.05f * cos(g), SUELO - LARGO_PIERNA + 0.01f + 0.012f * sin(g))
    val ang = -9f * cos(g)
    val h = hombroDe(cadera, ang)
    return Pose(cadera, ang, h + O(0.0f, 0.2f), h + O(0.0f, 0.2f), PIE_N, PIE_F)
}

private fun poseCobra(e: Float): Pose {
    val cadera = O(-0.10f, SUELO - 0.03f)
    val ang = lerp(88f, 38f, e)
    return Pose(
        cadera, ang, O(0.16f, SUELO), O(0.19f, SUELO),
        O(-0.51f, SUELO - 0.03f), O(-0.49f, SUELO - 0.03f), punta = 0f, inclinaCabeza = -22f * e
    )
}

private fun poseEstCuadriceps(e: Float): Pose {
    val h = hombroDe(CAD_PIE, 0f)
    val pie = O(-0.13f, SUELO - 0.22f - 0.02f * e)
    return Pose(CAD_PIE, 0f, pie, h + O(0.10f, 0.15f), pieN = pie, pieF = O(0.03f, SUELO), alphaLejano = 0.8f)
}

private fun poseForwardFold(e: Float): Pose {
    val cadera = O(-0.07f, SUELO - 0.41f)
    val ang = lerp(112f, 142f, e)
    return Pose(cadera, ang, O(0.10f, SUELO), O(0.13f, SUELO), PIE_N, PIE_F, inclinaCabeza = 10f)
}

private fun poseEstPecho(e: Float): Pose {
    val h = hombroDe(CAD_PIE, -3f)
    val m = h + lerp(O(-0.08f, 0.27f), O(-0.20f, 0.17f), e)
    return Pose(CAD_PIE, -3f, m, m + O(0.01f, 0f), PIE_N, PIE_F)
}

private fun poseRodillasPecho(e: Float): Pose {
    val h = hombroDe(CAD_SUELO, -90f)
    val pie = lerp(O(0.30f, SUELO), O(0.12f, SUELO - 0.26f), e)
    val mano = lerp(h + O(0.27f, 0f), O(0.10f, SUELO - 0.33f), e)
    return Pose(CAD_SUELO, -90f, mano, mano + O(0.01f, 0f), pie, pie + O(0.02f, 0f), punta = 0f)
}

private fun poseGenerica(e: Float): Pose {
    val cadera = O(0f, SUELO - LARGO_PIERNA + 0.01f * e)
    val h = hombroDe(cadera, 0f)
    val a1 = rad(lerp(8f, 80f, e)); val a2 = rad(lerp(8f, 80f, 1f - e))
    return Pose(
        cadera, 2f * e, h + O(sin(a1), cos(a1)) * 0.29f, h + O(sin(a2), cos(a2)) * 0.29f,
        O(0.03f, SUELO - 0.07f * e), O(-0.03f, SUELO - 0.07f * (1f - e))
    )
}

private fun poseSalto(): Pose {
    val cadera = O(0f, SUELO - LARGO_PIERNA - 0.14f)
    val h = hombroDe(cadera, 0f)
    return Pose(cadera, 0f, h + O(0.04f, -0.29f), h + O(-0.02f, -0.29f), O(0.03f, SUELO - 0.14f), O(-0.03f, SUELO - 0.14f))
}

private val KF_BURPEE: List<Pair<Float, Pose>> by lazy {
    val agachado = Pose(
        O(-0.10f, 0.70f), 80f, O(0.28f, SUELO), O(0.31f, SUELO), O(-0.05f, SUELO), O(-0.08f, SUELO), punta = 0.02f
    )
    listOf(0f to poseDePie(), 0.18f to agachado, 0.40f to poseFlexion(0.31f), 0.58f to agachado, 0.80f to poseSalto(), 1f to poseDePie())
}

private val KF_SENTADILLA_SALTO: List<Pair<Float, Pose>> by lazy {
    listOf(
        0f to poseDePie(), 0.30f to poseSentadilla(1f), 0.48f to poseSalto(),
        0.66f to poseDePie(), 0.80f to poseSentadilla(0.4f), 1f to poseDePie()
    )
}

internal fun keyframes(kf: List<Pair<Float, Pose>>, t: Float): Pose {
    for (i in 0 until kf.size - 1) {
        val (t0, p0) = kf[i]
        val (t1, p1) = kf[i + 1]
        if (t <= t1) return lerp(p0, p1, suave((t - t0) / (t1 - t0)))
    }
    return kf.last().second
}
