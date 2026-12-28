package com.jjas.labpomodoro.ui.guide

import com.jjas.labpomodoro.ui.components.isLargeFont
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.material3.HorizontalDivider
import com.jjas.labpomodoro.ui.components.ScreenHeader
import com.jjas.labpomodoro.ui.components.readableWidth
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jjas.labpomodoro.R
import com.jjas.labpomodoro.data.repository.SettingsRepository
import com.jjas.labpomodoro.domain.model.League
import com.jjas.labpomodoro.domain.model.Mastery
import com.jjas.labpomodoro.domain.model.Medal
import com.jjas.labpomodoro.domain.model.MedalProgress
import com.jjas.labpomodoro.domain.model.PeriodicTable
import com.jjas.labpomodoro.domain.model.SessionType
import com.jjas.labpomodoro.ui.components.DotState
import com.jjas.labpomodoro.ui.components.ElementTile
import com.jjas.labpomodoro.ui.components.KoalaAvatar
import com.jjas.labpomodoro.ui.components.LiquidEffect
import com.jjas.labpomodoro.ui.components.LiquidPalette
import com.jjas.labpomodoro.ui.components.MiniVessel
import com.jjas.labpomodoro.ui.components.PlanDot
import com.jjas.labpomodoro.ui.components.PlanDotView
import com.jjas.labpomodoro.ui.components.SessionIndicator
import com.jjas.labpomodoro.ui.components.UpNext
import com.jjas.labpomodoro.ui.components.VesselShape
import com.jjas.labpomodoro.ui.components.VesselView
import com.jjas.labpomodoro.ui.components.icon
import com.jjas.labpomodoro.ui.medals.MedalBadge
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.jjas.labpomodoro.ui.components.glassOutlineColor

@HiltViewModel
class GuideViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {
    fun markSeen() {
        viewModelScope.launch { settings.setGuideSeen() }
    }
}

private const val SEED = 7L
private val WorkColor = LiquidPalette.liquid(SessionType.WORK, SEED, 0)
private val ShortColor = LiquidPalette.liquid(SessionType.SHORT_BREAK, SEED, 1)
private val LongColor = LiquidPalette.liquid(SessionType.LONG_BREAK, SEED, 7)

/**
 * Guía de uso: explica la simbología con las mismas piezas que se ven en la app.
 * La primera vez se abre sola en versión corta ([intro]: lo esencial en 3 pasos); la completa está
 * en el menú (Guía).
 */
@Composable
fun GuideScreen(onDone: () -> Unit, intro: Boolean = false, viewModel: GuideViewModel = hiltViewModel()) {
    val pages: List<@Composable () -> Unit> = if (intro) {
        listOf(
            { WelcomePage(intro = true) },
            { LabPage() },
            // Versión corta: solo los botones, para que quepa sin desplazarse
            {
                ControlsPage(compact = true)
                Spacer(Modifier.height(16.dp))
                Body(stringResource(R.string.prog_guide_more_in_menu))
            },
        )
    } else {
        listOf(
            { WelcomePage() },
            { LabPage() },
            { SymbolsPage() },
            { ControlsPage() },
            { ShelfAndAmbientPage() },
            { ElementsPage() },
            { ProgressPage() },
        )
    }
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val finish = {
        viewModel.markSeen()
        onDone()
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .readableWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            if (intro) {
                ScreenHeader(stringResource(R.string.prog_guide_title), stringResource(R.string.prog_guide_skip), finish, navigation = false)
            } else {
                // Abierta desde el menú: se regresa con la flecha, como en las demás pantallas
                // (desplazada para que la flecha quede donde está en ellas)
                ScreenHeader(stringResource(R.string.prog_guide_title), stringResource(R.string.nav_back), finish, Modifier.offset(x = (-16).dp))
            }

            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 16.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { pages[page]() }
            }

            // Anterior · indicador de página · Siguiente
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            val step = stringResource(R.string.prog_guide_step_a11y, pager.currentPage + 1, pages.size)
            val dots: @Composable (Modifier) -> Unit = { dotsModifier ->
                Row(
                    dotsModifier.clearAndSetSemantics { contentDescription = step },
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(pages.size) { i ->
                        Box(
                            Modifier
                                .size(if (i == pager.currentPage) 10.dp else 7.dp)
                                .background(
                                    if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    CircleShape,
                                )
                        )
                    }
                }
            }
            // Con letra grande los botones ocupan casi todo el ancho y los puntos no cabían en medio
            val dotsAbove = isLargeFont()
            if (dotsAbove) dots(Modifier.fillMaxWidth().padding(bottom = 8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (pager.currentPage > 0) {
                    TextButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }) {
                        Text(stringResource(R.string.prog_guide_back))
                    }
                }
                if (dotsAbove) Spacer(Modifier.weight(1f)) else dots(Modifier.weight(1f))
                val last = pager.currentPage == pages.lastIndex
                Button(onClick = { if (last) finish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) {
                    // La primera vez se "empieza"; abierta desde el menú, solo se termina de leer
                    val lastLabel = if (intro) R.string.prog_guide_start else R.string.prog_guide_done
                    Text(stringResource(if (last) lastLabel else R.string.prog_guide_next))
                }
            }
        }
    }
}

@Composable
private fun PageTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun Body(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/** Fila de leyenda: símbolo a la izquierda, explicación a la derecha. */
@Composable
private fun LegendRow(symbol: @Composable () -> Unit, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(56.dp), contentAlignment = Alignment.Center) { symbol() }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun LegendIcon(icon: Int, tint: Color) {
    Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
}

@Composable
private fun LabPage() {
    PageTitle(stringResource(R.string.prog_guide_lab_title))
    // Alto fijo en el dibujo (no weight: dentro del desplazamiento no hay alto que repartir) y el
    // nombre debajo, así con letra grande no se encima
    // En pantallas bajas, más chicos para que el texto quepa sin desplazarse
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val vesselHeight = if (screenHeight < 700.dp) 150.dp else 190.dp
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            VesselView(VesselShape.ERLENMEYER, 0.6f, WorkColor, Color.Transparent, LiquidEffect.VAPOR, animate = true, modifier = Modifier.size(130.dp, vesselHeight))
            Text(stringResource(R.string.prog_guide_work), color = WorkColor, style = MaterialTheme.typography.titleMedium)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            VesselView(
                VesselShape.ROUND_FLASK, 0.4f, ShortColor,
                LiquidPalette.bubble(SessionType.SHORT_BREAK, SEED, 1), LiquidEffect.BUBBLES, animate = true,
                modifier = Modifier.size(130.dp, vesselHeight),
            )
            Text(stringResource(R.string.prog_guide_break), color = ShortColor, style = MaterialTheme.typography.titleMedium)
        }
    }
    Spacer(Modifier.height(20.dp))
    Body(stringResource(R.string.prog_guide_lab_body))
}

@Composable
private fun SymbolsPage() {
    PageTitle(stringResource(R.string.prog_guide_symbols_title))
    SessionIndicator(
        current = SessionType.WORK,
        currentColor = WorkColor,
        next = UpNext(SessionType.SHORT_BREAK, ShortColor, 5),
        dots = listOf(
            PlanDot(DotState.DONE, WorkColor, cycleEnd = false),
            PlanDot(DotState.CURRENT, WorkColor, cycleEnd = false),
            PlanDot(DotState.PENDING, WorkColor, cycleEnd = false),
            PlanDot(DotState.PENDING, WorkColor, cycleEnd = true),
            PlanDot(DotState.PENDING, WorkColor, cycleEnd = false),
        ),
        description = stringResource(R.string.prog_guide_indicator_desc),
    )
    Spacer(Modifier.height(20.dp))
    LegendRow({ LegendIcon(SessionType.WORK.icon(), WorkColor) }, stringResource(R.string.prog_guide_legend_work))
    LegendRow({ LegendIcon(SessionType.SHORT_BREAK.icon(), ShortColor) }, stringResource(R.string.prog_guide_legend_short_break))
    LegendRow({ LegendIcon(SessionType.LONG_BREAK.icon(), LongColor) }, stringResource(R.string.prog_guide_legend_long_break))
    LegendRow({ LegendIcon(R.drawable.ic_check, MaterialTheme.colorScheme.primary) }, stringResource(R.string.prog_guide_legend_plan_end))
    LegendRow({ Text("5′", style = MaterialTheme.typography.titleMedium) }, stringResource(R.string.prog_guide_legend_minutes))
    Spacer(Modifier.height(8.dp))
    LegendRow({ PlanDotView(PlanDot(DotState.DONE, WorkColor, false), 12.dp) }, stringResource(R.string.prog_guide_legend_done))
    LegendRow({ PlanDotView(PlanDot(DotState.CURRENT, WorkColor, false), 12.dp) }, stringResource(R.string.prog_guide_legend_current))
    LegendRow({ PlanDotView(PlanDot(DotState.PENDING, WorkColor, false), 12.dp) }, stringResource(R.string.prog_guide_legend_pending))
    LegendRow({ PlanDotView(PlanDot(DotState.SKIPPED, WorkColor, false), 12.dp) }, stringResource(R.string.prog_guide_legend_skipped))
    Spacer(Modifier.height(8.dp))
    Body(stringResource(R.string.prog_guide_symbols_gap))
}

/** Los botones como se ven en el dock: pausa en píldora llena, los demás tonales. */
@Composable
private fun ControlButton(icon: Int, highlighted: Boolean = false) {
    Box(
        Modifier
            .size(width = if (highlighted) 56.dp else 44.dp, height = 44.dp)
            .background(
                if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun ControlsPage(compact: Boolean = false) {
    PageTitle(stringResource(R.string.prog_guide_controls_title))
    LegendRow({ ControlButton(R.drawable.ic_pause, highlighted = true) }, stringResource(R.string.prog_guide_pause))
    LegendRow({ ControlButton(R.drawable.ic_skip) }, stringResource(R.string.prog_guide_skip_session))
    LegendRow({ ControlButton(R.drawable.ic_stop) }, stringResource(R.string.prog_guide_stop))
    LegendRow({ ControlButton(R.drawable.ic_menu) }, stringResource(R.string.prog_guide_open_menu))
    if (compact) return
    Spacer(Modifier.height(12.dp))
    Text(stringResource(R.string.prog_guide_in_menu), style = MaterialTheme.typography.titleMedium)
    // Los mismos bloques, íconos y nombres que el menú
    MenuGroup(R.string.main_menu_section_plan)
    MenuLegend(R.drawable.ic_group, R.string.room_title, R.string.room_menu_desc)
    MenuLegend(R.drawable.ic_headphones, R.string.main_dock_sound, R.string.main_menu_sound_desc)
    MenuGroup(R.string.main_menu_section_lab)
    MenuLegend(R.drawable.ic_grid, R.string.main_menu_table, R.string.main_menu_table_desc)
    MenuLegend(R.drawable.ic_flask, R.string.main_menu_synth, R.string.main_menu_synth_desc)
    MenuLegend(R.drawable.ic_beaker, R.string.el_lab_tab_glassware, R.string.main_menu_glassware_desc)
    MenuGroup(R.string.main_menu_section_progress)
    MenuLegend(R.drawable.ic_chart, R.string.main_menu_stats, R.string.main_menu_stats_desc)
    MenuLegend(R.drawable.ic_medal, R.string.main_menu_medals, R.string.main_menu_medals_desc)
    MenuLegend(R.drawable.ic_trophy, R.string.main_menu_league, R.string.main_menu_league_desc)
    MenuGroup(R.string.main_menu_section_app)
    LegendRow({ LegendIcon(R.drawable.ic_tune, MaterialTheme.colorScheme.onSurface) }, stringResource(R.string.prog_guide_menu_settings))
    LegendRow({ LegendIcon(R.drawable.ic_help, MaterialTheme.colorScheme.onSurface) }, stringResource(R.string.prog_guide_menu_help))
    Body(stringResource(R.string.prog_guide_controls_notification))
}

@Composable
private fun MenuGroup(title: Int) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp).semantics { heading() },
    )
}

@Composable
private fun ShelfAndAmbientPage() {
    PageTitle(stringResource(R.string.prog_guide_shelf_title))
    Row(
        modifier = Modifier.height(64.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val items = listOf(
            Triple(VesselShape.BEAKER, WorkColor, 1f),
            Triple(VesselShape.TEST_TUBE, ShortColor, 1f),
            Triple(VesselShape.ERLENMEYER, LiquidPalette.liquid(SessionType.WORK, SEED, 2), 0.5f),
            Triple(VesselShape.ROUND_FLASK, ShortColor, 0f),
        )
        items.forEachIndexed { i, (shape, color, fill) ->
            MiniVessel(
                shape, fill, color,
                outlineColor = when (i) {
                    2 -> color
                    3 -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f)
                    else -> glassOutlineColor().copy(alpha = 0.7f)
                },
                // El último ejemplo es una sesión saltada
                dashed = i == 3,
                modifier = Modifier.size(width = 56.dp * shape.aspect + 4.dp, height = 56.dp),
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    Body(stringResource(R.string.prog_guide_shelf_body))
    Spacer(Modifier.height(24.dp))
    LegendRow({ LegendIcon(R.drawable.ic_moon, MaterialTheme.colorScheme.secondary) }, stringResource(R.string.prog_guide_ambient))
    LegendRow({ LegendIcon(R.drawable.ic_stat_timer, MaterialTheme.colorScheme.tertiary) }, stringResource(R.string.prog_guide_floating))
}

@Composable
private fun ElementsPage() {
    PageTitle(stringResource(R.string.prog_guide_elements_title))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        ElementTile(PeriodicTable[1], discovered = true, size = 48.dp)
        Text("+", style = MaterialTheme.typography.titleLarge)
        ElementTile(PeriodicTable[92], discovered = true, size = 48.dp)
        Text("→", style = MaterialTheme.typography.titleLarge)
        ElementTile(PeriodicTable[93], discovered = true, size = 48.dp)
    }
    Spacer(Modifier.height(16.dp))
    Body(stringResource(R.string.prog_guide_elements_body1))
    Spacer(Modifier.height(12.dp))
    Body(stringResource(R.string.prog_guide_elements_body2))
    Spacer(Modifier.height(12.dp))
    Body(stringResource(R.string.prog_guide_elements_body3))
    Spacer(Modifier.height(12.dp))
    LegendRow({ LegendIcon(R.drawable.ic_atom, MaterialTheme.colorScheme.tertiary) }, stringResource(R.string.prog_guide_matter_clock))
    LegendRow({ LegendIcon(R.drawable.ic_headphones, MaterialTheme.colorScheme.secondary) }, stringResource(R.string.prog_guide_sound))
}

@Composable
private fun ProgressPage() {
    PageTitle(stringResource(R.string.prog_guide_progress_title))
    // La misma pieza con cada nivel de maestría
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Mastery.DISCOVERED, Mastery.BRONZE, Mastery.SILVER, Mastery.GOLD).forEach {
            ElementTile(PeriodicTable[79], discovered = true, size = 48.dp, mastery = it)
        }
    }
    Spacer(Modifier.height(12.dp))
    Body(stringResource(R.string.prog_guide_mastery_body))
    Spacer(Modifier.height(20.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(Medal.STREAK_3, Medal.MARATHON, Medal.HOURS_100).forEach { MedalBadge(MedalProgress(it, it.target), 48.dp) }
        MedalBadge(MedalProgress(Medal.STREAK_30, 12), 48.dp)
    }
    Spacer(Modifier.height(12.dp))
    Body(stringResource(R.string.prog_guide_medals_body))
    Spacer(Modifier.height(20.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(League.HYDROGEN, League.NEON, League.GOLD, League.PLATINUM).forEach { LeagueChip(it) }
    }
    Spacer(Modifier.height(12.dp))
    Body(stringResource(R.string.prog_guide_league_body))
}

@Composable
private fun LeagueChip(league: League) {
    Box(
        Modifier
            .size(48.dp)
            .background(Color(league.color), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(league.symbol, style = MaterialTheme.typography.titleMedium, color = Color.Black.copy(alpha = 0.8f))
    }
}

/** Saludo para quien abre la app por primera vez. */
@Composable
private fun WelcomePage(intro: Boolean = false) {
    KoalaAvatar()
    Spacer(Modifier.height(20.dp))
    PageTitle(stringResource(R.string.prog_guide_welcome_title))
    Body(stringResource(R.string.prog_guide_welcome_body1))
    Spacer(Modifier.height(12.dp))
    Body(stringResource(R.string.prog_guide_welcome_body2))
    if (intro) {
        Spacer(Modifier.height(12.dp))
        Body(stringResource(R.string.prog_guide_welcome_body3))
    }
}

/** Una entrada del menú en la guía: su ícono, su nombre y lo que hace. */
@Composable
private fun MenuLegend(icon: Int, title: Int, description: Int) {
    LegendRow({ LegendIcon(icon, MaterialTheme.colorScheme.onSurface) }, stringResource(title) + ": " + stringResource(description))
}
