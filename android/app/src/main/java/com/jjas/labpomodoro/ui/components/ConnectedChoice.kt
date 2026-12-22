package com.jjas.labpomodoro.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Elegir una opción entre pocas (Material 3 Expressive): botones unidos que se deforman al tocarlos;
 * el elegido se vuelve redondo. Reemplaza a los SegmentedButton.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ConnectedChoice(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Si alguna etiqueta no cabe en su parte sin partir una palabra (letra grande, pantalla
        // chica), las opciones van una debajo de otra
        val measurer = rememberTextMeasurer()
        val style = LocalTextStyle.current.merge(MaterialTheme.typography.labelLarge)
        val gaps = ButtonGroupDefaults.ConnectedSpaceBetween * (options.size - 1)
        val slot = with(LocalDensity.current) { ((maxWidth - gaps) / options.size - CHOICE_PADDING * 2).toPx() }
        val fits = options.all { (_, label) -> measurer.measure(label, style, maxLines = 1, softWrap = false).size.width <= slot }
        if (fits) {
            Row(
                // TalkBack anuncia "1 de 3" y que es un grupo de opciones; todas del mismo alto
                Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                options.forEachIndexed { index, (value, label) ->
                    ToggleButton(
                        checked = value == selected,
                        onCheckedChange = { onSelect(value) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics { role = Role.RadioButton },
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        // Caben cinco opciones cortas (las horas del recordatorio) en un teléfono
                        contentPadding = PaddingValues(horizontal = CHOICE_PADDING),
                    ) {
                        Text(label, textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxWidth().selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                options.forEach { (value, label) ->
                    ToggleButton(
                        checked = value == selected,
                        onCheckedChange = { onSelect(value) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { role = Role.RadioButton },
                    ) {
                        Text(label, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

private val CHOICE_PADDING = 8.dp
