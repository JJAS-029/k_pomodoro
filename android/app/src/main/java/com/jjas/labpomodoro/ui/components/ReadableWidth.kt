package com.jjas.labpomodoro.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Ancho cómodo para leer: en teléfonos no cambia nada; en tabletas el contenido se centra. */
val READABLE_WIDTH = 640.dp

/**
 * Limita el ancho a [max] y centra el contenido. En tabletas y en horizontal los renglones de
 * 1000 dp o más cansan y separan las etiquetas de sus controles.
 */
fun Modifier.readableWidth(max: Dp = READABLE_WIDTH): Modifier =
    fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max)

/** Alto mínimo de las tarjetas de cifras (laboratorio y estadísticas), para que una fila quede pareja. */
val STAT_CARD_MIN_HEIGHT = 84.dp
