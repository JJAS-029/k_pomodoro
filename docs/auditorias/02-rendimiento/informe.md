# Auditoría de rendimiento y batería — Lab Pomodoro 1.12

## Hallazgos

### 1. Ventana flotante (PiP) ejecuta el `VesselView` completo a 60 fps en segundo plano
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/ui/pip/PipScreen.kt:45-50`, `code/ui/components/VesselView.kt:154-164`, `mediciones.md:16`
- **Problema**: `PipScreen` reutiliza `Vessel` con `animate = !timer.isPaused`, lo que mantiene activo el bucle `withFrameNanos` a ~60 fps, la simulación de hasta 90 partículas y las 3 capas `Canvas` dentro de una ventana flotante pequeña mientras el usuario trabaja en otra app. En `mediciones.md:16` esto produce **605 cuadros / 10 s (~60 fps) y 32–44 % de CPU**, prácticamente igual que la app en primer plano (36–40 %). Afecta a cualquier usuario que use PiP en sesiones de 1–4 h.
- **Recomendación**: En `PipScreen`, pasar `vessel.copy(animate = false)` (o añadir un parámetro `lowPower = true` en `VesselView` que desactive `withFrameNanos` y partículas) para que el recipiente en PiP se redibuje solo cuando cambie el texto del reloj (1 vez/s) o cada varios segundos al variar `fill`. Si se quiere conservar algo de movimiento, limitar el bucle a ≤ 10 fps sin partículas ni `saveLayer`.
- **Impacto esperado**: Reducción en PiP de 605 cuadros / 10 s a ~10 cuadros / 10 s (1 fps del reloj) y de 32–44 % a < 3–4 % de CPU del proceso.
- **Esfuerzo estimado**: bajo

### 2. Tick de 200 ms en `TimerViewModel` recompone toda `MainScreen` 5 veces/s y genera 10 fps con "reducir movimiento"
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/ui/main/TimerViewModel.kt:180-305,397`, `code/ui/main/MainScreen.kt:218,221,244-250,495-526,568-817`, `code/ui/components/VesselView.kt:137`, `code/ui/components/VesselShelf.kt:95`, `mediciones.md:18`
- **Problema**: `TimerViewModel.ticking` emite cada `TICK_MILLIS = 200L` (5 veces/s) y ejecuta completo el bloque `combine` (`194-305`), recalculando `VesselReagents.pool`, `dots`, `shelf`, `LocalDate.now()` y creando un `TimerUi.Active` nuevo 5 veces por segundo. `MainScreen` colecta `timerViewModel.state` en el nivel superior (`MainScreen.kt:221`) y recrea `TagActions` (`244-250`), `RoomBadge` (`218`) y `MainActions` (`495-526`) en cada recomposición, recomponiendo `MainContent`, `ActivePanel`, `Vessel`, `VesselShelf`, `LabDock` y `Celebrations` 5 veces/s. Además, el cambio de `fill`/`progress` cada 200 ms dispara `animateFloatAsState(..., tween(300))` en `VesselView.kt:137` y `VesselShelf.kt:95`, explicando los **100 cuadros / 10 s (~10 fps) y 4–20 % de CPU** incluso con animaciones del sistema en 0 (`mediciones.md:18`).
- **Recomendación**: (1) Cambiar `ticking` para emitir 1 vez por segundo alineado al cruce de segundo con `state.millisToNextSecond(...)` (`code/timer/TimerState.kt:43`), en lugar de cada 200 ms; (2) separar en `TimerViewModel` el estado estructural de la sesión (plan, reactivo, `dots`, `shelf` estática, `season`, `templates`) de un `StateFlow` ligero con el tiempo restante/progreso; (3) leer el tiempo restante solo dentro de `ClockText` y pasar `fill` como lambda `() -> Float` a `VesselView`/`MiniVessel`; (4) omitir `animateFloatAsState` cuando `LocalReduceMotion.current` sea `true`; (5) memorizar `MainActions` y `TagActions` con `remember`.
- **Impacto esperado**: Con "reducir movimiento", bajar de 100 cuadros / 10 s a ~10 cuadros / 10 s (1 fps) y CPU de 4–20 % a < 2 %. En primer plano normal, ~80 % menos ejecuciones del `combine` y recomposiciones de `MainScreen` reducidas de 5/s a ≤ 1/s acotadas al reloj.
- **Esfuerzo estimado**: medio

### 3. Pantalla principal en reposo dibuja a 60 fps constantes por `SeasonalBackdrop`
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/ui/components/SeasonalBackdrop.kt:30-43`, `code/ui/main/MainScreen.kt:596`, `mediciones.md:14`
- **Problema**: En diciembre (`Season.WINTER`) y Día de Muertos (`Season.MUERTOS`), `SeasonalBackdrop` lanza un `rememberInfiniteTransition` continuo y lee `val time by ...` directamente en el cuerpo composable (`32-34`), provocando recomposición y redibujo a ~60 fps incluso con el temporizador en reposo (`TimerState.Idle`). Esto causa los **607 cuadros / 10 s (~60 fps)** medidos en reposo (`mediciones.md:14`). Afecta a todos los usuarios que dejan la app abierta sin temporizador activo durante esas temporadas.
- **Recomendación**: (1) Conservar el `State<Float>` sin `by` y leer `timeState.value` únicamente dentro del bloque `Canvas` para eliminar las 60 recomposiciones/s; (2) sustituir `rememberInfiniteTransition` por un bucle `withFrameNanos` limitado a 15–20 fps (son 14 partículas lentas de 15–30 s por caída); (3) pausar la caída cuando el temporizador está en `Idle`/`Finished` (dibujando las partículas estáticas o deteniéndolas tras unos segundos de inactividad).
- **Impacto esperado**: En pantalla principal en reposo en temporada, pasar de 607 cuadros / 10 s a 0 cuadros / 10 s (estático en reposo) o ~150–200 cuadros / 10 s (si se mantiene a 15–20 fps) con 0 recomposiciones/s.
- **Esfuerzo estimado**: bajo

### 4. Modo ambiente ("always on" de ahorro OLED) anima a 60 fps con refracción AGSL y lluvia independiente
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/ui/main/AmbientScreen.kt:75-96`, `code/ui/components/RainBackground.kt:32-35`, `code/ui/components/VesselView.kt:154-164`, `code/ui/components/GlassRefraction.kt:72-107`
- **Problema**: `AmbientScreen` está diseñado para mantener la pantalla encendida durante sesiones de 1–4 h con mínimo consumo, pero renderiza `Vessel(active.vessel, refraction = true)` con bucle de partículas a 60 fps y shader AGSL de refracción activo, y si el usuario eligió sonido de lluvia añade `RainBackground` con un segundo bucle `while (true) withFrameNanos` a 60 fps dibujando 90 líneas. Además recibe recomposiciones cada 200 ms desde `MainScreen`. Mantiene CPU y GPU activos a 60 fps durante horas.
- **Recomendación**: En `AmbientScreen`, pasar `refraction = false` y usar un modo de bajo consumo en `Vessel` (estático actualizado 1 vez/s con el reloj, o tope de 15 fps sin partículas); en `RainBackground`, limitar el bucle `withFrameNanos` a 20 fps (actualizar `frameNanos` solo cuando pasen ≥ 50 ms) y desactivar el modo lluvia visual si el ahorro en ambiente prioriza batería.
- **Impacto esperado**: Reducción de 65–95 % en cuadros dibujados en modo ambiente (de ~600 a 10–200 cuadros / 10 s según si el recipiente queda estático o a 15–20 fps) y caída proporcional en consumo de CPU/GPU en sesiones de 1–4 h.
- **Esfuerzo estimado**: bajo

### 5. Costo evitable por cuadro en `VesselView`: 3× `VesselGeometry.fit`, `saveLayer`, `Ribbon` de 48 pasos, 2× `LiquidTones.from` y sin tope de fps
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/ui/components/VesselView.kt:154-164,185,191,200,221,234,361-416,528-536,543-565,717,979-985`, `code/ui/components/VesselShape.kt:155-217,363-376`
- **Problema**: El bucle `withFrameNanos` corre a la tasa nativa de la pantalla (60 fps en el emulador, 90–120 fps en teléfonos modernos) y en **cada cuadro** repite trabajo estático y asignaciones:
  - `VesselGeometry.fit(...)` se llama **3 veces por cuadro** (`185`, `191`, `221`), creando 4 `Path` complejos cada vez (`VesselShape.kt:155-217`, 12 `Path`/cuadro).
  - `drawFrostedBody` (`528-536`) ejecuta `canvas.saveLayer(...)` + `Paint()` + `BlendMode.DstIn` en cada cuadro para `BEAKER`/`CRYSTALLIZER` para una capa que no se mueve.
  - `drawGlassLiquid` (`543-565`) crea `Path()`, `List(49)`, `map`, 49 `subList` + `.average()` y dos `Stroke` cada cuadro para un reflejo de vidrio estático.
  - `LiquidTones.from(animatedColor)` se ejecuta 2 veces por cuadro (`200`, `234`) con `FloatArray(3)` y conversión HSV.
  - `drawLiquid` (`361-416`) asigna 3 `Path` nuevos y `Brush` en cada cuadro, más `clipPath(path)` dentro de `clipPath(g.interior)`.
  - `ParticleSystem.update` (`717`) instancia `ArrayList<Particle>()` cada cuadro y `drawInLiquid` (`979`) crea un `Path` por cada `FLAKE`.
- **Recomendación**: (1) Cachear `VesselGeometry` por `(shape, size)` y mover el vidrio estático (`drawFrostedBody`, `drawGlassLiquid`, `drawGlass`, `drawMarks`) a `Modifier.drawWithCache` (o pre-renderizarlo a un `GraphicsLayer` / `ImageBitmap` solo cuando cambie `(shape, size, liquidColor, glassTint)`, eliminando `saveLayer` por cuadro); (2) memorizar `LiquidTones` con `remember(tones, animatedColor)`; (3) reutilizar `Path` preasignados (`reset()`) en `drawLiquid` y `FLAKE`, y reutilizar la lista `rings` en `ParticleSystem`; (4) limitar `withFrameNanos` en `VesselView.kt:154-164` a **30 fps** (actualizar `particles` y `frameNanos` solo si `now - last >= 33_000_000L`), lo que además evita dispararse a 90–120 fps en pantallas de alta tasa.
- **Impacto esperado**: En primer plano activo, reducción de cuadros de 607 a ~300 cuadros / 10 s (y hasta −75 % en teléfonos de 120 Hz) y reducción de CPU del proceso de 36–40 % a ~14–20 %, con menor actividad de GC en sesiones largas.
- **Esfuerzo estimado**: medio

### 6. Notificación del servicio en primer plano se republica cada 30 s incluso con pantalla apagada
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/service/TimerService.kt:46-54,98`, `mediciones.md:25-26`
- **Problema**: Mientras el temporizador corre, `TimerService` entra en un bucle con `delay(PROGRESS_REFRESH_MILLIS)` (`30_000L`) que vuelve a publicar la notificación cada 30 s aunque la pantalla esté apagada. `mediciones.md:25-26` muestra wakelocks parciales `NotificationManagerService:post` de ~200 ms cada 30 s (240–480 despertares en planes de 2–4 h), pese a que `setUsesChronometer(true)` ya actualiza los segundos sin intervención de la app y la barra de progreso total del plan avanza < 0.5 % cada 30 s.
- **Recomendación**: Consultar `PowerManager.isInteractive` antes de publicar: si la pantalla está apagada, omitir el reposteo periódico y registrar un `BroadcastReceiver` temporal para `Intent.ACTION_SCREEN_ON` dentro de `TimerService` que refresque la barra al encender la pantalla. Con pantalla encendida, subir `PROGRESS_REFRESH_MILLIS` a 60–120 s (o al menos ~2 % de la duración total del plan).
- **Impacto esperado**: Pasar de ~120 wakelocks `NotificationManagerService:post` por hora a 0 con pantalla apagada entre transiciones de sesión, y −50 a −75 % con pantalla encendida en segundo plano.
- **Esfuerzo estimado**: bajo

### 7. `TimerWidgetSync` hace polling cada 30 s y consultas en arranque incluso sin widgets instalados
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/widget/TimerWidget.kt:122-145,311-343,346`, `code/LabPomodoroApp.kt:77`
- **Problema**: `TimerWidgetSync.start()` se ejecuta en `LabPomodoroApp.onCreate()` y colecta `combine(engine.state, settings.settings, inventory.items)`, abriendo Room y DataStore en el arranque aunque no exista ningún widget. Además, mientras el temporizador corre, su bucle despierta cada `REFRESH_MILLIS = 30_000L` y hace 2 llamadas Binder (`manager.getAppWidgetIds`) aun sin widgets; si hay widgets, crea un `Bitmap` nuevo (`createBitmap` + `VesselGeometry.fit`) y lo envía por IPC cada 30 s incluso con la pantalla apagada.
- **Recomendación**: Comprobar si existen IDs de widget antes de mantener el bucle activo (activando en `AppWidgetProvider.onEnabled` y deteniendo en `onDisabled`), omitir refrescos cuando `!powerManager.isInteractive` (actualizando al recibir `ACTION_SCREEN_ON`) y ampliar `REFRESH_MILLIS` a 60–120 s (el `Chronometer` del widget ya cuenta los segundos por su cuenta).
- **Impacto esperado**: Cero despertares periódicos y cero consultas Room/DataStore en frío para usuarios sin widget; con widget, reducción de > 75 % en IPCs y asignaciones de `Bitmap` con pantalla apagada.
- **Esfuerzo estimado**: bajo

### 8. `LabPomodoroApp.onCreate()` construye 17 singletons e inicia 15 servicios síncronamente en el arranque en frío
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/LabPomodoroApp.kt:29-82`, `code/service/TimerEffects.kt:38-51`, `code/data/billing/BillingRepository.kt:96-120`, `code/core/di/FirebaseModule.kt:20-29`, `code/service/ShortcutPublisher.kt:31-53`, `code/service/StreakReminderScheduler.kt:46-62`, `code/service/FocusDnd.kt:33`, `code/service/PlaceTracker.kt:61`, `code/service/TagTracker.kt:41`, `mediciones.md:8-9`
- **Problema**: Antes de que `MainActivity` dibuje el primer cuadro, Hilt instancia en el hilo principal:
  - `FirebaseAuth`, `FirebaseFirestore` y `FirebaseAnalytics` (`FirebaseModule.kt:20-29`, vía `StudyRoomRepository`, `AutoBackup`, `LeagueSync`, `TimerEffects`), incluso si el usuario no inició sesión.
  - `BillingClient` y `client.startConnection(...)` (`BillingRepository.kt:96-120`), que al conectar lanza `loadOffers()` + `syncPurchases()`.
  - `SoundPool` y 3 llamadas `soundPool.load(R.raw.*)` (`TimerEffects.kt:38-51`) en el constructor.
  - 3 lecturas síncronas `getSharedPreferences(...)` en constructores (`FocusDnd.kt:33`, `PlaceTracker.kt:61`, `TagTracker.kt:41`).
  - `ShortcutPublisher.start()` ejecuta `setDynamicShortcuts` (IPC) y `StreakReminderScheduler.start()` llama `AlarmManager.cancel/set` en cada arranque aunque nada haya cambiado.
  Todo compite con el primer cuadro (mediana **736 ms** en `mediciones.md:9`).
- **Recomendación**: (1) Inyectar con `dagger.Lazy<T>` en `LabPomodoroApp` los servicios que no participan en el primer cuadro (`billing`, `shortcuts`, `streakReminder`, `leagueSync`, `autoBackup`, `studyRooms`, `wearSync`, `challengeSync`, `widgetSync`, `placeTracker`, `focusDnd`) y arrancarlos tras el primer cuadro o en una corrutina diferida en `Dispatchers.IO`/`Default`; (2) inicializar `SoundPool` y cargar los `.mp3` de forma perezosa fuera del hilo principal; (3) mover los `getSharedPreferences` a `by lazy` usados en `Dispatchers.IO`; (4) evitar publicar shortcuts o reprogramar alarmas en cada arranque si el valor no cambió respecto a la última escritura.
- **Impacto esperado**: Reducción de 150–250 ms en el arranque en frío (mediana de ~736 ms a ~500–580 ms antes del Baseline Profile).
- **Esfuerzo estimado**: medio

### 9. AdMob inicializa y precarga un intersticial (proceso WebView) al abrir la app
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/MainActivity.kt:124-126,130-141`, `code/ads/AdsManager.kt:69-117`, `code/AndroidManifest.xml:33-35`, `mediciones.md:28-29,32`
- **Problema**: `MainActivity.onCreate()` llama inmediatamente a `ads.gatherConsent(this)` -> `MobileAds.initialize(context)` -> `preloadInterstitial()`, aunque la pantalla principal no tiene banner y el intersticial solo se muestra al terminar un plan completo (1–4 h después). Esto levanta `SandboxedProcessService` de WebView desde el arranque (`mediciones.md:28-29`), consume CPU/red en frío y mantiene memoria asignada (parte de los ~150 MB PSS) durante toda la sesión. Además faltan los flags de optimización de AdMob en el manifiesto (`AndroidManifest.xml:33-35`).
- **Recomendación**: (1) Agregar en `AndroidManifest.xml` `<meta-data android:name="com.google.android.gms.ads.flag.OPTIMIZE_INITIALIZATION" android:value="true" />` y `OPTIMIZE_AD_LOADING=true`; (2) diferir `ads.gatherConsent` hasta después del primer cuadro; (3) quitar `preloadInterstitial()` de `AdsManager.kt:93` y precargarlo únicamente cuando el plan entre en su última sesión (`state.next == null`) o al acercarse el fin del plan.
- **Impacto esperado**: Ahorro de 40–100 ms en arranque en frío y reducción de ~25–50 MB de PSS total durante la mayor parte de la sesión al no levantar WebView hasta que haga falta un anuncio.
- **Esfuerzo estimado**: bajo

### 10. `Modifier.glassRefraction` ejecuta 64 `Region.setPath` y crea un `Bitmap` + `RenderEffect` sin caché
- **Dónde**: `code/ui/components/GlassRefraction.kt:72-107`, `code/ui/components/VesselView.kt:189`
- **Severidad**: 🟡 Mayor
- **Problema**: En Pro con Android 13+ (`MainScreen` y `AmbientScreen`), el bloque `graphicsLayer` de `glassRefraction` llama a `VesselGeometry.fit`, hace 64 intersecciones `Region.setPath`, crea `createBitmap(64, 1)` y un `BitmapShader` + `RuntimeShader` `RenderEffect` cada vez que se evalúa la capa (al recomponer `VesselView` cada 200 ms o a 60 fps con `METALLIC`/`GLOW`), aunque el resultado depende únicamente de `(shape, size)`.
- **Recomendación**: Guardar el último `(shape, size, ComposeRenderEffect)` en un holder con `remember(shape, shader)` y reutilizar el `RenderEffect` mientras `size` y `shape` no cambien; además reutilizar el `Bitmap` de 64×1 en lugar de crear uno nuevo.
- **Impacto esperado**: Elimina 5–60 asignaciones de `Bitmap` y 320–3 840 operaciones `Region.setPath` por segundo en Android 13+ Pro, reduciendo picos de CPU/jank y memoria nativa.
- **Esfuerzo estimado**: bajo

### 11. `BunsenBurner`, `VesselShelf`, `Vessel` (morph) y `ElementBubble` leen animaciones infinitas en composición
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/ui/components/BunsenBurner.kt:72-77,86,272-399`, `code/ui/components/VesselShelf.kt:108-113,121-136,142-159`, `code/ui/components/VesselView.kt:261-286`, `code/ui/main/MainScreen.kt:1435-1444`, `code/ui/main/ElementBubble.kt:98-128`
- **Problema**: Varios componentes leen valores animados en la fase de composición, disparando recomposiciones a 60 fps:
  - `BunsenBurner.kt:72-74` lee `animateFloat(...).value` en composición y redibuja el cuerpo metálico estático + sombra + manguera en cada cuadro.
  - `VesselShelf.kt:108-113` lee el `infiniteTransition("shelfBubbles").value` en composición, recomponiendo `ShelfVessel` y `MiniVessel` a 60 fps (con `VesselGeometry.fit` en cada cuadro dentro de `MiniVessel.kt:262`) sobre un `LazyRow` con `CompositingStrategy.Offscreen` (`fadingEdges`, línea 146).
  - `MainScreen.kt:1435-1444` lee `cycle` en composición cuando hay > 1 premio, recomponiendo `Vessel` y `VesselView` a 60 fps.
  - `ElementBubble.kt:98-115` lee `floating` (`by`), `rise.value` y `drag.value` en composición (recomponiendo `GlassOrb` y `ElementTile` a 60 fps) y mantiene corriendo `rememberInfiniteTransition` **aun cuando `LocalReduceMotion.current` es `true`** (solo ignora el valor en la línea 101).
- **Recomendación**: Pasar `State<Float>` o lambdas `() -> Float` y leer `.value` solo en `Canvas`, `Modifier.offset { }` o `Modifier.graphicsLayer { }`. En `BunsenBurner`, separar el cuerpo metálico en `drawWithCache` y animar solo la llama (a ≤ 30 fps). En `ElementBubble`, no crear `rememberInfiniteTransition` si `LocalReduceMotion.current` es `true`. En `ShelfVessel`, leer la fase dentro de `MiniVessel` con `VesselGeometry` cacheada y limitar las burbujas de la repisa a ≤ 15–20 fps.
- **Impacto esperado**: Elimina 2–4 fuentes simultáneas de recomposición a 60 fps durante sesiones activas; ahorro estimado de 15–25 % de CPU en Compose en primer plano.
- **Esfuerzo estimado**: medio

### 12. `VesselView` con elementos `METALLIC` o `GLOW` recompone todo el recipiente a 60 fps y duplica `VesselGeometry.fit` en `LiquidBlobs`
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/ui/components/VesselView.kt:209-218`, `code/ui/components/LiquidBlobs.kt:47-100`
- **Problema**: Cuando `behavior` es `METALLIC` o `GLOW`, `VesselView.kt:215` pasa `time = frameNanos / 1_000_000_000f` por valor a `LiquidBlobs`, leyendo `frameNanos` en composición y recomponiendo todo `VesselView` a 60 fps. Además, `LiquidBlobs` invoca `VesselGeometry.fit` **otras 2 veces por cuadro** (`77` y `88`) junto con un `RenderEffect` de desenfoque + `ColorMatrix` (`gooeyEffect`).
- **Recomendación**: Cambiar `time` y `fill` en `LiquidBlobs` a lambdas `() -> Float` leídas únicamente dentro de `Canvas`/`drawWithContent`, compartir la `VesselGeometry` cacheada del recipiente y aplicar el tope de 30 fps.
- **Impacto esperado**: Pasa de 60 recomposiciones/s de `VesselView` a 0 recomposiciones/s con elementos metálicos/luminosos y reduce > 50 % el costo de dibujo de `LiquidBlobs`.
- **Esfuerzo estimado**: bajo

### 13. `rememberLiquidTilt` deja registrado el sensor a `SENSOR_DELAY_GAME` (~50 Hz) al pasar a segundo plano
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/ui/components/LiquidTilt.kt:44-59`, `code/ui/components/VesselView.kt:132`, `code/ui/main/MainScreen.kt:619`
- **Problema**: `rememberLiquidTilt` registra `Sensor.TYPE_GRAVITY` / `TYPE_ACCELEROMETER` con `SENSOR_DELAY_GAME` (~50 Hz) en `DisposableEffect(Unit)`. Si la app pasa a segundo plano sin PiP o se apaga la pantalla, `MainScreen` sigue compuesta y el listener permanece registrado procesando ~50 eventos/s. Además, un filtro de inclinación suave no necesita 50 Hz.
- **Recomendación**: Usar `LifecycleResumeEffect` (o `LifecycleStartEffect`) para desregistrar el `SensorEventListener` en `onPause`/`onStop`, y reducir la tasa a `SensorManager.SENSOR_DELAY_UI` (~16 Hz).
- **Impacto esperado**: 0 eventos de sensor con la app en segundo plano o pantalla apagada y ~65 % menos interrupciones de sensor en primer plano.
- **Esfuerzo estimado**: bajo

### 14. Tres observadores ejecutan `SELECT * FROM sessions` en Room desde el arranque sin compartir el flujo
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/data/repository/SessionRepository.kt:62`, `code/data/local/dao/SessionDao.kt:42-43`, `code/service/ChallengeSync.kt:29`, `code/ui/main/GoalViewModel.kt:42`, `code/data/repository/MedalRepository.kt:23-27`, `code/ui/main/MainScreen.kt:210,212`
- **Problema**: `SessionRepository.allSessions` devuelve el `Flow` frío `sessionDao.observeAll()` (`SELECT * FROM sessions ORDER BY startedAtMillis`). Al abrir la app se suscriben 3 consumidores a la vez (`ChallengeSync`, `GoalViewModel` y `MedalViewModel`), disparando 3 consultas de tabla completa y reejecutando `WeeklyChallenges.progress`, `MedalCalculator.calculate` y agrupaciones en memoria cada vez que se registra una sesión o se guarda una nota (`setNote` invalida la tabla `sessions`). El costo crece linealmente con el tamaño del historial.
- **Recomendación**: (1) Añadir consultas SQL específicas en `SessionDao`: sesiones desde el inicio de semana (`WHERE epochDay >= :weekStart`) para `ChallengeSync`, y conteo diario agrupado (`SELECT epochDay, COUNT(*) FROM sessions WHERE type = 'WORK' AND completed = 1 GROUP BY epochDay`) para `GoalViewModel`; (2) compartir `allSessions` con `shareIn(..., SharingStarted.WhileSubscribed(5_000), replay = 1)` o mover los agregados de `MedalRepository` a consultas SQL.
- **Impacto esperado**: Elimina 2 de las 3 lecturas completas de `sessions` en arranque y tras cada pomodoro; mantiene memoria y latencia constantes aunque el usuario acumule miles de sesiones.
- **Esfuerzo estimado**: medio

### 15. `WearSync` llama `putDataItem(...setUrgent())` en cada arranque y cambio de inventario aunque no haya reloj Wear OS
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/wear/WearSync.kt:58-102`, `code/LabPomodoroApp.kt:79`
- **Problema**: `WearSync.start()` se inicia en `Application.onCreate()` y dispara `Wearable.getDataClient(context).putDataItem(...setUrgent()).await()` en el primer emit de `combine(engine.state, settings, rooms, inventory)` y en cada cambio de `inventory.items`, sin comprobar si existe un reloj conectado o la capacidad de la app compañera.
- **Recomendación**: Comprobar previamente con `Wearable.getCapabilityClient(context)` / `NodeClient.connectedNodes` si hay un reloj Wear OS vinculado; si no hay ninguno, no observar `inventory.items` ni invocar `putDataItem` hasta que aparezca un nodo.
- **Impacto esperado**: Elimina el tráfico IPC a Play Services Wearable en frío y en cada actualización de inventario para usuarios sin reloj.
- **Esfuerzo estimado**: bajo

### 16. `MainActivity.onResume()` dispara 4 consultas de Play Billing cada vez y `setContent` observa Room en la raíz
- **Severidad**: 🟢 Menor
- **Dónde**: `code/MainActivity.kt:169-182,203-207`, `code/data/billing/BillingRepository.kt:123-134,153-207`
- **Problema**: (a) `MainActivity.onResume()` llama `billing.refresh()` cada vez que la Activity vuelve a primer plano (salir de PiP, desbloquear pantalla, volver de otra app), ejecutando `queryProductDetails` × 2 y `queryPurchasesAsync` × 2 aunque el usuario no abra `ProScreen`; (b) `MainActivity.kt:169-175` colecta `inventory.discoveredCount` y `lab.obtainedCounts` directamente en el bloque raíz de `setContent`, manteniendo esas consultas activas en toda la app y recomponiendo el contenedor raíz al cambiar el inventario.
- **Recomendación**: (a) En `onResume()`, ejecutar solo `syncPurchases()` con enfriamiento (p. ej. cada 6–24 h) y llamar `loadOffers()` solo al entrar a `ProScreen`; (b) extraer los diálogos globales (`PodcastPromoDialog`, `TableCompleteDialog`, `MasteryTableDialog`) a un composable hermano separado de `LabNavHost`.
- **Impacto esperado**: Elimina 4 llamadas IPC/red de Play Billing por cada `onResume` y evita recomposiciones del árbol raíz de `MainActivity`.
- **Esfuerzo estimado**: bajo

### 17. Falta de `key` en `LazyRow` de `VesselShelf` y composición no perezosa de 118 elementos en `ElementList`
- **Severidad**: 🟢 Menor
- **Dónde**: `code/ui/components/VesselShelf.kt:79`, `code/ui/lab/LabScreen.kt:283-288,526-580`
- **Problema**: (a) `VesselShelf.kt:79` usa `itemsIndexed(items)` sin `key`, forzando a recrear estado interno (`Animatable`, `wasFull`) al modificar el plan; (b) `ElementList` (`LabScreen.kt:564-578`, vista por defecto con TalkBack o letra grande) compone los 118 `ListItem` + `ElementTile` a la vez dentro de un `Column.verticalScroll`, filtrando `items` en cada recomposición sin `remember(items, q)`.
- **Recomendación**: (a) Añadir `key = { index, _ -> index }` (o un identificador por sesión en `ShelfItemUi`) en `VesselShelf.kt:79`; (b) usar `LazyColumn` con `items(shown, key = { it.element.atomicNumber })` para la vista de lista de `LabScreen` y envolver el filtrado en `remember(items, q)`.
- **Impacto esperado**: Reduce las composiciones iniciales de la vista de lista de 118 elementos a ~12–15 elementos visibles y elimina pausas al teclear en el buscador.
- **Esfuerzo estimado**: bajo

### 18. `FocusSoundPlayer` sintetiza audio muestra a muestra en un hilo `MAX_PRIORITY` con bloques de 46 ms
- **Severidad**: 🟢 Menor
- **Dónde**: `code/service/FocusSoundPlayer.kt:30-98`
- **Problema**: Cuando un usuario Pro activa sonidos de concentración durante 1–4 h, `FocusSoundPlayer` mantiene un hilo `Thread.MAX_PRIORITY` que genera 22 050 muestras/s en Kotlin y escribe `CHUNK = 1_024` muestras (~46 ms) en `AudioTrack.MODE_STREAM`, despertando la CPU ~21.5 veces/s de forma continua incluso con pantalla apagada.
- **Recomendación**: Pregenerar un bucle sin cortes (p. ej. 10–15 s con crossfade) y reproducirlo mediante `AudioTrack.MODE_STATIC` con `setLoopPoints(...)` (o archivos Ogg/Opus con `MediaPlayer.isLooping = true`), o como paso inmediato aumentar `CHUNK` a 8 192–16 384 muestras (~370–740 ms) y bajar la prioridad del hilo.
- **Impacto esperado**: Reducción de ~88–99 % en despertares de CPU del audio de fondo durante sesiones Pro de 1–4 h (de ~21.5/s a ~1–2/s con chunks grandes o ~0/s con `MODE_STATIC`).
- **Esfuerzo estimado**: medio

### 19. Inestabilidad de modelos UI (`LiquidTones`, `FlameTones`, `LabThemeUi`, `VesselUi`) e invalidación de `LocalLabTheme`
- **Severidad**: 🟢 Menor
- **Dónde**: `code/ui/components/VesselView.kt:79`, `code/ui/components/BunsenBurner.kt:34,44-50`, `code/ui/components/LabThemeUi.kt:14-28`, `code/MainActivity.kt:148`, `code/ui/main/TimerViewModel.kt:55-144`, `code/domain/model/Element.kt:24`, `reportes/compose-metricas.json:2-18`, `reportes/compose-clases-inestables.txt:78-94,202-243`
- **Problema**: `compose-metricas.json` registra `markedStableClasses: 0` y 204 de 730 composables reiniciables no saltables. `LiquidTones` y `FlameTones` son clases simples sin `equals`/`hashCode` ni `@Immutable`; `FlameTones.of` (`BunsenBurner.kt:44-50`) crea instancias nuevas para todos los colores salvo `BLUE`. En `MainActivity.kt:148`, `LabThemeUi.of(...)` se recalcula sin `remember`, produciendo un `LabThemeUi` distinto (por referencia en `flame`) en cada recomposición de `setContent` e invalidando `LocalLabTheme` (`staticCompositionLocalOf`), lo que fuerza recomposición completa del subárbol.
- **Recomendación**: Convertir `LiquidTones` y `FlameTones` en `data class` anotadas con `@Immutable`, cachear las 5 instancias de `FlameTones.of` como constantes `val`, memorizar `labTheme` en `MainActivity.kt:148` con `remember(...)`, y anotar `@Immutable` en los modelos de UI de la pantalla principal (`VesselUi`, `ShelfItemUi`, `PlanDot`, `UpNext`, `TimerUi.Active`, `Element`, `SessionConfig`).
- **Impacto esperado**: Aumentar composables saltables de 526/730 a > 650/730 y eliminar recomposiciones completas causadas por `LocalLabTheme` al cambiar cualquier ajuste en `MainActivity`.
- **Esfuerzo estimado**: bajo

### 20. `PlaceTracker` solicita `PRIORITY_HIGH_ACCURACY` (GPS) con permiso de ubicación aproximada
- **Severidad**: 🟢 Menor
- **Dónde**: `code/service/PlaceTracker.kt:109-125`, `code/AndroidManifest.xml:16`
- **Problema**: El manifiesto solo declara `ACCESS_COARSE_LOCATION` y el lugar solo requiere precisión aproximada una vez por plan, pero `PlaceTracker.kt:119` solicita `Priority.PRIORITY_HIGH_ACCURACY` con timeout de 15 s antes de consultar `lastLocation`, provocando mayor consumo de radio/ubicación al iniciar planes en Pro.
- **Recomendación**: Consultar primero `client.lastLocation.await()` si su marca de tiempo es reciente (< 10 min) y, solo si no está disponible o caducó, usar `Priority.PRIORITY_BALANCED_POWER_ACCURACY`.
- **Impacto esperado**: Menor pico de batería y menor tiempo de espera de ubicación al iniciar un plan con Lugares (Pro).
- **Esfuerzo estimado**: bajo

---

## Lo que conviene conservar

1. **Motor del temporizador con `elapsedRealtime`, alarma única y cronómetros nativos** (`code/timer/TimerEngine.kt:68-82,364-373`, `code/service/AlarmDeadlineScheduler.kt:36-43`, `code/service/TimerNotifications.kt:79-82`, `code/widget/TimerWidget.kt:240-241`): permite 0 cuadros y 0 % de CPU con pantalla apagada (`mediciones.md:17`) y precisión en Doze con una sola alarma por sesión.
2. **Lectura diferida y caché de dibujo en `ElementTile` y `PeriodicTableGrid`** (`code/ui/components/ElementTile.kt:116,159-233`, `code/ui/components/GlassStyle.kt:83-84,106`, `code/ui/lab/LabScreen.kt:249-250,595-601`): las 118 casillas comparten un único `LocalGlassShimmer` leído solo en fase de dibujo, cachean `Brush`/`Path` en `drawWithCache`, precalculan paletas por familia y aplican el atenuado de filtro mediante `graphicsLayer` sin recomponer las casillas.
3. **Bucle bajo demanda en `ConfettiBurst` y compilación de release con R8 + `StrongSkipping`** (`code/ui/components/Confetti.kt:59,95-118`, `code/build.gradle.kts:53-54`, `reportes/compose-metricas.json:26`): `ConfettiBurst` termina su corrutina en cuanto caen las partículas y se omite con `LocalReduceMotion`; R8 con `isShrinkResources = true` y Strong Skipping ya reducen código y recomposiciones innecesarias.

---

## Recorridos que debe cubrir el Baseline Profile

Añadir `androidx.profileinstaller:profileinstaller` en `code/build.gradle.kts` y un módulo de pruebas `:baselineprofile` con `BaselineProfileRule` que ejercite estos recorridos críticos:

1. **Arranque en frío hasta `MainScreen` en reposo**: `startActivityAndWait()` y espera hasta que el reloj y el botón "Iniciar" sean visibles (cubre `LabPomodoroApp`, Hilt, DataStore, Room inicial, `LabNavHost` y primer cuadro de `VesselView`).
2. **Ciclo completo de temporizador en primer plano**: pulsar "Iniciar", esperar 2–3 s con `ActivePanel` + `VesselView` + `BunsenBurner` + `VesselShelf`, pausar, reanudar y abrir `AdjustPlanSheet` (alargar/ajustar plan) y detener.
3. **Transición a PiP y vuelta a pantalla completa**: con el temporizador corriendo, presionar Home para entrar en `PipScreen`, esperar 2 s y volver a la app.
4. **Hoja de menú y ajuste previo al plan**: en reposo, tocar el reloj para abrir `PlanEditorSheet` (desplazar y cerrar), abrir `LabMenu` y abrir `FocusSoundPanel`.
5. **Laboratorio (tabla periódica de 118 elementos)**: navegar a `LabScreen`, desplazar la cuadrícula `PeriodicTableGrid`, cambiar a vista `LIST`, filtrar en el buscador, abrir una ficha `ElementDetail`, cambiar a las pestañas `Synthesizer` y `GlassShop`.
6. **Progreso y estadísticas**: navegar a `StatsScreen`, alternar rangos (7 días / 30 días / Todo) para compilar `BarChart` y `YearHeatmapView`, y abrir la pestaña de medallas (`MedalGrid`).
7. **Configuración y Pro**: navegar a `SettingsScreen` (desplazar secciones) y a `ProScreen`.

---

## Plan de medición para comprobar las mejoras

Ejecutar siempre sobre la build `benchmark` (`./gradlew :app:installBenchmark`). Repetir el conteo de cuadros y CPU relativa en el mismo emulador para comparar 1:1 con `mediciones.md`, y validar tiempos de cuadro reales (p95/p99) en un dispositivo físico con GPU.

| Qué medir | Herramienta / Comando | Base actual (`mediciones.md`) | Objetivo tras mejoras |
|---|---|---|---|
| **Arranque en frío** | `for i in 1..10: adb shell am start-activity -W -S com.jjas.labpomodoro/.MainActivity` (o `StartupTimingMetric` en Macrobenchmark con `CompilationMode.Partial()`) | Mediana ≈ 736 ms | Mediana ≈ 420–550 ms en emulador (reducción de 25–40 % tras diferir arranque + AdMob + Baseline Profile) |
| **Cuadros en reposo (diciembre)** | `adb shell dumpsys gfxinfo com.jjas.labpomodoro reset`, esperar 10 s sin tocar, `adb shell dumpsys gfxinfo com.jjas.labpomodoro` (`Total frames rendered`) | 607 cuadros / 10 s | 0 cuadros / 10 s (estático en reposo) o ≤ 200 si se limita a 15–20 fps |
| **Cuadros y CPU — primer plano activo** | `dumpsys gfxinfo` (10 s) + `adb shell top -b -d 1 -n 10 -p <pid>` | 607 cuadros / 10 s; CPU 36–40 % | ≤ 300 cuadros / 10 s (a 30 fps); CPU ≈ 14–20 % |
| **Cuadros y CPU — ventana PiP** | Enviar a Home con timer activo; `dumpsys gfxinfo` (10 s) + `top` | 605 cuadros / 10 s; CPU 32–44 % | ≤ 10–15 cuadros / 10 s; CPU < 3–4 % |
| **Cuadros y CPU — reducir movimiento** | `adb shell settings put global animator_duration_scale 0`; `dumpsys gfxinfo` (10 s) + `top` | 100 cuadros / 10 s; CPU 4–20 % | ≤ 10–15 cuadros / 10 s (1 fps del reloj); CPU < 2 % |
| **Cuadros y CPU — modo ambiente (Pro)** | Activar modo ambiente (con y sin lluvia); `dumpsys gfxinfo` (10 s) + `top` | Sin medir (corre a ~60 fps) | ≤ 10–200 cuadros / 10 s; reducción ≥ 65 % de CPU frente a primer plano |
| **Wakelocks con pantalla apagada** | `adb shell dumpsys batterystats --reset`, iniciar sesión y apagar pantalla 15 min, `adb shell dumpsys batterystats com.jjas.labpomodoro` y `adb shell dumpsys power` | 1 wakelock `NotificationManagerService:post` (~200 ms) cada 30 s (~30 en 15 min) | 0 wakelocks `NotificationManagerService:post` con pantalla apagada entre transiciones de sesión; solo 1 alarma `ELAPSED_WAKEUP` al fin de sesión |
| **Sensores en segundo plano** | `adb shell dumpsys sensorservice` con la app en segundo plano / pantalla apagada | Listener activo a `SENSOR_DELAY_GAME` si `MainScreen` sigue compuesta | 0 conexiones activas de `com.jjas.labpomodoro` en `Active sensors` al estar en segundo plano |
| **Memoria y proceso WebView** | `adb shell dumpsys meminfo com.jjas.labpomodoro` y `adb shell ps -A` tras arrancar e iniciar sesión (build no Pro) | TOTAL PSS ≈ 150 MB + `SandboxedProcessService` activo al arrancar | Sin `SandboxedProcessService` al arrancar ni durante las primeras sesiones; PSS inicial ≈ 95–120 MB |
| **Estabilidad y recomposiciones Compose** | `./gradlew :app:assembleBenchmark -PcomposeReports=true` + Layout Inspector en Android Studio durante 10 s con timer activo | 526/730 saltables, 0 marcadas estables; `MainScreen` recompone 5/s y `BunsenBurner`/`VesselShelf` 60/s | > 650/730 saltables; 0 recomposiciones/s en `VesselView`, `BunsenBurner`, `VesselShelf` y `SeasonalBackdrop`; ≤ 1 recomposición/s aislada en `ClockText` |
| **Jank real y asignaciones (dispositivo físico)** | `FrameTimingMetric` en Macrobenchmark + traza Perfetto (`gfx`, `view`, `sched`, `freq`) durante 30 s de sesión activa | Sin medir en hardware real | `frameDurationCpuMs` p95 < 8 ms en 60 Hz, 0 `saveLayer` por cuadro en `VesselView`, < 1 GC menor por minuto |
