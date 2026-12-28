package com.jjas.labpomodoro.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay

/**
 * Cuadros por segundo de las animaciones continuas (líquido, llama, nieve, lluvia, destellos).
 * Son movimientos lentos: a 30 no se nota la diferencia con 60 y se dibuja la mitad.
 */
const val ANIMATION_FPS = 30

/** Duración de un refresco de la pantalla (16,7 ms a 60 Hz, 8,3 ms a 120 Hz). */
@Composable
fun rememberVsyncNanos(): Long {
    val view = LocalView.current
    return remember(view) { (1_000_000_000.0 / (view.display?.refreshRate ?: 60f).coerceAtLeast(1f)).toLong() }
}

/**
 * Espera hasta el siguiente cuadro de la rejilla común de [fps] cuadros por segundo, contada en
 * refrescos de pantalla ([vsyncNanos]): a 60 Hz, uno de cada dos. Todas las animaciones usan la
 * misma rejilla, así que comparten cuadros: varias a la vez siguen sumando [fps] y no más.
 *
 * Se despierta a mitad de camino entre dos refrescos: si despertara justo antes de uno, unas
 * animaciones lo alcanzarían y otras no, y volverían a repartirse los cuadros.
 */
suspend fun awaitAnimationGrid(frameNanos: Long, vsyncNanos: Long, fps: Int = ANIMATION_FPS) {
    // Refrescos por cuadro de animación: 2 a 60 Hz, 3 a 90 Hz, 4 a 120 Hz
    val stride = (1_000_000_000L / fps.coerceAtLeast(1) / vsyncNanos).coerceAtLeast(1L)
    val index = frameNanos / vsyncNanos
    val target = (index / stride + 1) * stride
    val wakeAt = frameNanos + (target - index) * vsyncNanos - vsyncNanos / 2
    // Desde ahora: dibujar el cuadro pudo tardar. Los cuadros usan el reloj de System.nanoTime
    val wait = (wakeAt - System.nanoTime()) / 1_000_000L
    if (wait > 0) delay(wait)
}

/**
 * Fase (0..1) que da una vuelta cada [periodMillis], a [ANIMATION_FPS] y en la rejilla común.
 * Leerla solo al dibujar (dentro de un Canvas o de graphicsLayer) para no recomponer. Con
 * [enabled] en false se queda en 0 y no pide cuadros.
 */
@Composable
fun rememberLoopPhase(periodMillis: Int, enabled: Boolean = true): State<Float> {
    val phase = remember { mutableFloatStateOf(0f) }
    val vsync = rememberVsyncNanos()
    if (enabled) {
        LaunchedEffect(periodMillis, vsync) {
            val start = withFrameNanos { it }
            while (true) {
                // Se escribe dentro del cuadro: escrita después, pediría otro cuadro solo para dibujarla
                val now = withFrameNanos { now ->
                    phase.floatValue = ((now - start) / 1_000_000f / periodMillis) % 1f
                    now
                }
                awaitAnimationGrid(now, vsync)
            }
        }
    } else {
        phase.floatValue = 0f
    }
    return phase
}

/**
 * Segundos desde que empezó a correr, a [ANIMATION_FPS] y en la rejilla común: para animaciones
 * que no se repiten en un ciclo fijo (los electrones de cada capa giran a velocidades distintas).
 * Leerlo solo al dibujar. Con [enabled] en false se queda donde iba y no pide cuadros.
 */
@Composable
fun rememberAnimationClock(enabled: Boolean = true): State<Double> {
    // En Double: en Float, tras un día con la vista abierta, el paso de un cuadro ya no cabe
    val seconds = remember { mutableDoubleStateOf(0.0) }
    val vsync = rememberVsyncNanos()
    if (enabled) {
        LaunchedEffect(vsync) {
            // Sigue desde donde se quedó si se pausó
            val offset = seconds.doubleValue
            val start = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { now ->
                    seconds.doubleValue = offset + (now - start) / 1_000_000_000.0
                    now
                }
                awaitAnimationGrid(now, vsync)
            }
        }
    }
    return seconds
}
