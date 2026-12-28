# Lab Pomodoro 1.13 · Paso 2 del "reloj de materia": verificación de correcciones

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).

App Android (Kotlin, Jetpack Compose, minSdk 26). `AtomView.kt` dibuja un átomo animado (modelo de
Bohr o nube de puntos del orbital de valencia); `AtomPreviewCard.kt` lo muestra en la ficha de un
elemento. En el paso 3 irá también, en grande, en la pantalla del temporizador (30 fps, 25 min).
Una revisión anterior (`informe_anterior.md`) encontró 12 problemas. Se corrigieron así:
- #1: `drawWithCache` sale temprano si `size.minDimension <= 0f` (Bohr y nube); en la nube, también
  si aún no hay nube; el punto central usa `min(4.5 dp, rMax · 0.1)`.
- #2: nueva `cloudFade(t, k)`: en la primera ranura (t < 4.5 s) el orbital 0 se ve completo; el
  orbital anterior solo se dibuja si `fade < 1`.
- #3: brillo por punto calculado en dp² (`radiusDp = rMax · 0.92 / density`), `CLOUD_EXPOSURE`
  recalibrado.
- #4, #9.2: la nube lleva `clipToBounds()` y `graphicsLayer { compositingStrategy = Offscreen }`
  (la suma de luz se hace en su capa y luego se compone sobre cualquier fondo). #9.1 (puntos
  redondos en API 26–27) se acepta: si salen cuadrados, solo cambia la estética.
- #5: halos y pinceles precalculados en `drawWithCache`; sin listas ni `Pair` por cuadro
  (`drawLayer` se llama una o dos veces; `CloudView` es un objeto por cuadro).
- #6: `formed` y `excited` con `rememberUpdatedState`, leídos solo en `onDrawBehind`.
- #7: `CloudCache` deduplica peticiones con un mapa de `Deferred` en un scope propio; `peek`.
- #8: `rememberAnimationClock` divide en `Double`; nueva clase `Phase` que acumula el ángulo con
  `dt · velocidad` (dt acotado a 0.25 s) para que al cambiar de velocidad no salte.
- #10: `h >= formed` y nada de puntos ni halos si `formed <= 0`.
- #11: el visor es decorativo (`clearAndSetSemantics {}`); el texto lleva `contentDescription` sin
  superíndices.
- #12: búfer de `POINTS_PER_ORBITAL * 2`; `produceState` arranca con `CloudCache.peek(z)`;
  `key(style)` reinicia el reloj al cambiar de estilo en la tarjeta.
Pruebas nuevas de `cloudFade`. Todas pasan (154) y la app compila.

## Qué buscar
1. Si cada corrección resuelve de verdad el problema, sin crear otro (por ejemplo: `Phase`
   compartida entre llamadas que la avanzan dos veces por cuadro, `return` dentro de
   `synchronized` en `CloudCache.get`, `Deferred` que queda en el mapa tras un error o cancelación,
   `drawWithCache` que no se reconstruye cuando llega la nube, capa offscreen que corta o cuesta
   demasiado, `cloudFade` con saltos en los múltiplos de 4.5 s).
2. Errores nuevos en el código cambiado.

## Qué NO reportar
- Estilo, nombres, comentarios en español. Ajustes estéticos. `OrbitalSampler.kt` (solo referencia).
