package com.jjas.labpomodoro.ui.lab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jjas.labpomodoro.R
import com.jjas.labpomodoro.domain.model.AtomStyle
import com.jjas.labpomodoro.domain.model.ElectronStructure
import com.jjas.labpomodoro.domain.model.Element
import com.jjas.labpomodoro.ui.components.AtomView
import com.jjas.labpomodoro.ui.components.ConnectedChoice
import com.jjas.labpomodoro.ui.components.atomColor
import com.jjas.labpomodoro.ui.components.look

/**
 * Vista previa del átomo del elemento en su ficha: cómo se vería en el "reloj de materia". La nube
 * se puede mirar sin Pro; usarla en el temporizador es lo que pide Pro.
 */
/** Botón de la ficha para usar el elemento en el reloj de materia. */
internal data class AtomClockLink(val inClock: Boolean, val onToggle: () -> Unit)

@Composable
internal fun AtomPreviewCard(element: Element, isPro: Boolean, animate: Boolean, clock: AtomClockLink? = null) {
    val z = element.atomicNumber
    var style by rememberSaveable { mutableStateOf(AtomStyle.BOHR) }
    val color = remember(z) { atomColor(element.look().color) }
    val shells = remember(z) { ElectronStructure.shells(z) }
    val valence = remember(z) { ElectronStructure.valence(z) }
    val detail = when (style) {
        AtomStyle.BOHR -> stringResource(R.string.el_atom_shells, shells.joinToString(" · "))
        AtomStyle.CLOUD -> stringResource(R.string.el_atom_valence, valence.label + superscript(valence.electrons))
    }
    // Para TalkBack, sin superíndices (algunos lectores los deletrean): "5d 10"
    val spoken = when (style) {
        AtomStyle.BOHR -> stringResource(R.string.el_atom_shells, shells.joinToString(", "))
        AtomStyle.CLOUD -> stringResource(R.string.el_atom_valence, "${valence.label} ${valence.electrons}")
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Fondo oscuro siempre: los electrones y la nube brillan como luz
                Box(
                    Modifier
                        .size(112.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(AtomBackdrop)
                        // Es ilustración: lo que dice ya está en el texto de al lado
                        .clearAndSetSemantics { },
                ) {
                    AtomView(
                        atomicNumber = z,
                        style = style,
                        color = color,
                        animate = animate,
                        modifier = Modifier.padding(6.dp).fillMaxWidth().height(100.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.el_atom_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { contentDescription = spoken },
                    )
                    Text(
                        stringResource(if (style == AtomStyle.BOHR) R.string.el_atom_bohr_hint else R.string.el_atom_cloud_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val cloudLabel = stringResource(R.string.el_atom_cloud)
            ConnectedChoice(
                options = listOf(
                    AtomStyle.BOHR to stringResource(R.string.el_atom_bohr),
                    AtomStyle.CLOUD to if (isPro) cloudLabel else stringResource(R.string.set_pro_suffix, cloudLabel),
                ),
                selected = style,
                onSelect = { style = it },
            )
            clock?.let { link ->
                Spacer(Modifier.height(4.dp))
                if (link.inClock) {
                    OutlinedButton(onClick = link.onToggle) { Text(stringResource(R.string.el_atom_remove_clock)) }
                } else {
                    FilledTonalButton(onClick = link.onToggle) { Text(stringResource(R.string.el_atom_use_clock)) }
                }
            }
        }
    }
}

private fun superscript(n: Int): String = n.toString().map { "⁰¹²³⁴⁵⁶⁷⁸⁹"[it - '0'] }.joinToString("")

/** Fondo del visor del átomo, igual en tema claro y oscuro. */
private val AtomBackdrop = Color(0xFF0B1220)
