package com.jjas.labpomodoro.ui.lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jjas.labpomodoro.data.repository.InventoryItem
import com.jjas.labpomodoro.data.repository.InventoryRepository
import com.jjas.labpomodoro.data.repository.LabRepository
import com.jjas.labpomodoro.data.repository.SessionRepository
import com.jjas.labpomodoro.data.repository.SettingsRepository
import com.jjas.labpomodoro.domain.model.BurnerStyle
import com.jjas.labpomodoro.domain.model.Element
import com.jjas.labpomodoro.domain.model.Mastery
import com.jjas.labpomodoro.domain.model.MasteryRules
import com.jjas.labpomodoro.domain.usecase.Fusion
import com.jjas.labpomodoro.domain.usecase.Streak
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.jjas.labpomodoro.domain.model.AtomSource
import com.jjas.labpomodoro.domain.model.AtomStyle
import com.jjas.labpomodoro.domain.model.MatterClock
import com.jjas.labpomodoro.domain.model.TimerDisplay
import javax.inject.Inject

data class LabUi(
    /** Los 118, en orden de número atómico. */
    val items: List<InventoryItem>,
    val streak: Streak,
    val totalWorkSeconds: Long,
    /** Elemento elegido para los recipientes; 0 = automático. */
    val vesselElement: Int = 0,
    /** Veces que se ha obtenido cada elemento (maestría). */
    val obtained: Map<Int, Int> = emptyMap(),
    /** Cristalería comprada en la tienda. */
    val ownedGlassware: Set<String> = emptySet(),
    /** Mechero en uso. */
    val burner: BurnerStyle = BurnerStyle.BUNSEN,
    /** Vista de la tabla que se eligió la última vez (null: la que convenga). */
    val labView: String? = null,
    /** Pro: la nube cuántica del reloj de materia. */
    val isPro: Boolean = false,
    /** Reloj de materia: lo elegido (el modelo, ya según lo que se tiene). */
    val timerDisplay: TimerDisplay = TimerDisplay.FLASK,
    val atomStyle: AtomStyle = AtomStyle.BOHR,
    val atomSource: AtomSource = AtomSource.NEXT,
    val atomElement: Int = 0,
) {
    val bohrOwned: Boolean get() = MatterClock.BOHR_KEY in ownedGlassware

    /** El reloj de materia se puede usar (Bohr comprado o Pro). */
    val atomUnlocked: Boolean get() = bohrOwned || isPro

    /** Elementos repetidos (todos menos el primero de cada uno): la moneda de la tienda. */
    val repeats: Int get() = items.sumOf { (it.quantity - 1).coerceAtLeast(0) }

    fun obtained(atomicNumber: Int): Int = obtained[atomicNumber] ?: 0

    fun mastery(element: Element): Mastery = MasteryRules.level(element, obtained(element.atomicNumber))

    /** Cuántos elementos hay en cada nivel de maestría. */
    val masteryCounts: Map<Mastery, Int>
        get() = items.groupingBy { mastery(it.element) }.eachCount()

    val discoveredCount: Int get() = items.count { it.discovered }
    val quantities: Map<Int, Int> get() = items.associate { it.element.atomicNumber to it.quantity }

    /** Elementos que se pueden fabricar ahora mismo con lo que hay. */
    val craftable: List<Element> get() {
        val q = quantities
        return items.map { it.element }.filter { Fusion.recipesFor(it.atomicNumber, q).isNotEmpty() }
    }
}

val InventoryItem.discovered: Boolean get() = firstObtainedAtMillis != null

sealed interface LabEvent {
    data class Fused(val result: Element) : LabEvent
    data object FusionFailed : LabEvent
    data class Bought(val item: ShopItem) : LabEvent
    data object NotEnoughRepeats : LabEvent
}

@HiltViewModel
class LabViewModel @Inject constructor(
    inventory: InventoryRepository,
    sessions: SessionRepository,
    private val lab: LabRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<LabUi?> = combine(
        inventory.items,
        sessions.streak,
        sessions.totalWorkSeconds,
        settings.settings,
        lab.obtainedCounts,
    ) { items, streak, total, prefs, obtained ->
        LabUi(items, streak, total, prefs.vesselElement, obtained, prefs.ownedGlassware, prefs.activeBurner, prefs.labView, prefs.isPro,
            prefs.timerDisplay, prefs.activeAtomStyle, prefs.atomSource, prefs.atomElement,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Los hallazgos que aún no se habían visto al abrir la pantalla, para marcarlos como nuevos. */
    private val _newAtomicNumbers = MutableStateFlow<Set<Int>>(emptySet())
    val newAtomicNumbers: StateFlow<Set<Int>> = _newAtomicNumbers

    private val _events = Channel<LabEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            _newAtomicNumbers.value = lab.unseen.first().map { it.element.atomicNumber }.toSet()
            lab.markAllSeen()
        }
    }

    /** Fija [atomicNumber] en los recipientes de trabajo, o vuelve a automático con 0. */
    fun setVesselElement(atomicNumber: Int) {
        viewModelScope.launch { settings.setVesselElement(atomicNumber) }
    }

    /** Compra [item] con repetidos; un mechero nuevo se pone en uso de una vez. */
    fun buy(item: ShopItem) {
        viewModelScope.launch {
            if (!lab.spendRepeats(item.price)) {
                _events.send(LabEvent.NotEnoughRepeats)
                return@launch
            }
            settings.addGlassware(item.key)
            item.burner?.let { settings.setBurner(it) }
            // El reloj de materia recién comprado se pone de una vez en el temporizador
            if (item == ShopItem.ATOM_BOHR) {
                settings.setAtomStyle(AtomStyle.BOHR)
                settings.setTimerDisplay(TimerDisplay.ATOM)
            }
            _events.send(LabEvent.Bought(item))
        }
    }

    fun setTimerDisplay(display: TimerDisplay) {
        viewModelScope.launch {
            settings.setTimerDisplay(display)
            // Sin el átomo, el secreto ya no se ve (aunque la pantalla principal no esté a la vista)
            if (display != TimerDisplay.ATOM) lab.forgetSecret()
        }
    }

    fun setAtomStyle(style: AtomStyle) {
        viewModelScope.launch { settings.setAtomStyle(style) }
    }

    fun setAtomSource(source: AtomSource) {
        viewModelScope.launch {
            settings.setAtomSource(source)
            if (source != AtomSource.NEXT) lab.forgetSecret()
        }
    }

    /** Fija [atomicNumber] en el reloj de materia y lo muestra; 0 vuelve al que vas a ganar. */
    fun setAtomElement(atomicNumber: Int) {
        viewModelScope.launch {
            if (atomicNumber == 0) {
                settings.setAtomSource(AtomSource.NEXT)
            } else {
                settings.setAtomElement(atomicNumber)
                settings.setTimerDisplay(TimerDisplay.ATOM)
                lab.forgetSecret()
            }
        }
    }

    fun setLabView(view: String) {
        viewModelScope.launch { settings.setLabView(view) }
    }

    fun useBurner(burner: BurnerStyle) {
        viewModelScope.launch { settings.setBurner(burner) }
    }

    fun fuse(recipe: Fusion.Recipe) {
        viewModelScope.launch {
            val ok = lab.fuse(recipe)
            if (ok) lab.markAllSeen()
            _events.send(if (ok) LabEvent.Fused(recipe.result) else LabEvent.FusionFailed)
        }
    }
}
