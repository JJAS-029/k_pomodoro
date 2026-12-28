package com.jjas.labpomodoro.ui.components

import android.graphics.BlendMode
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.jjas.labpomodoro.domain.model.ElectronStructure
import com.jjas.labpomodoro.domain.usecase.OrbitalCloud
import com.jjas.labpomodoro.domain.usecase.OrbitalSampler
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

/** Cómo se dibuja el átomo. */
enum class AtomStyle {
    /** Núcleo y electrones en órbitas, capa por capa. */
    BOHR,

    /** El orbital de valencia como nube de probabilidad (Pro). */
    CLOUD,
}

/**
 * Un átomo que gira: el "reloj de materia" que puede reemplazar al matraz.
 *
 * @param formed 0..1: cuántos electrones (o cuánta nube) se ven. El resto, en Bohr, queda como
 *   lugares vacíos: así el átomo se va armando.
 * @param excited en enfoque gira rápido y brilla; en descanso se relaja.
 * @param animate false: un cuadro quieto (modo ambiente, ventana flotante, reducir movimiento).
 * @param clock segundos de animación, si se quiere compartir; sin él, la vista lleva el suyo y lo
 *   reinicia al cambiar de estilo (la nube empieza en su primer orbital).
 */
@Composable
fun AtomView(
    atomicNumber: Int,
    style: AtomStyle,
    color: Color,
    modifier: Modifier = Modifier,
    formed: Float = 1f,
    excited: Boolean = true,
    animate: Boolean = true,
    clock: State<Double>? = null,
) {
    val time = clock ?: key(style) { rememberAtomClock(animate) }
    when (style) {
        AtomStyle.BOHR -> BohrAtom(atomicNumber, color, formed.coerceIn(0f, 1f), excited, time, modifier)
        AtomStyle.CLOUD -> CloudAtom(atomicNumber, color, formed.coerceIn(0f, 1f), excited, time, modifier)
    }
}

/** Reloj del átomo: quieto si no se anima o si la persona pidió reducir el movimiento. */
@Composable
fun rememberAtomClock(animate: Boolean): State<Double> = rememberAnimationClock(animate && !LocalReduceMotion.current)

/**
 * Color del elemento listo para brillar sobre fondo oscuro: los muy oscuros (carbono, yodo) se
 * aclaran hacia blanco hasta tener luminancia suficiente; los demás se quedan igual.
 */
fun atomColor(color: Color): Color {
    val opaque = color.copy(alpha = 1f)
    val l = opaque.luminance()
    if (l >= MIN_LUMINANCE) return opaque
    // La mezcla es en sRGB y la luminancia es lineal: se busca la mezcla justa por bisección
    var lo = 0f
    var hi = 1f
    repeat(12) {
        val mid = (lo + hi) / 2
        if (lerp(opaque, Color.White, mid).luminance() >= MIN_LUMINANCE) hi = mid else lo = mid
    }
    return lerp(opaque, Color.White, hi)
}

private const val MIN_LUMINANCE = 0.3f

/** Qué orbital de la nube se ve en el segundo [seconds], de [count] ocupados. */
fun cloudOrbitalIndex(seconds: Double, count: Int): Int = if (count <= 1) 0 else floor(seconds / ORBITAL_SECONDS).toInt().mod(count)

/**
 * Opacidad del orbital que entra (0..1) en el segundo [seconds]: el primero aparece de una vez (en
 * una vista quieta, con el reloj en 0, se ve el orbital 0 completo); los demás, con fundido.
 */
fun cloudFade(seconds: Double, count: Int): Float {
    if (count <= 1) return 1f
    val slot = floor(seconds / ORBITAL_SECONDS)
    return if (slot < 1.0) 1f else min(1.0, (seconds - slot * ORBITAL_SECONDS) / FADE_SECONDS).toFloat()
}

/**
 * Ángulo que se acumula a la velocidad del momento: al pasar de enfoque a descanso el giro se
 * frena sin saltar (con ángulo = t × velocidad, cambiar la velocidad lo movería de golpe). Se
 * actualiza al dibujar; no es estado de Compose.
 */
private class Phase {
    private var lastT = Double.NaN
    private var value = 0.0

    fun at(t: Double, rate: Float): Double {
        if (!lastT.isNaN()) value += (t - lastT).coerceIn(0.0, MAX_STEP_SECONDS) * rate
        lastT = t
        return value
    }
}

/** Salto máximo de un cuadro al siguiente: tras una pausa larga se sigue donde iba. */
private const val MAX_STEP_SECONDS = 0.25

private const val TAU = 2 * PI

// ---------- Bohr ----------

@Composable
private fun BohrAtom(z: Int, color: Color, formed: Float, excited: Boolean, clock: State<Double>, modifier: Modifier) {
    val shells = remember(z) { ElectronStructure.shells(z) }
    // Se leen al dibujar: así avanzar el pomodoro no rehace el núcleo ni los pinceles
    val formedNow = rememberUpdatedState(formed)
    val excitedNow = rememberUpdatedState(excited)
    val spin = remember { Phase() }
    Box(
        modifier.drawWithCache {
            if (size.minDimension <= 0f) return@drawWithCache onDrawBehind { }
            // Deja lugar para el electrón y su brillo en la capa de afuera
            val rMax = size.minDimension / 2f * 0.86f
            val c = Offset(size.width / 2f, size.height / 2f)
            val rNucleus = nucleusRadius(z, rMax)
            val nucleons = nucleons(z, rNucleus, c)
            val glow = Brush.radialGradient(listOf(color.copy(alpha = 0.45f), color.copy(alpha = 0f)), c, rNucleus * 3.2f)
            val r0 = rMax * 0.3f
            val radii = FloatArray(shells.size) { k -> if (shells.size == 1) (r0 + rMax) / 2 else r0 + (rMax - r0) * k / (shells.size - 1) }
            // Las capas de afuera giran más lento; una sí y otra no, al revés
            val shellRates = DoubleArray(shells.size) { k -> (if (k % 2 == 0) 1.0 else -1.0) / Math.pow(k + 1.0, 0.6) }
            val orbit = Stroke(width = 1.2f * density)
            onDrawBehind {
                val excited = excitedNow.value
                val turn = spin.at(clock.value, if (excited) 0.9f else 0.25f)
                drawCircle(glow, rNucleus * 3.2f, c, alpha = if (excited) 1f else 0.5f)
                val shown = (z * formedNow.value).roundToInt()
                var used = 0
                for (k in shells.indices) {
                    val count = shells[k]
                    val r = radii[k]
                    drawCircle(OrbitColor, r, c, alpha = if (excited) 0.16f else 0.09f, style = orbit)
                    val base = ((turn * shellRates[k]) % TAU).toFloat() + k * 0.7f
                    // Electrones más chicos en las capas llenas para que no se encimen
                    val er = rMax * (0.06f - count * 0.0012f).coerceAtLeast(0.022f)
                    for (i in 0 until count) {
                        val a = base + i * 2 * PI.toFloat() / count
                        val p = Offset(c.x + cos(a) * r, c.y + sin(a) * r)
                        if (used++ < shown) {
                            if (excited) drawCircle(ElectronGlow, er * 1.8f, p, alpha = 0.2f)
                            drawCircle(if (excited) ElectronBright else ElectronDim, er, p)
                        } else {
                            drawCircle(OrbitColor, er * 0.8f, p, alpha = 0.22f, style = orbit)
                        }
                    }
                }
                for (n in nucleons) drawCircle(n.brush, n.radius, n.center)
            }
        },
    )
}

/** Núcleo grande en los ligeros (si no, el hidrógeno se ve vacío) y un poco menor en los pesados. */
private fun nucleusRadius(z: Int, rMax: Float): Float = rMax * (0.17f - 0.055f * min(1f, (z - 1) / 36f))

private class Nucleon(val center: Offset, val radius: Float, val brush: Brush)

/** Protones y neutrones apretados (una muestra de hasta 46), siempre en el mismo lugar. */
private fun nucleons(z: Int, rNucleus: Float, center: Offset): List<Nucleon> {
    val count = if (z == 1) 1 else min(2 * z, 46)
    val r = if (count == 1) rNucleus * 0.8f else rNucleus * (0.75f / sqrt(count.toFloat())).coerceIn(0.3f, 0.6f)
    val spread = if (count == 1) 0f else (rNucleus - r) * 0.95f
    val random = Random(z * 7)
    return List(count) { i ->
        val a = random.nextFloat() * 2 * PI.toFloat()
        val d = sqrt(random.nextFloat()) * spread
        val p = Offset(center.x + cos(a) * d, center.y + sin(a) * d)
        val proton = i % 2 == 0
        val brush = Brush.radialGradient(
            listOf(if (proton) ProtonLight else NeutronLight, if (proton) ProtonDark else NeutronDark),
            Offset(p.x - r * 0.3f, p.y - r * 0.3f),
            r * 1.3f,
        )
        Nucleon(p, r, brush)
    }.sortedBy { it.center.y }
}

// ---------- Nube ----------

/**
 * Nubes ya calculadas: tardan decenas de milisegundos, se guardan las últimas. Dos vistas que piden
 * la misma a la vez esperan un solo cálculo, que termina aunque la vista que lo pidió se vaya.
 */
private object CloudCache {
    private val cache = LruCache<Int, OrbitalCloud>(6)
    private val pending = HashMap<Int, Deferred<OrbitalCloud>>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun peek(z: Int): OrbitalCloud? = cache.get(z)

    suspend fun get(z: Int): OrbitalCloud {
        cache.get(z)?.let { return it }
        val job = synchronized(pending) {
            cache.get(z)?.let { return it }
            pending.getOrPut(z) {
                scope.async {
                    try {
                        OrbitalSampler.cloud(z, POINTS_PER_ORBITAL).also { cache.put(z, it) }
                    } finally {
                        synchronized(pending) { pending.remove(z) }
                    }
                }
            }
        }
        return job.await()
    }
}

private class Halo(val radius: Float, val brush: Brush)

@Composable
private fun CloudAtom(z: Int, color: Color, formed: Float, excited: Boolean, clock: State<Double>, modifier: Modifier) {
    // Si ya está en caché se ve desde el primer cuadro. Si no, se calcula; se guarda con su número
    // porque produceState no se vacía al cambiar de elemento y no debe verse la nube del anterior
    val cached = remember(z) { CloudCache.peek(z) }
    val loaded by produceState<Pair<Int, OrbitalCloud>?>(null, z) { if (cached == null) value = z to CloudCache.get(z) }
    val cloud = cached ?: loaded?.takeIf { it.first == z }?.second
    val formedNow = rememberUpdatedState(formed)
    val excitedNow = rememberUpdatedState(excited)
    val sway = remember { Phase() }
    val flicker = remember { Phase() }
    // Puntos por nivel de brillo: drawPoints pinta todos los de un mismo color de una vez
    val buffers = remember { Array(LEVELS) { FloatArray(POINTS_PER_ORBITAL * 2) } }
    val counts = remember { IntArray(LEVELS) }
    val paint = remember {
        Paint().apply {
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) blendMode = BlendMode.PLUS else xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
    }
    Box(
        modifier
            // La suma de luz se hace en su propia capa (sobre transparente) y luego se pone encima
            // del fondo, sea claro u oscuro; lo que sale del 95 % de la nube se recorta
            .graphicsLayer {
                clip = true
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                if (size.minDimension <= 0f || cloud == null) return@drawWithCache onDrawBehind { }
                val rMax = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                val scale = rMax * 0.92f / cloud.radius95
                val dotRadius = min(4.5f * density, rMax * 0.1f)
                val dot = Brush.radialGradient(listOf(Color.White, color.copy(alpha = 0f)), c, dotRadius)
                // Capas internas: halos difusos a la escala n² (como el radio de Bohr)
                val halos = List(cloud.subshell.n - 1) { k ->
                    val r = min(rMax * 0.8f, scale * 1.5f * (k + 1) * (k + 1)) * 1.25f
                    Halo(r, Brush.radialGradient(0.5f to Color.Transparent, 0.75f to HaloColor, 1f to Color.Transparent, center = c, radius = r))
                }
                // Con suma de luz, el brillo de cada punto va según cuántos caen por área (en dp², pues
                // el punto también mide en dp): si no, en un visor chico la nube se quema y en uno
                // grande se pierde
                val radiusDp = rMax * 0.92f / density
                val perPoint = (CLOUD_EXPOSURE * radiusDp * radiusDp / (cloud.orbitals[0].size / OrbitalCloud.STRIDE)).coerceIn(0.08f, 0.9f)
                paint.strokeWidth = 1.8f * density
                onDrawBehind {
                    val t = clock.value
                    val formed = formedNow.value
                    val excited = excitedNow.value
                    val yaw = 0.55f * sin((sway.at(t, if (excited) 0.5f else 0.18f) % TAU).toFloat())
                    val flick = (flicker.at(t, if (excited) 6f else 2f) % TAU).toFloat()
                    if (formed > 0f) {
                        val haloAlpha = (if (excited) 0.10f else 0.05f) * min(1f, formed * 1.6f)
                        for (h in halos) drawCircle(h.brush, h.radius, c, alpha = haloAlpha)
                        val k = cloud.orbitals.size
                        val cur = cloudOrbitalIndex(t, k)
                        val fade = cloudFade(t, k)
                        val view = CloudView(c, scale, cloud.radius95, yaw, flick, formed, perPoint * if (excited) 1f else 0.6f, color)
                        if (fade < 1f) drawLayer(cloud.orbitals[(cur + k - 1) % k], 1f - fade, view, buffers, counts, paint)
                        drawLayer(cloud.orbitals[cur], fade, view, buffers, counts, paint)
                    }
                    drawCircle(dot, dotRadius, c)
                }
            },
    )
}

/** Lo que es igual para todos los puntos de un cuadro. */
private class CloudView(
    val center: Offset, val scale: Float, val radius95: Float, yaw: Float, val flick: Float,
    val formed: Float, val brightness: Float, val color: Color,
) {
    val cy = cos(yaw)
    val sy = sin(yaw)
}

private val TILT_COS = cos(0.28f)
private val TILT_SIN = sin(0.28f)

/** Un orbital: proyecta sus puntos con vaivén e inclinación y los pinta por niveles de brillo. */
private fun DrawScope.drawLayer(pts: FloatArray, weight: Float, v: CloudView, buffers: Array<FloatArray>, counts: IntArray, paint: Paint) {
    if (weight <= 0.01f) return
    counts.fill(0)
    for (i in pts.indices step OrbitalCloud.STRIDE) {
        val h = pts[i + 3]
        if (h >= v.formed) continue
        val x = pts[i]; val y = pts[i + 1]; val z = pts[i + 2]
        val x1 = x * v.cy + y * v.sy
        val y1 = -x * v.sy + y * v.cy
        val y2 = y1 * TILT_COS - z * TILT_SIN
        val z2 = y1 * TILT_SIN + z * TILT_COS
        // Lo de atrás, más tenue; cada punto titila a su ritmo
        val depth = 0.55f + 0.45f * (y2 / v.radius95).coerceIn(-1f, 1f)
        val twinkle = 0.65f + 0.35f * sin(v.flick + h * 97f)
        val level = ((depth * twinkle) * LEVELS).toInt().coerceIn(0, LEVELS - 1)
        val buf = buffers[level]
        val n = counts[level]
        buf[n] = v.center.x + x1 * v.scale
        buf[n + 1] = v.center.y - z2 * v.scale
        counts[level] = n + 2
    }
    drawIntoCanvas { canvas ->
        for (level in 0 until LEVELS) {
            if (counts[level] == 0) continue
            val alpha = v.brightness * (level + 0.5f) / LEVELS * weight
            paint.color = v.color.copy(alpha = alpha.coerceIn(0f, 1f)).toArgb()
            canvas.nativeCanvas.drawPoints(buffers[level], 0, counts[level], paint)
        }
    }
}

private const val POINTS_PER_ORBITAL = 2_500

/** Brillo de la nube por punto y por área (en dp²), ajustado a ojo. */
private const val CLOUD_EXPOSURE = 0.55f

/** Niveles de brillo con que se agrupan los puntos para dibujarlos. */
private const val LEVELS = 6

/** Segundos que se queda cada orbital de la nube y cuánto dura el fundido al siguiente. */
const val ORBITAL_SECONDS = 4.5
private const val FADE_SECONDS = 0.9

private val OrbitColor = Color(0xFFCFE3FF)
private val ElectronBright = Color(0xFFD8ECFF)
private val ElectronDim = Color(0xFF8FB2D6)
private val ElectronGlow = Color(0xFF9FD0FF)
private val HaloColor = Color(0x339FD0FF)
private val ProtonLight = Color(0xFFFF9A8A)
private val ProtonDark = Color(0xFFB8322A)
private val NeutronLight = Color(0xFFE9EEF2)
private val NeutronDark = Color(0xFF6B7480)
