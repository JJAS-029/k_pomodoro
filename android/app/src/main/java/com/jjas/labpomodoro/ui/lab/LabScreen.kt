@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.jjas.labpomodoro.ui.lab

import com.jjas.labpomodoro.ui.components.isLargeFont
import com.jjas.labpomodoro.ui.components.HUGE_FONT_SCALE
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import com.jjas.labpomodoro.ui.components.AdaptiveTabRow
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import android.view.accessibility.AccessibilityManager
import com.jjas.labpomodoro.ui.components.STAT_CARD_MIN_HEIGHT
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.statusBarsPadding
import com.jjas.labpomodoro.ui.components.wavyAmplitude
import com.jjas.labpomodoro.ui.components.ScreenHeader
import com.jjas.labpomodoro.ui.components.readableWidth
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.jjas.labpomodoro.ui.components.ConnectedChoice
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import com.jjas.labpomodoro.ui.theme.readableOn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jjas.labpomodoro.R
import com.jjas.labpomodoro.domain.model.BurnerStyle
import com.jjas.labpomodoro.domain.model.AtomSource
import com.jjas.labpomodoro.domain.model.TimerDisplay
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import com.jjas.labpomodoro.ui.components.rememberFullSheetState
import java.text.NumberFormat
import com.jjas.labpomodoro.domain.model.isGas
import com.jjas.labpomodoro.domain.model.kelvinToCelsius
import com.jjas.labpomodoro.domain.model.prettyConfiguration
import com.jjas.labpomodoro.domain.model.ElementState
import com.jjas.labpomodoro.domain.model.ElementPropertiesTable
import com.jjas.labpomodoro.ads.AdBanner
import com.jjas.labpomodoro.data.repository.InventoryItem
import com.jjas.labpomodoro.domain.model.Element
import com.jjas.labpomodoro.domain.model.ElementCategory
import com.jjas.labpomodoro.domain.model.Mastery
import com.jjas.labpomodoro.domain.model.MasteryRules
import com.jjas.labpomodoro.domain.model.PeriodicTable
import com.jjas.labpomodoro.domain.model.Rarity
import com.jjas.labpomodoro.domain.model.labelRes
import com.jjas.labpomodoro.domain.model.rarity
import com.jjas.labpomodoro.domain.usecase.Fusion
import com.jjas.labpomodoro.domain.usecase.RewardSchedule
import com.jjas.labpomodoro.ui.components.BronzeColor
import com.jjas.labpomodoro.ui.components.Celebration
import com.jjas.labpomodoro.ui.components.ConfettiBurst
import com.jjas.labpomodoro.ui.components.ElementSignatures
import com.jjas.labpomodoro.ui.components.ElementTile
import com.jjas.labpomodoro.ui.components.GlassPalette
import com.jjas.labpomodoro.ui.components.GoldColor
import com.jjas.labpomodoro.ui.components.LocalGlassShimmer
import com.jjas.labpomodoro.ui.components.glass
import com.jjas.labpomodoro.ui.components.masteryProgress
import com.jjas.labpomodoro.ui.components.rememberGlassShimmer
import com.jjas.labpomodoro.ui.components.rememberLiquidTilt
import com.jjas.labpomodoro.ui.components.LiquidEffect
import com.jjas.labpomodoro.ui.components.SilverColor
import com.jjas.labpomodoro.ui.components.VesselShape
import com.jjas.labpomodoro.ui.components.VesselView
import com.jjas.labpomodoro.ui.components.color
import com.jjas.labpomodoro.ui.components.elementDiscovery
import com.jjas.labpomodoro.ui.components.elementFact
import com.jjas.labpomodoro.ui.components.elementLookOrigin
import com.jjas.labpomodoro.ui.components.localizedName
import com.jjas.labpomodoro.ui.components.look
import com.jjas.labpomodoro.ui.components.metalColor
import com.jjas.labpomodoro.ui.promo.ShareText
import com.jjas.labpomodoro.ui.promo.shareText
import com.jjas.labpomodoro.ui.stats.formatFocus
import kotlinx.coroutines.delay
import kotlin.math.abs
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import com.jjas.labpomodoro.ui.theme.isLight

/** Logros: tabla periódica con lo descubierto, avance de recompensas y sintetizador. */
@Composable
fun LabScreen(onBack: () -> Unit, initialTab: Int = 0, initialElement: Int? = null, onOpenPro: () -> Unit = {}, viewModel: LabViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val newOnes by viewModel.newAtomicNumbers.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var fused by remember { mutableStateOf<Element?>(null) }
    val fusionFailed = stringResource(R.string.el_lab_fusion_failed)
    val notEnough = stringResource(R.string.shop_not_enough)
    val resources = LocalResources.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LabEvent.Fused -> fused = event.result
                LabEvent.FusionFailed -> snackbar.showSnackbar(fusionFailed)
                LabEvent.NotEnoughRepeats -> snackbar.showSnackbar(notEnough)
                is LabEvent.Bought -> snackbar.showSnackbar(resources.getString(R.string.shop_bought, resources.getString(event.item.nameRes)))
            }
        }
    }
    // El resultado de la fusión se muestra un momento al centro
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(fused) {
        if (fused != null) {
            delay(accessibility?.calculateRecommendedTimeoutMillis(1_800, containsIcons = true, containsText = true) ?: 1_800)
            fused = null
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column {
            Box(
                Modifier
                    .weight(1f)
                    .safeDrawingPadding()
                    // Más ancho que el resto: la tabla periódica aprovecha la pantalla grande
                    .readableWidth(LAB_MAX_WIDTH)
            ) {
                val current = state
                if (current == null) {
                    LoadingIndicator(Modifier.align(Alignment.Center))
                } else {
                    val atomActions = remember(viewModel, onOpenPro) {
                        AtomActions(
                            onDisplay = viewModel::setTimerDisplay,
                            onStyle = viewModel::setAtomStyle,
                            onSource = viewModel::setAtomSource,
                            onElement = viewModel::setAtomElement,
                            onOpenPro = onOpenPro,
                        )
                    }
                    LabContent(current, newOnes, onBack, viewModel::fuse, viewModel::setVesselElement, viewModel::buy, viewModel::useBurner, initialTab, initialElement, viewModel::setLabView, atomActions)
                }
                // Ráfaga con los colores del elemento recién fabricado, una por fusión
                val burst = remember(fused) {
                    fused?.let { Celebration(System.nanoTime(), listOf(it.look().color, it.category.color())) }
                }
                ConfettiBurst(burst, Modifier.fillMaxSize())
                FusionFlash(fused, Modifier.align(Alignment.Center))
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
            }
            // Solo en la versión gratis
            AdBanner(Modifier.navigationBarsPadding())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabContent(
    state: LabUi,
    newOnes: Set<Int>,
    onBack: () -> Unit,
    onFuse: (Fusion.Recipe) -> Unit,
    onVesselElement: (Int) -> Unit,
    onBuy: (ShopItem) -> Unit,
    onUseBurner: (BurnerStyle) -> Unit,
    initialTab: Int = 0,
    initialElement: Int? = null,
    onLabView: (String) -> Unit = {},
    atomActions: AtomActions = AtomActions(),
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    var selected by rememberSaveable { mutableStateOf(initialElement) }
    var target by rememberSaveable { mutableStateOf<Int?>(null) }
    // Familia resaltada desde la leyenda; null = todas
    var focus by rememberSaveable { mutableStateOf<ElementCategory?>(null) }
    // Un solo reloj para el destello de plata y oro; sin piezas brillantes no hace falta animar nada
    val anyShiny = state.items.any { it.discovered && state.mastery(it.element) >= Mastery.SILVER }
    CompositionLocalProvider(LocalGlassShimmer provides if (anyShiny) rememberGlassShimmer() else null) {
        // La barra y las pestañas quedan fijas arriba; lo de cada pestaña se desplaza
        Column(Modifier.fillMaxSize()) {
            val context = LocalContext.current
            ScreenHeader(stringResource(R.string.el_lab_title), stringResource(R.string.nav_back), onBack, Modifier.padding(start = 8.dp, end = 16.dp)) {
                val resources = LocalResources.current
                IconButton(onClick = {
                    val counts = state.masteryCounts
                    context.shareText(
                        ShareText.progress(
                            context = context,
                            discovered = state.discoveredCount,
                            total = PeriodicTable.SIZE,
                            bronze = counts[Mastery.BRONZE] ?: 0,
                            silver = counts[Mastery.SILVER] ?: 0,
                            gold = counts[Mastery.GOLD] ?: 0,
                            streak = state.streak.current,
                            focus = formatFocus(state.totalWorkSeconds, resources),
                        )
                    )
                }) {
                    Icon(painterResource(R.drawable.ic_share), contentDescription = stringResource(R.string.el_lab_share_progress))
                }
            }
            AdaptiveTabRow(
                selected = tab,
                labels = listOf(
                    stringResource(R.string.el_lab_tab_table),
                    stringResource(R.string.el_lab_tab_synthesizer),
                    stringResource(R.string.el_lab_tab_glassware),
                ),
                onSelect = { tab = it },
            )
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
            ) {
                when (tab) {
                    0 -> {
                        // El resumen va con la tabla; así las pestañas quedan justo bajo la barra
                        Stats(state, Modifier.padding(horizontal = 24.dp).padding(bottom = 12.dp))
                        MasterySummary(state, Modifier.padding(horizontal = 24.dp).padding(bottom = 12.dp))
                        RewardProgress(state.totalWorkSeconds, Modifier.padding(horizontal = 24.dp))
                        Spacer(Modifier.height(16.dp))
                        // En vertical la tabla completa queda diminuta: se puede ampliar o ver como lista.
                        // Se recuerda la última; la primera vez, la que convenga a la pantalla
                        val default = defaultTableView()
                        var view by rememberSaveable(state.labView) {
                            mutableStateOf(state.labView?.let { runCatching { TableView.valueOf(it) }.getOrNull() } ?: default)
                        }
                        ConnectedChoice(
                            listOf(
                                TableView.GRID to stringResource(R.string.el_view_table),
                                TableView.ZOOM to stringResource(R.string.el_view_zoom),
                                TableView.LIST to stringResource(R.string.el_view_list),
                            ),
                            view,
                            onSelect = {
                                view = it
                                onLabView(it.name)
                            },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        if (view == TableView.LIST) {
                            ElementList(state.items, onSelect = { selected = it }, modifier = Modifier.padding(horizontal = 8.dp))
                        } else {
                            if (view == TableView.ZOOM) {
                                Text(
                                    stringResource(R.string.el_zoom_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                                )
                            }
                            PeriodicTableGrid(
                                state.items,
                                newOnes,
                                onSelect = { selected = it },
                                // Ampliada: se desliza de borde a borde, con el margen dentro
                                modifier = if (view == TableView.ZOOM) Modifier else Modifier.padding(horizontal = 12.dp),
                                mastery = state::mastery,
                                focus = focus,
                                zoomed = view == TableView.ZOOM,
                            )
                            Spacer(Modifier.height(16.dp))
                            Legend(
                                focus = focus,
                                onFocus = { focus = if (focus == it) null else it },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                    1 -> Synthesizer(
                        state = state,
                        onTarget = { target = it },
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    else -> GlassShop(
                        state = state,
                        onBuy = onBuy,
                        onUseBurner = onUseBurner,
                        modifier = Modifier.padding(horizontal = 24.dp),
                        atomActions = atomActions,
                    )
                }
            }
        }

        selected?.let { z ->
            // La ficha es larga: se abre completa para no tener que arrastrarla
            ModalBottomSheet(
                onDismissRequest = { selected = null },
                modifier = Modifier.statusBarsPadding(),
                sheetState = rememberFullSheetState(),
            ) {
                val item = state.items[z - 1]
                ElementDetail(
                    item = item,
                    canCraft = Fusion.recipesFor(z, state.quantities).isNotEmpty(),
                    inVessels = state.vesselElement == z,
                    obtained = state.obtained(z),
                    mastery = state.mastery(item.element),
                    isPro = state.isPro,
                    // Usar este elemento en el reloj de materia (si ya se puede usar)
                    atomClock = if (state.atomUnlocked) {
                        AtomClockLink(
                            inClock = state.timerDisplay == TimerDisplay.ATOM && state.atomSource == AtomSource.FIXED && state.atomElement == z,
                            onToggle = {
                                val inClock = state.timerDisplay == TimerDisplay.ATOM && state.atomSource == AtomSource.FIXED && state.atomElement == z
                                atomActions.onElement(if (inClock) 0 else z)
                            },
                        )
                    } else {
                        null
                    },
                    onToggleVessel = { onVesselElement(if (state.vesselElement == z) 0 else z) },
                    onSynthesize = {
                        target = z
                        tab = 1
                        selected = null
                    },
                )
            }
        }
    }

    target?.let { z ->
        // Tras fusionar, la hoja sigue abierta mientras se pueda fabricar otro; si ya no, se cierra
        var fusedHere by remember(z) { mutableStateOf<Element?>(null) }
        val canFuseMore = Fusion.recipesFor(z, state.quantities).isNotEmpty()
        LaunchedEffect(canFuseMore, fusedHere) { if (fusedHere != null && !canFuseMore) target = null }
        ModalBottomSheet(onDismissRequest = { target = null }) {
            RecipesSheetContent(
                target = PeriodicTable[z],
                quantities = state.quantities,
                fused = fusedHere,
                onFuse = {
                    onFuse(it)
                    fusedHere = it.result
                },
            )
        }
    }
}

@Composable
private fun Stats(state: LabUi, modifier: Modifier = Modifier) {
    val cards: List<Pair<String, String>> = listOf(
        "${state.discoveredCount}/${PeriodicTable.SIZE}" to stringResource(R.string.el_stat_elements),
        pluralStringResource(R.plurals.el_stat_streak_days, state.streak.current, state.streak.current) to
            stringResource(R.string.el_stat_streak_label, state.streak.longest),
        formatFocus(state.totalWorkSeconds) to stringResource(R.string.el_stat_focus_label),
    )
    if (isLargeFont(HUGE_FONT_SCALE)) {
        // Con letra muy grande tres tarjetas en fila partían las palabras ("element / os"): una debajo de otra
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            cards.forEach { (value, label) -> StatCard(value, label, Modifier.fillMaxWidth()) }
        }
    } else {
        // Las tres con el alto de la más alta
        Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            cards.forEach { (value, label) -> StatCard(value, label, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        // TalkBack lee la cifra y su etiqueta juntas
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.heightIn(min = STAT_CARD_MIN_HEIGHT).padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Cuánto falta para el siguiente elemento de cada tipo. */
@Composable
private fun RewardProgress(totalWorkSeconds: Long, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Colores del tema: se distinguen entre sí y del fondo en claro y oscuro
        RewardBar(stringResource(R.string.el_reward_next_basic), totalWorkSeconds, RewardSchedule.BASIC_EVERY_SECONDS, MaterialTheme.colorScheme.tertiary)
        RewardBar(stringResource(R.string.el_reward_next_rare), totalWorkSeconds, RewardSchedule.RARE_EVERY_SECONDS, MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun RewardBar(label: String, totalWorkSeconds: Long, every: Long, color: Color) {
    val doneMinutes = totalWorkSeconds % every / 60
    // TalkBack lo lee de una vez: qué es, cuánto lleva y la barra
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.el_reward_minutes, doneMinutes.toInt(), (every / 60).toInt()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        // Expressive: la barra hacia el siguiente elemento es una onda
        LinearWavyProgressIndicator(
            progress = { RewardSchedule.progress(totalWorkSeconds, every) },
            color = color,
            trackColor = MaterialTheme.colorScheme.outline,
            amplitude = wavyAmplitude(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// Fila y columna de cada elemento: periodos 1–7 arriba y el bloque f (lantánidos y actínidos)
// en dos filas aparte, como en la tabla impresa
private val TABLE_POSITIONS: Map<Pair<Int, Int>, Element> = PeriodicTable.elements.associateBy { e ->
    when {
        e.group != null -> e.period to e.group
        e.category == ElementCategory.LANTHANIDE -> 9 to (e.atomicNumber - 57 + 3)
        else -> 10 to (e.atomicNumber - 89 + 3)
    }
}

private const val TABLE_COLUMNS = 18

/** Ancho máximo del laboratorio en tabletas. */
// Ancho para la tabla en tableta horizontal
private val LAB_MAX_WIDTH = 1120.dp

/** Ancho de las etiquetas de las fichas: igual en todas las tarjetas para que los datos se alineen. */
private val FACT_LABEL_WIDTH = 150.dp

/** Casilla de la tabla ampliada: el mínimo recomendado para tocar. */
private val ZOOM_CELL = 48.dp

private enum class TableView { GRID, ZOOM, LIST }

/** Con TalkBack o letra grande, la lista; en un teléfono angosto, la ampliada; si cabe, la tabla. */
@Composable
private fun defaultTableView(): TableView {
    val context = LocalContext.current
    val fontScale = LocalDensity.current.fontScale
    val widthDp = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val touchExploration = remember(context) {
        context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
    }
    return when {
        touchExploration || fontScale > 1.15f -> TableView.LIST
        widthDp < 480.dp -> TableView.ZOOM
        else -> TableView.GRID
    }
}

/** Los 118 elementos en filas grandes, con buscador: cómoda con una mano, letra grande y TalkBack. */
@Composable
private fun ElementList(items: List<InventoryItem>, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val names = stringArrayResource(R.array.element_names)
    val q = query.trim()
    val shown = items.filter { item ->
        val e = item.element
        q.isEmpty() || names[e.atomicNumber - 1].contains(q, ignoreCase = true) ||
            e.symbol.equals(q, ignoreCase = true) || e.atomicNumber.toString() == q
    }
    Column(modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            label = { Text(stringResource(R.string.el_search_hint)) },
            // Que se vea como buscador: lupa y botón para borrar
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.el_search_clear))
                    }
                }
            } else {
                null
            },
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(8.dp))
        if (shown.isEmpty()) {
            Text(
                stringResource(R.string.el_search_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        shown.forEach { item ->
            val e = item.element
            val category = stringResource(e.category.labelRes())
            ListItem(
                onClick = { onSelect(e.atomicNumber) },
                leadingContent = { ElementTile(e, discovered = item.discovered, quantity = item.quantity, size = 44.dp) },
                supportingContent = {
                    Text(
                        if (item.discovered) stringResource(R.string.el_list_owned, category, item.quantity)
                        else stringResource(R.string.el_list_undiscovered, category),
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            ) { Text("${e.atomicNumber}. ${names[e.atomicNumber - 1]}") }
        }
    }
}

@Composable
private fun PeriodicTableGrid(
    items: List<InventoryItem>,
    newOnes: Set<Int>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    mastery: (Element) -> Mastery = { Mastery.NONE },
    focus: ElementCategory? = null,
    zoomed: Boolean = false,
) {
    // Una sola animación para atenuar las demás familias; se lee al dibujar (graphicsLayer), así
    // las 118 casillas no se recomponen en cada cuadro. Se recuerda la última familia para que
    // al quitar el resaltado se desvanezca en lugar de saltar.
    val shown = remember { mutableStateOf(focus) }
    if (focus != null) shown.value = focus
    val dim = animateFloatAsState(if (focus != null) 1f else 0f, label = "atenuar")
    fun Modifier.dimmed(category: ElementCategory) = graphicsLayer {
        val active = shown.value
        alpha = if (active == null || category == active) 1f else 1f - (1f - DIMMED_ALPHA) * dim.value
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val gap = 2.dp
        // Normal: cabe completa (casillas compactas, el detalle se ve al tocar). Ampliada: casillas
        // de 48 dp para tocarlas y leerlas bien, y la tabla se desliza de lado
        // Ampliada: las casillas crecen con la letra del sistema (hasta 1.5×) para que se lean
        val zoomScale = LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
        val cell: Dp = if (zoomed) ZOOM_CELL * zoomScale else (maxWidth - gap * (TABLE_COLUMNS - 1)) / TABLE_COLUMNS
        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            modifier = if (zoomed) Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp) else Modifier,
        ) {
            for (row in 1..10) {
                if (row == 8) {
                    Spacer(Modifier.height(cell / 3))
                    continue
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (col in 1..TABLE_COLUMNS) {
                        val element = TABLE_POSITIONS[row to col]
                        if (element == null) {
                            FBlockMarker(row, col, cell, Modifier.dimmed(if (row == 6) ElementCategory.LANTHANIDE else ElementCategory.ACTINIDE))
                        } else {
                            val item = items[element.atomicNumber - 1]
                            ElementTile(
                                element = element,
                                discovered = item.discovered,
                                quantity = item.quantity,
                                size = cell,
                                highlighted = element.atomicNumber in newOnes,
                                mastery = mastery(element),
                                modifier = Modifier
                                    .dimmed(element.category)
                                    // Las que la leyenda apaga no se tocan ni las lee TalkBack
                                    .then(
                                        if (focus == null || element.category == focus) Modifier.clickable { onSelect(element.atomicNumber) }
                                        else Modifier.clearAndSetSemantics {}
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Hueco del grupo 3 en los periodos 6 y 7: ahí van los lantánidos y actínidos de abajo. */
@Composable
private fun FBlockMarker(row: Int, col: Int, cell: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(cell), contentAlignment = Alignment.Center) {
        if (col == 3 && (row == 6 || row == 7)) {
            val color = if (row == 6) ElementCategory.LANTHANIDE.color() else ElementCategory.ACTINIDE.color()
            // Lantánidos círculo, actínidos cuadro: no solo por color
            Box(
                Modifier
                    .size(cell / 3)
                    .background(color.copy(alpha = 0.6f), if (row == 6) CircleShape else RoundedCornerShape(2.dp))
            )
        }
    }
}

/** Opacidad de las casillas de otras familias mientras una está resaltada. */
private const val DIMMED_ALPHA = 0.15f

/** Leyenda en fichas: tocar una resalta su familia en la tabla; tocarla otra vez lo quita. */
@Composable
private fun Legend(
    focus: ElementCategory?,
    onFocus: (ElementCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val light = MaterialTheme.colorScheme.isLight
    Column(modifier) {
        Text(
            stringResource(R.string.el_legend_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        // Cada ficha ocupa 48 dp de alto para tocarla, aunque se vea más delgada
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ElementCategory.entries.forEach { category ->
                val glass = category.glass(light)
                val selected = focus == category
                val shape = RoundedCornerShape(50)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(shape)
                        .background(
                            if (selected) glass.orb.copy(alpha = if (light) 0.22f else 0.20f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        )
                        .border(if (selected) 1.5.dp else 1.dp, glass.orb.copy(alpha = if (selected) 0.9f else 0.3f), shape)
                        .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onFocus(category) })
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    GlassOrb(glass, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(category.labelRes()),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Canica neón de la familia, a juego con las casillas: vidrio oscuro con un núcleo luminoso del
 * color, aro neón y un destello nítido arriba a la izquierda.
 */
@Composable
private fun GlassOrb(glass: GlassPalette, modifier: Modifier = Modifier) {
    val light = MaterialTheme.colorScheme.isLight
    Box(
        modifier.drawWithCache {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val body = Brush.radialGradient(
                0f to lerp(glass.border, Color.White, 0.35f),
                0.35f to glass.border,
                1f to if (light) lerp(glass.border, Color.Black, 0.35f) else Color(0xFF07080B),
                center = Offset(center.x, center.y + r * 0.15f),
                radius = r * 1.05f,
            )
            onDrawBehind {
                drawCircle(body)
                drawCircle(glass.border, radius = r - r * 0.06f, style = Stroke(width = r * 0.12f))
                // Destello: el reflejo de la ventana sobre el vidrio
                drawOval(
                    Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(center.x - r * 0.55f, center.y - r * 0.62f),
                    size = Size(r * 0.5f, r * 0.3f),
                )
            }
        }
    )
}

/** Inclinación del teléfono (radianes) que lleva la tarjeta del detalle a su giro máximo. */
private const val DETAIL_TILT_RANGE = 0.3f

/** Giro máximo de la tarjeta del detalle, en grados: lo justo para que se sienta de cristal. */
private const val DETAIL_MAX_ROTATION = 10f

private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)

@Composable
private fun ElementDetail(
    item: InventoryItem,
    canCraft: Boolean,
    inVessels: Boolean,
    onToggleVessel: () -> Unit,
    onSynthesize: () -> Unit,
    obtained: Int = 0,
    mastery: Mastery = Mastery.NONE,
    isPro: Boolean = false,
    atomClock: AtomClockLink? = null,
) {
    val element = item.element
    val fact = elementFact(element.atomicNumber)
    val locale = LocalConfiguration.current.locales[0]
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        // Con letra grande el nombre al lado de la tarjeta se partía ("Hidrógen / o"): va debajo
        val stacked = isLargeFont()
        val header: @Composable () -> Unit = {
            // Tarjeta de cristal que se ladea con el teléfono; el reflejo se corre al mismo lado
            val tilt = rememberLiquidTilt(enabled = true)
            val lean = remember(tilt) { { (tilt.value / DETAIL_TILT_RANGE).coerceIn(-1f, 1f) } }
            ElementTile(
                element,
                discovered = item.discovered,
                quantity = item.quantity,
                // Crece con la letra del sistema (hasta 1.5×)
                size = 120.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f),
                mastery = mastery,
                progress = if (item.discovered) masteryProgress(element, obtained) else null,
                specular = lean,
                modifier = Modifier.graphicsLayer {
                    val t = lean()
                    rotationY = t * DETAIL_MAX_ROTATION
                    rotationX = -abs(t) * DETAIL_MAX_ROTATION * 0.35f
                    cameraDistance = 14f * density
                },
            )
            if (stacked) Spacer(Modifier.height(12.dp)) else Spacer(Modifier.width(16.dp))
            Column(horizontalAlignment = if (stacked) Alignment.CenterHorizontally else Alignment.Start) {
                Text(element.localizedName(), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.el_detail_subtitle, element.atomicNumber, stringResource(element.category.labelRes())),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        stringResource(element.rarity.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
            }
        }
        if (stacked) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { header() }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) { header() }
        }
        if (item.discovered) {
            Spacer(Modifier.height(16.dp))
            MasteryProgress(element, obtained)
        }
        // Lo que se puede hacer con el elemento va arriba, no al final de la ficha
        Spacer(Modifier.height(16.dp))
        // Cómo se ve en el timer: es la recompensa visual de tenerlo
        val look = element.look()
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                VesselView(
                    shape = VesselShape.BEAKER,
                    fill = 0.7f,
                    liquidColor = look.color,
                    bubbleColor = Color.Transparent,
                    effect = LiquidEffect.VAPOR,
                    animate = item.discovered,
                    behavior = look.behavior,
                    tones = ElementSignatures.tones(element.atomicNumber),
                    modifier = Modifier.size(width = 56.dp, height = 72.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.el_detail_in_vessels), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(look.behavior.descriptionRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val origin = elementLookOrigin(element.atomicNumber)
                    if (origin.isNotEmpty()) {
                        Text(
                            stringResource(R.string.el_detail_color_origin, origin.replaceFirstChar { it.lowercase(locale) }),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        if (item.discovered) {
            Spacer(Modifier.height(8.dp))
            if (inVessels) {
                OutlinedButton(onClick = onToggleVessel) { Text(stringResource(R.string.el_detail_remove_vessels)) }
            } else {
                FilledTonalButton(onClick = onToggleVessel) { Text(stringResource(R.string.el_detail_use_vessels)) }
            }
        }
        // Su átomo: vista previa del reloj de materia
        Spacer(Modifier.height(12.dp))
        AtomPreviewCard(element, isPro = isPro, animate = item.discovered, clock = atomClock.takeIf { item.discovered })
        Spacer(Modifier.height(16.dp))
        DiscoveryCard(element)
        Spacer(Modifier.height(12.dp))
        PropertiesCard(element)
        Spacer(Modifier.height(16.dp))
        Text(fact.description, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.el_detail_uses_title), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(fact.uses, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Spacer(Modifier.height(16.dp))
        val owned = when {
            !item.discovered -> stringResource(R.string.el_detail_not_discovered)
            item.quantity == 0 -> stringResource(R.string.el_detail_used_up)
            else -> pluralStringResource(R.plurals.el_detail_owned, item.quantity, item.quantity)
        }
        Text(owned, style = MaterialTheme.typography.bodyLarge)
        item.firstObtainedAtMillis?.let {
            val date = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DATE_FORMAT.withLocale(locale))
            Text(stringResource(R.string.el_detail_first_found, date), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            when (element.rarity) {
                Rarity.BASIC -> stringResource(R.string.el_detail_source_basic)
                Rarity.RARE -> stringResource(R.string.el_detail_source_rare)
                Rarity.SYNTHETIC -> stringResource(R.string.el_detail_source_synthetic)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (canCraft) {
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onSynthesize) { Text(stringResource(R.string.el_detail_synthesize)) }
        }
    }
}

/** Cuántos elementos hay en bronce, plata y oro. */
@Composable
private fun MasterySummary(state: LabUi, modifier: Modifier = Modifier) {
    val counts = state.masteryCounts
    val bronze = counts[Mastery.BRONZE] ?: 0
    val silver = counts[Mastery.SILVER] ?: 0
    val gold = counts[Mastery.GOLD] ?: 0
    // Hasta descubrir algo en bronce no hay nada que contar
    if (bronze + silver + gold == 0 && state.discoveredCount < PeriodicTable.SIZE) return
    // FlowRow: con letra grande los contadores bajan de línea en vez de encimarse
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.el_mastery_title), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MasteryCount(BronzeColor, stringResource(Mastery.BRONZE.labelRes), bronze)
        MasteryCount(SilverColor, stringResource(Mastery.SILVER.labelRes), silver)
        MasteryCount(GoldColor, stringResource(Mastery.GOLD.labelRes), gold)
    }
}

@Composable
private fun MasteryCount(color: Color, label: String, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Box(
            Modifier
                .size(12.dp)
                .border(2.dp, color, RoundedCornerShape(3.dp))
        )
        Spacer(Modifier.width(6.dp))
        Text("$count", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, softWrap = false)
    }
}

/** Nivel de maestría del elemento y cuánto falta para el siguiente. */
@Composable
private fun MasteryProgress(element: Element, obtained: Int) {
    val level = MasteryRules.level(element, obtained)
    val next = MasteryRules.next(element, obtained)
    val thresholds = MasteryRules.thresholds(element)
    val levelColor = level.metalColor()?.readableOn(MaterialTheme.colorScheme.surface) ?: MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        val levelText = @Composable {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.el_mastery_level_prefix), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(level.labelRes), style = MaterialTheme.typography.titleSmall, color = levelColor)
            }
        }
        val obtainedText = @Composable {
            Text(
                pluralStringResource(R.plurals.el_mastery_obtained, obtained, obtained),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isLargeFont()) {
            // Con letra grande no caben en una fila: "Obtenido N veces" va debajo
            levelText()
            obtainedText()
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                levelText()
                Spacer(Modifier.weight(1f).widthIn(min = 8.dp))
                obtainedText()
            }
        }
        Spacer(Modifier.height(6.dp))
        LinearWavyProgressIndicator(
            progress = { (obtained.toFloat() / thresholds[2]).coerceIn(0f, 1f) },
            // La barra toma el color de la meta que viene
            color = ((next?.first ?: Mastery.GOLD).metalColor() ?: GoldColor)
                .readableOn(MaterialTheme.colorScheme.surfaceContainerLow, minRatio = 3f),
            trackColor = MaterialTheme.colorScheme.outline,
            amplitude = wavyAmplitude(),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = next?.let { (goal, left) ->
                val goalLabel = stringResource(goal.labelRes).lowercase(LocalConfiguration.current.locales[0])
                pluralStringResource(R.plurals.el_mastery_left, left, left, goalLabel)
            } ?: stringResource(R.string.el_mastery_maxed),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Ficha técnica: cuándo, quién y dónde se descubrió, y su lugar en la tabla. */
@Composable
private fun DiscoveryCard(element: Element) {
    val discovery = elementDiscovery(element.atomicNumber)
    val locale = LocalConfiguration.current.locales[0]
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (discovery.year != null) {
                FactRow(stringResource(R.string.el_fact_discovered_in), discovery.year.toString())
                FactRow(stringResource(R.string.el_fact_by), discovery.discoverers)
                discovery.country?.let { FactRow(stringResource(R.string.el_fact_where), it) }
            } else {
                val era = discovery.era ?: stringResource(R.string.el_era_antiquity)
                FactRow(stringResource(R.string.el_fact_discovered), stringResource(R.string.el_fact_known_since, era.lowercase(locale)))
            }
            val place = element.group?.let { stringResource(R.string.el_fact_group, it) }
                ?: if (element.category == ElementCategory.LANTHANIDE) {
                    stringResource(R.string.el_fact_lanthanides)
                } else {
                    stringResource(R.string.el_fact_actinides)
                }
            FactRow(stringResource(R.string.el_fact_in_table), stringResource(R.string.el_fact_position, place, element.period))
        }
    }
}

/**
 * Propiedades físicas (PubChem): masa, configuración electrónica, estado, densidad, fusión,
 * ebullición y electronegatividad. Lo que nadie ha medido (superpesados) no se muestra.
 */
@Composable
private fun PropertiesCard(element: Element) {
    val props = ElementPropertiesTable.of(element.atomicNumber)
    val locale = LocalConfiguration.current.locales[0]
    fun number(value: Double, decimals: Int, fixed: Boolean = false): String =
        NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = decimals
            if (fixed) minimumFractionDigits = decimals
        }.format(value)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.el_props_title), style = MaterialTheme.typography.titleSmall)
            val labelWidth = FACT_LABEL_WIDTH
            FactRow(stringResource(R.string.el_prop_mass), "${number(props.atomicMass, 3)} u", labelWidth)
            val config = props.prettyConfiguration()
            FactRow(
                stringResource(R.string.el_prop_configuration),
                if (props.configurationPredicted) stringResource(R.string.el_prop_theoretical, config) else config,
                labelWidth,
            )
            val state = stringResource(
                when (props.state) {
                    ElementState.SOLID, ElementState.SOLID_PREDICTED -> R.string.el_state_solid
                    ElementState.LIQUID, ElementState.LIQUID_PREDICTED -> R.string.el_state_liquid
                    ElementState.GAS, ElementState.GAS_PREDICTED -> R.string.el_state_gas
                },
            )
            val predicted = props.state in setOf(ElementState.SOLID_PREDICTED, ElementState.LIQUID_PREDICTED, ElementState.GAS_PREDICTED)
            FactRow(
                stringResource(R.string.el_prop_state),
                if (predicted) stringResource(R.string.el_prop_predicted, state) else state,
                labelWidth,
            )
            props.density?.let { density ->
                // Los gases pesan tan poco que en g/cm³ serían puros ceros: van en g/L
                val text = if (props.state.isGas) "${number(density * 1000, 4)} g/L" else "${number(density, 3)} g/cm³"
                FactRow(stringResource(R.string.el_prop_density), text, labelWidth)
            }
            props.meltingKelvin?.let { FactRow(stringResource(R.string.el_prop_melting), "${number(kelvinToCelsius(it), 1)} °C", labelWidth) }
            props.boilingKelvin?.let { FactRow(stringResource(R.string.el_prop_boiling), "${number(kelvinToCelsius(it), 1)} °C", labelWidth) }
            props.electronegativity?.let { FactRow(stringResource(R.string.el_prop_electronegativity), number(it, 2, fixed = true), labelWidth) }
            Text(
                stringResource(R.string.el_props_source),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FactRow(label: String, value: String, labelWidth: Dp = FACT_LABEL_WIDTH) {
    // Con letra muy grande la columna de la izquierda no alcanza: dato debajo de su nombre
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(Modifier.padding(vertical = 2.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
        return
    }
    Row {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(labelWidth),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Synthesizer(
    state: LabUi,
    onTarget: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (missing, owned) = state.craftable.partition { !state.items[it.atomicNumber - 1].discovered }
    Column(modifier) {
        Text(
            stringResource(R.string.el_synth_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Quien duda en gastar su único ejemplar: no pierde el descubrimiento
        Text(
            stringResource(R.string.el_synth_keep_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(16.dp))
        if (missing.isEmpty() && owned.isEmpty()) {
            Text(
                stringResource(R.string.el_synth_empty),
                style = MaterialTheme.typography.bodyLarge,
            )
            return@Column
        }
        // Primero lo que aún no se tiene: es lo que hace avanzar la tabla
        CraftableGroup(stringResource(R.string.el_synth_new), missing, state, onTarget)
        CraftableGroup(stringResource(R.string.el_synth_more), owned, state, onTarget)
    }
}

@Composable
private fun CraftableGroup(title: String, elements: List<Element>, state: LabUi, onTarget: (Int) -> Unit) {
    if (elements.isEmpty()) return
    Text(title, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    // Tarjetas grandes de cristal: símbolo, nombre, cuántas hay y cuánto falta para la siguiente maestría
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 8.dp
        // Con letra muy grande, 3 por fila y más grandes (los nombres no crecen con la letra);
        // en tableta, tantas de 96 dp como quepan en vez de dejar medio ancho vacío
        val huge = isLargeFont(HUGE_FONT_SCALE)
        val columns = when {
            huge -> 3
            maxWidth < 360.dp -> 4
            else -> ((maxWidth + gap) / (96.dp + gap)).toInt().coerceAtLeast(5)
        }
        val cell = ((maxWidth - gap * (columns - 1)) / columns).coerceAtMost(if (huge) 128.dp else 96.dp)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
            maxItemsInEachRow = columns,
        ) {
            elements.forEach { element ->
                val item = state.items[element.atomicNumber - 1]
                ElementTile(
                    element = element,
                    discovered = item.discovered,
                    quantity = item.quantity,
                    size = cell,
                    mastery = state.mastery(element),
                    progress = if (item.discovered) masteryProgress(element, state.obtained(element.atomicNumber)) else null,
                    modifier = Modifier.clickable { onTarget(element.atomicNumber) },
                )
            }
        }
    }
    Spacer(Modifier.height(20.dp))
}

/** Hoja con las formas de fabricar [target]. */
@Composable
private fun RecipesSheetContent(target: Element, quantities: Map<Int, Int>, onFuse: (Fusion.Recipe) -> Unit, fused: Element? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        val locale = LocalConfiguration.current.locales[0]
        Text(stringResource(R.string.el_recipes_title, target.localizedName().lowercase(locale)), style = MaterialTheme.typography.titleLarge)
        // Lo que se acaba de fabricar, ya que la hoja tapa el destello
        fused?.let {
            Text(
                stringResource(R.string.el_fused, it.localizedName().lowercase(locale)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Spacer(Modifier.height(8.dp))
        val recipes = Fusion.recipesFor(target.atomicNumber, quantities)
        if (recipes.isEmpty()) {
            Text(stringResource(R.string.el_recipes_none), style = MaterialTheme.typography.bodyLarge)
        }
        recipes.take(MAX_RECIPES).forEach { recipe ->
            RecipeRow(recipe, quantities, onFuse = { onFuse(recipe) })
        }
    }
}

private const val MAX_RECIPES = 6

@Composable
private fun RecipeRow(recipe: Fusion.Recipe, quantities: Map<Int, Int>, onFuse: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ElementTile(recipe.a, discovered = true, quantity = quantities[recipe.a.atomicNumber] ?: 0, size = 40.dp)
        Text("+", Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.titleLarge)
        ElementTile(recipe.b, discovered = true, quantity = quantities[recipe.b.atomicNumber] ?: 0, size = 40.dp)
        Text("→", Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.titleLarge)
        ElementTile(recipe.result, discovered = true, size = 40.dp)
        Spacer(Modifier.weight(1f))
        // TalkBack dice qué se fusiona, no solo "Fusionar" seis veces
        val fuseLabel = stringResource(R.string.el_fuse_a11y, recipe.a.localizedName(), recipe.b.localizedName(), recipe.result.localizedName())
        // Tonal: con varias recetas seguidas, seis botones llenos competían entre sí
        FilledTonalButton(onClick = onFuse, modifier = Modifier.semantics { contentDescription = fuseLabel }) { Text(stringResource(R.string.el_fuse)) }
    }
}

/** Destello al terminar una fusión: el elemento nuevo aparece grande al centro. */
@Composable
private fun FusionFlash(element: Element?, modifier: Modifier = Modifier) {
    // Conserva el último para que la animación de salida tenga qué mostrar
    var shown by remember { mutableStateOf(element) }
    if (element != null) shown = element
    AnimatedVisibility(
        visible = element != null,
        enter = scaleIn(initialScale = 0.4f) + fadeIn(),
        exit = scaleOut(targetScale = 1.2f) + fadeOut(),
        // TalkBack anuncia el elemento que se acaba de crear
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        val e = shown ?: return@AnimatedVisibility
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, e.category.color()),
            shadowElevation = 12.dp,
        ) {
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ElementTile(e, discovered = true, size = 96.dp, decorative = true)
                Spacer(Modifier.height(12.dp))
                val locale = LocalConfiguration.current.locales[0]
                Text(stringResource(R.string.el_fused, e.localizedName().lowercase(locale)), fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

