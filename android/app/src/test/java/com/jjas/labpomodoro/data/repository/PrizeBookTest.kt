package com.jjas.labpomodoro.data.repository

import com.jjas.labpomodoro.domain.model.Rarity
import com.jjas.labpomodoro.domain.usecase.ElementPicker
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class PrizeBookTest {

    @Test
    fun `lo reservado es lo que se entrega`() {
        val book = PrizeBook(InMemoryPrizeStore(), ElementPicker(Random(1)))
        val reserved = book.reserve(Rarity.BASIC, 7, emptyMap())
        // Reservar otra vez no vuelve a sortear
        repeat(5) { assertEquals(reserved, book.reserve(Rarity.BASIC, 7, emptyMap())) }
        assertEquals(reserved, book.take(Rarity.BASIC, 7, emptyMap()))
    }

    @Test
    fun `la reserva solo se borra al confirmar la entrega`() {
        val store = InMemoryPrizeStore()
        val book = PrizeBook(store, ElementPicker(Random(2)))
        val reserved = book.reserve(Rarity.RARE, 3, emptyMap())
        // Si la entrega falla y se reintenta, sale el mismo
        assertEquals(reserved, book.take(Rarity.RARE, 3, emptyMap()))
        assertEquals(reserved, book.take(Rarity.RARE, 3, emptyMap()))
        book.release(Rarity.RARE, 3)
        assertEquals(null, store.get("RARE_3"))
    }

    @Test
    fun `restaurar borra todas las reservas`() {
        val store = InMemoryPrizeStore()
        val book = PrizeBook(store, ElementPicker(Random(5)))
        book.reserve(Rarity.BASIC, 0, emptyMap())
        book.reserve(Rarity.RARE, 1, emptyMap())
        store.clear()
        assertEquals(null, store.get("BASIC_0"))
        assertEquals(null, store.get("RARE_1"))
    }

    @Test
    fun `basicos y raros con el mismo numero no se mezclan`() {
        val store = InMemoryPrizeStore()
        val book = PrizeBook(store, ElementPicker(Random(3)))
        val basic = book.reserve(Rarity.BASIC, 0, emptyMap())
        val rare = book.reserve(Rarity.RARE, 0, emptyMap())
        assertEquals(basic, store.get("BASIC_0"))
        assertEquals(rare, store.get("RARE_0"))
    }

    @Test
    fun `sin reserva se sortea al entregar`() {
        val book = PrizeBook(InMemoryPrizeStore(), ElementPicker(Random(4)))
        val z = book.take(Rarity.BASIC, 0, emptyMap())
        assert(z in 1..118)
    }

    @Test
    fun `purga solo las reservas de premios ya entregados`() {
        val store = InMemoryPrizeStore()
        val book = PrizeBook(store, ElementPicker(Random(6)))
        listOf(0, 4, 5, 9).forEach { book.reserve(Rarity.BASIC, it, emptyMap()) }
        listOf(1, 2).forEach { book.reserve(Rarity.RARE, it, emptyMap()) }
        // Entregados: 5 básicos (0..4) y 2 raros (0..1)
        book.purgeDelivered(basicGranted = 5, rareGranted = 2)
        assertEquals(setOf("BASIC_5", "BASIC_9", "RARE_2"), store.keys())
    }
}
