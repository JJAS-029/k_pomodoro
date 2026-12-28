package com.jjas.labpomodoro.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jjas.labpomodoro.data.repository.InventoryRepository
import com.jjas.labpomodoro.data.repository.LabRepository
import com.jjas.labpomodoro.domain.model.PeriodicTable
import com.jjas.labpomodoro.domain.model.Rarity
import com.jjas.labpomodoro.domain.model.rarity
import com.jjas.labpomodoro.domain.usecase.Fusion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class LabRepositoryTest {

    private val clock = Clock.fixed(Instant.parse("2026-10-04T18:00:00Z"), ZoneOffset.UTC)
    private lateinit var db: LabDatabase
    private lateinit var lab: LabRepository
    private lateinit var inventory: InventoryRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), LabDatabase::class.java)
            .addCallback(LabDatabase.SeedInventory)
            .build()
        lab = LabRepository(db, db.inventoryDao(), db.discoveryDao(), clock)
        inventory = InventoryRepository(db.inventoryDao(), clock)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun total() = inventory.items.first().sumOf { it.quantity }

    @Test
    fun una_hora_da_dos_basicos_y_un_raro_y_no_se_repite() = runTest {
        lab.syncRewards(60 * 60L)
        lab.syncRewards(60 * 60L)
        val unseen = lab.unseen.first()
        assertEquals(3, unseen.size)
        assertEquals(2, unseen.count { it.element.rarity == Rarity.BASIC })
        assertEquals(1, unseen.count { it.element.rarity == Rarity.RARE })
        assertEquals(3, total())

        lab.markAllSeen()
        assertTrue(lab.unseen.first().isEmpty())
    }

    @Test
    fun la_fusion_gasta_los_ingredientes_y_entrega_el_resultado() = runTest {
        db.inventoryDao().add(1, 1, 0)
        db.inventoryDao().add(92, 1, 0)
        assertTrue(lab.fuse(Fusion.Recipe(PeriodicTable[1], PeriodicTable[92])))

        val items = inventory.items.first()
        assertEquals(0, items[0].quantity)
        assertEquals(0, items[91].quantity)
        assertEquals(1, items[92].quantity)
        // Lo gastado sigue contando como descubierto
        assertEquals(3, inventory.discoveredCount.first())
    }

    @Test
    fun la_tienda_gasta_repetidos_de_los_que_mas_hay_y_nunca_el_ultimo() = runTest {
        db.inventoryDao().add(1, 5, 0) // 4 repetidos
        db.inventoryDao().add(2, 3, 0) // 2 repetidos
        db.inventoryDao().add(3, 1, 0) // ninguno
        assertTrue(lab.spendRepeats(4))

        val items = inventory.items.first()
        // Primero del hidrógeno, el que más tiene; ya parejos, se reparte entre los dos
        assertEquals(2, items[0].quantity)
        assertEquals(2, items[1].quantity)
        assertEquals(1, items[2].quantity)
    }

    @Test
    fun si_no_alcanzan_los_repetidos_no_se_gasta_nada() = runTest {
        db.inventoryDao().add(1, 3, 0)
        db.inventoryDao().add(2, 1, 0)
        assertFalse(lab.spendRepeats(3))
        assertEquals(4, total())
    }

    @Test
    fun si_falta_un_ingrediente_no_se_gasta_nada() = runTest {
        db.inventoryDao().add(1, 1, 0)
        assertFalse(lab.fuse(Fusion.Recipe(PeriodicTable[1], PeriodicTable[92])))
        assertEquals(1, inventory.items.first()[0].quantity)
        assertEquals(1, total())
    }

    @Test
    fun el_atomo_secreto_es_el_premio_que_se_entrega() = runTest {
        val secret = lab.reserveNextPrize(0)
        assertEquals(0, secret.index)
        // Otra vista que lo pide antes de ganarlo ve el mismo
        assertEquals(secret, lab.reserveNextPrize(20 * 60L))
        // La sesión de trabajo en curso también lo tiene reservado
        assertEquals(listOf(secret.element), lab.reservePrizes(20 * 60L, 25 * 60L))

        lab.syncRewards(25 * 60L)
        assertEquals(1, lab.basicGranted.first())
        assertEquals(secret.element, lab.unseen.first().single().element)
        assertEquals(1, lab.reserveNextPrize(25 * 60L).index)
    }

    @Test
    fun ganado_sin_entregar_el_siguiente_secreto_va_despues() = runTest {
        val first = lab.reserveNextPrize(0)
        // Ya se completaron 25 min pero RewardSync aún no entrega: el secreto a la vista es el siguiente
        val next = lab.reserveNextPrize(25 * 60L)
        assertEquals(1, next.index)
        lab.syncRewards(25 * 60L)
        assertEquals(first.element, lab.unseen.first().single().element)
        assertEquals(next, lab.reserveNextPrize(25 * 60L))
    }

    @Test
    fun el_secreto_a_la_vista_se_celebra_al_entregarlo() = runTest {
        val secret = lab.reserveNextPrize(0, showSecret = true)
        assertNull(lab.pendingReveal.value)
        lab.syncRewards(25 * 60L)
        assertEquals(secret.element, lab.pendingReveal.value)
        lab.revealShown()
        assertNull(lab.pendingReveal.value)
        // El siguiente aún no se entrega: nada que celebrar
        lab.reserveNextPrize(25 * 60L, showSecret = true)
        lab.syncRewards(25 * 60L)
        assertNull(lab.pendingReveal.value)
    }

    @Test
    fun sin_secreto_a_la_vista_no_se_celebra() = runTest {
        lab.reserveNextPrize(0, showSecret = false)
        lab.syncRewards(25 * 60L)
        assertNull(lab.pendingReveal.value)

        lab.reserveNextPrize(25 * 60L, showSecret = true)
        lab.forgetSecret()
        lab.syncRewards(50 * 60L)
        assertNull(lab.pendingReveal.value)
    }

    @Test
    fun el_secreto_que_se_vio_primero_es_el_que_se_celebra() = runTest {
        val first = lab.reserveNextPrize(0, showSecret = true)
        // 25 min completados sin entregar aún: la vista pasa al siguiente, pero se celebra el primero
        lab.reserveNextPrize(25 * 60L, showSecret = true)
        lab.syncRewards(25 * 60L)
        assertEquals(first.element, lab.pendingReveal.value)
    }

    @Test
    fun ponerse_al_dia_no_se_celebra() = runTest {
        lab.reserveNextPrize(0, showSecret = true)
        lab.syncRewards(20 * 60 * 60L)
        assertNull(lab.pendingReveal.value)
    }

    @Test
    fun restaurar_un_respaldo_cambia_la_version_y_olvida_secreto_y_celebracion() = runTest {
        lab.reserveNextPrize(0, showSecret = true)
        lab.syncRewards(25 * 60L)
        lab.reserveNextPrize(25 * 60L, showSecret = true)
        val before = lab.inventoryVersion.value
        lab.replacingInventory { }
        assertEquals(before + 1, lab.inventoryVersion.value)
        assertNull(lab.pendingReveal.value)
        // El secreto de antes tampoco se celebra después
        lab.syncRewards(50 * 60L)
        assertNull(lab.pendingReveal.value)
    }

    @Test
    fun dejar_de_ver_el_secreto_olvida_la_celebracion_pendiente() = runTest {
        lab.reserveNextPrize(0, showSecret = true)
        lab.syncRewards(25 * 60L)
        assertNotNull(lab.pendingReveal.value)
        // Otra fuente (fijo o al azar): ni se celebra lo pendiente ni lo siguiente
        lab.reserveNextPrize(25 * 60L, showSecret = false)
        assertNull(lab.pendingReveal.value)
        lab.syncRewards(50 * 60L)
        assertNull(lab.pendingReveal.value)
    }

    @Test
    fun un_secreto_mas_adelante_que_el_que_se_forma_se_corrige() = runTest {
        // Calculado con un total que no era (p. ej. justo al restaurar un respaldo)
        lab.reserveNextPrize(10 * 60 * 60L, showSecret = true)
        val real = lab.reserveNextPrize(0, showSecret = true)
        assertEquals(0, real.index)
        lab.syncRewards(25 * 60L)
        assertEquals(real.element, lab.pendingReveal.value)
    }
}
