package com.jjas.labpomodoro.ui.stats

import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jjas.labpomodoro.R

/**
 * Columnas de una sola serie: todas del mismo tono y la más alta (o la que se toca) al color pleno.
 * La etiqueta de valor solo va en la barra destacada; el resto se ve tocando la barra.
 *
 * @param labels etiqueta del eje por barra ("" para dejarla vacía).
 * @param describe texto completo de una barra para la etiqueta superior y lectores de pantalla.
 */
@Composable
fun BarChart(
    values: List<Long>,
    labels: List<String>,
    describe: (Int) -> String,
    modifier: Modifier = Modifier,
    height: Dp = 140.dp,
    // Barra de hoy (o del mes en curso): su etiqueta va resaltada
    todayIndex: Int? = null,
    // Valor de la barra más alta, junto a una línea guía arriba
    maxLabel: String? = null,
) {
    val peak = values.withIndex().maxByOrNull { it.value }?.takeIf { it.value > 0 }?.index
    var selected by remember(values) { mutableStateOf<Int?>(null) }
    val focus = selected ?: peak
    val accent = MaterialTheme.colorScheme.primary
    // Las no destacadas, más tenues pero visibles sobre el fondo (antes 0.38, poco contraste)
    val muted = accent.copy(alpha = 0.6f)
    val grid = MaterialTheme.colorScheme.outlineVariant
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val noData = stringResource(R.string.prog_chart_no_data)
    val noDataPeriod = stringResource(R.string.prog_chart_no_data_period)

    // TalkBack recorre las barras una por una con acciones; el valor elegido se anuncia arriba
    val prevLabel = stringResource(R.string.chart_prev_bar)
    val nextLabel = stringResource(R.string.chart_next_bar)
    Column(
        modifier.semantics {
            contentDescription = values.indices.filter { values[it] > 0 }.joinToString(". ") { describe(it) }
                .ifEmpty { noData }
            if (values.isNotEmpty()) {
                customActions = listOf(
                    CustomAccessibilityAction(prevLabel) {
                        selected = ((focus ?: 0) - 1).coerceAtLeast(0)
                        true
                    },
                    CustomAccessibilityAction(nextLabel) {
                        selected = ((focus ?: -1) + 1).coerceAtMost(values.lastIndex)
                        true
                    },
                )
            }
        },
    ) {
        // Lo que dice la barra destacada (la más alta o la que se tocó)
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                text = focus?.let { describe(it) } ?: noDataPeriod,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (maxLabel != null && peak != null) {
                Text(
                    stringResource(R.string.chart_max, maxLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(values) {
                    detectTapGestures { offset ->
                        val slot = size.width / values.size.coerceAtLeast(1)
                        selected = (offset.x / slot).toInt().coerceIn(0, values.lastIndex)
                    }
                },
        ) {
            val slot = size.width / values.size.coerceAtLeast(1)
            // Barras de máximo 24 dp y siempre con aire entre ellas
            val barWidth = minOf(24.dp.toPx(), slot - 2.dp.toPx()).coerceAtLeast(1f)
            val radius = minOf(4.dp.toPx(), barWidth / 2)
            values.forEachIndexed { i, v ->
                if (v <= 0) return@forEachIndexed
                val h = (v.toFloat() / max) * size.height
                val left = i * slot + (slot - barWidth) / 2
                // Punta redondeada arriba, recta en la base
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = left,
                            top = size.height - h,
                            right = left + barWidth,
                            bottom = size.height,
                            topLeftCornerRadius = CornerRadius(radius),
                            topRightCornerRadius = CornerRadius(radius),
                            bottomLeftCornerRadius = CornerRadius.Zero,
                            bottomRightCornerRadius = CornerRadius.Zero,
                        )
                    )
                }
                drawPath(path, if (i == focus) accent else muted)
            }
            // Línea base fina y, punteada, la del máximo
            drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            if (maxLabel != null && peak != null) {
                drawLine(
                    grid, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                )
            }
        }
        // Las letras del eje ya van en la descripción de la gráfica: TalkBack no las lee sueltas
        // Cada etiqueta mide lo que necesita y se centra bajo su barra (sin salirse por los lados):
        // con 24 barras, limitarlas al ancho de una cortaba "12 h" en "1"
        Layout(
            content = {
                labels.forEachIndexed { i, label ->
                    val today = i == todayIndex
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (today) FontWeight.Bold else null,
                        color = if (today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).clearAndSetSemantics {},
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val slot = width.toFloat() / labels.size.coerceAtLeast(1)
            val placeables = measurables.map { it.measure(Constraints(maxWidth = width)) }
            layout(width, placeables.maxOfOrNull { it.height } ?: 0) {
                placeables.forEachIndexed { i, p ->
                    val x = (slot * (i + 0.5f) - p.width / 2f).roundToInt()
                    p.place(x.coerceIn(0, (width - p.width).coerceAtLeast(0)), 0)
                }
            }
        }
    }
}
