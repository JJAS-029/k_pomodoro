## Hallazgos

1. **Severidad**: 🔴 Error
   - **Dónde**: `AtomView.kt` › `BohrAtom`, `nucleons`, `CloudAtom`
   - **Problema**: Si el `Box` recibe `size.width == 0f` o `size.height == 0f` (primer paso de layout, contenedor colapsado o animación desde `0.dp`), `rMax` vale `0f`. Eso pasa `radius = 0f` a `Brush.radialGradient` en `glow` (`rNucleus * 3.2f`), en cada nucleón (`r * 1.3f`) y en los halos de `CloudAtom` (`r * 1.25f`). Al crear el shader, `android.graphics.RadialGradient` lanza `IllegalArgumentException("radius must be > 0")`.
   - **Recomendación**: Al inicio de `drawWithCache` en `BohrAtom` y `CloudAtom`, salir temprano cuando no haya área dibujable:
     `if (size.minDimension <= 0f) return@drawWithCache onDrawBehind {}`
     (y en `CloudAtom`, omitir cada halo si `r <= 0f`).

2. **Severidad**: 🔴 Error
   - **Dónde**: `AtomView.kt` › `drawOrbitals`, `cloudOrbitalIndex`
   - **Problema**: Para cualquier elemento con más de un orbital ocupado (`k > 1`), cuando `t == 0f`, `cloudOrbitalIndex(0f, k)` devuelve `0`, pero `fade` en `drawOrbitals` vale `0f`, por lo que `layers` dibuja `data.orbitals[k - 1]` con peso `1f` y omite `data.orbitals[0]` (`weight = 0f`). Con `animate = false` (elementos no descubiertos en `ElementDetail`, ventana flotante o `LocalReduceMotion = true`), la vista queda congelada en el último orbital en vez del primero y contradice cualquier etiqueta basada en `cloudOrbitalIndex`. Con `animate = true`, la nube arranca mostrando el último orbital y fundiéndolo al `0` durante los primeros `0.9 s`.
   - **Recomendación**: No aplicar fundido durante el primer intervalo (`t < ORBITAL_SECONDS`):
     `val slot = t / ORBITAL_SECONDS`
     `val fade = if (k > 1 && t >= ORBITAL_SECONDS) min(1f, (slot - floor(slot)) * ORBITAL_SECONDS / FADE_SECONDS) else 1f`

3. **Severidad**: 🔴 Error
   - **Dónde**: `AtomView.kt` › `drawOrbitals`
   - **Problema**: Al sustituir `scale = rMax * 0.92f / data.radius95` en `perPoint`, la expresión `scale * scale * data.radius95 * data.radius95` se reduce a `(rMax * 0.92f)²` en **píxeles²**. Como `paint.strokeWidth = 1.8f * density` escala el área de cada punto con `density²`, el solapamiento real de puntos depende del área en `dp²`, no en `px²`. Para el mismo visor de `100.dp` en `AtomPreviewCard`, `perPoint` vale `0.08f` (piso) en `mdpi` (`density = 1`), `0.61f` en `xxhdpi` (`density = 3`) y satura `0.9f` (techo) en `xxxhdpi` (`density = 4`, más de 11× más brillante). En el visor grande del paso 3 (`~240.dp`), `perPoint` alcanza el techo `0.9f` desde `xhdpi`, anulando la compensación por área y quemando las zonas densas hacia blanco.
   - **Recomendación**: Calcular la compensación en `dp²` dividiendo por `density * density` (y reajustar `CLOUD_EXPOSURE` respecto a la densidad usada al calibrarlo):
     `val rDp = rMax * 0.92f / density`
     `val perPoint = (CLOUD_EXPOSURE_DP * rDp * rDp / (data.orbitals[0].size / OrbitalCloud.STRIDE)).coerceIn(0.08f, 0.9f)`

4. **Severidad**: 🟡 Riesgo
   - **Dónde**: `AtomView.kt` › `CloudAtom`, `drawOrbitals`
   - **Problema**: `scale` encaja en `0.92 * rMax` el radio `radius95`, por lo que el 5 % exterior de los puntos se extiende mucho más allá (p. ej. en hidrógeno `1s`, `radius95 ≈ 3.15` mientras decenas de puntos alcanzan `4.2–6`, llegando a `1.2–1.75 × rMax`). `AtomPreviewCard` recorta mediante un `Box` externo con `.clip(...)`, pero `AtomView` no recorta su lienzo: al montarlo directamente en la pantalla del temporizador o en ventana flotante (paso 3), esos puntos se dibujarán fuera de sus límites sobre otros controles.
   - **Recomendación**: Añadir `.clipToBounds()` al `Box` de `CloudAtom` (o envolver `drawOrbitals` en `clipRect { ... }`).

5. **Severidad**: 🟡 Riesgo
   - **Dónde**: `AtomView.kt` › `CloudAtom`, `drawOrbitals`
   - **Problema**: Dentro de `onDrawBehind` (30 fps durante 25 min = 45 000 cuadros), `CloudAtom` instancia hasta 6 `Brush.radialGradient` por cuadro para los halos internos (p. ej. en Z = 118 con `subshell.n = 7` son 270 000 shaders por sesión), aunque sus radios y degradados no dependen de `t`. Además, `drawOrbitals` asigna una `List` y `Pair<FloatArray, Float>` (con boxing de `Float`) en cada cuadro.
   - **Recomendación**: Precalcular los halos (`List<Pair<Float, Brush>>`) en `drawWithCache` cuando `cloud != null` (fuera de `onDrawBehind`), y reemplazar `layers = listOf(...)` por una función auxiliar `drawLayer(pts, weight)` invocada directamente una o dos veces sin colecciones intermedias.

6. **Severidad**: 🟡 Riesgo
   - **Dónde**: `AtomView.kt` › `BohrAtom`, `CloudAtom`
   - **Problema**: `formed` y `excited` se capturan directamente en la lambda de `drawWithCache`. En el paso 3, cada vez que avanza `formed` durante el temporizador se invalida toda la caché de `drawWithCache`: en `BohrAtom` reconstruye `Random`, hasta 46 objetos `Nucleon` con sus 46 `Brush.radialGradient`, los ordena, y vuelve a crear `glow`, `radii` y `Stroke`.
   - **Recomendación**: Mantener `val formedState = rememberUpdatedState(formed)` y `val excitedState = rememberUpdatedState(excited)` fuera de `drawWithCache` y leer `.value` solo dentro de `onDrawBehind` (o recibir `formed` como `State<Float>` / `() -> Float` en `AtomView`, igual que `clock`, para evitar también recomposiciones).

7. **Severidad**: 🟡 Riesgo
   - **Dónde**: `AtomView.kt` › `CloudCache.get`
   - **Problema**: Aunque `LruCache.get`/`put` es sincronizado, el patrón `cache.get(z) ?: withContext(...)` no deduplica cálculos en vuelo. Si dos vistas solicitan el mismo `z` a la vez (p. ej. temporizador y ventana flotante/vista previa en el paso 3), ambas ejecutan `OrbitalSampler.cloud(z, 2500)` en paralelo. Además, al cambiar rápido de elemento, las corutinas canceladas siguen consumiendo CPU hasta terminar el bucle no cancelable de `OrbitalSampler.cloud` y luego descartan el resultado antes de llegar a `.also { cache.put(z, it) }`.
   - **Recomendación**: Deduplicar peticiones concurrentes por `z` con un mapa sincronizado de `Deferred<OrbitalCloud>` ejecutados en un scope compartido de `CloudCache` (`SupervisorJob() + Dispatchers.Default`), guardando el resultado en `LruCache` al completarse y retirando la entrada en vuelo en `finally`.

8. **Severidad**: 🟡 Riesgo
   - **Dónde**: `FrameRate.kt` › `rememberAnimationClock` y `AtomView.kt` › `BohrAtom`, `drawOrbitals`
   - **Problema**:
     1. `(now - start) / 1_000_000_000f` convierte `Long` (nanosegundos) a `Float` antes de dividir y acumula el tiempo en `MutableFloatState`. Si el proceso permanece vivo horas entre sesiones, `t * 6f` (titileo) pierde precisión gradualmente y hacia ~72 h (`t ≈ 262 144 s`) el `ulp` de `Float` alcanza `31.25 ms` (un cuadro completo a 30 fps), causando tirones.
     2. Al cambiar `excited` entre enfoque y descanso en el paso 3 (con `t` grande, p. ej. `1500 s`), multiplicar `t` por la nueva velocidad (`0.9f` vs `0.25f` en `BohrAtom`; `0.5f` vs `0.18f` y `6f` vs `2f` en `drawOrbitals`) provoca un salto instantáneo de ángulo en los electrones y en la rotación 3D de la nube.
   - **Recomendación**: Calcular la diferencia en `Double` (`(now - start) / 1_000_000_000.0`) y exponer `State<Double>` (o integrar fase con `dt * speed` entre cuadros acotando `dt`, lo que elimina tanto la pérdida de precisión tras horas como el salto al alternar `excited`).

9. **Severidad**: 🟡 Riesgo
   - **Dónde**: `AtomView.kt` › `CloudAtom`, `drawOrbitals`
   - **Problema**:
     1. En API 26–27 (HWUI OpenGLRenderer anterior al pipeline Skia por defecto en API 28), `Canvas.drawPoints` acelerado por hardware tenía diferencias conocidas con `Paint.Cap.ROUND` (dibujando puntos cuadrados en lugar de redondos en ciertas implementaciones; sin verificar en dispositivo/emulador API 26–27).
     2. `BlendMode.PLUS` / `PorterDuff.Mode.ADD` suma directamente sobre el lienzo del padre porque `AtomView` no pinta fondo propio ni usa capa aislada: sobre un fondo claro o una ventana flotante translúcida clara (paso 3), la mezcla aditiva satura a blanco y vuelve la nube casi invisible.
   - **Recomendación**: Probar `drawPoints` con `PorterDuff.Mode.ADD` y `Cap.ROUND` en un emulador API 26–27 con aceleración por hardware, y exigir o incluir un fondo oscuro opaco detrás de `AtomView` cuando `style == AtomStyle.CLOUD` (o aislar con `CompositingStrategy.Offscreen` si se compone sobre superficies semitransparentes).

10. **Severidad**: 🟢 Menor
    - **Dónde**: `AtomView.kt` › `CloudAtom`, `drawOrbitals`
    - **Problema**: Como `OrbitalSampler` genera `h` en `[0f, 1f)`, un punto con `h == 0f` pasa el filtro `if (h > formed) continue` aun cuando `formed == 0f`. Además, con `formed == 0f` se recorren igualmente todos los puntos de cada capa y se dibujan todos los halos con `alpha = 0f`.
    - **Recomendación**: Salir temprano cuando `formed <= 0f` (en los halos y al inicio de `drawOrbitals`) y usar `if (h >= formed) continue` (como `h < 1f`, con `formed == 1f` siguen mostrándose todos los puntos).

11. **Severidad**: 🟢 Menor
    - **Dónde**: `AtomPreviewCard.kt` › `AtomPreviewCard`
    - **Problema**: El `Box` del visor establece `.clearAndSetSemantics { contentDescription = detail }`, exactamente la misma cadena que el `Text(detail)` contiguo, haciendo que TalkBack anuncie dos veces seguidas las capas o el orbital de valencia. Además, en modo nube `detail` incluye superíndices Unicode (`¹⁰`, `¹⁴`) que varios lectores de pantalla verbalizan dígito a dígito.
    - **Recomendación**: Marcar el `Box` del visor como decorativo con `.clearAndSetSemantics {}` (ya que el texto contiguo transmite la información) o asignarle una descripción distinta propia del gráfico.

12. **Severidad**: 🟢 Menor
    - **Dónde**: `AtomView.kt` › `CloudAtom`, `AtomView`
    - **Problema**:
      1. `buffers` reserva `POINTS_PER_ORBITAL * 2 * 2` floats por nivel (`240 KB`), el doble de lo necesario porque `counts.fill(0)` se ejecuta en cada capa dentro de `drawOrbitals` (máximo real: `POINTS_PER_ORBITAL * 2` = `120 KB`).
      2. `produceState` parte siempre de `null`, produciendo un parpadeo de 1 cuadro vacío incluso cuando la nube ya está en `CloudCache` (al alternar Bohr ↔ Nube o volver a un elemento cacheado).
      3. Como `rememberAtomClock` vive en `AtomView`, al pasar varios segundos en Bohr y cambiar a Nube en `AtomPreviewCard`, la nube comienza en `t > 0` (en un orbital intermedio o en medio de un fundido en vez del orbital `0`).
    - **Recomendación**: Ajustar el tamaño del búfer a `POINTS_PER_ORBITAL * 2`, añadir `CloudCache.peek(z)` para inicializar `produceState` sin cuadro vacío en aciertos de caché, y reiniciar el reloj al cambiar entre Bohr y Nube cuando `clock` no se pase desde fuera.

## Pruebas que faltan

1. **Transición y borde `t = 0` de la nube**: probar `cloudOrbitalIndex` y el cálculo de capas/pesos de fundido en `t = 0f`, `t = FADE_SECONDS / 2`, `t = ORBITAL_SECONDS`, `t = ORBITAL_SECONDS * k`, tiempos negativos y grandes (`t > 100_000f`), verificando que en `t = 0f` el orbital visible es el `0` con peso `1f` y no hay saltos en los múltiplos de `ORBITAL_SECONDS`.
2. **Dibujo de `AtomView` en casos límite (prueba instrumentada / Compose UI)**: renderizar `Bohr` y `Cloud` con `Z = 1` y `Z = 118`, `formed = 0f`, `0.5f` y `1f`, `excited = true` y `false`, y tamaños `0.dp × 0.dp` y `24.dp × 24.dp`, comprobando ausencia de excepciones (`RadialGradient`, índices de `buffers`).
3. **Reloj, `LocalReduceMotion` y recomposiciones**: verificar que `rememberAtomClock` no avanza ni solicita cuadros cuando `animate = false` o `LocalReduceMotion.current == true`, que al pausar y reanudar continúa desde el valor detenido, y que avanzar `clock` no dispara recomposiciones de `AtomView`.
4. **Concurrencia y cambio de elemento en `CloudCache` / `CloudAtom`**: invocar `CloudCache.get(z)` desde varias corutinas simultáneas para el mismo `z` y cambiar `atomicNumber` mientras carga en `CloudAtom`, comprobando que no se muestra la nube del elemento previo ni se duplica el cálculo.
5. **Interacción y semántica de `AtomPreviewCard`**: comprobar el cambio entre Bohr y Nube, la presencia/ausencia del sufijo Pro según `isPro`, que `animate = false` (elemento no descubierto) mantiene la vista fija y que TalkBack no recibe nodos duplicados con el mismo texto `detail`.

## Lo que está bien

- **Aislamiento de la fase de dibujo**: `clock` se pasa como `State<Float>` y `clock.value` se lee únicamente dentro de `onDrawBehind` en `BohrAtom` y `CloudAtom`, evitando recomposiciones a 30 fps.
- **Protección contra carreras al cambiar de elemento**: `CloudAtom` guarda `z to cloud` en `produceState` y filtra con `takeIf { it.first == z }`, impidiendo mostrar la nube del elemento anterior mientras se calcula la nueva en `Dispatchers.Default`.
- **Renderizado por lotes sin asignaciones de puntos**: agrupar los 2 500 puntos en 6 niveles de brillo dentro de `FloatArray` reutilizados y dibujarlos con `nativeCanvas.drawPoints` evita crear miles de objetos por cuadro.
