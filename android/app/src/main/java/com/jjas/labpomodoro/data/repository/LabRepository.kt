package com.jjas.labpomodoro.data.repository

import com.jjas.labpomodoro.domain.usecase.RepeatSpending
import androidx.room.withTransaction
import com.jjas.labpomodoro.data.local.LabDatabase
import com.jjas.labpomodoro.data.local.dao.DiscoveryDao
import com.jjas.labpomodoro.data.local.dao.InventoryDao
import com.jjas.labpomodoro.data.local.entity.DiscoveryEntity
import com.jjas.labpomodoro.domain.model.DiscoverySource
import com.jjas.labpomodoro.domain.model.Element
import com.jjas.labpomodoro.domain.model.PeriodicTable
import com.jjas.labpomodoro.domain.model.Rarity
import com.jjas.labpomodoro.domain.usecase.ElementPicker
import com.jjas.labpomodoro.domain.usecase.Fusion
import com.jjas.labpomodoro.domain.usecase.RewardSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/** El próximo premio básico: su número (0 = el primero que se ganó en la vida) y el elemento. */
data class NextPrize(val index: Int, val element: Element)

/** Un hallazgo para mostrar en la app. */
data class Discovery(val id: Long, val element: Element, val source: DiscoverySource)

/** Recompensas y sintetizador: todo lo que cambia el inventario pasa por aquí, en transacción. */
@Singleton
class LabRepository @Inject constructor(
    private val db: LabDatabase,
    private val inventoryDao: InventoryDao,
    private val discoveryDao: DiscoveryDao,
    private val clock: Clock,
    private val prizes: PrizeStore = InMemoryPrizeStore(),
) {
    private val picker = ElementPicker()
    private val book = PrizeBook(prizes, picker)
    private val mutex = Mutex()
    private val version = MutableStateFlow(0)

    /** Premios básicos entregados de verdad: cuando sube, el que se reservó ya está en la tabla. */
    val basicGranted: Flow<Int> = discoveryDao.observeCountBySource(DiscoverySource.BASIC_REWARD).distinctUntilChanged()

    /**
     * Sube al restaurar un respaldo: las reservas se borraron y los números de premio pueden
     * significar otra cosa, así que lo que dependa de ellos se vuelve a calcular (sin celebrar nada).
     */
    val inventoryVersion: StateFlow<Int> = version

    private val reveal = MutableStateFlow(prizes.get(REVEAL_KEY)?.let { PeriodicTable[it] })

    /**
     * El premio secreto del reloj de materia que se acaba de entregar, para celebrarlo; queda
     * guardado (aunque la app se cierre) hasta [revealShown].
     */
    val pendingReveal: StateFlow<Element?> = reveal

    /** La pantalla ya celebró [pendingReveal]. */
    suspend fun revealShown() = mutex.withLock {
        prizes.remove(REVEAL_KEY)
        reveal.value = null
    }

    /**
     * El átomo secreto dejó de verse (matraz u otra fuente): entregarlo ya no se celebra, ni lo
     * que faltaba celebrar.
     */
    suspend fun forgetSecret() = mutex.withLock {
        prizes.remove(SECRET_KEY)
        prizes.remove(REVEAL_KEY)
        reveal.value = null
    }

    /** Hallazgos que el usuario aún no ha visto, para el aviso en la pantalla principal. */
    val unseen: Flow<List<Discovery>> = discoveryDao.observeUnseen().map { rows ->
        rows.map { Discovery(it.id, PeriodicTable[it.atomicNumber], it.source) }
    }

    suspend fun markAllSeen() = discoveryDao.markAllSeen()

    /**
     * Entrega las recompensas que correspondan al tiempo de enfoque acumulado. Es idempotente:
     * cuenta lo ya entregado en la tabla de hallazgos, así que se puede llamar cuantas veces sea.
     */
    suspend fun syncRewards(totalWorkSeconds: Long) = mutex.withLock {
        val delivered = mutableListOf<Pair<Rarity, Int>>()
        var revealed: Int? = null
        db.withTransaction {
            delivered.clear()
            revealed = null
            val pending = RewardSchedule.pending(
                totalWorkSeconds,
                grantedBasic = discoveryDao.countBySource(DiscoverySource.BASIC_REWARD),
                grantedRare = discoveryDao.countBySource(DiscoverySource.RARE_REWARD),
            )
            if (pending.isEmpty) return@withTransaction
            // Muchas de golpe = ponerse al día (p. ej. un historial restaurado), no un logro de ahora:
            // se entregan ya vistas, sin la burbuja de "¡N elementos nuevos!"
            val catchUp = pending.basic + pending.rare > CATCH_UP_REWARDS
            val counts = currentCounts().toMutableMap()
            val basicFrom = discoveryDao.countBySource(DiscoverySource.BASIC_REWARD)
            val rareFrom = discoveryDao.countBySource(DiscoverySource.RARE_REWARD)
            val secret = prizes.get(SECRET_KEY)?.minus(1)
            repeat(pending.basic) {
                val z = grant(Rarity.BASIC, DiscoverySource.BASIC_REWARD, counts, basicFrom + it, seen = catchUp)
                delivered += Rarity.BASIC to basicFrom + it
                // Era el átomo secreto que se estaba viendo: se celebra (no si es ponerse al día)
                if (basicFrom + it == secret && !catchUp) revealed = z
            }
            repeat(pending.rare) {
                grant(Rarity.RARE, DiscoverySource.RARE_REWARD, counts, rareFrom + it, seen = catchUp)
                delivered += Rarity.RARE to rareFrom + it
            }
        }
        // Solo cuando la entrega ya se guardó: si la transacción falla, las reservas siguen ahí
        delivered.forEach { (rarity, index) -> book.release(rarity, index) }
        if (delivered.isNotEmpty()) {
            // El secreto, si ya se entregó (celebrado o no), deja de estar pendiente
            val basicNow = discoveryDao.countBySource(DiscoverySource.BASIC_REWARD)
            prizes.get(SECRET_KEY)?.let { if (it - 1 < basicNow) prizes.remove(SECRET_KEY) }
            revealed?.let {
                prizes.put(REVEAL_KEY, it)
                reveal.value = PeriodicTable[it]
            }
            book.purgeDelivered(
                discoveryDao.countBySource(DiscoverySource.BASIC_REWARD),
                discoveryDao.countBySource(DiscoverySource.RARE_REWARD),
            )
        }
    }

    /**
     * Para restaurar un respaldo: [replace] cambia la base de datos sin que nada entregue ni
     * reserve premios a la vez, y luego se borran las reservas (se numeran por premios
     * entregados, que acaban de cambiar).
     */
    suspend fun <T> replacingInventory(replace: suspend () -> T): T = mutex.withLock {
        replace().also {
            // También el secreto y la celebración pendiente: eran de la tabla anterior
            prizes.clear()
            reveal.value = null
            version.update { it + 1 }
        }
    }

    /** Entrega la recompensa número [index] de su rareza: la que se reservó, si la hay. */
    private suspend fun grant(rarity: Rarity, source: DiscoverySource, counts: MutableMap<Int, Int>, index: Int, seen: Boolean = false): Int {
        val z = book.take(rarity, index, counts)
        give(z, source, seen)
        counts[z] = (counts[z] ?: 0) + 1
        return z
    }

    /**
     * Qué elementos dará una sesión de trabajo de [sessionSeconds] si se completa, sumada a
     * [totalWorkSeconds]. Se sortean una sola vez y se reservan: al terminar se entregan esos mismos.
     */
    suspend fun reservePrizes(totalWorkSeconds: Long, sessionSeconds: Long): List<Element> = mutex.withLock {
        val basicGranted = discoveryDao.countBySource(DiscoverySource.BASIC_REWARD)
        val rareGranted = discoveryDao.countBySource(DiscoverySource.RARE_REWARD)
        val before = RewardSchedule.pending(totalWorkSeconds, basicGranted, rareGranted)
        val after = RewardSchedule.pending(totalWorkSeconds + sessionSeconds, basicGranted, rareGranted)
        val counts = currentCounts().toMutableMap()
        val result = mutableListOf<Element>()
        fun reserve(rarity: Rarity, index: Int) {
            val z = book.reserve(rarity, index, counts)
            counts[z] = (counts[z] ?: 0) + 1
            result += PeriodicTable[z]
        }
        // Los ya ganados que aún no se entregan van antes: se cuentan para no repetir lo que darán
        for (i in 0 until before.basic) book.reserve(Rarity.BASIC, basicGranted + i, counts).let { counts[it] = (counts[it] ?: 0) + 1 }
        for (i in 0 until before.rare) book.reserve(Rarity.RARE, rareGranted + i, counts).let { counts[it] = (counts[it] ?: 0) + 1 }
        for (i in before.basic until after.basic) reserve(Rarity.BASIC, basicGranted + i)
        for (i in before.rare until after.rare) reserve(Rarity.RARE, rareGranted + i)
        result
    }

    /**
     * El siguiente elemento básico que se va a ganar con [totalWorkSeconds] de enfoque, aunque
     * falten varias sesiones: lo muestra el átomo sorpresa del temporizador. Si hay premios ya
     * ganados que aún no se entregan, es el que viene después de ellos (y esos también quedan
     * reservados, como en [reservePrizes]). Al ganarlo sale ese mismo.
     */
    suspend fun reserveNextPrize(totalWorkSeconds: Long, showSecret: Boolean = false): NextPrize =
        reserveNextPrize(showSecret) { totalWorkSeconds }

    /** Como el otro, con el enfoque leído ya dentro del candado (no se cruza con restaurar un respaldo). */
    suspend fun reserveNextPrize(showSecret: Boolean, totalWork: suspend () -> Long): NextPrize = mutex.withLock {
        val totalWorkSeconds = totalWork()
        val granted = discoveryDao.countBySource(DiscoverySource.BASIC_REWARD)
        val pending = RewardSchedule.pending(totalWorkSeconds, granted, 0).basic
        val counts = currentCounts().toMutableMap()
        var z = 0
        for (index in granted..granted + pending) {
            z = book.reserve(Rarity.BASIC, index, counts)
            counts[z] = (counts[z] ?: 0) + 1
        }
        val index = granted + pending
        // Se recuerda el secreto que se ve, para celebrarlo al entregarlo. Si ya había uno sin
        // entregar, sigue ese: es el que se vio terminar de formarse
        // (uno más adelante que el que se forma no puede ser: viene de otros datos). Si no se ve,
        // entregarlo ya no se celebra, ni lo que faltaba celebrar
        if (showSecret) {
            val shown = prizes.get(SECRET_KEY)?.minus(1)
            if (shown == null || shown < granted || shown > index) prizes.put(SECRET_KEY, index + 1)
        } else {
            prizes.remove(SECRET_KEY)
            prizes.remove(REVEAL_KEY)
            reveal.value = null
        }
        NextPrize(index, PeriodicTable[z])
    }

    /** Premio de un reto semanal: un elemento raro, elegido como las recompensas. */
    /** Entrega el premio de un reto y devuelve qué elemento fue. */
    suspend fun grantChallengeReward(): Int = mutex.withLock {
        db.withTransaction {
            val counts = currentCounts().toMutableMap()
            picker.pick(Rarity.RARE, counts).atomicNumber.also { give(it, DiscoverySource.CHALLENGE) }
        }
    }

    /** Veces obtenido; los descubiertos sin registro (de antes de la tabla de hallazgos) cuentan como 1. */
    private suspend fun currentCounts(): Map<Int, Int> {
        val counts = discoveryDao.countsByElement().associate { it.atomicNumber to it.total }.toMutableMap()
        inventoryDao.discoveredAtomicNumbers().forEach { z -> counts[z] = maxOf(counts[z] ?: 0, 1) }
        return counts
    }

    /** Veces que se ha obtenido cada elemento, para la maestría (bronce, plata y oro). */
    val obtainedCounts: Flow<Map<Int, Int>> = combine(
        discoveryDao.observeCountsByElement(),
        inventoryDao.observeAll(),
    ) { rows, inventory ->
        val counts = rows.associate { it.atomicNumber to it.total }.toMutableMap()
        inventory.filter { it.firstObtainedAtMillis != null }.forEach { counts[it.atomicNumber] = maxOf(counts[it.atomicNumber] ?: 0, 1) }
        counts
    }

    /**
     * Fusiona [recipe] en el sintetizador: gasta los dos ingredientes y entrega el resultado.
     * Devuelve false si ya no alcanzaban (por ejemplo, con dos toques seguidos).
     */
    suspend fun fuse(recipe: Fusion.Recipe): Boolean = mutex.withLock {
        val a = recipe.a.atomicNumber
        val b = recipe.b.atomicNumber
        try {
            db.withTransaction {
                val consumed = if (a == b) {
                    inventoryDao.consume(a, 2) == 1
                } else {
                    inventoryDao.consume(a, 1) == 1 && inventoryDao.consume(b, 1) == 1
                }
                // Si faltó alguno, la excepción deshace lo que ya se había gastado
                if (!consumed) throw NotEnoughMaterial()
                give(recipe.result.atomicNumber, DiscoverySource.FUSION)
            }
            true
        } catch (_: NotEnoughMaterial) {
            false
        }
    }

    /**
     * Gasta [amount] elementos repetidos (nunca el último de cada uno), empezando por los que más
     * hay. Devuelve false si no alcanzan; entonces no se gasta nada.
     */
    suspend fun spendRepeats(amount: Int): Boolean = mutex.withLock {
        val spare = inventoryDao.all().associate { it.atomicNumber to (it.quantity - 1).coerceAtLeast(0) }
        val plan = RepeatSpending.plan(spare, amount) ?: return@withLock false
        try {
            db.withTransaction {
                plan.forEach { (z, n) -> if (inventoryDao.consume(z, n) != 1) throw NotEnoughMaterial() }
            }
            true
        } catch (_: NotEnoughMaterial) {
            false
        }
    }

    /** Solo pruebas (botón en debug): obtiene [times] veces cada elemento, ya vistos. */
    suspend fun grantEachForTesting(times: Int) = mutex.withLock {
        db.withTransaction {
            val now = clock.millis()
            for (z in 1..PeriodicTable.SIZE) repeat(times) {
                inventoryDao.add(z, 1, now)
                discoveryDao.insert(DiscoveryEntity(atomicNumber = z, source = DiscoverySource.FUSION, obtainedAtMillis = now, seen = true))
            }
        }
    }

    private suspend fun give(atomicNumber: Int, source: DiscoverySource, seen: Boolean = false) {
        val now = clock.millis()
        inventoryDao.add(atomicNumber, 1, now)
        discoveryDao.insert(DiscoveryEntity(atomicNumber = atomicNumber, source = source, obtainedAtMillis = now, seen = seen))
    }

    private class NotEnoughMaterial : IllegalStateException("No alcanzan los ingredientes")
}

/** Más recompensas que esto en una sola sincronización se entregan ya vistas (ponerse al día). */
private const val CATCH_UP_REWARDS = 12

/** En el almacén de reservas: el premio básico secreto a la vista (número + 1) y el que falta celebrar. */
private const val SECRET_KEY = "SECRET"
private const val REVEAL_KEY = "REVEAL"
