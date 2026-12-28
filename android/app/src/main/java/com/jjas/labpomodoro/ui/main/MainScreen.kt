@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.jjas.labpomodoro.ui.main

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.jjas.labpomodoro.ui.components.rememberLoopPhase
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import android.view.accessibility.AccessibilityManager
import com.jjas.labpomodoro.ui.components.spokenTimeLeft
import com.jjas.labpomodoro.ui.components.spokenDuration
import com.jjas.labpomodoro.domain.model.PlanRounding
import com.jjas.labpomodoro.domain.model.Element
import androidx.compose.material3.minimumInteractiveComponentSize
import java.time.format.FormatStyle
import java.time.format.DateTimeFormatter
import com.jjas.labpomodoro.ui.components.edgeToEdgeScroll
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.statusBarsPadding
import com.jjas.labpomodoro.ui.components.LocalReduceMotion
import com.jjas.labpomodoro.ui.components.wavyAmplitude
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.widthIn
import com.jjas.labpomodoro.ui.components.readableWidth
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import android.Manifest
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jjas.labpomodoro.R
import androidx.compose.material3.AssistChip
import com.jjas.labpomodoro.ui.components.rememberFullSheetState
import com.jjas.labpomodoro.ui.room.StudyRoomViewModel
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.jjas.labpomodoro.ui.components.LocalLabTheme
import com.jjas.labpomodoro.ui.components.LabBackdrop
import com.jjas.labpomodoro.ui.components.SeasonalBackdrop
import com.jjas.labpomodoro.domain.model.Season
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import com.jjas.labpomodoro.domain.usecase.DailyGoal
import com.jjas.labpomodoro.domain.model.PlanTemplate
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalButton
import com.jjas.labpomodoro.domain.model.SessionConfig
import com.jjas.labpomodoro.ui.settings.StepperRow
import com.jjas.labpomodoro.ui.components.ElementSignatures
import com.jjas.labpomodoro.data.repository.Discovery
import com.jjas.labpomodoro.domain.model.DiscoverySource
import com.jjas.labpomodoro.domain.model.Medal
import com.jjas.labpomodoro.domain.model.SessionType
import com.jjas.labpomodoro.service.canScheduleExactAlarms
import com.jjas.labpomodoro.service.formatMinutesSeconds
import com.jjas.labpomodoro.service.labelRes
import com.jjas.labpomodoro.service.requestExactAlarms
import com.jjas.labpomodoro.ui.components.Celebration
import com.jjas.labpomodoro.ui.components.ConfettiBurst
import com.jjas.labpomodoro.ui.components.BunsenBurner
import com.jjas.labpomodoro.ui.components.DotState
import com.jjas.labpomodoro.ui.components.ElementTile
import com.jjas.labpomodoro.ui.components.LiquidEffect
import com.jjas.labpomodoro.ui.components.LiquidPalette
import com.jjas.labpomodoro.ui.components.PlanDot
import com.jjas.labpomodoro.ui.components.SessionIndicator
import com.jjas.labpomodoro.ui.components.ShelfItemUi
import com.jjas.labpomodoro.ui.components.UpNext
import com.jjas.labpomodoro.ui.components.VesselShape
import com.jjas.labpomodoro.ui.components.VesselShelf
import com.jjas.labpomodoro.ui.components.VesselView
import com.jjas.labpomodoro.ui.components.localizedName
import com.jjas.labpomodoro.ui.components.look
import com.jjas.labpomodoro.ui.medals.MedalBanner
import com.jjas.labpomodoro.ui.medals.MedalViewModel
import com.jjas.labpomodoro.ui.medals.colors
import com.jjas.labpomodoro.ui.promo.ShareText
import com.jjas.labpomodoro.ui.promo.shareText
import com.jjas.labpomodoro.ui.sound.FocusSoundPanel
import com.jjas.labpomodoro.ui.theme.LabPomodoroTheme
import kotlinx.coroutines.delay
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onOpenSettings: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenPro: () -> Unit,
    onOpenElement: (Int) -> Unit = { onOpenAchievements() },
    onOpenGuide: () -> Unit,
    onOpenGuideIntro: () -> Unit = onOpenGuide,
    onOpenStats: () -> Unit = {},
    onOpenSynthesizer: () -> Unit = {},
    onOpenGlassware: () -> Unit = {},
    onOpenMedals: () -> Unit = {},
    onOpenLeague: () -> Unit = {},
    onOpenStudyRoom: () -> Unit = {},
    viewModel: MainViewModel = hiltViewModel(),
    timerViewModel: TimerViewModel = hiltViewModel(),
    discoveryViewModel: DiscoveryViewModel = hiltViewModel(),
    medalViewModel: MedalViewModel = hiltViewModel(),
    tagViewModel: TagViewModel = hiltViewModel(),
    goalViewModel: GoalViewModel = hiltViewModel(),
    noteViewModel: NoteViewModel = hiltViewModel(),
    roomViewModel: StudyRoomViewModel = hiltViewModel(),
) {
    val account by viewModel.uiState.collectAsStateWithLifecycle()
    val roomState by roomViewModel.state.collectAsStateWithLifecycle()
    val room = roomState.room?.let { RoomBadge(it.room.code, it.members.size, it.isHost, it.room.started) }
    val discoveries by discoveryViewModel.unseen.collectAsStateWithLifecycle()
    val medals by medalViewModel.unseen.collectAsStateWithLifecycle()
    val timer by timerViewModel.state.collectAsStateWithLifecycle()
    val tags by tagViewModel.state.collectAsStateWithLifecycle()
    val goal by goalViewModel.state.collectAsStateWithLifecycle()
    val notePending by noteViewModel.pending.collectAsStateWithLifecycle()
    // Plantillas: las sugeridas hasta que se guarde o borre alguna
    val templates = timer.templates ?: suggestedTemplates()
    var goalDialog by rememberSaveable { mutableStateOf(false) }
    if (goalDialog) GoalDialog(goal, onGoalChange = goalViewModel::setGoal, onWeeklyChange = goalViewModel::setWeeklyGoal, onDismiss = { goalDialog = false })
    // Meta cumplida: confeti y aviso, una vez al día
    var goalBanner by remember { mutableStateOf(false) }
    // Los avisos que se cierran solos duran lo que recomiende la configuración de accesibilidad
    val accessibility = LocalAccessibilityManager.current
    var goalCelebration by remember { mutableStateOf<Celebration?>(null) }
    LaunchedEffect(goal.reached, goal.celebratedToday, medals.isEmpty()) {
        if (goal.reached && !goal.celebratedToday && medals.isEmpty()) {
            goalViewModel.markCelebrated()
            goalCelebration = Celebration(System.nanoTime(), GoalConfetti, big = true, originY = 0.1f)
            goalBanner = true
            delay(accessibility?.calculateRecommendedTimeoutMillis(GOAL_BANNER_MILLIS, containsIcons = false, containsText = true) ?: GOAL_BANNER_MILLIS)
            goalBanner = false
        }
    }
    val context = LocalContext.current
    val tagActions = TagActions(
        onSelect = tagViewModel::select,
        onCreate = tagViewModel::create,
        onUpdate = tagViewModel::update,
        onDelete = tagViewModel::delete,
        onOpenPro = onOpenPro,
    )

    // La primera vez se abre la guía sola (una sola vez, aunque DataStore tarde en guardar)
    var guideAutoOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(timer.guideSeen) {
        if (timer.guideSeen == false && !guideAutoOpened) {
            guideAutoOpened = true
            // La primera vez, la guía corta (3 pasos); la completa queda en el menú
            onOpenGuideIntro()
        }
    }

    // En Android 13+ hay que pedir permiso para mostrar la cuenta regresiva en la notificación.
    // El timer arranca igual si el usuario lo niega.
    // Android 14+ niega las alarmas exactas al instalar: se pide una vez. Sin ellas el timer funciona
    // igual, pero con la pantalla apagada el fin de sesión puede llegar tarde. No se interrumpe el
    // arranque del primer plan: se pregunta cuando termina el primer pomodoro (o el plan)
    var askExactAlarm by rememberSaveable { mutableStateOf(false) }
    val firstSessionDone = when (val t = timer.timer) {
        is TimerUi.Active -> t.completedWork >= 1
        is TimerUi.Finished -> true
        else -> false
    }
    LaunchedEffect(firstSessionDone, timer.exactAlarmAsked) {
        if (firstSessionDone && timer.exactAlarmAsked == false && !context.canScheduleExactAlarms()) askExactAlarm = true
    }
    val startPlan = { timerViewModel.start() }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { startPlan() }
    val onStart = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startPlan()
        }
    }
    if (askExactAlarm) {
        val close = {
            askExactAlarm = false
            timerViewModel.markExactAlarmAsked()
        }
        AlertDialog(
            onDismissRequest = close,
            confirmButton = {
                TextButton(onClick = {
                    close()
                    context.requestExactAlarms()
                }) { Text(stringResource(R.string.main_exact_alarm_allow)) }
            },
            dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.main_exact_alarm_later)) } },
            title = { Text(stringResource(R.string.main_exact_alarm_title)) },
            text = { Text(stringResource(R.string.main_exact_alarm_text)) },
        )
    }

    // Modo ambiente (Pro): tras N minutos sin tocar la pantalla con el timer corriendo
    var ambient by remember { mutableStateOf(false) }
    var lastTouch by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    val ambientDelay = timer.ambientDelayMillis
    // Con TalkBack (exploración táctil) no se entra solo: no se "toca" la pantalla como de costumbre
    val touchExploration = remember(context) {
        context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
    }
    LaunchedEffect(ambientDelay, lastTouch, touchExploration) {
        if (ambientDelay != null && !touchExploration) {
            delay(ambientDelay)
            ambient = true
        }
    }
    // Solo hay modo ambiente mientras exista una sesión; al terminar o detener se apaga
    val active = timer.timer as? TimerUi.Active
    LaunchedEffect(active == null) {
        if (active == null) ambient = false
    }
    val showAmbient = ambient && active != null

    // Teléfono nuevo con respaldo en la nube: se ofrece recuperar el progreso
    account.restoreOffer?.let { info ->
        RestoreOfferDialog(info, onRestore = viewModel::acceptRestore, onDismiss = viewModel::declineRestore)
    }

    // Hoja para elegir el sonido de concentración sin salir del timer
    // Hoja para ajustar el plan en curso (alargar, sumar o quitar pomodoros, terminar antes)
    var planSheet by rememberSaveable { mutableStateOf(false) }
    val adjustable = timer.timer as? TimerUi.Active
    if (planSheet && adjustable != null) {
        ModalBottomSheet(onDismissRequest = { planSheet = false }, modifier = Modifier.statusBarsPadding(), sheetState = rememberFullSheetState()) {
            AdjustPlanSheet(
                active = adjustable,
                onExtend = timerViewModel::extend,
                onAdd = timerViewModel::addPomodoro,
                onRemove = timerViewModel::removeLastPomodoro,
                onFinishAfter = {
                    timerViewModel.finishAfterCurrent()
                    planSheet = false
                },
            )
        }
    } else if (planSheet) {
        planSheet = false
    }

    var soundSheet by rememberSaveable { mutableStateOf(false) }
    if (soundSheet) {
        ModalBottomSheet(onDismissRequest = { soundSheet = false }, modifier = Modifier.statusBarsPadding(), sheetState = rememberFullSheetState()) {
            Column(
                Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(stringResource(R.string.main_focus_sound_title), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                FocusSoundPanel(onOpenPro = {
                    soundSheet = false
                    onOpenPro()
                })
            }
        }
    }
    // Antes de iniciar: tocar el reloj ajusta este plan (duraciones y etiqueta)
    var planEditor by rememberSaveable { mutableStateOf(false) }
    val idle = timer.timer as? TimerUi.Idle
    if (planEditor && idle != null) {
        ModalBottomSheet(onDismissRequest = { planEditor = false }, modifier = Modifier.statusBarsPadding(), sheetState = rememberFullSheetState()) {
            PlanEditorSheet(
                idle = idle,
                tags = tags,
                tagActions = tagActions,
                onEdit = timerViewModel::editPlan,
                onReset = timerViewModel::resetPlan,
                onSaveDefault = timerViewModel::savePlanAsDefault,
                templates = templates,
                onApplyTemplate = { template ->
                    timerViewModel.applyTemplate(template)
                    // La etiqueta de la plantilla, si trae una y sigue existiendo; si no, se queda la elegida
                    tags.find(template.tagId)?.let { tagViewModel.select(it.id) }
                },
                onSaveTemplate = { name -> timerViewModel.saveTemplate(name, tags.selected, templates) },
                onDeleteTemplate = { name -> timerViewModel.deleteTemplate(name, templates) },
                goal = goal.goal,
                onGoalChange = goalViewModel::setGoal,
                weekGoal = goal.weekGoal,
                onWeekGoalChange = goalViewModel::setWeeklyGoal,
                onDone = { planEditor = false },
                onStart = {
                    planEditor = false
                    onStart()
                },
            )
        }
    } else if (planEditor) {
        planEditor = false
    }

    // Cambiar la etiqueta a medio plan
    var tagSheet by rememberSaveable { mutableStateOf(false) }
    if (tagSheet) {
        ModalBottomSheet(onDismissRequest = { tagSheet = false }, modifier = Modifier.statusBarsPadding(), sheetState = rememberFullSheetState()) {
            Column(
                Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(stringResource(R.string.tag_question), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.tag_change_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                TagChips(tags, tags.current, tagActions.copy(onSelect = { tagViewModel.select(it); tagSheet = false }))
            }
        }
    }
    AmbientWindowEffect(showAmbient)

    // La pantalla no se apaga mientras corre la sesión (si el usuario lo activó) ni en modo ambiente
    val view = LocalView.current
    val keepScreenOn = timer.keepScreenOn || showAmbient
    DisposableEffect(keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    // Transición suave: al entrar se funde a negro despacio (como al apagarse el celular);
    // al despertar es más rápida (como al encender la pantalla)
    AnimatedContent(
        targetState = showAmbient,
        transitionSpec = {
            if (targetState) {
                fadeIn(tween(700, delayMillis = 500)) togetherWith fadeOut(tween(600))
            } else {
                fadeIn(tween(350)) togetherWith fadeOut(tween(250))
            }
        },
        modifier = Modifier.background(Color.Black),
        label = "ambient",
    ) { inAmbient ->
        if (inAmbient && active != null) {
            // El modo ambiente es siempre oscuro, aunque el teléfono use el tema claro
            LabPomodoroTheme(darkTheme = true, dynamicColor = timer.dynamicColor) {
                AmbientScreen(
                    active,
                    dynamicColor = timer.dynamicColor,
                    rain = timer.rainAmbience,
                    onWake = {
                        ambient = false
                        lastTouch = SystemClock.uptimeMillis()
                    },
                )
            }
        } else if (inAmbient) {
            // El plan terminó mientras se desvanecía el modo ambiente
            Box(Modifier.fillMaxSize())
        } else {
            MainContent(
                timer = timer.timer,
                atom = timer.atom,
                atomMode = timer.atomMode,
                account = account,
                showTitle = !timer.isPro,
                dynamicColor = timer.dynamicColor,
                discoveries = discoveries,
                medals = medals,
                season = timer.season,
                tags = tags,
                tagActions = tagActions,
                goal = goal,
                askNote = notePending != null,
                goalBanner = goalBanner,
                goalCelebration = goalCelebration,
                room = room,
                // Observa los toques sin consumirlos, para reiniciar la cuenta del modo ambiente
                modifier = Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            // Solo toques reales: el mouse pasando por encima (hover) no cuenta
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type != PointerEventType.Press) continue
                            val now = SystemClock.uptimeMillis()
                            if (now - lastTouch > 1_000) lastTouch = now
                        }
                    }
                },
                actions = MainActions(
                    onStart = onStart,
                    onPause = timerViewModel::pause,
                    onResume = timerViewModel::resume,
                    onSkip = timerViewModel::skip,
                    onStop = timerViewModel::stop,
                    onDismissSummary = timerViewModel::dismissSummary,
                    onAtomRevealShown = timerViewModel::revealShown,
                    onOpenSettings = onOpenSettings,
                    onOpenAchievements = onOpenAchievements,
                    onOpenElement = onOpenElement,
                    onOpenPro = onOpenPro,
                    onOpenGuide = onOpenGuide,
                    onOpenStats = onOpenStats,
                    onOpenSynthesizer = onOpenSynthesizer,
                    onOpenGlassware = onOpenGlassware,
                    onOpenMedals = onOpenMedals,
                    onOpenLeague = onOpenLeague,
                    onOpenStudyRoom = onOpenStudyRoom,
                    onDismissDiscoveries = discoveryViewModel::dismiss,
                    onDismissMedals = medalViewModel::dismiss,
                    onOpenSound = { soundSheet = true },
                    onOpenTags = { tagSheet = true },
                    onOpenPlanEditor = { planEditor = true },
                    onOpenGoal = { goalDialog = true },
                    onSaveNote = noteViewModel::save,
                    onSkipNote = noteViewModel::skip,
                    onOpenPlan = { planSheet = true },
                    onSignIn = { viewModel.signIn(context) },
                    onSignOut = viewModel::signOut,
                    // Modo ambiente al instante (Pro); si no es Pro, lleva a la pantalla Pro
                    onEnterAmbient = { if (timer.isPro) ambient = true else onOpenPro() },
                ),
            )
        }
    }
}

data class MainActions(
    val onStart: () -> Unit = {},
    val onPause: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onSkip: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onDismissSummary: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onOpenAchievements: () -> Unit = {},
    val onOpenElement: (Int) -> Unit = {},
    val onOpenPro: () -> Unit = {},
    val onOpenGuide: () -> Unit = {},
    val onOpenStats: () -> Unit = {},
    val onOpenSynthesizer: () -> Unit = {},
    val onOpenGlassware: () -> Unit = {},
    val onOpenMedals: () -> Unit = {},
    val onOpenLeague: () -> Unit = {},
    val onOpenSound: () -> Unit = {},
    val onOpenTags: () -> Unit = {},
    val onOpenPlanEditor: () -> Unit = {},
    val onOpenGoal: () -> Unit = {},
    val onSaveNote: (String) -> Unit = {},
    val onSkipNote: () -> Unit = {},
    val onOpenPlan: () -> Unit = {},
    val onDismissDiscoveries: () -> Unit = {},
    val onDismissMedals: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onEnterAmbient: () -> Unit = {},
    val onOpenStudyRoom: () -> Unit = {},
    val onAtomRevealShown: () -> Unit = {},
)

/** Sala de estudio en curso, para la pantalla principal y el dock. */
data class RoomBadge(val code: String, val members: Int, val isHost: Boolean, val started: Boolean)

@Composable
private fun MainContent(
    timer: TimerUi?,
    account: MainUiState,
    actions: MainActions,
    modifier: Modifier = Modifier,
    atom: AtomUi? = null,
    atomMode: Boolean = false,
    showTitle: Boolean = true,
    dynamicColor: Boolean = false,
    discoveries: List<Discovery> = emptyList(),
    medals: List<Medal> = emptyList(),
    tags: TagsUi = TagsUi(),
    tagActions: TagActions = TagActions(),
    season: Season? = null,
    goal: GoalUi = GoalUi(),
    askNote: Boolean = false,
    goalBanner: Boolean = false,
    goalCelebration: Celebration? = null,
    room: RoomBadge? = null,
) {
    // Con Material You el reloj toma el color del sistema
    val clockColor = if (dynamicColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.safeDrawingPadding()) {
            // Horizontal (teléfono girado, tableta): recipiente a la izquierda y el resto a la derecha
            val wide = maxWidth > maxHeight && maxWidth >= WIDE_MIN_WIDTH
            // Letra grande del sistema en vertical: la pantalla se desplaza y el recipiente tiene alto fijo
            val scrolls = !wide && LocalDensity.current.fontScale > SCROLL_FONT_SCALE
            // Fondo de laboratorio (Pro) y, encima, la temporada: pétalos o nieve
            LabBackdrop(LocalLabTheme.current.background, Modifier.matchParentSize())
            season?.let { SeasonalBackdrop(it, Modifier.matchParentSize()) }
            val vesselBlock: @Composable ColumnScope.() -> Unit = {
                // En Pro la pantalla queda limpia, sin título. Se desvanece (sin mover el recipiente)
                // mientras arriba hay un aviso o la burbuja de elementos, que caerían encima
                if (showTitle) {
                    val topBusy = medals.isNotEmpty() || goalBanner || discoveries.any { it.source != DiscoverySource.FUSION }
                    val titleAlpha by animateFloatAsState(if (topBusy) 0f else 1f, label = "titleAlpha")
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.alpha(titleAlpha),
                    )
                }
                val vesselModifier = Modifier
                    .then(if (scrolls) Modifier.height(SCROLL_VESSEL_HEIGHT) else Modifier.weight(1f))
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                if (atom != null) {
                    // Reloj de materia: el átomo en lugar del matraz, sin mechero
                    MatterClockDial(atom, vesselModifier, onRevealShown = actions.onAtomRevealShown)
                } else if (atomMode) {
                    // El átomo aún carga: un hueco, no el matraz por un instante
                    Spacer(vesselModifier)
                } else {
                    Vessel(
                        vessel = (timer as? TimerUi.Active)?.vessel ?: restingVessel(),
                        modifier = vesselModifier,
                        // Pro: vidrio con refracción (Android 13+)
                        refraction = !showTitle,
                        // Se inclina con el teléfono y hace ondas al tocarlo
                        interactive = true,
                    )
                    // Mechero bajo el recipiente: encendido mientras se trabaja (por eso se evapora)
                    val active = timer as? TimerUi.Active
                    BunsenBurner(
                        lit = active != null && active.type == SessionType.WORK && !active.isPaused,
                        modifier = Modifier
                            // La punta de la llama toca el fondo del recipiente
                            .offset(y = (-6).dp)
                            // En horizontal el recipiente es mucho más grande: el mechero crece con él
                            .size(width = if (wide) 180.dp else 120.dp, height = if (wide) 90.dp else 60.dp),
                    )
                }
                // En horizontal la repisa va aquí, bajo el mechero: a la derecha no cabe a lo alto
                if (wide && timer is TimerUi.Active) VesselShelf(timer.shelf, Modifier.fillMaxWidth())
            }
            val panelBlock: @Composable ColumnScope.() -> Unit = {
                room?.let { RoomChip(it, actions.onOpenStudyRoom) }
                when (timer) {
                    null -> LoadingIndicator()
                    is TimerUi.Idle -> IdlePanel(timer, clockColor, tags, tagActions, actions.onOpenPlanEditor)
                    // Con el átomo no se muestra el elemento del líquido: confundiría con el del átomo
                    is TimerUi.Active -> ActivePanel(
                        if (atomMode || atom != null) timer.copy(vessel = timer.vessel.copy(element = null)) else timer,
                        clockColor, tags, actions.onOpenTags, actions.onOpenElement,
                    )
                    is TimerUi.Finished -> FinishedPanel(timer, goal, discoveries, actions.onOpenAchievements)
                }
                if (!wide && timer is TimerUi.Active) {
                    Spacer(Modifier.height(16.dp))
                    VesselShelf(timer.shelf, Modifier.fillMaxWidth())
                }
                account.message?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            if (wide) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column(
                        Modifier
                            .weight(WIDE_VESSEL_WEIGHT)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = vesselBlock,
                    )
                    // El dock va debajo de esta columna
                    Column(
                        Modifier
                            .weight(1f - WIDE_VESSEL_WEIGHT)
                            .fillMaxHeight()
                            .padding(bottom = 84.dp)
                            .verticalScroll(rememberScrollState())
                            // Margen para que las fichas que se deslizan lleguen al borde
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        content = panelBlock,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        // Tableta en vertical: recipiente, panel y dock en una columna centrada
                        .readableWidth(MAIN_MAX_WIDTH)
                        // Con letra grande no cabe todo: la pantalla se desplaza en vez de recortar
                        .then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        // Espacio para el dock flotante
                        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 96.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    vesselBlock()
                    panelBlock()
                }
            }
            // En horizontal, el dock y la nota ocupan la columna derecha
            val bottomArea = if (wide) {
                Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxWidth(1f - WIDE_VESSEL_WEIGHT)
                    // En tableta, "Iniciar" de 600 dp para una palabra: se centra con un ancho cómodo
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = WIDE_DOCK_MAX_WIDTH)
            } else {
                Modifier.align(Alignment.BottomCenter).widthIn(max = MAIN_MAX_WIDTH)
            }

            // Elementos ganados: salen del recipiente en una burbuja; tocarla abre la tabla periódica.
            // Espera a que se cierre el aviso de medallas, que ocupa la misma franja de arriba
            AnimatedVisibility(
                visible = discoveries.any { it.source != DiscoverySource.FUSION } && medals.isEmpty(),
                enter = fadeIn(),
                exit = fadeOut() + scaleOut(),
            ) {
                // Se conserva la última lista mientras se anima la salida
                var shown by remember { mutableStateOf(discoveries) }
                if (discoveries.any { it.source != DiscoverySource.FUSION }) shown = discoveries
                ElementBubble(
                    discoveries = shown,
                    // El laboratorio los resalta y él mismo los marca como vistos al abrirse
                    onOpen = actions.onOpenAchievements,
                    onDismiss = actions.onDismissDiscoveries,
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                // Medallas nuevas; "Ver" lleva a Progreso, donde están todas
                AnimatedVisibility(
                    visible = medals.isNotEmpty(),
                    enter = slideInVertically { -it } + fadeIn(),
                    exit = slideOutVertically { -it } + fadeOut(),
                ) {
                    // Se conserva la última lista mientras se anima la salida
                    var shown by remember { mutableStateOf(medals) }
                    if (medals.isNotEmpty()) shown = medals
                    MedalBanner(
                        medals = shown,
                        onOpen = actions.onOpenMedals,
                        onDismiss = actions.onDismissMedals,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Meta diaria: anillo arriba a la izquierda (solo si hay meta). Se esconde mientras hay
            // un aviso de medallas o de meta, que ocupan ese mismo lugar
            AnimatedVisibility(
                visible = goal.hasAny && medals.isEmpty() && !goalBanner,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            ) {
                GoalRing(goal, onClick = actions.onOpenGoal)
            }
            AnimatedVisibility(
                visible = goalBanner,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp, start = 16.dp, end = 16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shadowElevation = 8.dp,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                ) {
                    Text(
                        pluralStringResource(R.plurals.goal_reached, goal.streak, pluralStringResource(R.plurals.goal_pomodoros_today, goal.today, goal.today), goal.streak),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    )
                }
            }

            Celebrations(timer, discoveries, medals, goalCelebration)

            // Nota de logro: abajo, sobre el menú, sin tapar el reloj
            AnimatedVisibility(
                visible = askNote,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = bottomArea.padding(start = 16.dp, end = 16.dp, bottom = 96.dp),
            ) {
                NoteCard(onSave = actions.onSaveNote, onSkip = actions.onSkipNote)
            }

            LabDock(
                timer = timer,
                account = account,
                actions = actions,
                room = room,
                modifier = if (scrolls) {
                    // Con letra grande la pantalla se desplaza: el dock lleva fondo para que lo que
                    // pasa por debajo (etiquetas) no se vea encimado
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = MAIN_MAX_WIDTH)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                } else {
                    bottomArea.padding(horizontal = 16.dp, vertical = 12.dp)
                },
            )
        }
    }
}

/** Ancho mínimo para el diseño a dos columnas (si además la pantalla es más ancha que alta). */
private val WIDE_MIN_WIDTH = 560.dp

/** Ancho máximo del dock en horizontal (tableta), centrado en la columna derecha. */
private val WIDE_DOCK_MAX_WIDTH = 480.dp

/** Parte del ancho para el recipiente en el diseño a dos columnas. */
private const val WIDE_VESSEL_WEIGHT = 0.45f

/**
 * Confeti en los momentos que valen la pena: un pomodoro completado (con el color de su
 * recipiente), el plan terminado y elementos nuevos (con los colores de los elementos).
 */
@Composable
private fun Celebrations(timer: TimerUi?, discoveries: List<Discovery>, medals: List<Medal>, goal: Celebration? = null) {
    var celebration by remember { mutableStateOf<Celebration?>(null) }
    // Una sola ráfaga por evento: al terminar un pomodoro pueden llegar juntos el aviso, el
    // elemento, la medalla y el fin del plan; dentro de la misma ventana solo gana el más importante
    var lastAt by remember { mutableLongStateOf(0L) }
    var lastPriority by remember { mutableIntStateOf(-1) }
    fun celebrate(next: Celebration, priority: Int) {
        val now = SystemClock.uptimeMillis()
        if (now - lastAt < CELEBRATION_WINDOW_MS && priority <= lastPriority) return
        lastAt = now
        lastPriority = priority
        celebration = next
    }
    LaunchedEffect(goal) { if (goal != null) celebrate(goal, priority = 3) }

    val active = timer as? TimerUi.Active
    // Se recuerda al girar la pantalla para no repetir la ráfaga
    var lastCompleted by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(active?.completedWork) {
        val now = active?.completedWork ?: return@LaunchedEffect
        val before = lastCompleted
        lastCompleted = now
        if (before != null && now > before) {
            val color = active.dots.lastOrNull { it.state == DotState.DONE }?.color ?: active.vessel.liquid
            celebrate(Celebration(System.nanoTime(), listOf(color, lerp(color, Color.White, 0.5f)), originY = 0.35f), priority = 0)
        }
    }

    val finished = timer as? TimerUi.Finished
    var finishedCelebrated by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(finished != null) {
        if (finished == null) {
            finishedCelebrated = false
        } else if (!finishedCelebrated && finished.workSessions > 0) {
            finishedCelebrated = true
            celebrate(Celebration(System.nanoTime(), ConfettiPalette, big = true, originY = 0.45f), priority = 3)
        }
    }

    val rewards = discoveries.filter { it.source != DiscoverySource.FUSION }
    var lastRewards by rememberSaveable { mutableIntStateOf(-1) }
    LaunchedEffect(rewards.size) {
        val before = lastRewards
        lastRewards = rewards.size
        if (before >= 0 && rewards.size > before) {
            celebrate(Celebration(System.nanoTime(), rewards.map { it.element.look().color }, originY = 0.12f), priority = 1)
        }
    }

    var lastMedals by rememberSaveable { mutableIntStateOf(-1) }
    LaunchedEffect(medals.size) {
        val before = lastMedals
        lastMedals = medals.size
        if (before >= 0 && medals.size > before) {
            celebrate(Celebration(System.nanoTime(), medals.flatMap { it.tier.colors() }, originY = 0.2f), priority = 2)
        }
    }

    ConfettiBurst(celebration, Modifier.fillMaxSize())
}

private const val CELEBRATION_WINDOW_MS = 1_500L
private const val MAX_FINISHED_ELEMENTS = 5

private val ConfettiPalette = listOf(
    Color(0xFF39FF14), Color(0xFFFFC107), Color(0xFF29B6F6), Color(0xFFF06292), Color(0xFFB388FF), Color(0xFFFF7043),
)

/**
 * Barra flotante inferior: el botón principal siempre visible y el resto de opciones
 * desplegables con la flecha, para dejar la pantalla libre para el recipiente.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabDock(timer: TimerUi?, account: MainUiState, actions: MainActions, modifier: Modifier = Modifier, room: RoomBadge? = null) {
    // Todas las opciones viven en una hoja inferior; abajo quedan siempre los controles del timer
    var menu by rememberSaveable { mutableStateOf(false) }
    if (menu) {
        // Completa desde el inicio: la lista es larga
        ModalBottomSheet(onDismissRequest = { menu = false }, modifier = Modifier.statusBarsPadding(), sheetState = rememberFullSheetState()) {
            LabMenu(timer, account, actions, close = { menu = false })
        }
    }

    // Detener y saltar piden confirmación: un toque de más junto a pausa no debe borrar el plan
    var confirm by rememberSaveable { mutableStateOf<DockConfirm?>(null) }
    confirm?.let { which ->
        val stop = which == DockConfirm.STOP
        AlertDialog(
            onDismissRequest = { confirm = null },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    if (stop) actions.onStop() else actions.onSkip()
                }) {
                    // Rojo: se pierde el avance de la sesión
                    Text(
                        stringResource(if (stop) R.string.main_stop_confirm_yes else R.string.main_skip_confirm_yes),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.main_confirm_keep_going)) } },
            title = { Text(stringResource(if (stop) R.string.main_stop_confirm_title else R.string.main_skip_confirm_title)) },
            text = { Text(stringResource(if (stop) R.string.main_stop_confirm_text else R.string.main_skip_confirm_text)) },
        )
    }

    Row(modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (timer is TimerUi.Active) {
            // Controles tipo reproductor: detener · pausar/continuar · saltar
            PlayerButton(R.drawable.ic_stop, stringResource(R.string.main_action_stop)) { confirm = DockConfirm.STOP }
            Spacer(Modifier.size(8.dp))
            // Expressive: corre = forma más cuadrada; en pausa = redondo, y se deforma al tocarlo
            val toggleLabel = stringResource(if (timer.isPaused) R.string.main_action_resume else R.string.main_action_pause)
            ToggleButton(
                checked = !timer.isPaused,
                onCheckedChange = { running -> if (running) actions.onResume() else actions.onPause() },
                // En una sala solo el anfitrión pausa (para todos)
                enabled = room == null || room.isHost,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = DOCK_HEIGHT)
                    // TalkBack: es un botón con verbo ("Pausar" / "Continuar"), no un interruptor;
                    // como conmutador decía "Pausar, activado" mientras corría
                    .clearAndSetSemantics {
                        role = Role.Button
                        contentDescription = toggleLabel
                        if (room == null || room.isHost) {
                            onClick(toggleLabel) {
                                if (timer.isPaused) actions.onResume() else actions.onPause()
                                true
                            }
                        } else {
                            disabled()
                        }
                    },
                shapes = ToggleButtonDefaults.shapesFor(DOCK_HEIGHT),
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(
                    painterResource(if (timer.isPaused) R.drawable.ic_play else R.drawable.ic_pause),
                    contentDescription = stringResource(if (timer.isPaused) R.string.main_action_resume else R.string.main_action_pause),
                    modifier = Modifier.size(26.dp),
                )
            }
            // En una sala todos van al mismo paso: no se salta
            if (room == null) {
                Spacer(Modifier.size(8.dp))
                // Saltar un descanso no pierde nada; saltar trabajo sí, por eso solo ahí se confirma
                PlayerButton(R.drawable.ic_skip, stringResource(R.string.main_action_skip)) {
                    if (timer.type == SessionType.WORK) confirm = DockConfirm.SKIP else actions.onSkip()
                }
            }
        } else {
            val (label, onClick) = when {
                timer is TimerUi.Finished -> stringResource(R.string.main_new_experiment) to actions.onDismissSummary
                room != null && !room.started && room.isHost -> stringResource(R.string.room_start_together) to actions.onStart
                // Los invitados esperan a que el anfitrión empiece
                room != null && !room.started -> stringResource(R.string.room_waiting_short) to actions.onStart
                else -> stringResource(R.string.main_start_button) to actions.onStart
            }
            Button(
                onClick = onClick,
                shapes = ButtonDefaults.shapesFor(DOCK_HEIGHT),
                enabled = timer != null && (room == null || room.started || room.isHost || timer is TimerUi.Finished),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = DOCK_HEIGHT),
            ) {
                Text(label, fontSize = 16.sp)
            }
        }
        Spacer(Modifier.size(8.dp))
        // Tonal como detener y saltar: se ve como un botón más del dock
        FilledTonalIconButton(
            onClick = { menu = true },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(DOCK_HEIGHT),
        ) {
            Icon(
                painterResource(R.drawable.ic_menu),
                contentDescription = stringResource(R.string.main_more_options),
            )
        }
    }
}

/** El menú completo, como lista de Android: lo del plan en curso arriba y luego la app. */
@Composable
private fun LabMenu(timer: TimerUi?, account: MainUiState, actions: MainActions, close: () -> Unit) {
    // Cada opción cierra la hoja antes de abrir lo suyo
    fun run(action: () -> Unit): () -> Unit = {
        close()
        action()
    }
    // La fila App queda fija al pie; lo demás se desplaza si no cabe
    Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
      Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        // Este plan: lo del plan en curso (en reposo, "Ajustar plan" ya está en el inicio)
        MenuSection(stringResource(R.string.main_menu_section_plan))
        if (timer is TimerUi.Active) {
            MenuItem(R.drawable.ic_more_time, stringResource(R.string.main_dock_plan), stringResource(R.string.main_menu_plan_desc), run(actions.onOpenPlan))
            MenuItem(R.drawable.ic_moon, stringResource(R.string.main_dock_ambient), stringResource(R.string.main_menu_ambient_desc), run(actions.onEnterAmbient))
        }
        MenuItem(R.drawable.ic_group, stringResource(R.string.room_title), stringResource(R.string.room_menu_desc), run(actions.onOpenStudyRoom))
        MenuItem(R.drawable.ic_headphones, stringResource(R.string.main_dock_sound), stringResource(R.string.main_menu_sound_desc), run(actions.onOpenSound))
        // Laboratorio: tu colección
        MenuSection(stringResource(R.string.main_menu_section_lab))
        MenuItem(R.drawable.ic_grid, stringResource(R.string.main_menu_table), stringResource(R.string.main_menu_table_desc), run(actions.onOpenAchievements))
        MenuItem(R.drawable.ic_flask, stringResource(R.string.main_menu_synth), stringResource(R.string.main_menu_synth_desc), run(actions.onOpenSynthesizer))
        MenuItem(R.drawable.ic_beaker, stringResource(R.string.el_lab_tab_glassware), stringResource(R.string.main_menu_glassware_desc), run(actions.onOpenGlassware))
        // Tu progreso: cómo vas y contra quién compites
        MenuSection(stringResource(R.string.main_menu_section_progress))
        MenuItem(R.drawable.ic_chart, stringResource(R.string.main_menu_stats), stringResource(R.string.main_menu_stats_desc), run(actions.onOpenStats))
        MenuItem(R.drawable.ic_medal, stringResource(R.string.main_menu_medals), stringResource(R.string.main_menu_medals_desc), run(actions.onOpenMedals))
        MenuItem(R.drawable.ic_trophy, stringResource(R.string.main_menu_league), stringResource(R.string.main_menu_league_desc), run(actions.onOpenLeague))
      }
        // Línea entre la lista que se desplaza y la fila fija: sin ella, lo que queda cortado
        // parece pegado al título "App"
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        // App: botones redondos, para que no alarguen la lista
        MenuSection(stringResource(R.string.main_menu_section_app))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            MenuButton(R.drawable.ic_tune, stringResource(R.string.main_dock_settings), run(actions.onOpenSettings))
            MenuButton(R.drawable.ic_help, stringResource(R.string.main_dock_guide), run(actions.onOpenGuide))
            MenuButton(R.drawable.ic_diamond, stringResource(R.string.main_dock_pro), run(actions.onOpenPro))
            when {
                account.isBusy -> MenuButton(R.drawable.ic_person, "…") {}
                account.isSignedIn -> MenuButton(R.drawable.ic_person, stringResource(R.string.main_dock_sign_out), run(actions.onSignOut))
                else -> MenuButton(R.drawable.ic_person, stringResource(R.string.main_dock_sign_in), run(actions.onSignIn))
            }
        }
    }
}

@Composable
private fun RowScope.MenuButton(icon: Int, label: String, onClick: () -> Unit) {
    // Cada botón toma una parte igual de la fila: con letra grande el nombre cabe en dos líneas
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
        FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(56.dp)) {
            // El nombre va abajo como texto aparte: TalkBack lo toma del ícono
            Icon(painterResource(icon), contentDescription = label)
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics {},
        )
    }
}

@Composable
private fun MenuSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun MenuItem(icon: Int, title: String, description: String?, onClick: () -> Unit) {
    ListItem(
        onClick = onClick,
        supportingContent = description?.let { { Text(it) } },
        leadingContent = { Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.padding(horizontal = 8.dp),
    ) { Text(title) }
}

/** Qué acción del dock espera confirmación. */
private enum class DockConfirm { STOP, SKIP }

/** Ancho máximo de la pantalla principal en vertical (tabletas). */
private val MAIN_MAX_WIDTH = 560.dp

/** Alto del recipiente cuando la pantalla se desplaza (letra grande). */
private val SCROLL_VESSEL_HEIGHT = 260.dp

/** A partir de este tamaño de letra del sistema la pantalla principal se desplaza. */
private const val SCROLL_FONT_SCALE = 1.15f

/** Alto de los botones del timer. */
private val DOCK_HEIGHT = 56.dp

@Composable
private fun PlayerButton(icon: Int, description: String, onClick: () -> Unit) {
    // Expressive: se deforma al tocarlo
    FilledTonalIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        modifier = Modifier.size(DOCK_HEIGHT),
    ) {
        Icon(painterResource(icon), contentDescription = description)
    }
}

@Composable
private fun ClockText(millis: Long, color: Color = MaterialTheme.colorScheme.onBackground, idle: Boolean = false) {
    // TalkBack: "Quedan 24 minutos y 41 segundos"; en reposo, "Primer pomodoro: 25 minutos"
    val spoken = if (idle) stringResource(R.string.a11y_first_pomodoro, spokenDuration(millis)) else spokenTimeLeft(millis)
    Text(
        text = formatMinutesSeconds(millis),
        style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp),
        color = color,
        modifier = Modifier.semantics { contentDescription = spoken },
    )
}

@Composable
private fun IdlePanel(
    idle: TimerUi.Idle,
    clockColor: Color,
    tags: TagsUi = TagsUi(),
    tagActions: TagActions = TagActions(),
    onEditPlan: () -> Unit = {},
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // La hora se toma al mostrar la pantalla; no hace falta que cambie mientras está abierta
        val resources = LocalResources.current
        val greeting = remember { Encouragement.greeting(resources, LocalTime.now().hour) }
        Text(
            greeting,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        idle.countdown?.let { (name, days) ->
            Text(
                if (days == 0L) stringResource(R.string.countdown_today, name) else pluralStringResource(R.plurals.countdown_left, days.toInt(), days.toInt(), name),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        // Reloj y resumen se tocan para ajustar este plan
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClickLabel = stringResource(R.string.main_edit_plan), onClick = onEditPlan)
                .padding(horizontal = 16.dp),
        ) {
            ClockText(idle.firstSessionMillis, clockColor, idle = true)
            Text(
                text = pluralStringResource(R.plurals.main_plan_summary, idle.pomodoros, idle.pomodoros, formatDuration(idle.workMinutes)),
                style = MaterialTheme.typography.bodyLarge,
                // Centrado también cuando la letra grande lo parte en dos líneas
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.main_with_breaks, formatDuration(idle.totalMinutes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            // Se ve como una acción (ícono + verbo), no como una nota; siempre dice qué hace al tocarlo
            val tint = if (idle.customized) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            Surface(
                shape = CircleShape,
                color = if (idle.customized) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Icon(painterResource(R.drawable.ic_tune), contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(if (idle.customized) R.string.main_plan_customized else R.string.main_tap_to_edit),
                        style = MaterialTheme.typography.labelLarge,
                        color = tint,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.tag_question),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        TagChips(tags, tags.selected, tagActions)
    }
}

@Composable
private fun ActivePanel(
    active: TimerUi.Active,
    clockColor: Color,
    tags: TagsUi = TagsUi(),
    onOpenTags: () -> Unit = {},
    onOpenElement: (Int) -> Unit = {},
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // La fase sola, en el color del texto; el reactivo va aparte, para que no parezca el premio
        Text(
            text = stringResource(active.type.labelRes()),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            // Al cambiar de sesión (trabajo/descanso) TalkBack lo anuncia sin que haya que buscarlo
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        active.vessel.element?.let { element -> ReagentChip(element, onClick = { onOpenElement(element.atomicNumber) }) }
        ClockText(active.remainingMillis, color = if (active.isPaused) MaterialTheme.colorScheme.onSurfaceVariant else clockColor)
        if (active.isPaused) {
            Text(
                stringResource(R.string.main_paused),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        // Lo que se busca de un vistazo: en qué sesión vas y a qué hora termina el plan
        val endsAt = remember(active.planRemainingMillis / 60_000, active.isPaused) {
            LocalTime.now().plusSeconds(active.planRemainingMillis / 1000).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
        }
        Text(
            // En pausa la hora de fin se va recorriendo: solo el número de sesión
            if (active.isPaused) {
                stringResource(R.string.main_session_of, active.sessionNumber, active.totalSessions)
            } else {
                stringResource(R.string.main_session_ends, active.sessionNumber, active.totalSessions, endsAt)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        ActiveIndicator(active)
        // Solo si ya usa etiquetas: quien no las usa no ve nada nuevo mientras trabaja
        if (tags.tags.isNotEmpty()) CurrentTag(tags.find(tags.current), onOpenTags)
        // Pausa activa: una sugerencia distinta en cada descanso
        if (active.type != SessionType.WORK) BreakTip(active.type, active.sessionNumber)
    }
}

/** Sugerencia para el descanso: moverse, respirar o descansar la vista. Las largas son más completas. */
@Composable
private fun BreakTip(type: SessionType, sessionNumber: Int) {
    val tips = stringArrayResource(if (type == SessionType.LONG_BREAK) R.array.break_tips_long else R.array.break_tips_short)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.padding(top = 8.dp),
    ) {
        Text(
            tips[sessionNumber.mod(tips.size)],
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun FinishedPanel(
    finished: TimerUi.Finished,
    goal: GoalUi = GoalUi(),
    discoveries: List<Discovery> = emptyList(),
    onOpenLab: () -> Unit = {},
) {
    // TalkBack avisa solo que terminó el plan
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(
            text = stringResource(R.string.main_experiment_complete),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = pluralStringResource(
                R.plurals.main_plan_summary,
                finished.workSessions,
                finished.workSessions,
                formatDuration(finished.workMinutes.toInt()),
            ),
            style = MaterialTheme.typography.bodyLarge,
        )
        // El día: pomodoros de hoy y, si hay meta, la racha
        val today = buildList {
            add(pluralStringResource(R.plurals.main_finished_today, goal.today, goal.today))
            if (goal.goal > 0 && goal.streak > 0) add(pluralStringResource(R.plurals.main_finished_streak, goal.streak, goal.streak))
        }.joinToString(" · ")
        Text(today, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // Lo ganado que aún no se ha visto, en una fila que lleva a la tabla
        val won = discoveries.filter { it.source != DiscoverySource.FUSION }.map { it.element }.distinct()
        if (won.isNotEmpty()) {
            val label = stringResource(R.string.main_finished_elements)
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClickLabel = label, onClick = onOpenLab)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                won.take(MAX_FINISHED_ELEMENTS).forEach { ElementTile(it, discovered = true, size = 32.dp) }
                if (won.size > MAX_FINISHED_ELEMENTS) Text("+${won.size - MAX_FINISHED_ELEMENTS}", style = MaterialTheme.typography.labelLarge)
            }
        }
        // Mensaje de ánimo; se elige una vez y no cambia al girar la pantalla
        val seed = rememberSaveable { System.nanoTime() }
        val resources = LocalResources.current
        Spacer(Modifier.height(12.dp))
        Text(
            text = Encouragement.finished(resources, finished.workSessions, seed),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        if (finished.workSessions > 0) {
            val context = LocalContext.current
            TextButton(onClick = {
                context.shareText(ShareText.finished(context, finished.workSessions, formatDuration(finished.workMinutes.toInt())))
            }) {
                Icon(painterResource(R.drawable.ic_share), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.main_share))
            }
        }
    }
}

/** El elemento que tiñe el líquido: chip discreto que abre su ficha. */
@Composable
private fun ReagentChip(element: Element, onClick: () -> Unit) {
    val label = stringResource(R.string.main_reagent_a11y, element.localizedName())
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                onClick { onClick(); true }
            }
            .padding(start = 4.dp, end = 12.dp, top = 3.dp, bottom = 3.dp),
    ) {
        ElementTile(element, discovered = true, size = 22.dp, decorative = true)
        Spacer(Modifier.width(6.dp))
        Text(
            element.localizedName(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
fun ActiveIndicator(active: TimerUi.Active, modifier: Modifier = Modifier) {
    SessionIndicator(
        current = active.type,
        currentColor = active.vessel.liquid,
        next = active.upNext,
        dots = active.dots,
        // Para lectores de pantalla: lo que el indicador simbólico dice con íconos
        description = active.next?.let {
            stringResource(
                R.string.main_session_description_next,
                active.sessionNumber,
                active.totalSessions,
                stringResource(it.labelRes()).lowercase(),
            )
        } ?: stringResource(R.string.main_session_description_last, active.sessionNumber, active.totalSessions),
        modifier = modifier,
    )
}

@Composable
fun Vessel(
    vessel: VesselUi,
    modifier: Modifier = Modifier,
    refraction: Boolean = false,
    interactive: Boolean = false,
    /**
     * Ventana flotante y modo ambiente: el líquido no se anima (sin partículas ni cuadros
     * continuos); solo se redibuja cuando baja el nivel. Ahí nadie lo mira de cerca y son horas.
     */
    lowPower: Boolean = false,
) {
    // En el último tramo de un pomodoro con premio, el líquido muta hacia el elemento que se va a
    // ganar; si son varios, pasa de uno a otro
    val targets = vessel.morphTo
    val morphing = targets.isNotEmpty() && vessel.morph > 0f
    var liquid = vessel.liquid
    var behavior = vessel.behavior
    var tones = vessel.tones
    if (morphing) {
        // Con movimiento reducido se queda quieto en el primero
        val cycling = targets.size > 1 && !LocalReduceMotion.current && !lowPower
        val cycle = rememberLoopPhase(MORPH_SLOT_MS * targets.size, enabled = cycling).value * targets.size
        val slot = cycle.toInt() % targets.size
        val current = targets[slot]
        // Se queda en cada elemento y se funde con el siguiente al final de su turno
        val crossfade = ((cycle - cycle.toInt() - 0.7f) / 0.3f).coerceIn(0f, 1f)
        val target = lerp(current.look().color, targets[(slot + 1) % targets.size].look().color, crossfade)
        liquid = lerp(vessel.liquid, target, vessel.morph)
        // Pasada la mitad ya se comporta como el premio (metal fundido, brillo radiactivo…)
        if (vessel.morph > 0.6f) behavior = current.look().behavior
        tones = if (vessel.morph >= 0.99f && targets.size == 1) ElementSignatures.tones(current.atomicNumber) else null
    }
    if (vessel.indicator > 0f) {
        // Fenolftaleína: vira a rosa fucsia, más rápido al principio, como al caer la gota
        val turn = 1f - (1f - vessel.indicator) * (1f - vessel.indicator)
        liquid = lerp(liquid, Phenolphthalein, turn)
        tones = null
    }
    VesselView(
        shape = vessel.shape,
        fill = vessel.fill,
        liquidColor = liquid,
        bubbleColor = vessel.bubbles,
        effect = vessel.effect,
        animate = vessel.animate && !lowPower,
        modifier = modifier,
        behavior = behavior,
        refraction = refraction,
        interactive = interactive,
        tones = tones,
        boiling = vessel.boiling,
    )
}

/** Rosa de la fenolftaleína en medio básico. */
private val Phenolphthalein = Color(0xFFE6197E)

/** Cuánto se queda el líquido en cada premio cuando son varios. */
private const val MORPH_SLOT_MS = 1_600

private fun formatDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "$m min"
        m == 0 -> "$h h"
        else -> "$h h $m min"
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun MainContentActivePreview() {
    val shapes = VesselShape.entries
    LabPomodoroTheme {
        MainContent(
            timer = TimerUi.Active(
                type = SessionType.WORK,
                remainingMillis = 754_000,
                progress = 0.5f,
                sessionNumber = 3,
                totalSessions = 9,
                isPaused = false,
                next = SessionType.SHORT_BREAK,
                vessel = VesselUi(VesselShape.ERLENMEYER, 0.5f, LiquidPalette.liquid(SessionType.WORK, 1, 2), Color.Transparent, LiquidEffect.VAPOR, animate = false),
                shelf = List(9) { i ->
                    ShelfItemUi(shapes[i % shapes.size], LiquidPalette.liquid(SessionType.WORK, 1, i), if (i < 2) 1f else if (i == 2) 0.5f else 0f, i == 2, skipped = i == 1)
                },
                upNext = UpNext(SessionType.SHORT_BREAK, LiquidPalette.liquid(SessionType.SHORT_BREAK, 1, 3), 5),
                dots = List(5) { i ->
                    PlanDot(if (i < 1) DotState.DONE else if (i == 1) DotState.CURRENT else DotState.PENDING, LiquidPalette.liquid(SessionType.WORK, 1, i), cycleEnd = i == 3)
                },
            ),
            account = MainUiState(),
            actions = MainActions(),
        )
    }
}

/** Hoja "Este plan": duraciones y etiqueta del próximo plan, sin tocar Configuración. */
@Composable
private fun PlanEditorSheet(
    idle: TimerUi.Idle,
    tags: TagsUi,
    tagActions: TagActions,
    onEdit: ((SessionConfig) -> SessionConfig) -> Unit,
    onReset: () -> Unit,
    onSaveDefault: () -> Unit,
    templates: List<PlanTemplate> = emptyList(),
    onApplyTemplate: (PlanTemplate) -> Unit = {},
    onSaveTemplate: (String) -> Unit = {},
    onDeleteTemplate: (String) -> Unit = {},
    goal: Int = 0,
    onGoalChange: (Int) -> Unit = {},
    weekGoal: Int = 0,
    onWeekGoalChange: (Int) -> Unit = {},
    onDone: () -> Unit = {},
    onStart: () -> Unit = {},
) {
    val config = idle.config
    // Los botones quedan fijos al pie; lo demás se desplaza
    Column(Modifier.navigationBarsPadding()) {
    Column(
        Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 16.dp)
    ) {
        Text(stringResource(R.string.main_plan_editor_title), style = MaterialTheme.typography.titleLarge)
        Text(
            pluralStringResource(R.plurals.main_plan_summary, idle.pomodoros, idle.pomodoros, formatDuration(idle.workMinutes)) +
                " · " + stringResource(R.string.main_with_breaks, formatDuration(idle.totalMinutes)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        TemplateRow(templates, config, onApplyTemplate, onSaveTemplate, onDeleteTemplate)
        Spacer(Modifier.height(8.dp))
        StepperRow(stringResource(R.string.set_total_hours), config.totalHours, SessionConfig.TOTAL_HOURS, "h") { v -> onEdit { it.copy(totalHours = v) } }
        StepperRow(stringResource(R.string.set_pomodoro), config.workMinutes, SessionConfig.WORK_MINUTES, "min", step = 5) { v -> onEdit { it.copy(workMinutes = v) } }
        StepperRow(stringResource(R.string.set_short_break), config.shortBreakMinutes, SessionConfig.SHORT_BREAK_MINUTES, "min") { v -> onEdit { it.copy(shortBreakMinutes = v) } }
        StepperRow(stringResource(R.string.set_long_break), config.longBreakMinutes, SessionConfig.LONG_BREAK_MINUTES, "min", step = 5) { v -> onEdit { it.copy(longBreakMinutes = v) } }
        StepperRow(stringResource(R.string.set_pomodoros_until_long), config.pomodorosUntilLong, SessionConfig.POMODOROS_UNTIL_LONG, "") { v -> onEdit { it.copy(pomodorosUntilLong = v) } }
        // Si las horas no salen en pomodoros enteros, se dice cuánto dura el último
        val remainder = (config.totalHours * 60) % config.workMinutes
        if (config.rounding == PlanRounding.TRIM_LAST && remainder > 0) {
            Text(
                stringResource(R.string.plan_trim_note, remainder, config.totalHours),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        // "Solo para el próximo plan" va junto a lo que afecta (duraciones), no junto a las metas
        Text(
            stringResource(R.string.main_plan_editor_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (idle.customized) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                TextButton(onClick = onReset) { Text(stringResource(R.string.main_plan_reset)) }
                FilledTonalButton(onClick = onSaveDefault) { Text(stringResource(R.string.main_plan_save_default)) }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.tag_question), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        TagChips(tags, tags.selected, tagActions)
        // Los gestos ocultos, dichos
        Text(
            stringResource(R.string.plan_long_press_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        // Las metas no son de este plan: se guardan para siempre
        Text(stringResource(R.string.goals_section), style = MaterialTheme.typography.titleSmall)
        StepperRow(stringResource(R.string.goal_label), goal, DailyGoal.GOAL_RANGE, "") { onGoalChange(it) }
        StepperRow(stringResource(R.string.goal_week_label), weekGoal, DailyGoal.WEEKLY_RANGE, "", step = 5) { onWeekGoalChange(it) }
        Text(
            stringResource(R.string.goal_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
    ) {
        TextButton(onClick = onDone) { Text(stringResource(R.string.plan_done)) }
        Button(onClick = onStart) { Text(stringResource(R.string.plan_start_this)) }
    }
    }
}

/** Plantillas sugeridas hasta que el usuario guarde o borre alguna. */
@Composable
private fun suggestedTemplates(): List<PlanTemplate> = PlanTemplate.suggested(
    stringResource(R.string.template_quick),
    stringResource(R.string.template_study),
    stringResource(R.string.template_deep),
)

/**
 * Plantillas: tocar una la usa para este plan; mantenerla presionada la borra; "+ Guardar"
 * guarda el plan como está ahora (con su etiqueta).
 */
/** Las plantillas tienen dos líneas: con esquinas de píldora el texto rozaba la curva. */
private val TemplateChipShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TemplateRow(
    templates: List<PlanTemplate>,
    current: SessionConfig,
    onApply: (PlanTemplate) -> Unit,
    onSave: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    var saving by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    Text(stringResource(R.string.template_title), style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(6.dp))
    Row(Modifier.edgeToEdgeScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        templates.forEach { template ->
            val selected = template.config == current
            Surface(
                shape = TemplateChipShape,
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .border(1.dp, if (selected) Color.Transparent else MaterialTheme.colorScheme.outline, TemplateChipShape)
                    .clip(TemplateChipShape)
                    .combinedClickable(
                        onClick = { onApply(template) },
                        onLongClick = { deleting = template.name },
                        onLongClickLabel = stringResource(R.string.template_delete_a11y),
                    ),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text(template.name, style = MaterialTheme.typography.labelLarge)
                    Text(
                        stringResource(R.string.template_summary, template.config.totalHours, template.config.workMinutes, template.config.shortBreakMinutes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (templates.size < PlanTemplate.MAX_TEMPLATES) {
            Surface(
                shape = TemplateChipShape,
                color = Color.Transparent,
                modifier = Modifier
                    .border(1.dp, MaterialTheme.colorScheme.outline, TemplateChipShape)
                    .clip(TemplateChipShape)
                    .clickable { saving = true },
            ) {
                Text(
                    stringResource(R.string.template_save),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                )
            }
        }
    }
    if (saving) {
        var name by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { saving = false },
            title = { Text(stringResource(R.string.template_save_title)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(PlanTemplate.MAX_NAME) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.field_template_name)) },
                    placeholder = { Text(stringResource(R.string.template_name_hint)) },
                )
            },
            confirmButton = {
                TextButton(onClick = { onSave(name); saving = false }, enabled = name.isNotBlank()) { Text(stringResource(R.string.tag_save)) }
            },
            dismissButton = { TextButton(onClick = { saving = false }) { Text(stringResource(R.string.tag_cancel)) } },
        )
    }
    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.template_delete_title, target)) },
            confirmButton = {
                TextButton(onClick = { onDelete(target); deleting = null }) {
                    Text(stringResource(R.string.template_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.tag_cancel)) } },
        )
    }
}

/** Anillo de la meta diaria: cuántos pomodoros van de los que se propuso hoy. */
@Composable
private fun GoalRing(goal: GoalUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // Sin meta diaria, el anillo es el de la semana
    val daily = goal.goal > 0
    val fraction = if (daily) goal.fraction else goal.weekFraction
    // Cumplida = anillo completo; la pista con contraste suficiente para verse (3:1)
    val color = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outline
    // Debajo dice si es la meta de hoy o de la semana (sin eso, "4/6" no dice de qué)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(52.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f))
            .clip(CircleShape)
            .clickable(onClickLabel = stringResource(R.string.goal_title), onClick = onClick),
    ) {
        // Expressive: el avance es una onda, como el líquido
        val progress by animateFloatAsState(fraction.coerceIn(0f, 1f), MaterialTheme.motionScheme.slowSpatialSpec(), label = "goal")
        CircularWavyProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxSize().padding(2.dp),
            color = color,
            trackColor = track,
            amplitude = wavyAmplitude(),
            wavelength = 12.dp,
        )
        val spoken = if (daily) {
            pluralStringResource(R.plurals.goal_today, goal.goal, goal.today, goal.goal)
        } else {
            pluralStringResource(R.plurals.goal_week, goal.weekGoal, goal.week, goal.weekGoal)
        }
        Text(
            if (daily) "${goal.today}/${goal.goal}" else "${goal.week}/${goal.weekGoal}",
            modifier = Modifier.semantics { contentDescription = spoken },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
    Text(
        stringResource(if (daily) R.string.goal_ring_today else R.string.goal_ring_week),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.clearAndSetSemantics {},
    )
    }
}

/** Meta del día: cómo vas, la racha y para cambiarla. */
@Composable
private fun GoalDialog(goal: GoalUi, onGoalChange: (Int) -> Unit, onWeeklyChange: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goal_title)) },
        text = {
            Column {
                if (goal.goal > 0) {
                    Text(pluralStringResource(R.plurals.goal_today, goal.goal, goal.today, goal.goal), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        pluralStringResource(R.plurals.goal_streak, goal.streak, goal.streak),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                }
                StepperRow(stringResource(R.string.goal_short), goal.goal, DailyGoal.GOAL_RANGE, "") { onGoalChange(it) }
                Spacer(Modifier.height(12.dp))
                if (goal.weekGoal > 0) {
                    Text(pluralStringResource(R.plurals.goal_week, goal.weekGoal, goal.week, goal.weekGoal), style = MaterialTheme.typography.bodyLarge)
                }
                StepperRow(stringResource(R.string.goal_week_short), goal.weekGoal, DailyGoal.WEEKLY_RANGE, "", step = 5) { onWeeklyChange(it) }
                Text(stringResource(R.string.goal_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.prog_close)) } },
    )
}

private val GoalConfetti = listOf(Color(0xFF39FF14), Color(0xFFFFD54F), Color(0xFF29B6F6), Color(0xFFF06292))

private const val GOAL_BANNER_MILLIS = 4_500L

/** "¿Qué lograste?" al completar un pomodoro: una línea opcional para el diario. */
@Composable
private fun NoteCard(onSave: (String) -> Unit, onSkip: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, shadowElevation = 8.dp) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.note_question), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(NoteViewModel.MAX_NOTE) },
                label = { Text(stringResource(R.string.field_note)) },
                placeholder = { Text(stringResource(R.string.note_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { text = ""; onSkip() }) { Text(stringResource(R.string.note_skip)) }
                TextButton(onClick = { onSave(text); text = "" }, enabled = text.isNotBlank()) { Text(stringResource(R.string.tag_save)) }
            }
        }
    }
}

/** Recipiente en reposo: verde neón, o el color principal del sistema si se usa Material You (Pro). */
@Composable
internal fun restingVessel(): VesselUi =
    // En reposo el líquido toma el verde del tema (tonal o del sistema), no el neón fijo
    VesselUi.Resting.copy(liquid = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))

/** Aviso de la sala en curso: código y cuántos hay; lleva a la sala. */
@Composable
private fun RoomChip(room: RoomBadge, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(pluralStringResource(R.plurals.room_chip, room.members, room.code, room.members)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_person), contentDescription = null, modifier = Modifier.size(18.dp)) },
        modifier = Modifier.padding(bottom = 4.dp),
    )
}
