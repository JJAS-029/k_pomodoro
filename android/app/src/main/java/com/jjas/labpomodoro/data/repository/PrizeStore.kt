package com.jjas.labpomodoro.data.repository

import android.content.Context
import com.jjas.labpomodoro.domain.model.Rarity
import com.jjas.labpomodoro.domain.usecase.ElementPicker
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Premios ya sorteados para recompensas que aún no se entregan: clave "BASIC_12" (la recompensa
 * básica número 12) → número atómico. Así el líquido puede mutar hacia el elemento que de verdad
 * se va a ganar.
 */
interface PrizeStore {
    fun get(key: String): Int?
    fun put(key: String, atomicNumber: Int)
    fun remove(key: String)

    /** Borra todas las reservas (al restaurar un respaldo dejan de corresponder). */
    fun clear()

    /** Claves guardadas ("BASIC_12"…). */
    fun keys(): Set<String>
}

/** Para pruebas: sin guardar nada fuera de la memoria. */
class InMemoryPrizeStore : PrizeStore {
    private val map = mutableMapOf<String, Int>()
    override fun get(key: String) = map[key]
    override fun put(key: String, atomicNumber: Int) {
        map[key] = atomicNumber
    }
    override fun remove(key: String) {
        map.remove(key)
    }
    override fun clear() = map.clear()
    override fun keys(): Set<String> = map.keys.toSet()
}

@Singleton
class PrefsPrizeStore @Inject constructor(@ApplicationContext context: Context) : PrizeStore {
    private val prefs = context.getSharedPreferences("prize_reservations", Context.MODE_PRIVATE)
    override fun get(key: String): Int? = prefs.getInt(key, 0).takeIf { it > 0 }
    override fun put(key: String, atomicNumber: Int) = prefs.edit { putInt(key, atomicNumber) }
    override fun remove(key: String) = prefs.edit { remove(key) }
    // Al restaurar: se escribe ya, no en segundo plano, para que un cierre no deje reservas viejas
    override fun clear() = prefs.edit(commit = true) { clear() }
    override fun keys(): Set<String> = prefs.all.keys.toSet()
}

/**
 * Reserva y entrega de premios. La recompensa número [index] de una rareza se sortea una sola vez:
 * si se reservó antes (para el líquido que muta o el átomo sorpresa), al entregarla sale la misma.
 */
class PrizeBook(private val store: PrizeStore, private val picker: ElementPicker) {

    /** Sortea (o recuerda) el premio sin entregarlo. */
    fun reserve(rarity: Rarity, index: Int, counts: Map<Int, Int>): Int {
        val key = key(rarity, index)
        return store.get(key) ?: picker.pick(rarity, counts).atomicNumber.also { store.put(key, it) }
    }

    /**
     * El premio que se entrega ahora: el reservado, si lo hay. No lo borra: eso se hace con
     * [release] cuando la entrega ya quedó guardada, para que si falla se vuelva a dar el mismo.
     */
    fun take(rarity: Rarity, index: Int, counts: Map<Int, Int>): Int =
        store.get(key(rarity, index)) ?: picker.pick(rarity, counts).atomicNumber

    /** Olvida la reserva de un premio ya entregado. */
    fun release(rarity: Rarity, index: Int) = store.remove(key(rarity, index))

    /**
     * Borra las reservas de premios que ya se entregaron (índice menor que lo entregado): quedan
     * si la app se cerró entre la entrega y [release].
     */
    fun purgeDelivered(basicGranted: Int, rareGranted: Int) {
        for (key in store.keys()) {
            val rarity = key.substringBefore('_')
            val index = key.substringAfter('_').toIntOrNull() ?: continue
            val granted = when (rarity) {
                Rarity.BASIC.name -> basicGranted
                Rarity.RARE.name -> rareGranted
                else -> continue
            }
            if (index < granted) store.remove(key)
        }
    }

    private fun key(rarity: Rarity, index: Int) = "${rarity.name}_$index"
}
