package com.jjas.labpomodoro.ui.components

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * Reducir movimiento: el líquido, las burbujas, el confeti, la nieve, la lluvia y las fichas que
 * giran se quedan quietos. Se activa en Apariencia o solo, si la persona quitó las animaciones en la
 * accesibilidad de Android (WCAG 2.3.3).
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** true si en Android están quitadas las animaciones (escala de duración de animaciones en 0). */
@Composable
fun systemAnimationsOff(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}
