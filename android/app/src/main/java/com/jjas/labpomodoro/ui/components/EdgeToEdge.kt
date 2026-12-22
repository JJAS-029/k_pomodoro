package com.jjas.labpomodoro.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Fila que se desliza de lado hasta el borde de la pantalla: se sale del margen [inset] del padre
 * (que debe tenerlo) y vuelve a empezar alineada con el resto del contenido. Así lo que no cabe se
 * asoma por el borde en vez de cortarse a medio margen.
 */
@Composable
fun Modifier.edgeToEdgeScroll(inset: Dp = 24.dp): Modifier =
    bleed(inset).horizontalScroll(rememberScrollState()).padding(horizontal = inset)

/** Se ensancha [inset] a cada lado, sobre el margen del padre. */
fun Modifier.bleed(inset: Dp): Modifier = layout { measurable, constraints ->
    val extra = inset.roundToPx() * 2
    if (!constraints.hasBoundedWidth) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra),
    )
    layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
}
