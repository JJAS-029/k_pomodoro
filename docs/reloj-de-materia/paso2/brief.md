# Lab Pomodoro 1.13 · Paso 2 del "reloj de materia": brief para revisión de errores

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).

## 1. Contexto
App Android (Kotlin, Jetpack Compose, minSdk 26, targetSdk 36) de temporizador Pomodoro con tema de
química. La 1.13 añade un modo opcional en que el matraz del temporizador se cambia por un átomo
animado ("reloj de materia"). El paso 1 (ya revisado) dejó la lógica: `ElectronStructure.kt`
(capas y subnivel de valencia de los 118) y `OrbitalSampler.kt` (puntos que muestrean |ψ|² del
orbital de valencia, un juego por orbital ocupado; cada punto lleva x, y = profundidad, z, h ∈ [0,1)
para mostrar solo una fracción).

Este paso 2 agrega la vista y una vista previa:
- `AtomView.kt`: composable que dibuja el átomo en un `Box` con `drawWithCache`.
  - **Bohr**: núcleo (tamaño mayor en los ligeros), protones y neutrones fijos con semilla, capas
    con electrones que giran (sentido alterno por capa); `formed` 0..1 deja lugares vacíos.
  - **Nube**: la nube se calcula fuera del hilo principal (`CloudCache`, `LruCache` de 6) con
    `produceState`; se ve un orbital a la vez con fundido cada 4.5 s, vaivén 3D, profundidad y
    titileo; los puntos se agrupan en 6 niveles de brillo y se dibujan con `Canvas.drawPoints`
    nativo y mezcla aditiva (`BlendMode.PLUS` en API 29+, `PorterDuff.Mode.ADD` antes).
  - `excited` (enfoque/descanso) cambia velocidad y brillo; `animate` false o "reducir movimiento"
    (`LocalReduceMotion`) lo deja quieto.
  - `atomColor`: aclara colores muy oscuros (bisección en sRGB) para que brillen sobre fondo negro.
- `FrameRate.kt` › nueva `rememberAnimationClock`: segundos a 30 fps en la rejilla común de la app.
- `AtomPreviewCard.kt`: tarjeta "Su átomo" en la ficha del elemento, con selector Bohr / Nube
  (la nube se puede ver sin Pro; usarla en el temporizador será Pro en el paso 3).
- `LabScreen_ElementDetail_extracto.kt` y `cambios.diff`: dónde se inserta, `isPro` en `LabUi`, textos.
- `AtomViewTest.kt`: pruebas de las funciones puras. Todo compila; lint sin errores.

En el paso 3 la misma `AtomView` irá en la pantalla principal del temporizador (vista grande,
siempre visible, hasta 25 min seguidos, también en ventana flotante con `animate = false`).

## 2. Qué buscar
1. **Errores de dibujo o de lógica**: índices de los búferes de puntos (¿pueden desbordarse?),
   fundido entre orbitales (saltos, orbital equivocado, división por cero con 1 orbital), rotación
   y proyección, `formed` en 0 y en 1, Z = 1 y Z = 118, tamaños cero o muy chicos.
2. **Compose**: estado que no se reinicia al cambiar de elemento, recomposiciones por cuadro (el
   reloj debe leerse solo al dibujar), `drawWithCache` que captura valores viejos, `remember` sin
   la llave correcta, fugas o trabajo cuando la vista no está visible.
3. **Rendimiento** (para el paso 3, a 30 fps durante 25 min): asignaciones por cuadro, costo del
   bucle de puntos, `LruCache` y concurrencia de `CloudCache` (dos peticiones a la vez), precisión
   de `Float` en el reloj tras horas.
4. **Compatibilidad**: `Paint` nativo con `BlendMode`/`xfermode` en API 26–28 y en lienzos con
   aceleración por hardware; `drawPoints` con `strokeWidth` y `Cap.ROUND`.
5. **Accesibilidad**: descripción para TalkBack, reducir movimiento.
6. **Pruebas**: qué falta probar.

## 3. Qué NO reportar
- Estilo, nombres o comentarios en español.
- Ajustes estéticos (colores, tamaños) salvo que algo quede fuera de la vista o invisible.
- Lo ya revisado del paso 1 (`ElectronStructure.kt`, `OrbitalSampler.kt` van solo de referencia).
