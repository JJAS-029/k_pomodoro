package com.jjas.labpomodoro.ui.main

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jjas.labpomodoro.data.repository.InventoryRepository
import com.jjas.labpomodoro.data.repository.SettingsRepository
import com.jjas.labpomodoro.domain.model.AppSettings
import com.jjas.labpomodoro.domain.model.AtomStyle
import com.jjas.labpomodoro.domain.model.Element
import com.jjas.labpomodoro.domain.model.MatterClock
import com.jjas.labpomodoro.domain.model.TimerDisplay
import com.jjas.labpomodoro.data.repository.InventoryItem
import com.jjas.labpomodoro.data.repository.NextPrize
import com.jjas.labpomodoro.domain.model.AtomSource
import kotlin.coroutines.cancellation.CancellationException
import com.jjas.labpomodoro.domain.model.FocusSound
import com.jjas.labpomodoro.domain.model.SessionType
import com.jjas.labpomodoro.domain.usecase.SessionPlanGenerator
import com.jjas.labpomodoro.timer.TimeSource
import com.jjas.labpomodoro.timer.TimerEngine
import com.jjas.labpomodoro.timer.TimerState
import com.jjas.labpomodoro.ui.components.DotState
import com.jjas.labpomodoro.ui.components.ElementBehavior
import com.jjas.labpomodoro.ui.components.LiquidEffect
import com.jjas.labpomodoro.ui.components.ElementSignatures
import com.jjas.labpomodoro.ui.components.LiquidPalette
import com.jjas.labpomodoro.ui.components.LiquidTones
import com.jjas.labpomodoro.ui.components.PlanDot
import com.jjas.labpomodoro.ui.components.ShelfItemUi
import com.jjas.labpomodoro.ui.components.UpNext
import com.jjas.labpomodoro.ui.components.VesselReagents
import com.jjas.labpomodoro.ui.components.VesselShape
import com.jjas.labpomodoro.ui.components.look
import com.jjas.labpomodoro.ui.theme.NeonGreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import com.jjas.labpomodoro.domain.model.Season
import java.time.LocalDate
import com.jjas.labpomodoro.domain.usecase.Countdown
import com.jjas.labpomodoro.domain.model.PlanTemplate
import com.jjas.labpomodoro.domain.model.SessionConfig
import kotlinx.coroutines.flow.MutableStateFlow
import com.jjas.labpomodoro.data.repository.SessionRepository
import com.jjas.labpomodoro.data.repository.LabRepository
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface TimerUi {
    /** Vista previa del plan que se generaría con la configuración actual. */
    data class Idle(
        val firstSessionMillis: Long,
        val pomodoros: Int,
        val workMinutes: Int,
        val totalMinutes: Int,
        /** Con lo que arrancará el próximo plan. */
        val config: SessionConfig = SessionConfig(),
        /** true si se ajustó solo para este plan (distinto de lo de Configuración). */
        val customized: Boolean = false,
        /** Cuenta regresiva: nombre y días que faltan (null si no hay o ya pasó). */
        val countdown: Pair<String, Long>? = null,
    ) : TimerUi

    data class Active(
        val type: SessionType,
        val remainingMillis: Long,
        val progress: Float,
        val sessionNumber: Int,
        val totalSessions: Int,
        val isPaused: Boolean,
        val next: SessionType?,
        val vessel: VesselUi,
        val shelf: List<ShelfItemUi>,
        val upNext: UpNext?,
        val dots: List<PlanDot>,
        /** Pomodoros completados en este plan; cuando sube, hay confeti. */
        val completedWork: Int = 0,
        /** Para ajustar el plan: pomodoros que faltan después de la sesión actual. */
        val pomodorosLeft: Int = 0,
        /** Lo que falta de todo el plan (esta sesión y las siguientes). */
        val planRemainingMillis: Long = 0,
        /** Se le pueden sumar 5 min a esta sesión (no pasa del tope). */
        val canExtend: Boolean = true,
    ) : TimerUi

    data class Finished(val workSessions: Int, val workMinutes: Long) : TimerUi
}

/** Lo que dibuja el recipiente: en trabajo el líquido se evapora, en descanso se llena (como el prototipo). */
data class VesselUi(
    val shape: VesselShape,
    val fill: Float,
    val liquid: Color,
    val bubbles: Color,
    val effect: LiquidEffect,
    val animate: Boolean,
    /** Elemento de tu colección que tiñe el líquido y define su comportamiento (solo en trabajo). */
    val element: Element? = null,
    /** Elementos que gana este pomodoro al completarse: en el último tramo el líquido muta hacia ellos. */
    val morphTo: List<Element> = emptyList(),
    /** Cuánto ha mutado (0..1). */
    val morph: Float = 0f,
    /**
     * Fenolftaleína (0..1): en el último tramo de un pomodoro sin premio el líquido vira a rosa,
     * como una titulación que llega a su punto final.
     */
    val indicator: Float = 0f,
    /** Último minuto de trabajo: hierve. */
    val boiling: Boolean = false,
) {
    val behavior: ElementBehavior? get() = element?.look()?.behavior

    /** Tonos de firma si el elemento tiene una (oro, mercurio…); si no, se calculan del color. */
    val tones: LiquidTones? get() = element?.let { ElementSignatures.tones(it.atomicNumber) }

    companion object {
        /** Vaso con líquido y quieto, antes de empezar o al terminar. */
        val Resting = VesselUi(VesselShape.BEAKER, 0.8f, NeonGreen.copy(alpha = 0.8f), Color.Transparent, LiquidEffect.NONE, animate = false)
    }
}

/**
 * El reloj de materia: el átomo que reemplaza al matraz. [hidden] = es el próximo premio y su
 * símbolo no se ve hasta ganarlo. [reveal]: el premio secreto que se acaba de entregar, para
 * celebrarlo (hasta que la pantalla avise que ya lo mostró). [ring] es el avance de la sesión
 * (null antes de empezar).
 */
data class AtomUi(
    val element: Element,
    val style: AtomStyle,
    val hidden: Boolean,
    val formed: Float,
    val ring: Float?,
    val excited: Boolean,
    val animate: Boolean,
    val reveal: Element? = null,
)

data class TimerScreenState(
    val timer: TimerUi? = null,
    /** null = matraz (o el átomo aún cargando, ver [atomMode]). */
    val atom: AtomUi? = null,
    /** El reloj de materia está activo: mientras carga el átomo no se muestra el matraz. */
    val atomMode: Boolean = false,
    val keepScreenOn: Boolean = false,
    val isPro: Boolean = false,
    /** Con Material You activo el reloj toma el color del sistema. */
    val dynamicColor: Boolean = false,
    /** null mientras carga; false = hay que mostrar la guía la primera vez. */
    val guideSeen: Boolean? = null,
    /** null mientras carga; false = aún no se pide permitir las alarmas exactas. */
    val exactAlarmAsked: Boolean? = null,
    /** Pro con el sonido de lluvia elegido: en modo ambiente se ve llover detrás del recipiente. */
    val rainAmbience: Boolean = false,
    /** Si no es null, tras este tiempo sin tocar la pantalla se entra al modo ambiente. */
    val ambientDelayMillis: Long? = null,
    /** Plantillas guardadas; null = aún no se tocan (se muestran las sugeridas). */
    val templates: List<PlanTemplate>? = null,
    /** Temporada activa (Día de Muertos, invierno), si los temas de temporada están encendidos. */
    val season: Season? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TimerViewModel @Inject constructor(
    private val engine: TimerEngine,
    private val settingsRepository: SettingsRepository,
    private val time: TimeSource,
    inventory: InventoryRepository,
    private val lab: LabRepository,
    private val sessions: SessionRepository,
) : ViewModel() {

    private val inventoryItems = inventory.items

    /** Ajuste del próximo plan hecho desde la pantalla de inicio; null = lo de Configuración. */
    private val planOverride = MutableStateFlow<SessionConfig?>(null)

    /**
     * Premios del pomodoro en curso, reservados al empezarlo (clave = plan, sesión y duración, por si
     * se alarga). Así el líquido muta hacia el elemento que de verdad se va a ganar.
     */
    private val totalWork = sessions.totalWorkSeconds.distinctUntilChanged()

    // Se recalcula también cuando cambia el enfoque guardado: al pasar de una sesión a otra, la
    // sesión anterior puede guardarse un instante después y la cuenta saldría corrida. Recalcular
    // no cambia los premios: las reservas ya hechas se respetan. También tras restaurar un
    // respaldo, que borra las reservas
    private val prizes: StateFlow<Pair<String, List<Element>>?> = combine(
        engine.state
            .map { state ->
                (state as? TimerState.Active)?.takeIf { it.current.type == SessionType.WORK }?.let {
                    "${it.planSeed}_${it.index}_${it.current.durationSeconds}" to it.current.durationSeconds.toLong()
                }
            }
            .distinctUntilChanged(),
        totalWork,
        lab.inventoryVersion,
    ) { key, total, version -> key?.let { PrizeKey(it.first, it.second, total, version) } }
        .distinctUntilChanged()
        .mapLatest { key ->
            // Si no se pudo, sin dato (no "sin premio", que pondría el líquido rosa)
            key?.let { k -> retrying { lab.reservePrizes(k.total, k.seconds) }?.let { k.id to it } }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Con el reloj de materia activo; y si muestra el próximo premio en secreto. */
    private val atomDisplay = settingsRepository.settings
        .map { s -> (s.activeTimerDisplay == TimerDisplay.ATOM).let { on -> on to (on && s.atomSource == AtomSource.NEXT) } }
        .distinctUntilChanged()

    /**
     * El próximo premio básico, reservado, con el enfoque guardado con que se calculó (van juntos
     * para que el átomo y su avance no se desfasen). Se recalcula al entregar premios y al restaurar
     * un respaldo. Solo con el reloj de materia activo. Si se ve en secreto, el repositorio lo
     * recuerda para celebrarlo cuando lo entregue.
     */
    // El enfoque se vuelve a leer de la base de datos: tras restaurar un respaldo, la versión cambia
    // antes de que llegue el total nuevo. Todo pasa por el mismo mapLatest, así olvidar el secreto y
    // marcarlo van en orden. Solo mientras se ve la pantalla (sin margen extra: ya lo da [state]):
    // no se marca un secreto que nadie vio
    private val nextPrize: StateFlow<NextAtom?> = combine(atomDisplay, totalWork, lab.basicGranted, lab.inventoryVersion) { (on, secret), total, granted, version ->
        if (on) NextAtom(total, granted, version, secret, null) else null
    }
        .distinctUntilChanged()
        .mapLatest { key ->
            if (key == null) {
                retrying { lab.forgetSecret() }
                null
            } else {
                retrying {
                    // (leído bajo el candado del repositorio: no se cruza con restaurar un respaldo)
                    var total = key.total
                    val prize = lab.reserveNextPrize(key.secret) { sessions.currentTotalWorkSeconds().also { total = it } }
                    key.copy(total = total, prize = prize)
                } ?: key
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), null)

    /** La revelación que se está mostrando: dura lo mismo aunque se gire la pantalla o falle algo. */
    private val showing = MutableStateFlow<Element?>(null)

    private val rewards = combine(prizes, nextPrize, lab.pendingReveal, showing) { p, n, r, s -> Rewards(p, n, s ?: r) }

    // Solo hace falta "tic" en pantalla mientras corre; el motor no depende de esto
    private val ticking = engine.state.flatMapLatest { state ->
        if (state is TimerState.Active && !state.isPaused) {
            // Una vez por segundo, justo después de que cambia el segundo (como la notificación):
            // antes eran 5 por segundo y cada una recomponía la pantalla principal
            flow {
                while (true) {
                    emit(state)
                    delay(state.millisToNextSecond(time.elapsedRealtime()))
                }
            }
        } else {
            flowOf(state)
        }
    }

    val state: StateFlow<TimerScreenState> = combine(ticking, settingsRepository.settings, inventoryItems, rewards, planOverride) { timer, settings, items, (prizes, next, revealed), override ->
        val ui = when (timer) {
            TimerState.Idle -> {
                val config = override ?: settings.session
                val plan = SessionPlanGenerator.generate(config)
                TimerUi.Idle(
                    config = config,
                    customized = override != null && override != settings.session,
                    countdown = settings.countdownDay?.let { day ->
                        val left = Countdown.daysLeft(LocalDate.ofEpochDay(day), LocalDate.now())
                        if (left >= 0) settings.countdownName to left else null
                    },
                    firstSessionMillis = plan.first().durationSeconds * 1000L,
                    pomodoros = plan.count { it.type == SessionType.WORK },
                    workMinutes = plan.filter { it.type == SessionType.WORK }.sumOf { it.durationSeconds } / 60,
                    totalMinutes = plan.sumOf { it.durationSeconds } / 60,
                )
            }
            is TimerState.Active -> {
                val remaining = timer.remainingMillis(time.elapsedRealtime())
                val total = timer.current.durationSeconds * 1000f
                val progress = (1f - remaining / total).coerceIn(0f, 1f)
                val type = timer.current.type
                // Premios de esta sesión; null mientras se calculan
                val sessionPrizes = prizes?.takeIf { it.first == "${timer.planSeed}_${timer.index}_${timer.current.durationSeconds}" }?.second
                // La semilla del plan es su hora de inicio: se usan los elementos que ya se tenían
                val pool = VesselReagents.pool(items, timer.planSeed)
                fun reagent(i: Int): Element? =
                    VesselReagents.reagent(timer.plan, i, timer.planSeed, pool, settings.vesselElement)
                fun liquid(i: Int): Color =
                    reagent(i)?.look()?.color ?: LiquidPalette.liquid(timer.plan[i].type, timer.planSeed, i, settings.paletteOn(LocalDate.now()))
                TimerUi.Active(
                    type = timer.current.type,
                    remainingMillis = remaining,
                    progress = progress,
                    sessionNumber = timer.index + 1,
                    totalSessions = timer.plan.size,
                    isPaused = timer.isPaused,
                    next = timer.next?.type,
                    vessel = VesselUi(
                        shape = LiquidPalette.vessel(timer.planSeed, timer.index, settings.ownedGlassware),
                        fill = if (type == SessionType.WORK) 1f - progress else progress,
                        liquid = liquid(timer.index),
                        bubbles = LiquidPalette.bubble(type, timer.planSeed, timer.index, settings.paletteOn(LocalDate.now())),
                        effect = if (type == SessionType.WORK) LiquidEffect.VAPOR else LiquidEffect.BUBBLES,
                        animate = !timer.isPaused,
                        element = reagent(timer.index),
                        morphTo = sessionPrizes.orEmpty(),
                        // En el último tramo del pomodoro (solo trabajo)
                        morph = if (type == SessionType.WORK) ((progress - MORPH_START) / (1f - MORPH_START)).coerceIn(0f, 1f) else 0f,
                        // Sin premio (ya se sabe que no hay): vira a rosa al final
                        boiling = type == SessionType.WORK && !timer.isPaused && remaining in 1..BOIL_MILLIS,
                        indicator = if (type == SessionType.WORK && sessionPrizes?.isEmpty() == true) {
                            ((progress - INDICATOR_START) / (1f - INDICATOR_START)).coerceIn(0f, 1f)
                        } else {
                            0f
                        },
                    ),
                    upNext = timer.next?.let {
                        UpNext(it.type, liquid(timer.index + 1), it.durationSeconds / 60)
                    },
                    dots = timer.plan.withIndex()
                        .filter { it.value.type == SessionType.WORK }
                        .map { (i, _) ->
                            PlanDot(
                                state = when {
                                    i in timer.skippedIndices -> DotState.SKIPPED
                                    i < timer.index -> DotState.DONE
                                    i == timer.index -> DotState.CURRENT
                                    else -> DotState.PENDING
                                },
                                color = liquid(i),
                                cycleEnd = timer.plan.getOrNull(i + 1)?.type == SessionType.LONG_BREAK,
                            )
                        },
                    completedWork = timer.completedWorkSessions,
                    pomodorosLeft = timer.plan.drop(timer.index + 1).count { it.type == SessionType.WORK },
                    planRemainingMillis = remaining + timer.plan.drop(timer.index + 1).sumOf { it.durationSeconds } * 1000L,
                    canExtend = timer.current.durationSeconds + 5 * 60 <= TimerEngine.MAX_SESSION_SECONDS,
                    shelf = timer.plan.mapIndexed { i, session ->
                        ShelfItemUi(
                            shape = LiquidPalette.vessel(timer.planSeed, i, settings.ownedGlassware),
                            color = liquid(i),
                            fill = when {
                                i < timer.index -> 1f
                                i == timer.index -> progress
                                else -> 0f
                            },
                            isCurrent = i == timer.index,
                            skipped = i in timer.skippedIndices,
                            tones = reagent(i)?.let { ElementSignatures.tones(it.atomicNumber) },
                        )
                    },
                )
            }
            is TimerState.Finished -> TimerUi.Finished(timer.completedWorkSessions, timer.completedWorkSeconds / 60)
        }
        val running = ui is TimerUi.Active && !ui.isPaused
        val atomOn = settings.activeTimerDisplay == TimerDisplay.ATOM
        val atom = if (atomOn) atom(timer, settings, items, next, revealed) else null
        TimerScreenState(
            timer = ui,
            atom = atom,
            // Mientras carga, un hueco; si no se pudo saber qué átomo mostrar, el matraz
            atomMode = atomOn && (atom != null || next == null),
            // El modo ambiente necesita la pantalla encendida para poder mostrar el reloj
            keepScreenOn = running && (settings.keepScreenOn || settings.ambientActive),
            isPro = settings.isPro,
            dynamicColor = settings.dynamicColorActive,
            guideSeen = settings.guideSeen,
            exactAlarmAsked = settings.exactAlarmAsked,
            rainAmbience = settings.isPro && settings.focusSound == FocusSound.RAIN,
            ambientDelayMillis = if (running && settings.ambientActive) settings.ambientDelayMinutes * 60_000L else null,
            templates = settings.planTemplates,
            season = settings.seasonOn(LocalDate.now()),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimerScreenState())

    /** El átomo del reloj de materia en este momento; null si aún no se sabe qué elemento mostrar. */
    private fun atom(timer: TimerState, settings: AppSettings, items: List<InventoryItem>, next: NextAtom?, revealed: Element?): AtomUi? {
        next ?: return null
        val active = timer as? TimerState.Active
        val working = active?.current?.type == SessionType.WORK
        val progress = active?.let { (1f - it.remainingMillis(time.elapsedRealtime()) / (it.current.durationSeconds * 1000f)).coerceIn(0f, 1f) }
        // Al azar: de los que se tenían al empezar el plan y uno por pomodoro (el descanso sigue con
        // el del pomodoro anterior); fuera de un plan, uno por día. Fijo: cualquiera que tengas
        val pool = VesselReagents.pool(items, if (settings.atomSource == AtomSource.RANDOM) active?.planSeed ?: Long.MAX_VALUE else Long.MAX_VALUE)
        val seed = active?.let { a -> a.planSeed * 31 + a.plan.take(a.index + 1).count { it.type == SessionType.WORK } } ?: LocalDate.now().toEpochDay()
        val chosen = MatterClock.chosen(settings.atomSource, settings.atomElement, pool, seed)
        // Solo se celebra el secreto ("el que vas a ganar"); si falló reservar el siguiente, se
        // celebra igual
        val reveal = revealed.takeIf { settings.atomSource == AtomSource.NEXT }
        val element = chosen ?: next.prize?.element ?: reveal ?: return null
        val currentWork = if (working && progress != null) (progress * active.current.durationSeconds).toLong() else 0L
        return AtomUi(
            element = element,
            style = settings.activeAtomStyle,
            hidden = chosen == null,
            formed = MatterClock.formed(next.total, currentWork),
            ring = progress,
            excited = working && !active.isPaused,
            animate = active?.isPaused != true,
            reveal = reveal,
        )
    }

    /** La pantalla empezó a celebrar el premio revelado: se cuenta aquí lo que dura. */
    fun revealShown() {
        if (showing.value != null) return
        val element = lab.pendingReveal.value ?: return
        showing.value = element
        viewModelScope.launch {
            retrying { lab.revealShown() }
            delay(ATOM_REVEAL_MILLIS)
            showing.value = null
        }
    }

    /** Intenta unas veces más si falla la base de datos; null si no se pudo. La cancelación sigue su curso. */
    private suspend fun <T> retrying(block: suspend () -> T): T? {
        repeat(RETRIES) { attempt ->
            try {
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (attempt < RETRIES - 1) delay(RETRY_DELAY_MILLIS * (attempt + 1))
            }
        }
        return null
    }

    fun markExactAlarmAsked() {
        viewModelScope.launch { settingsRepository.setExactAlarmAsked() }
    }

    fun start() {
        viewModelScope.launch {
            engine.start(planOverride.value ?: settingsRepository.settings.first().session)
            // El ajuste era solo para este plan
            planOverride.value = null
        }
    }

    /** Ajusta solo el próximo plan, sin tocar Configuración. */
    fun editPlan(transform: (SessionConfig) -> SessionConfig) {
        viewModelScope.launch {
            val base = planOverride.value ?: settingsRepository.settings.first().session
            planOverride.value = transform(base).normalized()
        }
    }

    /** Usa una plantilla para el próximo plan. */
    fun applyTemplate(template: PlanTemplate) {
        planOverride.value = template.config.normalized()
    }

    /** Guarda el plan como está ahora (con su etiqueta) en la lista de plantillas. */
    fun saveTemplate(name: String, tagId: Long?, current: List<PlanTemplate>) {
        val trimmed = name.trim().take(PlanTemplate.MAX_NAME).ifEmpty { return }
        viewModelScope.launch {
            val config = planOverride.value ?: settingsRepository.settings.first().session
            val list = current.filterNot { it.name == trimmed } + PlanTemplate(trimmed, config, tagId)
            settingsRepository.setPlanTemplates(list.takeLast(PlanTemplate.MAX_TEMPLATES))
        }
    }

    fun deleteTemplate(name: String, current: List<PlanTemplate>) {
        viewModelScope.launch { settingsRepository.setPlanTemplates(current.filterNot { it.name == name }) }
    }

    /** Vuelve a lo de Configuración. */
    fun resetPlan() {
        planOverride.value = null
    }

    /** Guarda el ajuste como el plan de siempre. */
    fun savePlanAsDefault() {
        val config = planOverride.value ?: return
        viewModelScope.launch {
            settingsRepository.updateSession { config }
            planOverride.value = null
        }
    }

    fun extend() {
        viewModelScope.launch { engine.extendCurrent(5) }
    }

    fun addPomodoro() {
        viewModelScope.launch { engine.addPomodoro() }
    }

    fun removeLastPomodoro() {
        viewModelScope.launch { engine.removeLastPomodoro() }
    }

    fun finishAfterCurrent() {
        viewModelScope.launch { engine.finishAfterCurrent() }
    }

    fun pause() {
        viewModelScope.launch { engine.pause() }
    }

    fun resume() {
        viewModelScope.launch { engine.resume() }
    }

    fun skip() {
        viewModelScope.launch { engine.skip() }
    }

    fun stop() {
        viewModelScope.launch { engine.reset() }
    }

    fun dismissSummary() {
        viewModelScope.launch { engine.dismissFinished() }
    }

}

private data class PrizeKey(val id: String, val seconds: Long, val total: Long, val version: Int)

/**
 * El próximo premio ([prize], null si no se pudo reservar) y con qué datos se calculó; [secret]:
 * se muestra en secreto.
 */
private data class NextAtom(val total: Long, val granted: Int, val version: Int, val secret: Boolean, val prize: NextPrize?)

private data class Rewards(val prizes: Pair<String, List<Element>>?, val next: NextAtom?, val reveal: Element?)

private const val RETRIES = 3
private const val RETRY_DELAY_MILLIS = 1_000L

/** Desde qué avance del pomodoro el líquido empieza a mutar hacia el premio (último 20 %). */
private const val MORPH_START = 0.8f

/** El último minuto del trabajo, el líquido hierve. */
private const val BOIL_MILLIS = 60_000L

/** Desde qué avance vira a rosa un pomodoro sin premio (último 15 %). */
private const val INDICATOR_START = 0.85f
