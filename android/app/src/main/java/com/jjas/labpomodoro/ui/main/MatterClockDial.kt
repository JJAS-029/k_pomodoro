package com.jjas.labpomodoro.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jjas.labpomodoro.R
import com.jjas.labpomodoro.domain.model.Element
import com.jjas.labpomodoro.domain.model.MatterClock
import com.jjas.labpomodoro.ui.components.AtomView
import com.jjas.labpomodoro.ui.components.LocalReduceMotion
import com.jjas.labpomodoro.ui.components.atomColor
import com.jjas.labpomodoro.ui.components.localizedName
import com.jjas.labpomodoro.ui.components.look
import com.jjas.labpomodoro.ui.components.rememberAtomClock
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import java.util.Locale

/**
 * El reloj de materia: el átomo en un disco oscuro, con el anillo de la sesión alrededor y, debajo,
 * su símbolo ("?" si es el premio secreto). Al ganarlo sale un fotón y se revela unos segundos.
 */
@Composable
fun MatterClockDial(atom: AtomUi, modifier: Modifier = Modifier, onRevealShown: () -> Unit = {}) {
    val reduceMotion = LocalReduceMotion.current
    // El premio secreto recién entregado: fotón y su símbolo unos segundos (los cuenta el
    // ViewModel, así sobrevive a girar la pantalla y no se repite si se sale a medias). Se avisa al
    // empezar a mostrarlo
    val reveal = atom.reveal
    val photon = remember { Animatable(1f) }
    val revealStarted by rememberUpdatedState(onRevealShown)
    LaunchedEffect(reveal) {
        if (reveal == null) return@LaunchedEffect
        revealStarted()
        photon.snapTo(0f)
        if (!reduceMotion) photon.animateTo(1f, tween(ATOM_PHOTON_MILLIS, easing = FastOutSlowInEasing)) else photon.snapTo(1f)
    }

    val shown = reveal ?: atom.element
    val hidden = reveal == null && atom.hidden
    val color = remember(shown) { atomColor(shown.look().color) }
    val clock = rememberAtomClock(atom.animate)
    val name = if (hidden) stringResource(R.string.atom_secret) else shown.localizedName()
    val percent = (atom.formed * 100).roundToInt()
    val caption = when {
        reveal != null -> stringResource(R.string.atom_revealed, name.lowercase(Locale.ROOT))
        // El cesio marca el segundo de los relojes atómicos
        !hidden && shown.atomicNumber == CESIUM -> stringResource(R.string.atom_cesium)
        else -> name
    }
    // (el nombre a media frase va en minúscula, como en "¡Descubriste hierro!")
    val description = if (reveal != null) {
        stringResource(R.string.atom_clock_revealed_description, name.lowercase(Locale.ROOT))
    } else {
        stringResource(R.string.atom_clock_description, name, percent)
    }

    // TalkBack lee una sola frase para todo el reloj; durante la revelación es región en vivo,
    // así anuncia el premio (y no cada cambio del porcentaje)
    Column(
        modifier.clearAndSetSemantics {
            contentDescription = description
            if (reveal != null) liveRegion = LiveRegionMode.Polite
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val side = min(maxWidth.value, maxHeight.value).dp
            Box(Modifier.size(side).aspectRatio(1f), contentAlignment = Alignment.Center) {
                val ringColor = MaterialTheme.colorScheme.primary
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 6.dp.toPx()
                    val r = size.minDimension / 2f - stroke
                    // Disco oscuro siempre: los electrones y la nube brillan como luz, también en tema claro
                    drawCircle(DialBackdrop, r - stroke, center)
                    drawCircle(trackColor, r, center, style = Stroke(stroke))
                    atom.ring?.let { p ->
                        drawArc(
                            ringColor, -90f, 360f * p, useCenter = false,
                            topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2),
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                }
                AtomView(
                    atomicNumber = shown.atomicNumber,
                    style = atom.style,
                    color = color,
                    formed = if (reveal != null) 1f else atom.formed,
                    excited = atom.excited || reveal != null,
                    animate = atom.animate,
                    clock = clock,
                    modifier = Modifier.fillMaxSize().padding(side * 0.12f),
                )
                if (MatterClock.isRadioactive(shown.atomicNumber) && atom.animate && !reduceMotion) {
                    AlphaParticles(clock, Modifier.fillMaxSize().padding(side * 0.1f))
                }
                if (reveal != null && photon.value < 1f) {
                    Canvas(Modifier.fillMaxSize()) { drawPhoton(photon.value, color) }
                }
            }
        }
        Text(
            if (hidden) "?" else shown.symbol,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (reveal != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
        )
        Text(
            caption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** De vez en cuando sale disparada una partícula alfa (2 protones y 2 neutrones). */
@Composable
private fun AlphaParticles(clock: State<Double>, modifier: Modifier) {
    Canvas(modifier) {
        val t = clock.value
        val round = floor(t / ALPHA_EVERY_SECONDS)
        val p = ((t - round * ALPHA_EVERY_SECONDS) / ALPHA_FLIGHT_SECONDS).toFloat()
        if (p >= 1f) return@Canvas
        val angle = (round * 2.4).toFloat()
        val d = size.minDimension / 2f * p
        val c = Offset(center.x + cos(angle) * d, center.y + sin(angle) * d)
        val r = size.minDimension * 0.018f
        val alpha = 1f - p * p
        drawCircle(AlphaProton, r, Offset(c.x - r * 0.6f, c.y - r * 0.5f), alpha = alpha)
        drawCircle(AlphaNeutron, r, Offset(c.x + r * 0.6f, c.y - r * 0.5f), alpha = alpha)
        drawCircle(AlphaNeutron, r, Offset(c.x - r * 0.6f, c.y + r * 0.5f), alpha = alpha)
        drawCircle(AlphaProton, r, Offset(c.x + r * 0.6f, c.y + r * 0.5f), alpha = alpha)
    }
}

/** El fotón al ganar el elemento: un destello que se abre y una onda que sale hacia arriba. */
private fun DrawScope.drawPhoton(p: Float, color: Color) {
    val rMax = size.minDimension / 2f
    drawCircle(
        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f), color.copy(alpha = 0.5f), Color.Transparent), center, rMax * (0.2f + p)),
        rMax * (0.2f + p),
        center,
        alpha = 1f - p,
    )
    val path = Path()
    val length = rMax * 0.5f
    val start = rMax * 1.1f * p
    val steps = 40
    for (i in 0..steps) {
        val s = start + length * i / steps
        val wave = sin(i / steps.toFloat() * 4 * PI.toFloat()) * rMax * 0.04f
        val x = center.x + wave
        val y = center.y - s
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, color, alpha = 1f - p, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
}

private const val CESIUM = 55
/** El fotón al revelar el premio secreto. */
private const val ATOM_PHOTON_MILLIS = 1_600

/** Cuánto se muestra el premio secreto revelado, fotón incluido. */
const val ATOM_REVEAL_MILLIS = 5_600L
private const val ALPHA_EVERY_SECONDS = 7.0
private const val ALPHA_FLIGHT_SECONDS = 1.2

private val DialBackdrop = Color(0xFF0B1220)
private val AlphaProton = Color(0xFFFF8A7A)
private val AlphaNeutron = Color(0xFFDDE3EA)
