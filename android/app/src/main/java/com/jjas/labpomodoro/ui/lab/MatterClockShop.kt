package com.jjas.labpomodoro.ui.lab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.jjas.labpomodoro.R
import com.jjas.labpomodoro.domain.model.AtomSource
import com.jjas.labpomodoro.domain.model.AtomStyle
import com.jjas.labpomodoro.domain.model.PeriodicTable
import com.jjas.labpomodoro.domain.model.TimerDisplay
import com.jjas.labpomodoro.ui.components.AtomView
import com.jjas.labpomodoro.ui.components.ConnectedChoice
import com.jjas.labpomodoro.ui.components.atomColor
import com.jjas.labpomodoro.ui.components.localizedName
import com.jjas.labpomodoro.ui.components.look
import java.util.Locale

/** Lo que se puede cambiar del reloj de materia desde el laboratorio. */
data class AtomActions(
    val onDisplay: (TimerDisplay) -> Unit = {},
    val onStyle: (AtomStyle) -> Unit = {},
    val onSource: (AtomSource) -> Unit = {},
    /** Fija un elemento en el reloj (0 = volver al que vas a ganar). */
    val onElement: (Int) -> Unit = {},
    val onOpenPro: () -> Unit = {},
)

/**
 * Sección de la Cristalería para el reloj de materia: el modelo de Bohr se compra con repetidos,
 * la nube viene con Pro y, con cualquiera de los dos, se elige qué se ve en el temporizador.
 */
@Composable
internal fun MatterClockShop(state: LabUi, onBuy: (ShopItem) -> Unit, actions: AtomActions) {
    SectionHeader(R.string.shop_section_atom, R.string.shop_section_atom_desc)
    ShopCard(
        nameRes = R.string.shop_atom_bohr,
        descriptionRes = R.string.shop_atom_bohr_desc,
        preview = { AtomPreview(AtomStyle.BOHR) },
    ) {
        if (state.bohrOwned) {
            OwnedLabel(R.string.shop_owned)
        } else {
            Button(onClick = { onBuy(ShopItem.ATOM_BOHR) }, enabled = state.repeats >= ShopItem.ATOM_BOHR.price) {
                Text(stringResource(R.string.shop_buy, ShopItem.ATOM_BOHR.price))
            }
        }
    }
    ShopCard(
        nameRes = R.string.el_atom_cloud,
        descriptionRes = R.string.shop_atom_cloud_desc,
        preview = { AtomPreview(AtomStyle.CLOUD) },
    ) {
        if (state.isPro) {
            OwnedLabel(R.string.shop_atom_cloud_pro)
        } else {
            OutlinedButton(onClick = actions.onOpenPro) { Text(stringResource(R.string.shop_atom_see_pro)) }
        }
    }
    if (state.bohrOwned || state.isPro) MatterClockSettings(state, actions)
}

@Composable
private fun MatterClockSettings(state: LabUi, actions: AtomActions) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(stringResource(R.string.atom_display_title), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            ConnectedChoice(
                options = listOf(
                    TimerDisplay.FLASK to stringResource(R.string.atom_display_flask),
                    TimerDisplay.ATOM to stringResource(R.string.atom_display_atom),
                ),
                selected = state.timerDisplay,
                onSelect = actions.onDisplay,
            )
            // Con los dos modelos se elige; con uno solo, es ese
            if (state.bohrOwned && state.isPro) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.atom_model_title), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                ConnectedChoice(
                    options = listOf(
                        AtomStyle.BOHR to stringResource(R.string.el_atom_bohr),
                        AtomStyle.CLOUD to stringResource(R.string.el_atom_cloud),
                    ),
                    selected = state.atomStyle,
                    onSelect = actions.onStyle,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.atom_source_title), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            ConnectedChoice(
                options = listOf(
                    AtomSource.NEXT to stringResource(R.string.atom_source_next),
                    AtomSource.RANDOM to stringResource(R.string.atom_source_random),
                    AtomSource.FIXED to stringResource(R.string.atom_source_fixed),
                ),
                selected = state.atomSource,
                onSelect = actions.onSource,
            )
            Spacer(Modifier.height(6.dp))
            val fixed = state.atomElement.takeIf { z -> state.items.any { it.element.atomicNumber == z && it.discovered } }
            Text(
                when (state.atomSource) {
                    // Contar electrones solo se puede con Bohr; la nube se adivina por su forma
                    AtomSource.NEXT -> stringResource(if (state.atomStyle == AtomStyle.CLOUD) R.string.atom_source_next_desc_cloud else R.string.atom_source_next_desc)
                    AtomSource.RANDOM -> stringResource(R.string.atom_source_random_desc)
                    AtomSource.FIXED -> fixed?.let { stringResource(R.string.atom_source_fixed_desc, PeriodicTable[it].localizedName().lowercase(Locale.ROOT)) }
                        ?: stringResource(R.string.atom_source_fixed_none)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Muestra del modelo en el visor oscuro, con carbono (pocos electrones, se lee bien en chico). */
@Composable
private fun AtomPreview(style: AtomStyle) {
    val carbon = remember { PeriodicTable[6] }
    val color = remember { atomColor(carbon.look().color) }
    Box(
        Modifier
            .size(width = 64.dp, height = 72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(PreviewBackdrop)
            .clearAndSetSemantics { },
    ) {
        AtomView(6, style, color, Modifier.padding(4.dp).fillMaxWidth().height(64.dp), animate = false)
    }
}

private val PreviewBackdrop = Color(0xFF0B1220)
