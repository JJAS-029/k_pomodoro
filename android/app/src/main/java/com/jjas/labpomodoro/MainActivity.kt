package com.jjas.labpomodoro

import androidx.compose.runtime.remember
import dagger.Lazy
import com.jjas.labpomodoro.core.runWhenIdle
import com.jjas.labpomodoro.ui.components.systemAnimationsOff
import com.jjas.labpomodoro.ui.components.LocalReduceMotion
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import com.jjas.labpomodoro.data.room.StudyRoomRepository
import com.jjas.labpomodoro.ui.navigation.PROGRESS_STATS
import com.jjas.labpomodoro.ui.navigation.Routes
import com.jjas.labpomodoro.service.ShortcutPublisher
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.MutableStateFlow
import android.content.Intent
import com.jjas.labpomodoro.ui.components.LocalLabTheme
import com.jjas.labpomodoro.ui.components.LabThemeUi
import androidx.compose.runtime.CompositionLocalProvider
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.rememberNavController
import com.jjas.labpomodoro.ads.AdsManager
import com.jjas.labpomodoro.data.billing.BillingRepository
import com.jjas.labpomodoro.data.repository.InventoryRepository
import com.jjas.labpomodoro.data.repository.LabRepository
import com.jjas.labpomodoro.data.repository.SettingsRepository
import com.jjas.labpomodoro.domain.model.Mastery
import com.jjas.labpomodoro.domain.model.MasteryRules
import com.jjas.labpomodoro.domain.model.PeriodicTable
import com.jjas.labpomodoro.service.TimerService
import com.jjas.labpomodoro.timer.TimerEngine
import com.jjas.labpomodoro.timer.TimerState
import com.jjas.labpomodoro.ui.main.MasteryTableDialog
import com.jjas.labpomodoro.ui.main.TableCompleteDialog
import com.jjas.labpomodoro.ui.navigation.LabNavHost
import com.jjas.labpomodoro.ui.pip.PipScreen
import com.jjas.labpomodoro.ui.promo.PodcastPromoDialog
import com.jjas.labpomodoro.ui.theme.LabPomodoroTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var engine: TimerEngine

    @Inject lateinit var studyRooms: Lazy<StudyRoomRepository>

    @Inject lateinit var settingsRepository: SettingsRepository

    @Inject lateinit var ads: AdsManager

    @Inject lateinit var billing: Lazy<BillingRepository>

    @Inject lateinit var inventory: InventoryRepository

    @Inject lateinit var lab: LabRepository

    private var isInPip by mutableStateOf(false)

    /** Pantalla a la que lleva un acceso directo; la navegación la toma al componerse. */
    private val pendingRoute = MutableStateFlow<String?>(null)

    private val supportsPip by lazy {
        packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcut(intent)
    }

    /**
     * Accesos directos del ícono: iniciar el plan (el de siempre o una plantilla, con su etiqueta)
     * o abrir Tu progreso. Si ya hay un plan en curso, solo se abre la app.
     */
    private fun handleShortcut(intent: Intent?) {
        when (intent?.action) {
            ShortcutPublisher.ACTION_START -> lifecycleScope.launch {
                if (engine.state.value is TimerState.Active) return@launch
                val prefs = settingsRepository.settings.first()
                val index = intent.getIntExtra(ShortcutPublisher.EXTRA_TEMPLATE, -1)
                val template = (prefs.planTemplates ?: ShortcutPublisher.suggested(this@MainActivity)).getOrNull(index)
                template?.tagId?.let { settingsRepository.setSelectedTag(it) }
                engine.start(template?.config ?: prefs.session)
            }
            ShortcutPublisher.ACTION_PROGRESS -> pendingRoute.value = Routes.progress(PROGRESS_STATS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        isInPip = isInPictureInPictureMode
        if (savedInstanceState == null) handleShortcut(intent)
        addOnPictureInPictureModeChangedListener { isInPip = it.isInPictureInPictureMode }

        if (supportsPip) {
            // Los botones y la entrada automática a PiP dependen de si hay un plan en curso
            lifecycleScope.launch {
                engine.state.collect { setPictureInPictureParams(pipParams(it)) }
            }
        }

        // Versión gratis: consentimiento de privacidad y anuncios. En Pro no se carga nada de esto
        lifecycleScope.launch {
            // Después de dibujar la primera pantalla: el consentimiento y AdMob no la necesitan
            if (settingsRepository.settings.first().isPro) return@launch
            // En una instalación nueva, Pro llega de Google Play un momento después: se espera a
            // que responda (con tope) para no mostrarle el formulario ni cargar AdMob a quien pagó
            withTimeoutOrNull(PRO_CHECK_TIMEOUT_MILLIS) { billing.get().purchasesChecked.first { it } }
            if (!settingsRepository.settings.first().isPro) runWhenIdle { ads.gatherConsent(this@MainActivity) }
        }
        // Anuncio de pantalla completa al terminar el plan, nunca durante una sesión
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                engine.state
                    .filterIsInstance<TimerState.Finished>()
                    // Una sola vez por plan: al cerrar el anuncio la app vuelve aquí con el mismo resumen
                    .filter { it !== ads.endAdShownFor }
                    .collect { finished ->
                        // Primero se ve el resumen del experimento
                        delay(END_AD_DELAY_MILLIS)
                        if (!settingsRepository.settings.first().isPro && !isInPip) {
                            ads.endAdShownFor = finished
                            ads.showEndOfPlan(this@MainActivity)
                        }
                    }
            }
        }

        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            val pureBlack = settings?.pureBlack ?: false
            val labTheme = remember(settings?.activeGlassTint, settings?.activeFlame, settings?.activeBackground, settings?.dynamicColorActive, settings?.activeBurner) {
                settings?.let { LabThemeUi.of(it.activeGlassTint, it.activeFlame, it.activeBackground, it.dynamicColorActive, it.activeBurner) } ?: LabThemeUi()
            }
            val reduceMotion = settings?.reduceMotion == true || systemAnimationsOff()
            CompositionLocalProvider(LocalLabTheme provides labTheme, LocalReduceMotion provides reduceMotion) {
            LabPomodoroTheme(dynamicColor = settings?.dynamicColorActive == true, pureBlack = pureBlack) {
                // Fuera del if para conservar la pantalla en la que estaba al volver de PiP
                val navController = rememberNavController()
                val route by pendingRoute.collectAsStateWithLifecycle()
                LaunchedEffect(route) {
                    route?.let {
                        navController.navigate(it) { launchSingleTop = true }
                        pendingRoute.value = null
                    }
                }
                // La ventana flotante es siempre oscura: se lee mejor encima de cualquier app
                if (isInPip) LabPomodoroTheme(darkTheme = true, dynamicColor = settings?.dynamicColorActive == true, pureBlack = pureBlack) { PipScreen() } else LabNavHost(navController)
                // Los avisos y celebraciones esperan a la app completa: no caben en la ventana flotante
                if (!isInPip) {
                    // Anuncio propio de fin de plan (podcast)
                    val promo by ads.housePromo.collectAsStateWithLifecycle()
                    promo?.let { PodcastPromoDialog(it, onDismiss = ads::dismissHousePromo) }
                    // Una sola vez en la vida: al descubrir los 118 elementos
                    val discovered by inventory.discoveredCount.collectAsStateWithLifecycle(initialValue = 0)
                    if (discovered >= PeriodicTable.SIZE && settings?.tableCelebrated == false) {
                        TableCompleteDialog(onDismiss = { lifecycleScope.launch { settingsRepository.setTableCelebrated() } })
                    } else {
                        // Tabla de bronce, plata y oro: una vez cada una
                        val counts by lab.obtainedCounts.collectAsStateWithLifecycle(initialValue = emptyMap())
                        val tableLevel = MasteryRules.tableLevel(counts)
                        val celebrated = settings?.masteryCelebrated
                        if (celebrated != null && tableLevel >= Mastery.BRONZE && tableLevel.ordinal > celebrated) {
                            MasteryTableDialog(tableLevel, onDismiss = {
                                lifecycleScope.launch { settingsRepository.setMasteryCelebrated(tableLevel.ordinal) }
                            })
                        }
                    }
                }
            }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            engine.ensureRestored()
            if (engine.state.value is TimerState.Active) {
                // Si el plan empezó o se recuperó desde segundo plano, Android pudo no dejar arrancar
                // el servicio (y su notificación); con la app al frente siempre se puede
                TimerService.start(this@MainActivity)
                // Y si la sesión ya terminó mientras el teléfono dormía, se cierra ahora
                engine.onDeadline()
            }
        }
        // Las salas (Firebase) se crean después del primer cuadro
        runWhenIdle { studyRooms.get().setAway(false) }
    }

    /**
     * En una sala, irse a otra app durante el trabajo se ve como "salió de la app". Apagar la
     * pantalla o girar el teléfono no cuentan.
     */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) studyRooms.get().setAway(getSystemService(PowerManager::class.java).isInteractive)
    }

    override fun onResume() {
        super.onResume()
        // Una suscripción pudo renovarse o cancelarse mientras la app estaba cerrada. Sin repetir
        // cada vez que se vuelve de la ventana flotante o se desbloquea el teléfono
        runWhenIdle { billing.get().refreshIfStale() }
    }

    /** Antes de Android 12 no hay entrada automática: se entra a PiP al salir de la app con Home. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val state = engine.state.value
        if (supportsPip && Build.VERSION.SDK_INT < Build.VERSION_CODES.S && state is TimerState.Active) {
            enterPictureInPictureMode(pipParams(state))
        }
    }

    private fun pipParams(state: TimerState): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder().setAspectRatio(Rational(3, 4))
        val active = state as? TimerState.Active
        val actions = if (active == null) {
            emptyList()
        } else {
            val (action, icon, title) = if (active.isPaused) {
                Triple(TimerService.ACTION_RESUME, R.drawable.ic_play, getString(R.string.main_action_resume))
            } else {
                Triple(TimerService.ACTION_PAUSE, R.drawable.ic_pause, getString(R.string.main_action_pause))
            }
            listOf(
                RemoteAction(
                    Icon.createWithResource(this, icon),
                    title,
                    title,
                    TimerService.actionIntent(this, action),
                )
            )
        }
        builder.setActions(actions)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(active != null)
        }
        return builder.build()
    }

    private companion object {
        const val END_AD_DELAY_MILLIS = 2_500L
        const val PRO_CHECK_TIMEOUT_MILLIS = 4_000L
    }
}
