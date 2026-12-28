package com.jjas.labpomodoro.domain.usecase

import com.jjas.labpomodoro.domain.model.ElectronStructure
import com.jjas.labpomodoro.domain.model.Subshell
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Nube de un elemento: un juego de puntos por cada orbital ocupado de su [subshell] de valencia.
 * Cada juego es un FloatArray con x, y, z, h por punto ([STRIDE] valores): y es la profundidad (un
 * eje delgado del orbital, para que se vea de frente) y h, un número al azar en 0..1 para
 * mostrarlos poco a poco y hacerlos titilar.
 */
class OrbitalCloud(val subshell: Subshell, val orbitals: List<FloatArray>, val radius95: Float) {
    companion object {
        const val STRIDE = 4
    }
}

/**
 * Muestras de la densidad de probabilidad |ψ|² de un átomo hidrogenoide: parte radial con los
 * polinomios de Laguerre y parte angular con los armónicos esféricos reales. No es un cálculo
 * de muchos electrones; da la forma correcta de cada orbital (s, p, d, f) y sus nodos.
 *
 * Se calcula una vez por elemento y se guarda: con miles de puntos tarda decenas de milisegundos,
 * así que no se llama en el hilo principal.
 */
object OrbitalSampler {

    /** Armónicos reales sin normalizar, en función del vector unitario (x, y, z). */
    private val angular: List<List<(Double, Double, Double) -> Double>> = listOf(
        listOf({ _, _, _ -> 1.0 }),
        listOf({ x, _, _ -> x }, { _, y, _ -> y }, { _, _, z -> z }),
        listOf(
            { x, y, _ -> 1.7 * x * y }, { x, _, z -> 1.7 * x * z }, { _, y, z -> 1.7 * y * z },
            { x, y, _ -> 0.85 * (x * x - y * y) }, { _, _, z -> 0.5 * (3 * z * z - 1) },
        ),
        listOf(
            { _, _, z -> 0.6 * z * (5 * z * z - 3) }, { x, _, z -> 0.6 * x * (5 * z * z - 1) },
            { _, y, z -> 0.6 * y * (5 * z * z - 1) }, { x, y, z -> 1.9 * z * (x * x - y * y) },
            { x, y, z -> 3.8 * x * y * z }, { x, y, _ -> 0.8 * x * (x * x - 3 * y * y) },
            { x, y, _ -> 0.8 * y * (3 * x * x - y * y) },
        ),
    )

    /**
     * Eje (0 = x, 1 = y, 2 = z) que queda como profundidad en cada orbital, elegido para que sus
     * lóbulos queden en el plano de la pantalla. Fijo por orbital: no depende del azar.
     */
    private val depthAxis = listOf(
        listOf(1),
        listOf(1, 0, 1), // px, py, pz
        listOf(2, 1, 0, 2, 1), // xy, xz, yz, x²−y², z²
        listOf(1, 1, 0, 1, 1, 2, 2), // z³, xz², yz², z(x²−y²), xyz, x(x²−3y²), y(3x²−y²)
    )

    /** Nombre del orbital [index] de un subnivel de tipo [l] ("xy", "z²"…); "" en los s. */
    fun orbitalName(l: Int, index: Int): String = listOf(
        listOf(""),
        listOf("x", "y", "z"),
        listOf("xy", "xz", "yz", "x²−y²", "z²"),
        listOf("z³", "xz²", "yz²", "z(x²−y²)", "xyz", "x(x²−3y²)", "y(3x²−y²)"),
    )[l][index]

    /** Puntos de la nube de [atomicNumber], [pointsPerOrbital] por orbital ocupado. Siempre los mismos. */
    fun cloud(atomicNumber: Int, pointsPerOrbital: Int): OrbitalCloud {
        require(pointsPerOrbital > 0) { "pointsPerOrbital debe ser positivo: $pointsPerOrbital" }
        val valence = ElectronStructure.valence(atomicNumber)
        val random = Random(atomicNumber * 31L + pointsPerOrbital)
        val radii = radialSampler(valence.n, valence.l)
        val orbitals = (0 until valence.occupiedOrbitals).map { m ->
            faceViewer(sample(radii, valence.l, m, pointsPerOrbital, random), depthAxis[valence.l][m])
        }
        return OrbitalCloud(valence, orbitals, radius95(orbitals))
    }

    /** Parte radial R(r) con unidades de radio de Bohr y Z efectiva 1 (la escala se ajusta al dibujar). */
    internal fun radial(n: Int, l: Int, r: Double): Double {
        val rho = 2 * r / n
        return rho.pow(l) * exp(-rho / 2) * laguerre(n - l - 1, 2 * l + 1, rho)
    }

    /** |ψ|² del orbital [m] del subnivel (n, l) en el punto (x, y, z). */
    internal fun density(n: Int, l: Int, m: Int, x: Double, y: Double, z: Double): Double {
        val r = hypot(hypot(x, y), z).coerceAtLeast(1e-9)
        val radial = radial(n, l, r)
        val ang = angular[l][m](x / r, y / r, z / r)
        return radial * radial * ang * ang
    }

    /** Polinomio generalizado de Laguerre L_k^a(x), por recurrencia. */
    internal fun laguerre(k: Int, a: Int, x: Double): Double {
        if (k == 0) return 1.0
        var l0 = 1.0
        var l1 = 1.0 + a - x
        for (i in 1 until k) {
            val l2 = ((2 * i + 1 + a - x) * l1 - (i + a) * l0) / (i + 1)
            l0 = l1
            l1 = l2
        }
        return l1
    }

    /** Radio hasta donde se muestrea: más allá queda menos de 1 en 10 000 de la probabilidad. */
    internal fun maxRadius(n: Int): Double = 3.0 * n * n + 12

    /**
     * Muestreo separado en distancia y dirección: |ψ|² dV = [r² R(r)² dr] · [Y(θ, φ)² dΩ].
     * La distancia sale de la distribución acumulada de r² R² en una malla fina (sin rechazos y
     * sin perder el pico de los s cerca del núcleo); la dirección, por rechazo sobre la esfera con
     * el máximo de Y² medido en una malla de direcciones (acepta más del 10 % en todos los casos).
     */
    private fun sample(radii: (Double) -> Double, l: Int, m: Int, count: Int, random: Random): FloatArray {
        val ang = angular[l][m]
        val maxAng = angularMaxima[l][m]
        val out = FloatArray(count * OrbitalCloud.STRIDE)
        for (p in 0 until count) {
            var x: Double
            var y: Double
            var z: Double
            while (true) {
                // Dirección uniforme en la esfera
                z = random.nextDouble() * 2 - 1
                val phi = random.nextDouble() * 2 * PI
                val s = sqrt(1 - z * z)
                x = s * cos(phi)
                y = s * sin(phi)
                val v = ang(x, y, z)
                if (random.nextDouble() * maxAng < v * v) break
            }
            val r = radii(random.nextDouble())
            val i = p * OrbitalCloud.STRIDE
            out[i] = (x * r).toFloat()
            out[i + 1] = (y * r).toFloat()
            out[i + 2] = (z * r).toFloat()
            out[i + 3] = random.nextFloat()
        }
        return out
    }

    /** Inversa de la distribución acumulada de r² R(r)² hasta [maxRadius]: u en 0..1 → r. */
    private fun radialSampler(n: Int, l: Int): (Double) -> Double {
        val rMax = maxRadius(n)
        val cdf = DoubleArray(RADIAL_STEPS + 1)
        var prev = 0.0
        for (i in 1..RADIAL_STEPS) {
            val r = rMax * i / RADIAL_STEPS
            val rr = radial(n, l, r)
            val f = r * r * rr * rr
            cdf[i] = cdf[i - 1] + (prev + f) / 2
            prev = f
        }
        val total = cdf[RADIAL_STEPS]
        return { u ->
            val target = u * total
            var lo = 0
            var hi = RADIAL_STEPS
            while (hi - lo > 1) {
                val mid = (lo + hi) / 2
                if (cdf[mid] < target) lo = mid else hi = mid
            }
            val span = cdf[hi] - cdf[lo]
            val t = if (span > 0) (target - cdf[lo]) / span else 0.0
            rMax * (lo + t) / RADIAL_STEPS
        }
    }

    /** Máximo de Y² de cada armónico (con un margen), medido una sola vez. */
    private val angularMaxima: List<List<Double>> by lazy { angular.map { row -> row.map { angularMax(it) * ANGULAR_MARGIN } } }

    /** Máximo de Y² en una malla de direcciones. */
    private fun angularMax(ang: (Double, Double, Double) -> Double): Double {
        var max = 0.0
        for (i in 0..ANGULAR_GRID) {
            val z = -1.0 + 2.0 * i / ANGULAR_GRID
            val s = sqrt(1 - z * z)
            for (j in 0 until 2 * ANGULAR_GRID) {
                val phi = PI * j / ANGULAR_GRID
                val v = ang(s * cos(phi), s * sin(phi), z)
                max = maxOf(max, v * v)
            }
        }
        return max
    }

    /**
     * Rota los ejes (permutación cíclica: no refleja la figura) para que [depth] quede como
     * profundidad (índice 1). Cambia el arreglo en su lugar y lo devuelve.
     */
    private fun faceViewer(points: FloatArray, depth: Int): FloatArray {
        if (depth == 1) return points
        for (i in points.indices step OrbitalCloud.STRIDE) {
            val x = points[i]
            val y = points[i + 1]
            val z = points[i + 2]
            if (depth == 0) {
                // (x, y, z) → (z, x, y): x pasa a ser la profundidad
                points[i] = z; points[i + 1] = x; points[i + 2] = y
            } else {
                // (x, y, z) → (y, z, x): z pasa a ser la profundidad
                points[i] = y; points[i + 1] = z; points[i + 2] = x
            }
        }
        return points
    }

    /** Radio que encierra el 95 % de los puntos: así se escala la nube al dibujarla. */
    private fun radius95(orbitals: List<FloatArray>): Float {
        val radii = FloatArray(orbitals.sumOf { it.size / OrbitalCloud.STRIDE })
        var k = 0
        for (pts in orbitals) {
            for (i in pts.indices step OrbitalCloud.STRIDE) {
                radii[k++] = sqrt(pts[i] * pts[i] + pts[i + 1] * pts[i + 1] + pts[i + 2] * pts[i + 2])
            }
        }
        radii.sort()
        return radii.getOrNull((radii.size * 0.95).toInt()) ?: 1f
    }

    private const val RADIAL_STEPS = 4_000
    private const val ANGULAR_GRID = 90
    private const val ANGULAR_MARGIN = 1.02
}
