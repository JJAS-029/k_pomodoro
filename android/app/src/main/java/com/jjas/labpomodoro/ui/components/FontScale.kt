package com.jjas.labpomodoro.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity

/** Letra del sistema grande (más de 130 %): las filas de etiqueta + control se apilan. */
const val LARGE_FONT_SCALE = 1.3f

/** Letra muy grande (150 % o más): las rejillas pierden columnas y las filas de tarjetas se apilan. */
const val HUGE_FONT_SCALE = 1.5f

/** Si la letra del sistema supera [threshold] (por defecto, [LARGE_FONT_SCALE]). */
@Composable
@ReadOnlyComposable
fun isLargeFont(threshold: Float = LARGE_FONT_SCALE): Boolean = LocalDensity.current.fontScale > threshold
