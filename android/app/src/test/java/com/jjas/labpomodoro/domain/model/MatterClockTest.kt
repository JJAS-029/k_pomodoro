package com.jjas.labpomodoro.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatterClockTest {

    private val pool = listOf(PeriodicTable[1], PeriodicTable[6], PeriodicTable[79])

    @Test
    fun formedCountsSavedFocusPlusCurrentPomodoro() {
        assertEquals(0f, MatterClock.formed(0, 0), 0f)
        assertEquals(0.5f, MatterClock.formed(0, 750), 1e-4f)
        // Lo guardado cuenta desde el último elemento ganado
        assertEquals(0.2f, MatterClock.formed(1500 * 3 + 300, 0), 1e-4f)
        assertEquals(0.6f, MatterClock.formed(1500 + 300, 600), 1e-4f)
    }

    @Test
    fun formedStaysFullUntilThePomodoroEnds() {
        assertEquals(1f, MatterClock.formed(1400, 1500), 0f)
        assertEquals(1f, MatterClock.formed(0, 3000), 0f)
        assertEquals(0f, MatterClock.formed(-5, -5), 0f)
    }

    @Test
    fun nextIsTheSecretPrize() {
        assertNull(MatterClock.chosen(AtomSource.NEXT, 79, pool, 1))
    }

    @Test
    fun fixedNeedsAnElementYouHave() {
        assertEquals(79, MatterClock.chosen(AtomSource.FIXED, 79, pool, 1)?.atomicNumber)
        // Uno que no tienes (o ninguno): el secreto
        assertNull(MatterClock.chosen(AtomSource.FIXED, 92, pool, 1))
        assertNull(MatterClock.chosen(AtomSource.FIXED, 0, pool, 1))
    }

    @Test
    fun randomIsStablePerSeedAndFromThePool() {
        val a = MatterClock.chosen(AtomSource.RANDOM, 0, pool, 42)
        assertEquals(a, MatterClock.chosen(AtomSource.RANDOM, 0, pool, 42))
        assertTrue(a in pool)
        val seen = (0L until 50L).mapNotNull { MatterClock.chosen(AtomSource.RANDOM, 0, pool, it) }.toSet()
        assertEquals(pool.toSet(), seen)
        assertNull(MatterClock.chosen(AtomSource.RANDOM, 0, emptyList(), 42))
    }

    @Test
    fun radioactiveElements() {
        assertTrue(MatterClock.isRadioactive(43))
        assertTrue(MatterClock.isRadioactive(61))
        assertTrue(MatterClock.isRadioactive(84))
        assertTrue(MatterClock.isRadioactive(118))
        assertFalse(MatterClock.isRadioactive(83))
        assertFalse(MatterClock.isRadioactive(55))
    }

    @Test
    fun atomNeedsBohrOrPro() {
        val wantsAtom = AppSettings(timerDisplay = TimerDisplay.ATOM)
        assertEquals(TimerDisplay.FLASK, wantsAtom.activeTimerDisplay)
        assertEquals(TimerDisplay.ATOM, wantsAtom.copy(ownedGlassware = setOf(MatterClock.BOHR_KEY)).activeTimerDisplay)
        assertEquals(TimerDisplay.ATOM, wantsAtom.copy(proTesting = true).activeTimerDisplay)
        assertEquals(TimerDisplay.FLASK, AppSettings(proTesting = true).activeTimerDisplay)
    }

    @Test
    fun cloudOnlyWithPro() {
        val bohr = AppSettings(ownedGlassware = setOf(MatterClock.BOHR_KEY), atomStyle = AtomStyle.CLOUD)
        assertEquals(AtomStyle.BOHR, bohr.activeAtomStyle)
        assertEquals(AtomStyle.CLOUD, bohr.copy(proTesting = true).activeAtomStyle)
        // Pro sin Bohr comprado: la nube, aunque se hubiera elegido Bohr
        assertEquals(AtomStyle.CLOUD, AppSettings(proTesting = true, atomStyle = AtomStyle.BOHR).activeAtomStyle)
        assertEquals(AtomStyle.BOHR, bohr.copy(proTesting = true, atomStyle = AtomStyle.BOHR).activeAtomStyle)
    }
}
