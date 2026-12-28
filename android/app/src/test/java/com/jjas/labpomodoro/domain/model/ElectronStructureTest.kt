package com.jjas.labpomodoro.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectronStructureTest {

    @Test
    fun `los 118 suman tantos electrones como su numero atomico`() {
        for (z in 1..PeriodicTable.SIZE) {
            assertEquals("Z = $z", z, ElectronStructure.subshells(z).sumOf { it.electrons })
            assertEquals("Z = $z", z, ElectronStructure.shells(z).sum())
        }
    }

    @Test
    fun `ningun subnivel pasa de su capacidad ni se repite`() {
        for (z in 1..PeriodicTable.SIZE) {
            val subs = ElectronStructure.subshells(z)
            subs.forEach { assertTrue("Z = $z: $it", it.electrons in 1..2 * (2 * it.l + 1) && it.l < it.n) }
            assertEquals("Z = $z", subs.size, subs.map { it.n to it.l }.toSet().size)
        }
    }

    @Test
    fun `capas con las excepciones reales`() {
        assertEquals(listOf(1), ElectronStructure.shells(1))
        assertEquals(listOf(2, 4), ElectronStructure.shells(6))
        assertEquals(listOf(2, 8, 13, 1), ElectronStructure.shells(24)) // Cr: 3d5 4s1
        assertEquals(listOf(2, 8, 18, 1), ElectronStructure.shells(29)) // Cu: 3d10 4s1
        assertEquals(listOf(2, 8, 18, 18), ElectronStructure.shells(46)) // Pd: 4d10, sin 5s
        assertEquals(listOf(2, 8, 18, 32, 18, 1), ElectronStructure.shells(79)) // Au
        assertEquals(listOf(2, 8, 18, 32, 32, 18, 8), ElectronStructure.shells(118)) // Og
    }

    @Test
    fun `subnivel de valencia del bloque del elemento`() {
        assertEquals(Subshell(1, 0, 1), ElectronStructure.valence(1))
        assertEquals(Subshell(2, 1, 2), ElectronStructure.valence(6))
        assertEquals("5d", ElectronStructure.valence(79).label)
        assertEquals("4d", ElectronStructure.valence(46).label)
        assertEquals(Subshell(5, 3, 3), ElectronStructure.valence(92)) // U: 5f3 6d1
        assertEquals(Subshell(3, 2, 10), ElectronStructure.valence(29)) // Cu: 3d10 4s1
        assertEquals("4f", ElectronStructure.valence(58).label) // Ce: 4f1 5d1
        assertEquals("5d", ElectronStructure.valence(57).label) // La: sin 4f
        assertEquals("6d", ElectronStructure.valence(90).label) // Th: sin 5f
        assertEquals("3p", ElectronStructure.valence(17).label)
        assertEquals("4s", ElectronStructure.valence(20).label)
        assertEquals("6d", ElectronStructure.valence(103).label) // Lr: 5f14 6d1
        assertEquals("7p", ElectronStructure.valence(118).label)
    }

    @Test
    fun `orbitales ocupados por la regla de Hund`() {
        assertEquals(2, Subshell(2, 1, 2).occupiedOrbitals)
        assertEquals(3, Subshell(2, 1, 4).occupiedOrbitals)
        assertEquals(5, Subshell(5, 2, 9).occupiedOrbitals)
        assertEquals(1, Subshell(1, 0, 2).occupiedOrbitals)
    }

    @Test
    fun `la valencia siempre es uno de sus subniveles`() {
        for (z in 1..PeriodicTable.SIZE) {
            assertTrue("Z = $z", ElectronStructure.valence(z) in ElectronStructure.subshells(z))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fuera de la tabla falla`() {
        ElectronStructure.subshells(119)
    }
}
