@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.jjas.labpomodoro.ui.settings

import androidx.compose.foundation.layout.RowScope
import com.jjas.labpomodoro.ui.components.isLargeFont
import androidx.compose.runtime.key
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.jjas.labpomodoro.domain.usecase.DailyGoal
import com.jjas.labpomodoro.ui.main.GoalViewModel
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import com.jjas.labpomodoro.ui.components.edgeToEdgeScroll
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import com.jjas.labpomodoro.ui.components.ScreenHeader
import com.jjas.labpomodoro.ui.components.readableWidth
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import com.jjas.labpomodoro.ui.components.ConnectedChoice
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jjas.labpomodoro.BuildConfig
import com.jjas.labpomodoro.R
import com.jjas.labpomodoro.domain.model.LabBackground
import java.time.format.FormatStyle
import java.time.format.DateTimeFormatter
import java.time.LocalDate
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePicker
import com.jjas.labpomodoro.domain.usecase.Countdown
import androidx.compose.foundation.border
import com.jjas.labpomodoro.domain.model.FlameColor
import com.jjas.labpomodoro.domain.model.GlassTint
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItem
import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import com.jjas.labpomodoro.domain.model.LabPalette
import com.jjas.labpomodoro.service.requestExactAlarms
import com.jjas.labpomodoro.service.canScheduleExactAlarms
import com.jjas.labpomodoro.ads.AdBanner
import com.jjas.labpomodoro.domain.model.AppSettings
import com.jjas.labpomodoro.domain.model.PeriodicTable
import com.jjas.labpomodoro.domain.model.PlanRounding
import com.jjas.labpomodoro.domain.model.SessionConfig
import com.jjas.labpomodoro.service.requestAddTimerTile
import com.jjas.labpomodoro.ui.components.localizedName
import com.jjas.labpomodoro.ui.promo.GITHUB_URL
import com.jjas.labpomodoro.ui.promo.PRIVACY_URL
import com.jjas.labpomodoro.ui.promo.Podcast
import com.jjas.labpomodoro.ui.promo.SUGGESTIONS_EMAIL
import com.jjas.labpomodoro.ui.promo.ShareText
import com.jjas.labpomodoro.ui.promo.openUrl
import com.jjas.labpomodoro.ui.promo.sendSuggestion
import com.jjas.labpomodoro.ui.promo.shareText
import com.jjas.labpomodoro.ui.sound.FocusSoundPanel
import com.jjas.labpomodoro.ui.theme.LabPomodoroTheme
import com.jjas.labpomodoro.widget.requestPinTimerWidget

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenPro: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val exportMessage by viewModel.message.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val exportFileName = stringResource(R.string.set_export_file_name)
    // Respaldo a archivo: guardar y abrir (cualquier tipo: algunos gestores no reconocen la extensión)
    val backupFileName = stringResource(R.string.file_backup_name, java.time.LocalDate.now().toString())
    val backupSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        uri?.let(viewModel::exportBackup)
    }
    var restoreUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val backupOpener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> restoreUri = uri }
    restoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { restoreUri = null },
            title = { Text(stringResource(R.string.file_restore_title)) },
            text = { Text(stringResource(R.string.file_restore_warning)) },
            confirmButton = {
                TextButton(onClick = { viewModel.importBackup(uri); restoreUri = null }) {
                    Text(stringResource(R.string.file_restore_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { restoreUri = null }) { Text(stringResource(R.string.tag_cancel)) } },
        )
    }
    // El usuario elige dónde guardar el archivo (Descargas, Drive…)
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::exportCsv)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val current = settings
        if (current == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        } else {
            Column {
                SettingsContent(
                    modifier = Modifier.weight(1f),
                    settings = current,
                    onBack = onBack,
                    onSessionChange = viewModel::updateSession,
                    onSoundChange = viewModel::setSoundEnabled,
                    onVibrationChange = viewModel::setVibrationEnabled,
                    onKeepScreenOnChange = viewModel::setKeepScreenOn,
                    onAmbientChange = viewModel::setAmbientMode,
                    onAmbientDelayChange = viewModel::setAmbientDelayMinutes,
                    onDynamicColorChange = viewModel::setDynamicColor,
                    onPureBlackChange = viewModel::setPureBlack,
                    onReduceMotionChange = viewModel::setReduceMotion,
                    onPaletteChange = viewModel::setLabPalette,
                    onGlassTintChange = viewModel::setGlassTint,
                    onSeasonalChange = viewModel::setSeasonalThemes,
                    onBackgroundChange = viewModel::setLabBackground,
                    onAchievementNotesChange = viewModel::setAchievementNotes,
                    onLabSoundsChange = viewModel::setLabSounds,
                    onCountdownChange = viewModel::setCountdown,
                    onFocusDndChange = { enabled ->
                        if (enabled && !viewModel.hasDndAccess()) {
                            // Android pide dar el acceso a mano; al volver, el usuario lo activa de nuevo
                            activity?.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                        } else {
                            viewModel.setFocusDnd(enabled)
                        }
                    },
                    onFlameChange = viewModel::setFlameColor,
                    onOpenPro = onOpenPro,
                    onResetVesselElement = viewModel::resetVesselElement,
                    onReminderChange = viewModel::setReminder,
                    onReminderHourChange = viewModel::setReminderHour,
                    soundSection = { FocusSoundPanel(onOpenPro = onOpenPro) },
                    backupSection = { CloudBackupSection() },
                    onRedeemReviewCode = viewModel::redeemReviewCode,
                    dataSection = {
                        DataSection(
                            isPro = current.isPro,
                            message = exportMessage,
                            onExport = { exportLauncher.launch(exportFileName) },
                            onSaveBackup = { backupSaver.launch(backupFileName) },
                            onOpenBackup = { backupOpener.launch(arrayOf("*/*")) },
                            onOpenPro = onOpenPro,
                            showPrivacy = !current.isPro && viewModel.privacyOptionsRequired,
                            onPrivacy = { activity?.let(viewModel::showPrivacyOptions) },
                        )
                    },
                )
                // Solo en la versión gratis; no tapa nada porque va debajo del contenido
                AdBanner(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun DataSection(
    isPro: Boolean,
    message: String?,
    onExport: () -> Unit,
    onOpenPro: () -> Unit,
    showPrivacy: Boolean,
    onPrivacy: () -> Unit,
    onSaveBackup: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
) {
    // Respaldo a archivo: gratis y sin cuenta
    Text(
        stringResource(R.string.file_backup_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    // FlowRow: con letra grande el segundo botón baja de línea en vez de aplastarse
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onSaveBackup) { Text(stringResource(R.string.file_backup_save)) }
        OutlinedButton(onClick = onOpenBackup) { Text(stringResource(R.string.file_backup_open)) }
    }
    Spacer(Modifier.height(16.dp))
    Text(
        stringResource(R.string.set_export_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    if (isPro) {
        OutlinedButton(onClick = onExport) { Text(stringResource(R.string.set_export_csv)) }
    } else {
        FilledTonalButton(onClick = onOpenPro) { Text(stringResource(R.string.set_export_pro)) }
    }
    message?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
    if (showPrivacy) {
        TextButton(onClick = onPrivacy) { Text(stringResource(R.string.set_ads_privacy)) }
    }
}

@Composable
private fun SettingsContent(
    settings: AppSettings,
    onBack: () -> Unit,
    onSessionChange: ((SessionConfig) -> SessionConfig) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onAmbientChange: (Boolean) -> Unit,
    onAmbientDelayChange: (Int) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onPureBlackChange: (Boolean) -> Unit = {},
    onReduceMotionChange: (Boolean) -> Unit = {},
    onPaletteChange: (LabPalette) -> Unit = {},
    onGlassTintChange: (GlassTint) -> Unit = {},
    onSeasonalChange: (Boolean) -> Unit = {},
    onBackgroundChange: (LabBackground) -> Unit = {},
    onFocusDndChange: (Boolean) -> Unit = {},
    onAchievementNotesChange: (Boolean) -> Unit = {},
    onLabSoundsChange: (Boolean) -> Unit = {},
    onCountdownChange: (String, Long?) -> Unit = { _, _ -> },
    onFlameChange: (FlameColor) -> Unit = {},
    onOpenPro: () -> Unit = {},
    modifier: Modifier = Modifier,
    onResetVesselElement: () -> Unit = {},
    onReminderChange: (Boolean) -> Unit = {},
    onReminderHourChange: (Int) -> Unit = {},
    soundSection: @Composable () -> Unit = {},
    dataSection: @Composable () -> Unit = {},
    backupSection: @Composable () -> Unit = {},
    onRedeemReviewCode: (String) -> Boolean = { false },
) {
    val session = settings.session
    var group by rememberSaveable { mutableStateOf<SettingsGroup?>(null) }
    BackHandler(enabled = group != null) { group = null }
    // La barra queda fija arriba; lo demás se desplaza
    Column(modifier.safeDrawingPadding().readableWidth()) {
        // Dentro de un grupo, la flecha vuelve a la lista de grupos; en la lista, sale
        ScreenHeader(
            stringResource(group?.titleRes ?: R.string.set_title),
            stringResource(R.string.nav_back),
            onAction = { if (group != null) group = null else onBack() },
            modifier = Modifier.padding(start = 8.dp, end = 16.dp),
        )
        // Cada grupo empieza desde arriba
        val scroll = key(group) { rememberScrollState() }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {

            // Tres grupos en vez de once secciones seguidas
            if (group == null) {
                Spacer(Modifier.height(8.dp))
                SettingsGroup.entries.forEach { g ->
                    // Tarjeta tonal con ">" para que se note que abre otra página
                    ListItem(
                        onClick = { group = g },
                        supportingContent = { Text(stringResource(g.descriptionRes)) },
                        leadingContent = { Icon(painterResource(g.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        trailingContent = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        modifier = Modifier.padding(vertical = 4.dp).clip(MaterialTheme.shapes.medium),
                    ) { Text(stringResource(g.titleRes)) }
                }
            }

            if (group == SettingsGroup.ACCOUNT) LanguageSection()

            if (group == SettingsGroup.TIMER) {
            SectionTitle(stringResource(R.string.set_section_plan))
            StepperRow(stringResource(R.string.set_total_hours), session.totalHours, SessionConfig.TOTAL_HOURS, "h") { v ->
                onSessionChange { it.copy(totalHours = v) }
            }
            StepperRow(stringResource(R.string.set_pomodoro), session.workMinutes, SessionConfig.WORK_MINUTES, "min", step = 5) { v ->
                onSessionChange { it.copy(workMinutes = v) }
            }
            StepperRow(stringResource(R.string.set_short_break), session.shortBreakMinutes, SessionConfig.SHORT_BREAK_MINUTES, "min") { v ->
                onSessionChange { it.copy(shortBreakMinutes = v) }
            }
            StepperRow(stringResource(R.string.set_long_break), session.longBreakMinutes, SessionConfig.LONG_BREAK_MINUTES, "min", step = 5) { v ->
                onSessionChange { it.copy(longBreakMinutes = v) }
            }
            StepperRow(stringResource(R.string.set_pomodoros_until_long), session.pomodorosUntilLong, SessionConfig.POMODOROS_UNTIL_LONG, "") { v ->
                onSessionChange { it.copy(pomodorosUntilLong = v) }
            }

            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.set_rounding_title), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            val options = listOf(
                PlanRounding.TRIM_LAST to stringResource(R.string.set_rounding_trim),
                PlanRounding.WHOLE_POMODOROS to stringResource(R.string.set_rounding_whole),
            )
            ConnectedChoice(options, session.rounding, onSelect = { mode -> onSessionChange { it.copy(rounding = mode) } })
            Text(
                text = when (session.rounding) {
                    PlanRounding.TRIM_LAST -> stringResource(R.string.set_rounding_trim_desc)
                    PlanRounding.WHOLE_POMODOROS -> stringResource(R.string.set_rounding_whole_desc)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )

            // Las metas también aquí, no solo en el editor del plan
            GoalsSection()
            SectionTitle(stringResource(R.string.countdown_section))
            CountdownSetting(settings.countdownName, settings.countdownDay, onCountdownChange)

            SectionTitle(stringResource(R.string.set_section_alerts))
            SwitchRow(stringResource(R.string.set_sounds), settings.soundEnabled, onSoundChange)
            if (settings.soundEnabled) {
                SwitchRow(
                    proTitle(R.string.set_lab_sounds, settings.isPro),
                    settings.isPro && settings.labSounds,
                    onCheckedChange = { if (settings.isPro) onLabSoundsChange(it) else onOpenPro() },
                )
                Text(
                    stringResource(R.string.set_lab_sounds_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SwitchRow(stringResource(R.string.set_vibration), settings.vibrationEnabled, onVibrationChange)
            SwitchRow(stringResource(R.string.set_keep_screen_on), settings.keepScreenOn, onKeepScreenOnChange)
            SwitchRow(
                proTitle(R.string.set_focus_dnd, settings.isPro),
                settings.isPro && settings.focusDnd,
                onCheckedChange = { if (settings.isPro) onFocusDndChange(it) else onOpenPro() },
            )
            Text(
                stringResource(R.string.set_focus_dnd_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SwitchRow(
                proTitle(R.string.set_notes, settings.isPro),
                settings.isPro && settings.achievementNotes,
                onCheckedChange = { if (settings.isPro) onAchievementNotesChange(it) else onOpenPro() },
            )
            Text(
                stringResource(R.string.set_notes_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SwitchRow(stringResource(R.string.set_streak_reminder), settings.reminderEnabled, onReminderChange)
            Text(
                stringResource(R.string.set_streak_reminder_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (settings.reminderEnabled) {
                Spacer(Modifier.height(8.dp))
                val hours = AppSettings.REMINDER_HOURS
                ConnectedChoice(hours.map { it to "$it:00" }, settings.reminderHour, onReminderHourChange)
            }

            SectionTitle(proTitle(R.string.set_section_ambient, settings.isPro))
            SwitchRow(
                label = stringResource(R.string.set_ambient_switch),
                checked = settings.ambientActive,
                onCheckedChange = onAmbientChange,
                enabled = settings.isPro,
                onLockedClick = onOpenPro,
            )
            Text(
                text = stringResource(if (settings.isPro) R.string.set_ambient_desc else R.string.set_available_in_pro),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (settings.ambientActive) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.set_ambient_after), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                val delays = AppSettings.AMBIENT_DELAYS
                ConnectedChoice(delays.map { it to "$it min" }, settings.ambientDelayMinutes, onAmbientDelayChange)
            }

            }
            if (group == SettingsGroup.LOOK) {
            // Material You existe desde Android 12
            val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            SectionTitle(stringResource(R.string.set_section_appearance))
            // Cada descripción debajo de su interruptor
            SwitchRow(stringResource(R.string.set_pure_black), settings.pureBlack, onPureBlackChange)
            Text(
                stringResource(R.string.set_pure_black_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            SwitchRow(stringResource(R.string.set_reduce_motion), settings.reduceMotion, onReduceMotionChange)
            Text(
                stringResource(R.string.set_reduce_motion_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            SwitchRow(stringResource(R.string.set_seasonal), settings.seasonalThemes, onSeasonalChange)
            Text(
                stringResource(R.string.set_seasonal_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            SwitchRow(
                label = stringResource(R.string.set_dynamic_color),
                checked = settings.dynamicColorActive,
                onCheckedChange = onDynamicColorChange,
                enabled = settings.isPro && dynamicAvailable,
                onLockedClick = if (dynamicAvailable && !settings.isPro) onOpenPro else null,
            )
            Text(
                text = when {
                    !dynamicAvailable -> stringResource(R.string.set_requires_android_12)
                    !settings.isPro -> stringResource(R.string.set_available_in_pro)
                    else -> stringResource(R.string.set_dynamic_color_desc)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            PaletteChooser(
                selected = settings.activePalette,
                isPro = settings.isPro,
                onSelect = onPaletteChange,
                onOpenPro = onOpenPro,
            )
            Spacer(Modifier.height(12.dp))
            SwatchChooser(
                title = stringResource(R.string.set_glass_tint),
                options = GlassTint.entries,
                selected = settings.activeGlassTint,
                isPro = settings.isPro,
                label = { stringResource(it.labelRes) },
                swatch = { it.argb?.let(::Color) },
                onSelect = onGlassTintChange,
                onOpenPro = onOpenPro,
            )
            Spacer(Modifier.height(12.dp))
            SwatchChooser(
                title = stringResource(R.string.set_background),
                options = LabBackground.entries,
                selected = settings.activeBackground,
                isPro = settings.isPro,
                label = { stringResource(it.labelRes) },
                swatch = { null },
                onSelect = onBackgroundChange,
                onOpenPro = onOpenPro,
            )
            Spacer(Modifier.height(12.dp))
            SwatchChooser(
                title = stringResource(R.string.set_flame),
                options = FlameColor.entries,
                selected = settings.activeFlame,
                isPro = settings.isPro,
                label = { stringResource(it.labelRes) },
                swatch = { Color(it.swatch) },
                onSelect = onFlameChange,
                onOpenPro = onOpenPro,
            )

            SectionTitle(stringResource(R.string.set_section_vessels))
            val fixed = settings.vesselElement.takeIf { it in 1..PeriodicTable.SIZE }?.let { PeriodicTable[it] }
            Text(
                text = if (fixed == null) {
                    stringResource(R.string.set_vessels_varied)
                } else {
                    val locale = LocalConfiguration.current.locales[0]
                    stringResource(R.string.set_vessels_fixed, fixed.localizedName().lowercase(locale))
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            if (fixed != null) {
                TextButton(onClick = onResetVesselElement) { Text(stringResource(R.string.set_vessels_reset)) }
            } else {
                Text(
                    stringResource(R.string.set_vessels_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }


            SectionTitle(stringResource(R.string.set_section_shortcuts))
            val context = LocalContext.current
            Text(
                stringResource(R.string.set_shortcuts_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Con separación propia: con letra grande los botones crecen y sus bordes se tocaban
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { context.requestPinTimerWidget() }) { Text(stringResource(R.string.set_add_home_screen)) }
                // Widget claro: Pro (sin Pro, el widget invita a conocerlo)
                OutlinedButton(onClick = { context.requestPinTimerWidget(light = true) }) {
                    Text(proTitle(R.string.set_add_home_screen_light, settings.isPro))
                }
                // Android 13+ permite agregar el botón de los ajustes rápidos desde la app
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    OutlinedButton(onClick = { context.requestAddTimerTile() }) { Text(stringResource(R.string.set_add_quick_settings)) }
                }
            }
            }
            if (group == SettingsGroup.TIMER) {
            SectionTitle(proTitle(R.string.set_section_focus_sound, settings.isPro))
            soundSection()
            }

            if (group == SettingsGroup.ACCOUNT) {
            SectionTitle(stringResource(R.string.set_section_backup))
            backupSection()

            SectionTitle(stringResource(R.string.set_section_data))
            dataSection()

            SectionTitle(stringResource(R.string.set_section_about))
            AboutSection(onRedeemReviewCode = onRedeemReviewCode)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Grupos de Configuración. */
private enum class SettingsGroup(@StringRes val titleRes: Int, @StringRes val descriptionRes: Int, @DrawableRes val icon: Int) {
    TIMER(R.string.set_group_timer, R.string.set_group_timer_desc, R.drawable.ic_flask),
    LOOK(R.string.set_group_look, R.string.set_group_look_desc, R.drawable.ic_tune),
    ACCOUNT(R.string.set_group_account, R.string.set_group_account_desc, R.drawable.ic_person),
}

/** Título de sección con " · Pro" si el usuario aún no es Pro. */
@Composable
private fun proTitle(@StringRes title: Int, isPro: Boolean): String =
    if (isPro) stringResource(title) else stringResource(R.string.set_pro_suffix, stringResource(title))

/**
 * Idioma de la app. Desde Android 13 se elige por app en los ajustes del sistema; antes, la app
 * sigue el idioma del teléfono y la fila no se muestra.
 */
@Composable
private fun LanguageSection() {
    val context = LocalContext.current
    // Se revisa al volver de los ajustes del sistema
    var exactAlarms by remember { mutableStateOf(context.canScheduleExactAlarms()) }
    LifecycleResumeEffect(Unit) {
        exactAlarms = context.canScheduleExactAlarms()
        onPauseOrDispose { }
    }
    val showLanguage = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    if (!showLanguage && exactAlarms) return
    SectionTitle(stringResource(R.string.set_section_general))
    if (!exactAlarms) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable { context.requestExactAlarms() }
                .padding(vertical = 6.dp),
        ) {
            Text(stringResource(R.string.set_exact_alarms), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.set_exact_alarms_off),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
    if (!showLanguage) return
    val locale = LocalConfiguration.current.locales[0]
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable {
                context.startActivity(
                    Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))
                )
            }
            .padding(vertical = 6.dp),
    ) {
        Text(stringResource(R.string.set_language), style = MaterialTheme.typography.bodyLarge)
        Text(
            locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun GoalsSection(viewModel: GoalViewModel = hiltViewModel()) {
    val goal by viewModel.state.collectAsStateWithLifecycle()
    SectionTitle(stringResource(R.string.goals_section))
    StepperRow(stringResource(R.string.goal_label), goal.goal, DailyGoal.GOAL_RANGE, "") { viewModel.setGoal(it) }
    StepperRow(stringResource(R.string.goal_week_label), goal.weekGoal, DailyGoal.WEEKLY_RANGE, "", step = 5) { viewModel.setWeeklyGoal(it) }
    Text(
        stringResource(R.string.goal_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(24.dp))
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() },
    )
    HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 8.dp), color = MaterialTheme.colorScheme.outline)
}

@Composable
internal fun StepperRow(
    label: String,
    value: Int,
    range: IntRange,
    unit: String,
    step: Int = 1,
    onValueChange: (Int) -> Unit,
) {
    // TalkBack lee "Disminuir Pomodoro" en vez de "menos"
    val less = stringResource(R.string.a11y_decrease, label)
    val more = stringResource(R.string.a11y_increase, label)
    val controls: @Composable RowScope.() -> Unit = {
        OutlinedIconButton(
            onClick = { onValueChange((value - step).coerceIn(range)) },
            enabled = value > range.first,
            modifier = Modifier.semantics { contentDescription = less },
        ) { Text("−", Modifier.clearAndSetSemantics {}) }
        Text(
            text = if (unit.isEmpty()) "$value" else "$value $unit",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MaterialTheme.typography.displaySmall.fontFamily),
            textAlign = TextAlign.Center,
            // TalkBack dice el valor nuevo después de cada + o −
            modifier = Modifier.widthIn(min = 72.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        OutlinedIconButton(
            onClick = { onValueChange((value + step).coerceIn(range)) },
            enabled = value < range.last,
            modifier = Modifier.semantics { contentDescription = more },
        ) { Text("+", Modifier.clearAndSetSemantics {}) }
    }
    if (isLargeFont()) {
        // Con letra grande, "− 25 min +" ocupa media fila y partía la etiqueta a media palabra:
        // la etiqueta va arriba a todo lo ancho y los controles debajo
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = controls)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            controls()
        }
    }
}

@Composable
internal fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    // Si está apagado por falta de Pro, tocar la fila lleva a Pro en vez de no hacer nada
    onLockedClick: (() -> Unit)? = null,
) {
    // Toda la fila es el interruptor: se toca en cualquier parte y TalkBack lo anuncia como tal
    val locked = !enabled && onLockedClick != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (locked) {
                    Modifier.clickable(onClickLabel = stringResource(R.string.main_dock_pro), onClick = onLockedClick)
                } else {
                    Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
                },
            )
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun SettingsContentPreview() {
    LabPomodoroTheme {
        SettingsContent(AppSettings(), {}, {}, {}, {}, {}, {}, {}, {})
    }
}

/** Créditos: el creador, sus podcasts y su GitHub. Se ve también en Pro. */
@Composable
private fun AboutSection(onRedeemReviewCode: (String) -> Boolean) {
    val context = LocalContext.current
    var askReviewCode by rememberSaveable { mutableStateOf(false) }
    // Mantener presionada la versión: código para los revisores de Google Play
    Text(
        stringResource(R.string.set_about_credits, BuildConfig.VERSION_NAME),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        // Gesto oculto sin anunciarse como botón
        modifier = Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { askReviewCode = true }) },
    )
    if (askReviewCode) ReviewCodeDialog(onRedeem = onRedeemReviewCode, onDismiss = { askReviewCode = false })
    Spacer(Modifier.height(8.dp))
    Podcast.entries.forEach { podcast ->
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { context.openUrl(podcast.spotifyUrl) }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painterResource(podcast.cover),
                contentDescription = null,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Spacer(Modifier.width(12.dp))
            // Con letra grande "Escuchar" va debajo: a la derecha partía el nombre del podcast
            val listenBelow = isLargeFont()
            Column(Modifier.weight(1f)) {
                Text(podcast.title, style = MaterialTheme.typography.titleSmall)
                Text(stringResource(podcast.taglineRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (listenBelow) {
                    Text(stringResource(R.string.set_listen), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            if (!listenBelow) {
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.set_listen), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.set_suggest_prompt),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    OutlinedButton(onClick = { context.sendSuggestion(BuildConfig.VERSION_NAME) }) { Text(stringResource(R.string.set_send_suggestions)) }
    Text(
        SUGGESTIONS_EMAIL,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp),
    )
    FilledTonalButton(onClick = { context.shareText(ShareText.invite(context)) }) { Text(stringResource(R.string.set_recommend)) }
    TextButton(onClick = { context.openUrl(GITHUB_URL) }) { Text(stringResource(R.string.set_github)) }
    TextButton(onClick = { context.openUrl(PRIVACY_URL) }) { Text(stringResource(R.string.set_privacy_policy)) }
}

@Composable
private fun ReviewCodeDialog(onRedeem: (String) -> Boolean, onDismiss: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    var done by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            if (done) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.set_done)) }
            } else {
                TextButton(onClick = { if (onRedeem(code)) done = true else wrong = true }) { Text(stringResource(R.string.set_review_apply)) }
            }
        },
        dismissButton = if (done) null else {
            { TextButton(onClick = onDismiss) { Text(stringResource(R.string.set_cancel)) } }
        },
        title = { Text(stringResource(R.string.set_review_title)) },
        text = {
            if (done) {
                Text(stringResource(R.string.set_review_ok))
            } else {
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it.take(32)
                        wrong = false
                    },
                    singleLine = true,
                    label = { Text(stringResource(R.string.field_code)) },
                    isError = wrong,
                    supportingText = if (wrong) {
                        { Text(stringResource(R.string.set_review_wrong)) }
                    } else {
                        null
                    },
                )
            }
        },
    )
}

/** Paletas de laboratorio (Pro): cada opción muestra tres pomodoros y los dos descansos. */
@Composable
private fun PaletteChooser(selected: LabPalette, isPro: Boolean, onSelect: (LabPalette) -> Unit, onOpenPro: () -> Unit) {
    Text(stringResource(R.string.set_palette), style = MaterialTheme.typography.bodyLarge)
    Text(
        stringResource(if (isPro) R.string.set_palette_desc else R.string.set_available_in_pro),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    Row(Modifier.edgeToEdgeScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LabPalette.entries.filterNot { it.seasonal }.forEach { palette ->
            FilterChip(
                // Píldora, como las etiquetas y plantillas
                shape = CircleShape,
                selected = palette == selected,
                onClick = { if (isPro) onSelect(palette) else onOpenPro() },
                label = { Text(stringResource(palette.labelRes)) },
                leadingIcon = {
                    // Muestra: tres pomodoros de la gama y los dos descansos
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        val swatches = listOf(0.1f, 0.5f, 0.9f).map { Color.hsl(palette.hueAt(it), palette.saturation, palette.lightness) } +
                            listOf(Color(palette.shortBreak), Color(palette.longBreak))
                        swatches.forEach { Box(Modifier.size(8.dp).background(it, CircleShape)) }
                    }
                },
            )
        }
    }
}

/** Fichas con una muestra de color (Pro): tinte del cristal o color de la llama. */
@Composable
private fun <T> SwatchChooser(
    title: String,
    options: List<T>,
    selected: T,
    isPro: Boolean,
    label: @Composable (T) -> String,
    swatch: (T) -> Color?,
    onSelect: (T) -> Unit,
    onOpenPro: () -> Unit,
) {
    Text(title, style = MaterialTheme.typography.bodyLarge)
    if (!isPro) {
        Text(stringResource(R.string.set_available_in_pro), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.edgeToEdgeScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                // Píldora, como las etiquetas y plantillas
                shape = CircleShape,
                selected = option == selected,
                onClick = { if (isPro) onSelect(option) else onOpenPro() },
                label = { Text(label(option)) },
                // "Ninguno" o "Automático" no llevan muestra
                leadingIcon = swatch(option)?.let { color ->
                    { Box(Modifier.size(12.dp).background(color, CircleShape)) }
                },
            )
        }
    }
}

/** Cuenta regresiva: nombre y fecha; se ve en la pantalla de inicio hasta que pasa la fecha. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountdownSetting(name: String, day: Long?, onChange: (String, Long?) -> Unit) {
    var text by rememberSaveable(name) { mutableStateOf(name) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    Text(stringResource(R.string.countdown_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.take(Countdown.MAX_NAME) },
        singleLine = true,
        label = { Text(stringResource(R.string.field_countdown_name)) },
        placeholder = { Text(stringResource(R.string.countdown_name_hint)) },
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { picking = true }) {
            Text(
                day?.let { LocalDate.ofEpochDay(it).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)) }
                    ?: stringResource(R.string.countdown_pick_date),
            )
        }
        if (day != null) {
            TextButton(onClick = { text = ""; onChange("", null) }) { Text(stringResource(R.string.countdown_clear)) }
        }
    }
    if (picking) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (day ?: LocalDate.now().plusDays(7).toEpochDay()) * MILLIS_PER_DAY,
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(text, it / MILLIS_PER_DAY) }
                    picking = false
                }) { Text(stringResource(R.string.tag_save)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.tag_cancel)) } },
        ) { DatePicker(state) }
    } else if (day != null && text != name) {
        // El nombre se guarda al cambiarlo, con la fecha que ya había
        LaunchedEffect(text) {
            delay(600)
            onChange(text, day)
        }
    }
}

private const val MILLIS_PER_DAY = 86_400_000L
