package com.jjas.labpomodoro.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp

/**
 * Pestañas fijas mientras cada título quepa en su parte del ancho; si alguno no cabe (letra
 * grande, teléfono chico, otro idioma), pestañas desplazables. Así nunca se parte una palabra
 * ("Estadí / sticas").
 */
@Composable
fun AdaptiveTabRow(selected: Int, labels: List<String>, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val measurer = rememberTextMeasurer()
        // Tab usa titleSmall y deja 16 dp a cada lado del texto
        val style = MaterialTheme.typography.titleSmall
        val slot = with(LocalDensity.current) { (maxWidth / labels.size - TAB_TEXT_PADDING * 2).toPx() }
        val fits = labels.all { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width <= slot }
        val tabs = @Composable {
            labels.forEachIndexed { i, label ->
                Tab(
                    selected = selected == i,
                    onClick = { onSelect(i) },
                    text = { Text(label, maxLines = 1, softWrap = false) },
                )
            }
        }
        if (fits) {
            PrimaryTabRow(selectedTabIndex = selected) { tabs() }
        } else {
            PrimaryScrollableTabRow(selectedTabIndex = selected, edgePadding = 16.dp) { tabs() }
        }
    }
}

private val TAB_TEXT_PADDING = 16.dp
