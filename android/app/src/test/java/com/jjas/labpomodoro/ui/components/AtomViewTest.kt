package com.jjas.labpomodoro.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AtomViewTest {

    @Test
    fun darkColorsAreLightenedToBeVisible() {
        val carbon = atomColor(Color(0xFF202020))
        assertTrue(carbon.luminance() >= 0.29f)
        assertEquals(1f, carbon.alpha)
    }

    @Test
    fun brightColorsAreKept() {
        val gold = Color(0xFFFFD54F)
        assertEquals(gold, atomColor(gold))
    }

    @Test
    fun translucentColorsBecomeOpaque() {
        assertEquals(1f, atomColor(Color(0x80FFD54F)).alpha)
    }

    @Test
    fun cloudCyclesThroughOrbitals() {
        assertEquals(0, cloudOrbitalIndex(0.0, 3))
        assertEquals(1, cloudOrbitalIndex(ORBITAL_SECONDS + 0.1, 3))
        assertEquals(0, cloudOrbitalIndex(ORBITAL_SECONDS * 3 + 0.1, 3))
        assertEquals(0, cloudOrbitalIndex(100.0, 1))
        assertEquals(0, cloudOrbitalIndex(100.0, 0))
    }

    @Test
    fun stillCloudShowsTheFirstOrbitalWhole() {
        // Vista quieta (reloj en 0): el orbital 0, sin fundido desde el último
        assertEquals(0, cloudOrbitalIndex(0.0, 5))
        assertEquals(1f, cloudFade(0.0, 5), 0f)
        assertEquals(1f, cloudFade(ORBITAL_SECONDS - 0.01, 5), 0f)
    }

    @Test
    fun laterOrbitalsFadeIn() {
        assertEquals(0f, cloudFade(ORBITAL_SECONDS, 3), 1e-4f)
        val mid = cloudFade(ORBITAL_SECONDS + 0.3, 3)
        assertTrue(mid > 0f && mid < 1f)
        assertEquals(1f, cloudFade(ORBITAL_SECONDS * 2 - 0.1, 3), 0f)
        // Tras dar la vuelta también hay fundido (del último al primero)
        assertEquals(0f, cloudFade(ORBITAL_SECONDS * 3, 3), 1e-3f)
        assertEquals(1f, cloudFade(100.0, 1), 0f)
    }

    @Test
    fun clockStaysPreciseAfterDays() {
        // Tres días con la vista abierta: el orbital y el fundido siguen al cuadro
        val t = 3 * 86_400.0 + ORBITAL_SECONDS * 0.5
        assertEquals(1f, cloudFade(t - ORBITAL_SECONDS * 0.5 + 0.95, 3), 0f)
        assertTrue(cloudFade(t - ORBITAL_SECONDS * 0.5 + 1.0 / 30, 3) < 0.1f)
    }
}
