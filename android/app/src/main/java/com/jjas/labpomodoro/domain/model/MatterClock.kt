package com.jjas.labpomodoro.domain.model

import com.jjas.labpomodoro.domain.usecase.RewardSchedule
import kotlin.random.Random

/** Qué se ve en el temporizador: el matraz de siempre o el átomo del reloj de materia. */
enum class TimerDisplay { FLASK, ATOM }

/** Cómo se dibuja el átomo. */
enum class AtomStyle {
    /** Núcleo y electrones en órbitas, capa por capa (se compra con repetidos). */
    BOHR,

    /** El orbital de valencia como nube de probabilidad (Pro). */
    CLOUD,
}

/** Qué elemento muestra el reloj de materia. */
enum class AtomSource {
    /** El próximo elemento básico que vas a ganar, en secreto hasta ganarlo. */
    NEXT,

    /** Uno de tu tabla, distinto en cada sesión. */
    RANDOM,

    /** Uno que elegiste en su ficha. */
    FIXED,
}

/** Reglas del reloj de materia, sin Android para poder probarlas. */
object MatterClock {
    /** Clave del modelo de Bohr en la cristalería comprada. */
    const val BOHR_KEY = "ATOM_BOHR"

    /** Precio del modelo de Bohr en repetidos. */
    const val BOHR_PRICE = 40

    /**
     * Cuánto se ha formado el átomo (0..1): el avance hacia el siguiente elemento básico, con el
     * enfoque ya guardado ([totalWorkSeconds]) más lo que va del pomodoro en curso. Se queda lleno
     * hasta terminar el pomodoro: el elemento solo se gana al completarlo.
     */
    fun formed(totalWorkSeconds: Long, currentWorkSeconds: Long): Float {
        val every = RewardSchedule.BASIC_EVERY_SECONDS
        val done = totalWorkSeconds.coerceAtLeast(0) % every + currentWorkSeconds.coerceAtLeast(0)
        return (done.toFloat() / every).coerceIn(0f, 1f)
    }

    /**
     * El elemento elegido para el átomo: uno de [pool] (los que ya tienes) según [source]; [seed]
     * cambia en cada sesión. null = mostrar el próximo premio, en secreto: lo pide [AtomSource.NEXT]
     * y es también el respaldo si lo elegido no se puede (tabla vacía, elemento que ya no tienes).
     */
    fun chosen(source: AtomSource, fixed: Int, pool: List<Element>, seed: Long): Element? = when (source) {
        AtomSource.NEXT -> null
        AtomSource.FIXED -> pool.firstOrNull { it.atomicNumber == fixed }
        AtomSource.RANDOM -> if (pool.isEmpty()) null else pool[Random(seed * 13 + 5).nextInt(pool.size)]
    }

    /** Radiactivos (sin isótopos estables): tecnecio, prometio y del polonio en adelante. */
    fun isRadioactive(atomicNumber: Int): Boolean = atomicNumber == 43 || atomicNumber == 61 || atomicNumber >= 84
}
