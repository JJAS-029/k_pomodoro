package com.jjas.labpomodoro.ui.components

import android.provider.Settings
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Reducir movimiento: el líquido, las burbujas, el confeti, la nieve, la lluvia y las fichas que
 * giran se quedan quietos. Se activa en Apariencia o solo, si la persona quitó las animaciones en la
 * accesibilidad de Android (WCAG 2.3.3).
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * true si en Android están quitadas las animaciones (escala de duración de animaciones en 0). Se
 * vuelve a leer cada vez que la app regresa al frente, por si la persona lo cambió en Ajustes.
 */
@Composable
fun systemAnimationsOff(): Boolean {
    val resolver = LocalContext.current.contentResolver
    fun read() = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    var off by remember(resolver) { mutableStateOf(read()) }
    LifecycleResumeEffect(resolver) {
        off = read()
        onPauseOrDispose { }
    }
    return off
}

/** Amplitud de las barras onduladas: planas si se reduce el movimiento. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun wavyAmplitude(): (Float) -> Float =
    if (LocalReduceMotion.current) NoWave else WavyProgressIndicatorDefaults.indicatorAmplitude

private val NoWave: (Float) -> Float = { 0f }
