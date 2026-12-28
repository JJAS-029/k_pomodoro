## Estado de cada hallazgo anterior

| # | ¿Resuelto? | Evidencia |
|---|---|---|
| 1 | Sí | `AtomView.kt` › `BohrAtom` (L151), `CloudAtom` (L268, L272): salida temprana con `size.minDimension <= 0f` (y `cloud == null`); `dotRadius` acotado con `min(4.5f * density, rMax * 0.1f)`. Todos los radios pasados a `Brush.radialGradient` son `> 0f`. |
| 2 | Sí | `AtomView.kt` › `cloudFade` (L117–121), `CloudAtom` (L298–301); `AtomViewTest.kt` › `stillCloudShowsTheFirstOrbitalWhole`, `laterOrbitalsFadeIn`: para `slot < 1f` (`t < 4.5 s`) devuelve `1f` y el orbital previo solo se dibuja si `fade < 1f`, sin saltos en múltiplos de `4.5 s`. |
| 3 | Sí | `AtomView.kt` › `CloudAtom` (L282–283, L372): `radiusDp = rMax * 0.92f / density` calcula `perPoint` en `dp²` (independiente de `density`) con `CLOUD_EXPOSURE = 0.55f`. |
| 4 | Sí | `AtomView.kt` › `CloudAtom` (L265): añade `.clipToBounds()` al `Box` de la nube. |
| 5 | Sí | `AtomView.kt` › `CloudAtom` (L273–284, L300–301), `drawLayer` (L319–349): `dot`, `halos`, `perPoint` y `pointWidth` se precalculan en `drawWithCache`; `drawLayer` se llama una o dos veces sin `List` ni `Pair` por cuadro. |
| 6 | Sí | `AtomView.kt` › `BohrAtom` (L146–148, L164, L167), `CloudAtom` (L247–248, L287–288): `formed` y `excited` usan `rememberUpdatedState` y su `.value` solo se lee en `onDrawBehind` (requiere *strong skipping* habilitado en el compilador de Compose para memoizar las lambdas de `drawWithCache` que capturan `shells`, `Phase`, `buffers`, `counts` y `paint`; configuración Gradle sin verificar). |
| 7 | Sí | `AtomView.kt` › `CloudCache` (L215–238): deduplica peticiones concurrentes por `z` en `pending` con `synchronized` y `scope.async` (`SupervisorJob() + Dispatchers.Default`); `pending.remove(z)` corre en `finally` (sin fugas tras error) y el `return it` dentro de `synchronized` + `let` (ambas `inline`) ejecuta `monitorexit` en su `finally`. |
| 8 | Parcial | `AtomView.kt` › `Phase` (L128–137), `BohrAtom` (L149, L165), `CloudAtom` (L249–250, L289–290): `Phase` elimina el salto de ángulo al cambiar `excited` y acota `dt` a `0.25 s`. En cambio, `FrameRate.kt` › `rememberAnimationClock` (L79, L89) mantiene `mutableFloatStateOf` (`State<Float>`): dividir en `Double` y truncar de inmediato con `.toFloat()` conserva la pérdida de precisión tras horas. |
| 9 | Sí | `AtomView.kt` › `CloudAtom` (L266): 9.2 resuelto aislando la mezcla aditiva con `graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }` (la suma se realiza sobre transparente y luego se compone con `SrcOver`). 9.1 (puntos redondos en API 26–27) aceptado explícitamente en `brief.md`. |
| 10 | Sí | `AtomView.kt` › `CloudAtom` (L291), `drawLayer` (L324): con `formed <= 0f` no dibuja halos ni llama a `drawLayer`, y el filtro usa `if (h >= v.formed) continue`. |
| 11 | Sí | `AtomPreviewCard.kt` › `AtomPreviewCard` (L58–61, L74, L92): el `Box` del visor usa `.clearAndSetSemantics { }` y el `Text` contiguo usa `Modifier.semantics { contentDescription = spoken }` sin superíndices ni separador `·`. |
| 12 | Parcial | `AtomView.kt` › `CloudAtom` (L245–246, L252), `AtomView` (L75); `AtomPreviewCard.kt` › `AtomPreviewCard` (L77): el búfer pasa a `POINTS_PER_ORBITAL * 2`, `produceState` inicializa con `CloudCache.peek(z)` al montarse y `key(style)` reinicia el reloj en la tarjeta. Pero `produceState` ignora `initialValue` al cambiar `z` en una instancia ya montada (1 cuadro vacío aunque haya acierto en caché) y `AtomView` no reinicia el reloj interno al cambiar `style` fuera de `AtomPreviewCard`. |

## Problemas nuevos

1. **Severidad**: 🟡 Riesgo
   - **Dónde**: `FrameRate.kt` › `rememberAnimationClock` (L78–95) y `AtomView.kt` › `Phase.at` (L132–136)
   - **Problema**: Aunque `(now - start) / 1_000_000_000.0` divide en `Double`, la línea 89 convierte el resultado a `Float`, lo suma a `offset: Float` y lo guarda en `mutableFloatStateOf(0f)` (`State<Float>`). Cuando el proceso acumula horas, el `ulp` de `seconds.floatValue` sigue creciendo (`15.6 ms` a ~36 h, `31.25 ms` a ~72.8 h, `62.5 ms` a ~145.6 h). A 30 fps (`33.3 ms`), `Phase.at(t, rate)` pasa a recibir `t - lastT == 0f` en un cuadro (imagen congelada) y un salto doble en el siguiente; si `ulp` superara `0.25 s`, `coerceIn(0f, MAX_STEP_SECONDS)` recortaría cada avance y frenaría la rotación.
   - **Recomendación**: Almacenar los segundos en `mutableDoubleStateOf(0.0)`, exponer `State<Double>` desde `rememberAnimationClock` / `rememberAtomClock`, y aceptar `t: Double` en `Phase.at`, `cloudOrbitalIndex` y `cloudFade`.

2. **Severidad**: 🟡 Riesgo
   - **Dónde**: `AtomView.kt` › `CloudAtom` (L245–246)
   - **Problema**: `produceState(CloudCache.peek(z)?.let { z to it }, z)` internamente hace `remember { mutableStateOf(initialValue) }` sin clave `z`, por lo que solo usa `initialValue` en la primera composición:
     1. Si `CloudAtom` permanece montado y `atomicNumber` cambia de `z1` a `z2` con `z2` ya presente en `CloudCache`, `loaded` conserva `z1 to cloud1` en esa composición, `cloud` pasa a `null`, `drawWithCache` se invalida a un dibujo vacío (parpadeo de 1 cuadro) y se vuelve a reconstruir al siguiente cuadro tras ejecutarse `LaunchedEffect(z)`.
     2. Además, en cada recomposición de `CloudAtom` (p. ej. cada vez que avanza `formed` en el temporizador del paso 3), `CloudCache.peek(z)?.let { z to it }` se evalúa igualmente en cada llamada (adquiere el lock de `LruCache` y crea un `Pair`) para que `produceState` lo descarte.
   - **Recomendación**: Leer la caché memorizada por `z` y usarla de forma inmediata antes de recurrir a `produceState`:
     `val cached = remember(z) { CloudCache.peek(z) }`
     `val loaded by produceState(cached?.let { z to it }, z) { if (cached == null) value = z to CloudCache.get(z) }`
     `val cloud = cached ?: loaded?.takeIf { it.first == z }?.second`

3. **Severidad**: 🟢 Menor
   - **Dónde**: `AtomView.kt` › `CloudAtom` (L265–266)
   - **Problema**: `.clipToBounds()` en Compose equivale a `.graphicsLayer(clip = true)`. Encadenarlo con `.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }` crea dos modificadores `GraphicsLayerModifier` (dos `RenderNode`) en lugar de uno para la misma vista animada a 30 fps.
   - **Recomendación**: Combinar ambos en un único `.graphicsLayer { clip = true; compositingStrategy = CompositingStrategy.Offscreen }`.

4. **Severidad**: 🟢 Menor
   - **Dónde**: `AtomView.kt` › `AtomView` (L68–80)
   - **Problema**: El reinicio del reloj al cambiar entre `BOHR` y `CLOUD` se puso únicamente en `AtomPreviewCard.kt` (L77) mediante `key(style)`. Si el paso 3 (o cualquier otro llamador) usa `AtomView` sin `clock` externo ni `key(style)` y alterna `style`, el reloj de `AtomView` sigue corriendo con `t > 0` y la nube vuelve a abrirse en un orbital o fundido intermedio.
   - **Recomendación**: Aceptar `clock: State<Float>? = null` (o `State<Double>?`) en `AtomView` y resolver el reloj interno con `clock ?: key(style) { rememberAtomClock(animate) }` para garantizar el reinicio en cualquier pantalla.

5. **Severidad**: 🟢 Menor
   - **Dónde**: `AtomView.kt` › `CloudAtom` (L284, L299)
   - **Problema**: `paint.strokeWidth = pointWidth` se asigna dentro de `onDrawBehind` en cada cuadro (llamada JNI `Paint.setStrokeWidth` a 30 fps), aunque `pointWidth` (`1.8f * density`) es constante mientras no se invalide `drawWithCache`.
   - **Recomendación**: Mover `paint.strokeWidth = pointWidth` al bloque `drawWithCache`, justo después de calcular `pointWidth` (L284).
