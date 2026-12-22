@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.jjas.labpomodoro.ui.stats

import com.jjas.labpomodoro.ui.components.isLargeFont
import com.jjas.labpomodoro.ui.components.AdaptiveTabRow
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.platform.LocalDensity
import com.jjas.labpomodoro.ui.components.STAT_CARD_MIN_HEIGHT
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.border
import com.jjas.labpomodoro.ui.components.wavyAmplitude
import com.jjas.labpomodoro.ui.components.ScreenHeader
import com.jjas.labpomodoro.domain.model.PeriodicTable
import com.jjas.labpomodoro.ui.components.localizedName
import com.jjas.labpomodoro.ui.components.ElementTile
import com.jjas.labpomodoro.ui.components.readableWidth
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import com.jjas.labpomodoro.ui.components.ConnectedChoice
import android.Manifest
import android.content.res.Resources
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jjas.labpomodoro.R
import com.jjas.labpomodoro.domain.usecase.ChallengeKind
import com.jjas.labpomodoro.domain.usecase.ChallengeProgress
import java.time.ZoneId
import java.time.Instant
import com.jjas.labpomodoro.data.local.entity.SessionEntity
import java.time.format.FormatStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Canvas
import com.jjas.labpomodoro.domain.usecase.HeatDay
import com.jjas.labpomodoro.ui.league.LeaguePanel
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import com.jjas.labpomodoro.domain.model.TagColors
import com.jjas.labpomodoro.data.local.entity.TagTotal
import com.jjas.labpomodoro.ads.AdBanner
import com.jjas.labpomodoro.ui.medals.MedalDialog
import com.jjas.labpomodoro.ui.medals.MedalGrid
import com.jjas.labpomodoro.ui.medals.MedalFilter
import com.jjas.labpomodoro.ui.medals.MedalHeader
import com.jjas.labpomodoro.data.local.entity.PlaceTotal
import com.jjas.labpomodoro.domain.model.MedalProgress
import com.jjas.labpomodoro.domain.usecase.FocusStats
import com.jjas.labpomodoro.domain.usecase.StatsRange
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Tiempo legible: "25 min", "1 h 15 min", "3 h". */
fun formatFocus(seconds: Long, resources: Resources): String {
    val minutes = seconds / 60
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0L -> resources.getString(R.string.prog_focus_minutes, m)
        m == 0L -> resources.getString(R.string.prog_focus_hours, h)
        else -> resources.getString(R.string.prog_focus_hours_minutes, h, m)
    }
}

/** [formatFocus] con los recursos de la pantalla actual. */
@Composable
fun formatFocus(seconds: Long): String {
    // Se lee la configuración para que cambie con el idioma
    LocalConfiguration.current
    return formatFocus(seconds, LocalResources.current)
}

@Composable
fun StatsScreen(onBack: () -> Unit, onOpenPro: () -> Unit, initialTab: Int = 0, viewModel: StatsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val range by viewModel.range.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column {
            // La barra queda fija arriba; lo demás se desplaza
            Column(Modifier.weight(1f).safeDrawingPadding().readableWidth()) {
                ScreenHeader(stringResource(R.string.prog_title), stringResource(R.string.nav_back), onBack, Modifier.padding(start = 8.dp, end = 16.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                ) {
                    AdaptiveTabRow(
                        selected = tab,
                        labels = listOf(
                            stringResource(R.string.prog_tab_stats),
                            stringResource(R.string.prog_tab_medals),
                            stringResource(R.string.el_lab_tab_league),
                        ),
                        onSelect = { tab = it },
                    )
                    Spacer(Modifier.height(16.dp))

                    val current = state
                    if (tab == 2) {
                        LeaguePanel()
                    } else if (current == null) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { LoadingIndicator() }
                    } else if (tab == 1) {
                        LaunchedEffect(current.medals) { viewModel.markMedalsSeen(current.medals) }
                        Challenges(current.challenges, current.weekDaysLeft, current.challengePrizes)
                        Spacer(Modifier.height(8.dp))
                        Medals(current.medals)
                    } else {
                        RangeSelector(range, viewModel::setRange)
                        Spacer(Modifier.height(16.dp))
                        Summary(current.stats, current.streak.current)
                        if (current.stats.isEmpty) {
                            Spacer(Modifier.height(24.dp))
                            Text(
                                stringResource(R.string.prog_empty_period),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            // Estado vacío con salida: volver al temporizador
                            FilledTonalButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
                                Text(stringResource(R.string.prog_empty_start))
                            }
                        } else {
                            Charts(current.stats)
                        }
                        // Primero todo lo que sigue al filtro (7 días / 30 días / todo)...
                        Section(stringResource(R.string.tag_stats_section), stringResource(R.string.tag_stats_subtitle))
                        Tags(current.tags)
                        Section(stringResource(R.string.prog_places_section))
                        Places(
                            ui = current.places,
                            onOpenPro = onOpenPro,
                            onEnable = { viewModel.setPlacesEnabled(true) },
                            onDisable = { viewModel.setPlacesEnabled(false) },
                            onRename = viewModel::renamePlace,
                        )
                        // ...y al final lo que no depende de él: el año y el diario
                        Section(
                            stringResource(R.string.heat_section),
                            pluralStringResource(R.plurals.heat_subtitle, current.activeDays, current.activeDays),
                        )
                        YearHeatmapView(current.year)
                        Section(stringResource(R.string.note_section), stringResource(R.string.note_section_subtitle))
                        if (current.notes.isNotEmpty()) {
                            Notes(current.notes)
                        } else {
                            Text(
                                stringResource(R.string.note_section_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
            AdBanner(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun RangeSelector(range: StatsRange, onChange: (StatsRange) -> Unit) {
    ConnectedChoice(StatsRange.entries.map { it to stringResource(it.labelRes) }, range, onChange)
}

@Composable
private fun Summary(stats: FocusStats, streak: Int) {
    val tiles = listOf(
        formatFocus(stats.workSeconds) to stringResource(R.string.prog_tile_focus),
        stats.completed.toString() to stringResource(R.string.prog_tile_pomodoros),
        (stats.completionRate?.let { stringResource(R.string.prog_percent, it) } ?: "—") to stringResource(R.string.prog_tile_completion),
        pluralStringResource(R.plurals.prog_streak_days, streak, streak) to stringResource(R.string.prog_tile_streak),
    )
    if (isLargeFont(SUMMARY_ONE_COLUMN_FONT_SCALE)) {
        // Con letra muy grande, dos por fila partían las etiquetas ("completado / s"): una por fila
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.forEach { (value, label) -> Tile(value, label, Modifier.fillMaxWidth()) }
        }
    } else {
        // Los dos mosaicos de cada fila miden lo mismo aunque una etiqueta ocupe dos líneas
        tiles.chunked(2).forEachIndexed { row, pair ->
            if (row > 0) Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                pair.forEach { (value, label) -> Tile(value, label, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
    if (stats.activeDays > 0) {
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.prog_average, formatFocus(stats.averagePerActiveDaySeconds)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Medals(medals: List<MedalProgress>) {
    var selected by remember { mutableStateOf<MedalProgress?>(null) }
    var filter by rememberSaveable { mutableStateOf(MedalFilter.ALL) }
    Section(
        stringResource(R.string.prog_medals),
        stringResource(R.string.prog_medals_subtitle, medals.count { it.earned }, medals.size),
    )
    MedalHeader(medals, filter, onFilter = { filter = it })
    Spacer(Modifier.height(16.dp))
    MedalGrid(medals, onSelect = { selected = it }, filter = filter)
    selected?.let { chosen ->
        // Se busca de nuevo para que el progreso se actualice si la ventana sigue abierta
        MedalDialog(medals.firstOrNull { it.medal == chosen.medal } ?: chosen, onDismiss = { selected = null })
    }
}

@Composable
private fun Tile(value: String, label: String, modifier: Modifier = Modifier) {
    // TalkBack lee la cifra y su etiqueta juntas
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.semantics(mergeDescendants = true) {}) {
        // Todas las tarjetas de cifras del mismo alto, aunque una etiqueta ocupe dos líneas
        Column(Modifier.heightIn(min = STAT_CARD_MIN_HEIGHT).padding(vertical = 14.dp, horizontal = 12.dp), verticalArrangement = Arrangement.Center) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Section(title: String, subtitle: String? = null) {
    Spacer(Modifier.height(28.dp))
    // Títulos con jerarquía: más grandes y con peso, en el verde de la marca
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() },
    )
    subtitle?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Charts(stats: FocusStats) {
    val resources = LocalResources.current
    val locale: Locale = LocalConfiguration.current.locales[0]
    // Patrones según el idioma: "mar, 5 oct" en español, "Tue, Oct 5" en inglés
    val day = remember(locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), locale) }
    val month = remember(locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMMyyyy"), locale) }
    fun value(label: String, seconds: Long) =
        resources.getString(R.string.prog_bar_value, label.replaceFirstChar { it.uppercase(locale) }, formatFocus(seconds, resources))
    // Horas del día como en el reloj del teléfono: "9 AM" con 12 h, "9:00" con 24 h. En el eje, con
    // 24 h, "6 h" (o "6:00" en inglés: "6 h" solo se lee como duración)
    val clock24 = DateFormat.is24HourFormat(LocalContext.current)
    val hourFormat = remember(locale, clock24) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, if (clock24) "Hmm" else "ha"), locale)
    }
    fun hourOfDay(hour: Int) = hourFormat.format(java.time.LocalTime.of(hour, 0))
    fun hourAxis(hour: Int) = if (clock24) resources.getString(R.string.prog_hour_axis, hour) else hourOfDay(hour)
    fun hourRange(hour: Int) = resources.getString(R.string.prog_hour_range, hourOfDay(hour), hourOfDay((hour + 1) % 24))

    val timeline = stats.timeline
    val monthly = stats.range == StatsRange.ALL
    val todayLabel = stringResource(R.string.goal_ring_today)
    Section(
        stringResource(if (monthly) R.string.prog_by_month else R.string.prog_by_day),
        stringResource(R.string.prog_tap_bar),
    )
    BarChart(
        values = timeline.map { it.seconds },
        labels = timeline.mapIndexed { i, b ->
            when {
                monthly -> b.start.month.getDisplayName(TextStyle.NARROW, locale).uppercase(locale)
                // En 7 días la última barra se llama "Hoy"
                timeline.size <= 7 && i == timeline.lastIndex -> todayLabel
                timeline.size <= 7 -> weekdayShort(b.start.dayOfWeek, locale)
                // En 30 días, una etiqueta por semana
                (timeline.size - 1 - i) % 7 == 0 -> b.start.dayOfMonth.toString()
                else -> ""
            }
        },
        describe = { i ->
            val b = timeline[i]
            value(if (monthly) month.format(b.start) else day.format(b.start), b.seconds)
        },
        todayIndex = timeline.lastIndex.takeIf { it >= 0 },
        maxLabel = timeline.maxOfOrNull { it.seconds }?.takeIf { it > 0 }?.let { formatFocus(it, resources) },
    )

    // En "7 días" sería la misma gráfica de arriba en otro orden: solo con 30 días o todo
    if (stats.range != StatsRange.WEEK) {
        Section(
            stringResource(R.string.prog_weekdays_title),
            stats.bestWeekday?.let { stringResource(R.string.prog_best_day, it.getDisplayName(TextStyle.FULL, locale)) },
        )
        BarChart(
            values = stats.byWeekday,
            labels = DayOfWeek.entries.map { weekdayShort(it, locale) },
            describe = { i -> value(DayOfWeek.of(i + 1).getDisplayName(TextStyle.FULL, locale), stats.byWeekday[i]) },
        )
    }

    Section(
        stringResource(R.string.prog_hours_title),
        stats.bestHour?.let { stringResource(R.string.prog_best_hour, hourOfDay(it), hourOfDay((it + 1) % 24)) },
    )
    BarChart(
        values = stats.byHour,
        labels = (0..23).map { if (it % 6 == 0) hourAxis(it) else "" },
        describe = { i -> value(hourRange(i), stats.byHour[i]) },
    )
}

/** Enfoque por etiqueta: tiempo, pomodoros y qué parte del total fue cada una. */
@Composable
private fun Tags(tags: List<TagTotal>) {
    if (tags.isEmpty()) {
        Text(
            stringResource(R.string.tag_stats_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val total = tags.sumOf { it.workSeconds }.coerceAtLeast(1)
    tags.forEach { tag ->
        val color = Color(TagColors.of(tag.color))
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(color, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(tag.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(formatFocus(tag.workSeconds), style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { tag.workSeconds.toFloat() / total },
                color = color,
                trackColor = MaterialTheme.colorScheme.outline,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                pluralStringResource(R.plurals.tag_stats_row, tag.completed, tag.completed, tag.workSeconds * 100 / total),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Places(
    ui: PlacesUi,
    onOpenPro: () -> Unit,
    onEnable: () -> Unit,
    onDisable: () -> Unit,
    onRename: (Long, String) -> Unit,
) {
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onEnable()
    }
    val explain = stringResource(R.string.prog_places_explain)
    when (ui) {
        PlacesUi.NotPro -> {
            Text(explain, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(onClick = onOpenPro) { Text(stringResource(R.string.prog_places_pro)) }
        }
        PlacesUi.Disabled -> {
            Text(explain, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(onClick = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }) {
                Text(stringResource(R.string.prog_places_enable))
            }
        }
        is PlacesUi.Enabled -> {
            if (ui.places.isEmpty()) {
                Text(
                    stringResource(R.string.prog_places_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    stringResource(R.string.prog_places_tap),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val max = ui.places.maxOf { it.workSeconds }.coerceAtLeast(1)
                ui.places.forEach { PlaceRow(it, max, onRename) }
            }
            TextButton(onClick = onDisable) { Text(stringResource(R.string.prog_places_disable)) }
        }
    }
}

@Composable
private fun PlaceRow(place: PlaceTotal, maxSeconds: Long, onRename: (Long, String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    val total = place.completed + place.skipped
    Column(
        Modifier
            .fillMaxWidth()
            .clickable { editing = true }
            .padding(vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(place.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(formatFocus(place.workSeconds), style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { place.workSeconds.toFloat() / maxSeconds },
                trackColor = MaterialTheme.colorScheme.outline,
            modifier = Modifier.fillMaxWidth(),
        )
        if (total > 0) {
            Text(
                stringResource(R.string.prog_place_stats, place.completed * 100 / total, total),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (editing) {
        var name by rememberSaveable { mutableStateOf(place.name) }
        AlertDialog(
            onDismissRequest = { editing = false },
            confirmButton = {
                TextButton(onClick = {
                    onRename(place.placeId, name)
                    editing = false
                }) { Text(stringResource(R.string.prog_save)) }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text(stringResource(R.string.prog_cancel)) } },
            title = { Text(stringResource(R.string.prog_place_name)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.field_place_name)) },
                    placeholder = { Text(stringResource(R.string.prog_place_hint), textAlign = TextAlign.Start) },
                )
            },
        )
    }
}

/**
 * Mapa de calor del último año, al estilo de GitHub: una columna por semana (lunes arriba) y un
 * cuadro por día, más intenso entre más enfoque. Arranca mostrando lo más reciente; al tocar un
 * día se ve su fecha y sus minutos.
 */
@Composable
private fun YearHeatmapView(weeks: List<List<HeatDay?>>) {
    if (weeks.isEmpty()) return
    val locale = LocalConfiguration.current.locales[0]
    val accent = MaterialTheme.colorScheme.primary
    // Sin enfoque: bien distinto del nivel más bajo (antes casi se confundían)
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    // Borde de las celdas vacías: con 3:1 sobre el fondo, para que se vea la cuadrícula
    val emptyEdge = MaterialTheme.colorScheme.outline
    val levels = listOf(empty, accent.copy(alpha = 0.3f), accent.copy(alpha = 0.5f), accent.copy(alpha = 0.75f), accent)
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = labelColor)
    var selected by remember { mutableStateOf<HeatDay?>(null) }
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    // Solo cambia al cruzar el borde, no en cada cuadro del desplazamiento
    val scrolledAway by remember { derivedStateOf { scroll.value > 0 } }
    val gap = 3.dp
    // Alturas a partir de la letra: con letra grande los nombres de mes y día no se enciman
    val density = LocalDensity.current
    val labelHeight = with(density) { remember(labelStyle, density.fontScale) { measurer.measure("M", labelStyle).size.height.toDp() } }
    val header = labelHeight + 4.dp
    val cell = maxOf(13.dp, labelHeight - gap)
    val monthFormat = remember(locale) { DateTimeFormatter.ofPattern("MMM", locale) }
    // TalkBack: un resumen por mes en vez de 365 casillas sin nombre
    // "diciembre de 2026" / "December 2026": el patrón lo da el idioma
    val monthName = remember(locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMMyyyy"), locale) }
    val byMonth = remember(weeks) {
        weeks.flatten().filterNotNull().filter { it.minutes > 0 }.groupBy { java.time.YearMonth.from(it.date) }.toSortedMap()
    }
    val resources = LocalResources.current
    val summary = if (byMonth.isEmpty()) {
        stringResource(R.string.heat_none_a11y)
    } else {
        byMonth.entries.joinToString(". ") { (month, days) ->
            resources.getQuantityString(R.plurals.heat_month_a11y, days.size, monthName.format(month), formatFocus(days.sumOf { it.minutes } * 60L, resources), days.size)
        }
    }
    // TalkBack: el resumen por mes y acciones para recorrer día por día o mes por mes
    val days = remember(weeks) { weeks.flatten().filterNotNull() }
    fun moveDay(by: Int) {
        val i = days.indexOf(selected).takeIf { it >= 0 } ?: days.lastIndex
        selected = days.getOrNull((i + by).coerceIn(0, days.lastIndex))
    }
    fun moveMonth(by: Long) {
        val from = selected?.date ?: days.last().date
        val month = java.time.YearMonth.from(from).plusMonths(by)
        days.firstOrNull { java.time.YearMonth.from(it.date) == month }?.let { selected = it }
    }
    val prevDay = stringResource(R.string.heat_prev_day)
    val nextDay = stringResource(R.string.heat_next_day)
    val prevMonth = stringResource(R.string.heat_prev_month)
    val nextMonth = stringResource(R.string.heat_next_month)
    Row(
        Modifier.clearAndSetSemantics {
            contentDescription = summary
            customActions = listOf(
                CustomAccessibilityAction(prevDay) { moveDay(-1); true },
                CustomAccessibilityAction(nextDay) { moveDay(1); true },
                CustomAccessibilityAction(prevMonth) { moveMonth(-1); true },
                CustomAccessibilityAction(nextMonth) { moveMonth(1); true },
            )
        },
    ) {
        // Lunes, miércoles y viernes, como referencia
        Column(Modifier.padding(top = header, end = 4.dp)) {
            DayOfWeek.entries.forEachIndexed { i, day ->
                Box(Modifier.height(cell + gap), contentAlignment = Alignment.CenterStart) {
                    if (i % 2 == 0 && i < 6) Text(day.getDisplayName(TextStyle.NARROW, locale), style = labelStyle)
                }
            }
        }
        // Empieza en la semana actual; si hay meses a la izquierda, el borde se desvanece
        val fadeColor = MaterialTheme.colorScheme.background
        Box(
            Modifier
                .horizontalScroll(scroll)
                .drawWithContent {
                    drawContent()
                    if (scroll.value > 0) {
                        val fade = 24.dp.toPx()
                        val left = scroll.value.toFloat()
                        drawRect(
                            Brush.horizontalGradient(listOf(fadeColor, Color.Transparent), startX = left, endX = left + fade),
                            topLeft = Offset(left, 0f),
                            size = Size(fade, size.height),
                        )
                    }
                },
        ) {
            Canvas(
                Modifier
                    .width((cell + gap) * weeks.size)
                    .height(header + (cell + gap) * 7)
                    .pointerInput(weeks) {
                        detectTapGestures { pos ->
                            val step = (cell + gap).toPx()
                            val w = (pos.x / step).toInt()
                            val d = ((pos.y - header.toPx()) / step).toInt()
                            selected = weeks.getOrNull(w)?.getOrNull(d)
                        }
                    },
            ) {
                val step = (cell + gap).toPx()
                val size = cell.toPx()
                val top = header.toPx()
                weeks.forEachIndexed { w, week ->
                    // Nombre del mes en la semana donde empieza
                    val first = week.firstOrNull()?.date
                    if (first != null && first.dayOfMonth <= 7) {
                        drawText(measurer, monthFormat.format(first).trimEnd('.'), Offset(w * step, 0f), labelStyle)
                    }
                    week.forEachIndexed { d, day ->
                        if (day != null) {
                            drawRoundRect(
                                levels[day.level],
                                topLeft = Offset(w * step, top + d * step),
                                size = Size(size, size),
                                cornerRadius = CornerRadius(size * 0.25f),
                            )
                            if (day.level == 0) {
                                val edge = 1.dp.toPx()
                                drawRoundRect(
                                    emptyEdge,
                                    topLeft = Offset(w * step + edge / 2, top + d * step + edge / 2),
                                    size = Size(size - edge, size - edge),
                                    cornerRadius = CornerRadius(size * 0.25f),
                                    style = Stroke(edge),
                                )
                            }
                            if (day == selected) {
                                drawRoundRect(
                                    labelColor,
                                    topLeft = Offset(w * step, top + d * step),
                                    size = Size(size, size),
                                    cornerRadius = CornerRadius(size * 0.25f),
                                    style = Stroke(1.5.dp.toPx()),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    // Leyenda: qué significa cada tono (no solo por color)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.padding(top = 6.dp).clearAndSetSemantics {},
    ) {
        Text(stringResource(R.string.heat_less), style = MaterialTheme.typography.labelSmall, color = labelColor)
        levels.forEachIndexed { i, level ->
            val shape = RoundedCornerShape(3.dp)
            Box(Modifier.size(cell).background(level, shape).then(if (i == 0) Modifier.border(1.dp, emptyEdge, shape) else Modifier))
        }
        Text(stringResource(R.string.heat_more), style = MaterialTheme.typography.labelSmall, color = labelColor)
    }
    if (scrolledAway) {
        Text(stringResource(R.string.heat_swipe_hint), style = MaterialTheme.typography.labelSmall, color = labelColor, modifier = Modifier.clearAndSetSemantics {})
    }
    Spacer(Modifier.height(6.dp))
    val day = selected
    Text(
        if (day == null) {
            stringResource(R.string.heat_tap)
        } else {
            stringResource(
                R.string.heat_day,
                day.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)),
                formatFocus(day.minutes * 60L),
            )
        },
        style = MaterialTheme.typography.bodySmall,
        color = labelColor,
        // Al moverse con las acciones de TalkBack, se anuncia el día elegido
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Diario: las notas de logro más recientes, con su fecha y hora. */
@Composable
private fun Notes(notes: List<SessionEntity>) {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale) }
    notes.forEach { session ->
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Text(session.note.orEmpty(), style = MaterialTheme.typography.bodyLarge)
            Text(
                Instant.ofEpochMilli(session.startedAtMillis).atZone(ZoneId.systemDefault()).format(format),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Retos de la semana: su avance y el premio (un elemento raro). */
@Composable
private fun Challenges(challenges: List<ChallengeProgress>, daysLeft: Int, prizes: Map<ChallengeKind, Int> = emptyMap()) {
    if (challenges.isEmpty()) return
    Section(stringResource(R.string.challenge_section), pluralStringResource(R.plurals.challenge_days_left, daysLeft, daysLeft))
    challenges.forEach { challenge ->
        val target = challenge.kind.target
        val countSpoken = if (challenge.done) {
            stringResource(R.string.a11y_completed)
        } else {
            stringResource(R.string.a11y_count_of, challenge.current.coerceAtMost(target), target)
        }
        // Cada reto se lee de una vez: título, avance, barra y premio
        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pluralStringResource(challenge.kind.titleRes(), target, target),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (challenge.done) "✓" else "${challenge.current.coerceAtMost(target)}/$target",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (challenge.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { contentDescription = countSpoken },
                )
            }
            Spacer(Modifier.height(4.dp))
            LinearWavyProgressIndicator(progress = { challenge.fraction }, trackColor = MaterialTheme.colorScheme.outline, amplitude = wavyAmplitude(), modifier = Modifier.fillMaxWidth())
            val prize = prizes[challenge.kind]?.let { PeriodicTable[it] }
            if (challenge.done && prize != null) {
                // Qué elemento dio el reto, con su ficha
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    ElementTile(prize, discovered = true, size = 28.dp, decorative = true)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.challenge_done_prize, prize.localizedName()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    stringResource(if (challenge.done) R.string.challenge_done else R.string.challenge_reward),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun ChallengeKind.titleRes(): Int = when (this) {
    ChallengeKind.EARLY_BIRD -> R.plurals.challenge_early
    ChallengeKind.STEADY_DAYS -> R.plurals.challenge_days
    ChallengeKind.FOCUS_MINUTES -> R.plurals.challenge_minutes
    ChallengeKind.BIG_DAY -> R.plurals.challenge_big_day
    ChallengeKind.TAGGED -> R.plurals.challenge_tagged
    ChallengeKind.WEEKEND -> R.plurals.challenge_weekend
}

/** Día de la semana en dos letras ("Lu", "Ma", "Mi"): una sola letra repite M, M y J y confunde. */
private fun weekdayShort(day: DayOfWeek, locale: java.util.Locale): String =
    day.getDisplayName(TextStyle.SHORT, locale).replace(".", "").take(2).replaceFirstChar { it.titlecase(locale) }

/** Desde esta letra del sistema el resumen va en una columna. */
private const val SUMMARY_ONE_COLUMN_FONT_SCALE = 1.7f
