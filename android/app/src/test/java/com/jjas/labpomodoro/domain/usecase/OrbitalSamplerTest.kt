package com.jjas.labpomodoro.domain.usecase

import com.jjas.labpomodoro.domain.model.ElectronStructure
import com.jjas.labpomodoro.domain.model.PeriodicTable
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class OrbitalSamplerTest {

    @Test
    fun `polinomios de Laguerre conocidos`() {
        assertEquals(1.0, OrbitalSampler.laguerre(0, 3, 2.0), 1e-12)
        assertEquals(1.0 + 3 - 2.0, OrbitalSampler.laguerre(1, 3, 2.0), 1e-12)
        // L_2^1(x) = (x² - 6x + 6) / 2
        val x = 1.5
        assertEquals((x * x - 6 * x + 6) / 2, OrbitalSampler.laguerre(2, 1, x), 1e-12)
    }

    @Test
    fun `los orbitales p y d tienen nodo en el nucleo y el s no`() {
        assertTrue(OrbitalSampler.density(1, 0, 0, 0.01, 0.0, 0.0) > 0.9)
        assertEquals(0.0, OrbitalSampler.density(2, 1, 0, 0.0, 0.0, 0.0), 1e-12)
        assertEquals(0.0, OrbitalSampler.density(3, 2, 0, 0.0, 0.0, 0.0), 1e-12)
    }

    @Test
    fun `el 2s tiene un nodo radial en r = 2`() {
        assertEquals(0.0, OrbitalSampler.radial(2, 0, 2.0), 1e-12)
        assertTrue(abs(OrbitalSampler.radial(2, 0, 1.0)) > 0.1)
    }

    @Test
    fun `el px no tiene densidad en el plano yz`() {
        assertEquals(0.0, OrbitalSampler.density(2, 1, 0, 0.0, 1.0, 2.0), 1e-12)
        assertTrue(OrbitalSampler.density(2, 1, 0, 2.0, 0.0, 0.0) > 0.0)
    }

    @Test
    fun `una nube por orbital ocupado, completa y siempre igual`() {
        val carbon = OrbitalSampler.cloud(6, 300)
        assertEquals(2, carbon.orbitals.size)
        carbon.orbitals.forEach { assertEquals(300 * OrbitalCloud.STRIDE, it.size) }
        assertArrayEquals(carbon.orbitals[0], OrbitalSampler.cloud(6, 300).orbitals[0], 0f)
        assertEquals(5, OrbitalSampler.cloud(79, 100).orbitals.size)
    }

    /** Suma de cuadrados en profundidad (y) y en el plano de la pantalla (x, z). */
    private fun spread(pts: FloatArray): Pair<Double, Double> {
        var depth = 0.0
        var plane = 0.0
        for (i in pts.indices step OrbitalCloud.STRIDE) {
            depth += pts[i + 1] * pts[i + 1]
            plane += pts[i] * pts[i] + pts[i + 2] * pts[i + 2]
        }
        return depth to plane
    }

    @Test
    fun `cada orbital queda de frente, con los lobulos fuera de la profundidad`() {
        // Carbono 2p2: px y py. El py nace a lo largo de y (la profundidad) y debe girarse
        OrbitalSampler.cloud(6, 800).orbitals.forEachIndexed { m, pts ->
            val (depth, plane) = spread(pts)
            assertTrue("2p[$m]: depth = $depth, plane = $plane", plane > 2.5 * depth)
        }
        // Escandio 3d1: dxy, cuyo eje delgado es z
        val (depth, plane) = spread(OrbitalSampler.cloud(21, 800).orbitals[0])
        assertTrue("3dxy: depth = $depth, plane = $plane", plane > 2.5 * depth)
    }

    @Test
    fun `la distancia media coincide con la teorica, aun en capas grandes`() {
        // <r> = (3n² − l(l+1)) / 2 radios de Bohr en el átomo hidrogenoide
        fun meanR(z: Int): Double {
            val pts = OrbitalSampler.cloud(z, 3000).orbitals[0]
            return (pts.indices step OrbitalCloud.STRIDE).map {
                sqrt((pts[it] * pts[it] + pts[it + 1] * pts[it + 1] + pts[it + 2] * pts[it + 2]).toDouble())
            }.average()
        }
        assertEquals(1.5, meanR(1), 0.1) // 1s
        assertEquals(73.5, meanR(87), 2.5) // Fr: 7s
        assertEquals(72.5, meanR(118), 2.5) // Og: 7p
        assertEquals(31.5, meanR(92), 1.5) // U: 5f
    }

    @Test(expected = IllegalArgumentException::class)
    fun `no acepta cero puntos`() {
        OrbitalSampler.cloud(1, 0)
    }

    @Test
    fun `todos los elementos dan su nube, aun los superpesados`() {
        for (z in 1..PeriodicTable.SIZE) {
            val cloud = OrbitalSampler.cloud(z, 60)
            assertEquals("Z = $z", ElectronStructure.valence(z).occupiedOrbitals, cloud.orbitals.size)
            cloud.orbitals.forEach { assertEquals("Z = $z", 60 * OrbitalCloud.STRIDE, it.size) }
            assertTrue("Z = $z", cloud.radius95 > 0f)
        }
    }

    @Test
    fun `los puntos h sirven para mostrar la nube poco a poco`() {
        val pts = OrbitalSampler.cloud(1, 2000).orbitals[0]
        val hs = (pts.indices step OrbitalCloud.STRIDE).map { pts[it + 3] }
        assertTrue(hs.all { it in 0f..1f })
        // Con avance 0.5 se ve más o menos la mitad
        assertEquals(0.5, hs.count { it <= 0.5f } / hs.size.toDouble(), 0.05)
        // y el 1s queda centrado en el núcleo
        val meanR = (pts.indices step OrbitalCloud.STRIDE).map { sqrt(pts[it] * pts[it] + pts[it + 1] * pts[it + 1] + pts[it + 2] * pts[it + 2]) }.average()
        assertEquals(1.5, meanR, 0.15) // <r> del 1s = 1.5 radios de Bohr
    }
}
