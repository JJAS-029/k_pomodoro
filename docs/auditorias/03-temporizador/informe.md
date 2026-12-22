# Auditoría de confiabilidad del temporizador — Lab Pomodoro 1.12

## Hallazgos

### 1. El aviso tras despertar de proceso muerto (arreglo 1) falla por carga asíncrona de `SoundPool`, carrera de suscripción y `goAsync()` prematuro
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/service/TimerEffects.kt:49-65`, `code/service/TimerEffects.kt:78-122`, `code/LabPomodoroApp.kt:67-76`, `code/timer/TimerEngine.kt:51`, `code/timer/TimerEngine.kt:310-311`, `code/service/TimerAlarmReceiver.kt:21-31`
- **Escenario**: Android cierra el proceso durante un pomodoro de 25 min. Al llegar a 00:00, `TimerAlarmReceiver` despierta un proceso nuevo. `LabPomodoroApp.onCreate()` instancia `TimerEffects` (lanzando `soundPool.load(...)` asíncrono; con sonidos de laboratorio Pro, `labSounds` es `by lazy` y ni siquiera empieza a cargarse hasta `handle()`), llama a `timerEffects.start()` y enseguida lanza `engine.ensureRestored()` en el mismo `ApplicationScope` (`Dispatchers.Default`). Acto seguido, `TimerAlarmReceiver.onReceive()` ejecuta `engine.onDeadline()` y cierra `pending.finish()` en `finally`.
- **Problema**: Tres fallos independientes impiden que el usuario oiga o sienta el aviso que el arreglo 1 buscaba restaurar:
  1. `SoundPool.load()` decodifica en segundo plano; llamar a `soundPool.play()` milisegundos después en arranque en frío (y siempre en la primera llamada a `labSounds` en Pro) falla en silencio devolviendo `0`, sin sonido.
  2. `_events` tiene `replay = 0`: si `ensureRestored()` u `onDeadline()` emite `SessionEnded(late = false)` antes de que la corrutina de `TimerEffects` llegue a `engine.events.collect`, el evento se descarta (ni sonido ni vibración).
  3. `TimerAlarmReceiver` llama a `pending.finish()` en cuanto `onDeadline()` deposita el evento en el buffer (`extraBufferCapacity = 16`), sin esperar a que `TimerEffects.handle()` lea DataStore, reproduzca el audio ni complete la vibración de ~1.9 s. En la última sesión del plan tampoco se inicia `TimerService`, por lo que Android puede suspender el proceso antes de que suene o vibre.
- **Recomendación**: Esperar a `SoundPool.OnLoadCompleteListener` (mediante un `CompletableDeferred` por `soundId`, cargando también `labSounds` con espera antes de reproducir) o usar `MediaPlayer` en el aviso de fin de sesión; registrar la suscripción de `TimerEffects` de forma determinista antes de lanzar `ensureRestored()` (por ejemplo con un `Channel` con buffer o `CoroutineStart.UNDISPATCHED`); y retener el `goAsync()` de `TimerAlarmReceiver` (con un timeout acotado, p. ej. 4–5 s) hasta que el aviso haya terminado de dispararse.
- **Esfuerzo estimado**: medio

---

### 2. El `delay()` del motor se congela con el CPU dormido y, sin `SCHEDULE_EXACT_ALARM` o en Doze (límite de 9 min), el reloj se queda en `00:00` y los descansos de 5 min se retrasan
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/service/AlarmDeadlineScheduler.kt:15-43`, `code/timer/TimerEngine.kt:374-383`, `code/ui/main/TimerViewModel.kt:181-194`, `code/service/TimerService.kt:112-117`
- **Escenario**:
  - **A (sin permiso de alarma exacta, valor por defecto en Android 14–16)**: El usuario inicia un pomodoro de 25 min y deja el teléfono bloqueado en la mesa (el CPU suspende durante ~20 min). Al minuto 24:50 desbloquea el teléfono y abre la app.
  - **B (con permiso de alarma exacta, en Doze profundo)**: Corre un plan estándar 25 min trabajo / 5 min descanso con la pantalla apagada. La alarma `setExactAndAllowWhileIdle` despierta al minuto 25:00 y programa el descanso de 5 min para el minuto 30:00.
- **Problema**:
  - En **A**, `kotlinx.coroutines.delay()` en `TimerEngine.kt:379` usa un reloj monotónico que **se detiene cuando el CPU duerme** (no `elapsedRealtime`), por lo que tras 20 min de sueño aún le faltan ~20 min y **no funciona como respaldo** pese al comentario de `AlarmDeadlineScheduler.kt:18`. Al ser inexacta `setAndAllowWhileIdle` y no existir nada que invoque `engine.onDeadline()` al encender la pantalla o al llegar `remaining == 0`, el usuario ve la app abierta congelada en `00:00` durante minutos, sin transición ni aviso.
  - En **B**, Android limita tanto `setAndAllowWhileIdle` como `setExactAndAllowWhileIdle` a **una alarma cada 9 minutos por app en Doze**: la alarma del descanso de 5 min se aplaza ~4 min hasta el minuto 34:00. Si el proceso había muerto entre sesiones, al superar `LATE_ALERT_WINDOW_MILLIS` (60 s), la sesión se cierra con `late = true` y **sin sonido ni vibración**.
- **Recomendación**: Cuando `canScheduleExactAlarms()` sea `true`, programar el fin de sesión con `AlarmManager.setAlarmClock(...)` (exento del tope de 9 min en Doze); además, llamar a `engine.onDeadline()` al encender la pantalla (`ACTION_SCREEN_ON` en `TimerService`), en `MainActivity.onStart()`, y desde `TimerViewModel` si `remaining == 0`, reprogramando el `delay` interno del motor al despertar el dispositivo.
- **Esfuerzo estimado**: medio

---

### 3. Imposible detener el temporizador en una sala de estudio sin conexión a internet
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/data/room/StudyRoomRepository.kt:178-181`, `code/data/room/StudyRoomRepository.kt:217-219`, `code/data/room/StudyRoomRepository.kt:290-303`, `code/timer/TimerEngine.kt:122-125`
- **Escenario**: El usuario está en una sala de estudio con un plan en curso. Pierde conectividad (modo avión, metro o Wi-Fi sin salida) y pulsa **Detener** (en la app, la notificación o el widget) o **Salir y detener**.
- **Problema**: `TimerEngine.reset()` llama a `roomLink?.onStop()` antes de `resetLocal()`. `onStop()` toma `StudyRoomRepository.lock` y ejecuta `memberDoc(...).delete().await()` (y `roomDoc(...).delete().await()` si es anfitrión). En Firestore para Android, `.await()` en operaciones de escritura espera confirmación del servidor y **se suspende indefinidamente sin red**. `onStop()` nunca retorna, `resetLocal()` nunca se ejecuta y `lock` queda retenido: el temporizador **sigue corriendo y no se puede detener** ni se puede volver a operar con salas hasta recuperar red o matar la app.
- **Recomendación**: En `leaveLocked()`, ejecutar `detach()`, limpiar estado/preferencias y liberar `lock` de inmediato, disparando el borrado en Firestore en una corrutina separada sin `.await()` bloqueante (o con un `withTimeoutOrNull` muy corto), de modo que `engine.resetLocal()` se ejecute siempre al instante.
- **Esfuerzo estimado**: bajo

---

### 4. Fallo fatal (`ForegroundServiceStartNotAllowedException`) en Android 12–16 al iniciar desde Wear OS o desde una sala en segundo plano
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/timer/TimerEngine.kt:83`, `code/timer/TimerEngine.kt:267`, `code/wear/WearCommandService.kt:38-47`, `code/data/room/StudyRoomRepository.kt:253-255`, `code/service/TimerTileService.kt:68-69`
- **Escenario**:
  - **A**: El teléfono está bloqueado en el bolsillo (app en segundo plano) y el usuario pulsa **Iniciar** en el reloj Wear OS (`WearCommandService.onMessageReceived` llama a `engine.start()`).
  - **B**: Un invitado está en una sala con la app en segundo plano y el anfitrión inicia el plan (`roomListener` lanza `engine.follow()`).
- **Problema**: `TimerEngine.start()` (línea 83) y `TimerEngine.follow()` (línea 267) llaman a `serviceLauncher.start()` (`startForegroundService`) sin capturar excepciones. En Android 12–16, ni `WearableListenerService` ni un snapshot de Firestore otorgan exención para iniciar un servicio en primer plano desde segundo plano: se lanza `ForegroundServiceStartNotAllowedException`. En `WearCommandService` (`runBlocking`) y `StudyRoomRepository` (`scope.launch` sin `CoroutineExceptionHandler`) la app **se cierra con crash**, dejando el plan ya guardado en `FileTimerStore` y con alarma armada, pero sin haber emitido `PlanStarted` (sin sonido, etiqueta ni lugar). En `TimerTileService` el `runCatching` evita el crash, pero deja el plan corriendo sin servicio ni `PlanStarted`.
- **Recomendación**: Capturar `ForegroundServiceStartNotAllowedException` (o `runCatching`) alrededor de `serviceLauncher.start()` dentro de `TimerEngine.start()` y `follow()`, garantizando que `_events.emit(PlanStarted)` siempre se ejecute y registrando que falta iniciar el servicio al abrir la app (hallazgo 5).
- **Esfuerzo estimado**: bajo

---

### 5. Si `TimerService` no pudo arrancar al restaurar en segundo plano, la notificación nunca vuelve al abrir la app
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/timer/TimerEngine.kt:278-279`, `code/timer/TimerEngine.kt:314-318`, `code/MainActivity.kt:195-215`
- **Escenario**: Un plan activo se recupera en segundo plano en un contexto donde Android 12–16 bloquea `startForegroundService` (por ejemplo, alarma inexacta sin `SCHEDULE_EXACT_ALARM`, `TimerTileService`, `WearCommandService` o restricciones de fabricante). `restoreLocked()` establece `restored = true` y absorbe la excepción en `runCatching { serviceLauncher.start() }`. Más tarde el usuario abre `MainActivity`.
- **Problema**: Pese al comentario de `TimerEngine.kt:317` (*"la notificación vuelve al abrir la app"*), `MainActivity` nunca arranca `TimerService`, `ensureRestored()` retorna de inmediato por `restored == true`, y ni `resume()` ni `finishCurrent()` vuelven a llamar a `serviceLauncher.start()`. El plan continúa sin notificación, sin protección de servicio en primer plano (vulnerable a nuevos cierres de Android al minimizar) y con los controles del widget inoperativos.
- **Recomendación**: En `MainActivity.onStart()` (y en `TimerEngine.resume()` cuando el servicio no esté activo), comprobar si `engine.state.value is TimerState.Active` y llamar a `TimerService.start(this)`.
- **Esfuerzo estimado**: bajo

---

### 6. Los botones de pausa, saltar y detener del widget (y de la notificación) usan `PendingIntent.getService` y fallan si `TimerService` no está vivo
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/service/TimerService.kt:137-142`, `code/widget/TimerWidget.kt:272`, `code/widget/TimerWidget.kt:277-278`, `code/service/TimerNotifications.kt:70`, `code/service/TimerNotifications.kt:83`, `code/service/TimerNotifications.kt:86-87`
- **Escenario**: Hay un plan activo visible en el widget. Android mata el proceso (antes de que `START_STICKY` lo recree) o `TimerService` no pudo iniciar en segundo plano (hallazgo 5). El usuario toca **Pausar**, **Saltar** o **Detener** en el widget.
- **Problema**: Mientras el botón **Iniciar** del widget usa `PendingIntent.getBroadcast` (`WidgetActionReceiver`), el resto de acciones pasan por `TimerService.actionIntent()`, que usa `PendingIntent.getService()`. En Android 8–16, iniciar un servicio en segundo plano con `PendingIntent.getService()` es bloqueado por el sistema: la pulsación se ignora sin efecto (y si llegara a `onStartCommand()`, `startInForeground()` sin exención lanzaría `ForegroundServiceStartNotAllowedException`).
- **Recomendación**: Cambiar `TimerService.actionIntent()` para que envíe un `PendingIntent.getBroadcast` hacia un `BroadcastReceiver` (como `WidgetActionReceiver`) con `goAsync()` que ejecute directamente `engine.pause()`/`resume()`/`skip()`/`reset()`.
- **Esfuerzo estimado**: bajo

---

### 7. El plan autónomo del reloj (`LocalPlan`) pierde alarmas al reiniciar/actualizar, falla con cambios de hora y puede perder sesiones offline por condición de carrera
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/wear-app/LocalPlan.kt:53-78`, `code/wear-app/LocalPlan.kt:124-186`, `code/wear-app/LocalPlan.kt:222-245`, `code/wear-app/AndroidManifest.xml:1-89`, `code/wear-app/WatchTimerService.kt:54-57`
- **Escenario**:
  - **A**: El reloj corre un plan autónomo y se reinicia o la app Wear se actualiza.
  - **B**: El reloj atrasa su hora de pared mientras el plan autónomo está en pausa y luego se reanuda.
  - **C**: Al reconectar con el teléfono, `WatchTimerService.onMessageReceived` (`/lab/ack`) ejecuta `LocalPlan.acknowledge()` en un hilo de fondo simultáneamente con `LocalPlan.collect()` desde `LocalPlanReceiver` o `WearMainActivity` en el hilo principal.
  - **D**: `LocalPlanReceiver.onReceive()` dispara `LocalPlan.refresh()` (que llama a `putDataItem` sin esperar resultado) y llama a `WatchVibes.vibrate()` sin comprobar el retorno de `refresh()`.
- **Problema**:
  - **A**: `code/wear-app/AndroidManifest.xml` no declara `RECEIVE_BOOT_COMPLETED` ni ningún receptor para `BOOT_COMPLETED` o `MY_PACKAGE_REPLACED`: se pierden las alarmas y la notificación; no vibra ni sincroniza hasta abrir la app manualmente.
  - **B**: `LocalPlan` usa `System.currentTimeMillis()` + `RTC_WAKEUP`, y `resume()` (línea 76) suma `now - pausedAt` sin `.coerceAtLeast(0)`: si la hora retrocedió, `pausedTotal` se vuelve negativo y da sesiones por terminadas; un adelanto de hora también las marca como completadas falsamente.
  - **C**: `LocalPlan` no sincroniza la lectura/escritura de la clave `OFFLINE` en `SharedPreferences`: la carrera entre `acknowledge()` y `collect()` sobrescribe la lista y **pierde pomodoros completados** que nunca llegan al teléfono.
  - **D**: Sin `goAsync()`, Wear OS puede finalizar el proceso antes de que `putDataItem` se entregue a Play Services; además, si la alarma llega apenas antes del fin, vibra dos veces.
- **Recomendación**: Sincronizar los métodos de estado de `LocalPlan` (`@Synchronized` o `Mutex`), acotar `(now - pausedAt).coerceAtLeast(0)`, añadir un receptor de `BOOT_COMPLETED`/`MY_PACKAGE_REPLACED` en Wear, basar el avance en `elapsedRealtime` (con traducción solo tras reinicio), y en `LocalPlanReceiver` usar `goAsync()` para esperar `putDataItem().await()` y vibrar solo si `refresh()` indica cambio de sesión o fin del plan.
- **Esfuerzo estimado**: medio

---

### 8. En salas de estudio, desfase de reloj (> 2 s) o reconexión cerca del fin de sesión descarta un pomodoro trabajado sin registrarlo
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/data/room/StudyRoomRepository.kt:174`, `code/data/room/StudyRoomRepository.kt:205`, `code/data/room/StudyRoomRepository.kt:212-213`, `code/data/room/StudyRoomRepository.kt:243-256`, `code/timer/TimerEngine.kt:211-265`
- **Escenario**: El anfitrión y un invitado tienen una diferencia de reloj de pared > 2 s (o el invitado estuvo en Doze / sin red al concluir un pomodoro). En la siguiente actualización de la sala (pausa, reanudación o reconexión), `StudyRoomRepository` calcula `elapsed` restando el `startedAt` del reloj del anfitrión contra el `clock.millis()` del invitado y llama a `engine.follow()`.
- **Problema**: Si `follow()` calcula `index = 1` (descanso) mientras el motor local aún está en `index = 0` con `remainingMillis > 2_000L` (línea 247), reemplaza `TimerState.Active` directamente por `index = 1` **sin invocar `finishCurrent()`**. El invitado pierde el registro del pomodoro completado, su racha y sus recompensas. Además, si el usuario ya tenía un plan local corriendo y se une a una sala aún sin iniciar, `attach()` fija `engine.roomLink = this`: desde ese momento Pausar (`onPause()` retorna `true` sin pausar porque `!current.started`) y Saltar dejan de funcionar sobre su plan local.
- **Recomendación**: Usar marcas de tiempo del servidor (`FieldValue.serverTimestamp()` o estimación de desfase cliente-servidor) en lugar de `clock.millis()` entre dispositivos; en `TimerEngine.follow()`, cuando `same == true` y `index > s.index`, evitar pisar una sesión local próxima a concluir sin registrarla; y detener explícitamente (o impedir) un plan local previo antes de enlazar `engine.roomLink` a una sala en espera.
- **Esfuerzo estimado**: medio

---

### 9. Al despertar de proceso muerto justo al terminar el plan, se pierden etiqueta, lugar, aviso al reloj y respaldo automático
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/service/TagTracker.kt:43-67`, `code/service/PlaceTracker.kt:63-100`, `code/LabPomodoroApp.kt:75-87`, `code/service/TimerAlarmReceiver.kt:21-31`
- **Escenario**: Android mata el proceso durante un plan con etiqueta y lugar activos. La alarma despierta el proceso al concluir la última sesión del plan (o una intermedia).
- **Problema**:
  1. `TagTracker` y `PlaceTracker` restauran el id guardado colectando `engine.state` (`StateFlow`, conflated) en una corrutina distinta a la que colecta `engine.events`. Al terminar la última sesión en `restoreLocked()`, `engine.state` pasa de `Idle → Active → Finished` en microsegundos: los colectores solo observan `Finished`, nunca restauran `_current` ni `currentPlaceId`, y la última sesión se guarda **sin etiqueta ni lugar** (y en sesiones intermedias hay carrera entre ambos colectores).
  2. `WearSync` y `AutoBackup` arrancan diferidos dentro de `runWhenIdle` (`LabPomodoroApp.kt:79-87`) y `TimerAlarmReceiver` llama a `pending.finish()` sin esperarlos: al concluir la última sesión (sin `TimerService`), el proceso puede suspenderse antes de publicar `FINISHED` en el reloj o ejecutar `AutoBackup`.
- **Recomendación**: Incluir `planSeed` en `TimerEvent.SessionEnded` para que `TagTracker` y `PlaceTracker` resuelvan el id directamente desde `SharedPreferences` si aún no estaba en memoria (sin depender de observar `TimerState.Active`); e iniciar `WearSync` fuera de `runWhenIdle` (o coordinar la finalización de `TimerAlarmReceiver` para esperar con timeout breve la publicación a Wear OS y el etiquetado).
- **Esfuerzo estimado**: medio

---

### 10. En Wear OS, al terminar un plan autónomo reaparece un temporizador fantasma del teléfono, y el Tile cuenta en negativo si se pierde conexión
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/wear-app/WatchTimerService.kt:39-42`, `code/wear-app/WatchTimerService.kt:50`, `code/wear-app/LastTimer.kt:37`, `code/wear-app/TimerTileService.kt:44`, `code/wear-app/TimerTileService.kt:120-126`
- **Escenario**:
  - **A**: El teléfono tenía un plan activo (guardado en `LastTimer`). El usuario se aleja e inicia un `LocalPlan` en el reloj; mientras tanto el teléfono termina o detiene su plan y envía `IDLE`/`FINISHED`. `WatchTimerService` entra en `if (!timer.active) return` (línea 40) antes de `LastTimer.save()`. Al acabar el `LocalPlan`, `shownTimer()` cae en `LastTimer.read()`.
  - **B**: Con un plan del teléfono activo en el Tile del reloj, se pierde conexión Bluetooth o el teléfono retrasa el cierre por Doze y el reloj supera `timer.endsAt`.
- **Problema**: En **A**, el Tile y la complicación vuelven a mostrar el estado `ACTIVE` caducado del teléfono en vez de inactivo/finalizado. En **B**, `TimerTileService.countdown()` usa `DynamicInstant.platformTimeWithSecondsPrecision().durationUntil(endsAt)` sin acotar y con `freshnessIntervalMillis = 0` sin `TimeInterval` en el timeline: al pasar `endsAt`, el Tile muestra una cuenta regresiva **negativa** indefinidamente.
- **Recomendación**: En `WatchTimerService.onDataChanged()`, guardar siempre el estado recibido en `LastTimer` (omitiendo solo vibración y notificación mientras `LocalPlan` esté activo); en `TimerTileService`, añadir una entrada en `Timeline` con validez hasta `endsAt` y una entrada posterior en `0:00` (o acotar la duración dinámica a ≥ 0).
- **Esfuerzo estimado**: bajo

---

### 11. El recordatorio de racha se pierde tras actualizar la app y se desajusta con cambios de zona horaria/hora; la liga no reinicia semana si el proceso cruza el lunes UTC
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/AndroidManifest.xml:112-118`, `code/service/StreakReminderScheduler.kt:55-71`, `code/service/StreakReminderScheduler.kt:120-145`, `code/service/LeagueSync.kt:37-40`, `code/data/repository/SessionRepository.kt:35`, `code/data/repository/SessionRepository.kt:53-55`
- **Escenario**:
  - **A**: Play Store actualiza la app en segundo plano (`MY_PACKAGE_REPLACED`), borrando las alarmas de `AlarmManager`.
  - **B**: El usuario viaja a otra zona horaria o cambia manualmente la hora del dispositivo sin reiniciar el proceso.
  - **C**: La app permanece en memoria al cruzar el lunes 00:00 UTC.
- **Problema**:
  - **A**: `StreakReminderReceiver` solo registra `BOOT_COMPLETED` (falta `MY_PACKAGE_REPLACED`): tras actualizar, el recordatorio diario deja de sonar hasta que el usuario abra la app, arriesgando la racha.
  - **B**: Tampoco escucha `ACTION_TIMEZONE_CHANGED` ni `ACTION_TIME_CHANGED`, manteniendo la alarma `RTC_WAKEUP` en el instante de la zona anterior. Además, si el `Clock` inyectado (su proveedor DI no está en `code/`: *sin verificar*) es `Clock.systemDefaultZone()` singleton, `clock.zone` queda congelado en la zona de arranque, registrando `epochDay`/`hourOfDay` erróneos en `SessionRepository` y evaluando el día incorrecto en `ChallengeSync` y `StreakReminderScheduler`.
  - **C**: `LeagueSync.weeklyXp()` evalúa `LeagueRules.weekStart(clock.instant())` una única vez al suscribirse: si el proceso cruza el lunes UTC, sigue acumulando minutos de la semana anterior en la nueva.
- **Recomendación**: Registrar `MY_PACKAGE_REPLACED`, `ACTION_TIMEZONE_CHANGED` y `ACTION_TIME_CHANGED` en `StreakReminderReceiver` (reprogramando en esas acciones en vez de disparar `onAlarm()`); obtener `ZoneId.systemDefault()` dinámicamente en cada operación (no desde un `Clock` con zona fija); y recalcular `weekStart` periódicamente o al insertar sesiones en `LeagueSync`.
- **Esfuerzo estimado**: bajo

---

### 12. Huecos en los arreglos 2 y 3 ante cambios de hora de pared: reloj Wear OS desincronizado, `endedAt < startedAt` y pérdida/falso cierre del plan tras reinicio
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/wear/WearSync.kt:60-83`, `code/timer/TimerEngine.kt:283-303`, `code/timer/TimerEngine.kt:336`, `code/service/TimerService.kt:44-52`
- **Escenario**:
  - **A**: Durante un plan activo con el reloj emparejado, cambia la hora de pared del teléfono (+1 h o -1 h). `TimerService` republica la notificación (arreglo 3), pero `engine.state` no cambia.
  - **B**: La hora de pared retrocede 1 h durante un pomodoro de 25 min y la sesión termina normalmente.
  - **C**: La hora de pared retrocede antes de reiniciar (o al reiniciar, `BOOT_COMPLETED` se ejecuta antes de que NTP/NITZ sincronice la hora) y `restoreLocked()` entra por `!sameBoot` (arreglo 2).
- **Problema**:
  - **A**: `WearSync` publica `KEY_ENDS_AT = System.currentTimeMillis() + remaining` solo cuando cambia `Snapshot`: el reloj queda desfasado (o en `0:00`) hasta el siguiente cambio de sesión.
  - **B**: `TimerEngine.finishCurrent()` (línea 336) calcula `endedAt` con el nuevo `time.now()`, mientras `sessionStartedAt` conserva la hora anterior, guardando en Room una sesión con `endedAtMillis < startedAtMillis`.
  - **C**: Tras un reinicio (`!sameBoot`), si `nowWall < snapshot.savedAtWallMillis`, `age < 0` hace que `restoreLocked()` ejecute `store.save(null)` y **descarte el plan completo**; si la hora se había adelantado antes del reinicio, `endsAtElapsed - bootShift` adelanta el cierre y registra como completadas sesiones que no ocurrieron.
- **Recomendación**: Suscribir `WearSync` a `ACTION_TIME_CHANGED` para republicar `KEY_ENDS_AT`; en `finishCurrent()`, normalizar `startedAt` si `endedAt < startedAt` (p. ej. derivando de `actualSeconds`); y en `restoreLocked()` tras `!sameBoot`, tolerar pequeños retrocesos de hora de pared al arranque antes de descartar el snapshot (o conservarlo en pausa/reintentar tras `ACTION_TIME_CHANGED`).
- **Esfuerzo estimado**: medio

---

### 13. Efectos fuera del `Mutex` en `TimerEngine`, bloqueo del `Mutex` al recuperar > 16 sesiones y fallo en primer toque del mosaico tras muerte de proceso
- **Severidad**: 🟢 Menor
- **Dónde**: `code/timer/TimerEngine.kt:51`, `code/timer/TimerEngine.kt:83-84`, `code/timer/TimerEngine.kt:266-269`, `code/timer/TimerEngine.kt:307-312`, `code/timer/TimerEngine.kt:362`, `code/service/TimerTileService.kt:61-73`
- **Escenario**:
  - **A**: `start()` libera el `mutex` y, antes de llegar a las líneas 83–84, `reset()` desde la notificación o el reloj toma el `mutex` y detiene el plan.
  - **B**: El proceso muere con un plan extendido (> 16 sesiones pendientes; `MAX_POMODOROS = 24` permite hasta 47 sesiones) y el usuario abre la app horas después.
  - **C**: Tras morir el proceso con un plan activo, el usuario pulsa el mosaico de Ajustes Rápidos (`TimerTileService.onClick`) antes de que finalice `ensureRestored()`.
- **Problema**: En **A**, `start()` arranca `TimerService` y emite `PlanStarted` sobre un plan ya en `Idle`: suena el inicio tras detener y `PlaceTracker` lanza una ubicación de 15 s sin plan. En **B**, `finishCurrent()` emite a `_events` (`extraBufferCapacity = 16`, `BufferOverflow.SUSPEND`) **manteniendo el `mutex`**, por lo que a partir de la sesión 17 el candado queda bloqueado esperando a colectores que hacen I/O en Room/DataStore. En **C**, `TimerTileService.onClick()` lee `engine.state.value` (`Idle`), llama a `engine.start()` en vez de `pause()`, y el toque del usuario no pausa el plan.
- **Recomendación**: Acumular eventos dentro del `mutex` y emitirlos (solo si la transición sigue vigente) después de liberarlo o mediante `tryEmit`/cola sin bloqueo; y llamar a `engine.ensureRestored()` al inicio de `TimerTileService.onClick()` (y de `MainActivity.handleShortcut()` antes de modificar `selectedTag`).
- **Esfuerzo estimado**: bajo

---

### 14. `FileTimerStore.load()` anula la recuperación `.bak` de `AtomicFile` y la persistencia no atómica puede duplicar sesiones en Room
- **Severidad**: 🟢 Menor
- **Dónde**: `code/service/FileTimerStore.kt:47-53`, `code/timer/TimerEngine.kt:337-360`, `code/wear/WearCommandService.kt:77-81`
- **Escenario**:
  - **A**: En dispositivos donde `AtomicFile` utiliza respaldo `.bak` (Android 10 y anteriores; `MainActivity.kt:221` mantiene compatibilidad `< Android 12`), el proceso muere después de que `startWrite()` renombra `timer_plan.json` a `.bak` y antes de `finishWrite()`.
  - **B**: El proceso muere justo entre `sessions.record()` (Room) y `FileTimerStore.save()` (en `finishCurrent()`), o entre `sessions.record()` y `prefs.edit().apply()` asíncrono en `WearCommandService.recordOffline()`.
- **Problema**: En **A**, la guarda `if (!file.baseFile.exists()) return null` impide que `AtomicFile.readFully()` restaure el archivo `.bak` y el plan se pierde. En **B**, al reabrir la app el snapshot (o el `DataItem` de Wear) vuelve a procesar la misma sesión y la inserta **duplicada** en Room, otorgando doble progreso y recompensas.
- **Recomendación**: Eliminar `if (!file.baseFile.exists())` en `FileTimerStore.load()` y capturar `FileNotFoundException` sobre `file.readFully()`; añadir una restricción de unicidad/idempotencia en `SessionDao` (esquema de Room no presente en `code/`: *sin verificar*) por `startedAtMillis` + `type` (o `sessionId` determinista con `IGNORE`); y usar `.commit()` en `WearCommandService.recordOffline()`.
- **Esfuerzo estimado**: bajo

---

### 15. Parpadeo de No Molestar (`FocusDnd`) al recuperar proceso muerto y carrera de salida del hilo en `FocusSoundPlayer`
- **Severidad**: 🟢 Menor
- **Dónde**: `code/service/FocusDnd.kt:35-62`, `code/LabPomodoroApp.kt:72`, `code/LabPomodoroApp.kt:76`, `code/service/FocusSoundPlayer.kt:26-36`, `code/service/FocusSoundPlayer.kt:80-89`
- **Escenario**:
  - **A**: Android mata el proceso durante una sesión de trabajo con No Molestar automático activo y `START_STICKY` lo reinicia. `focusDnd.start()` empieza antes de que termine `engine.ensureRestored()`.
  - **B**: El usuario pausa o termina un trabajo (iniciando el fundido de salida del sonido de concentración) y reanuda en el instante en que el hilo `focus-sound` salió del `while` pero sigue ejecutando `finally { track.stop(); track.release() }`.
- **Problema**: En **A**, `FocusDnd` recibe primero `TimerState.Idle`, desactiva DND (`restore()`) y milisegundos después `ensureRestored()` emite `Active(WORK)` y lo reactiva, dejando pasar notificaciones durante el parpadeo. En **B**, `FocusSoundPlayer.play()` ve `thread?.isAlive == true` y no arranca un hilo nuevo; el hilo saliente termina y el sonido de concentración queda en silencio.
- **Recomendación**: En `FocusDnd.start()`, llamar a `engine.ensureRestored()` antes de colectar `engine.state`; en `FocusSoundPlayer`, verificar la condición de salida y limpiar `thread = null` dentro de `synchronized(this)` en `run()`.
- **Esfuerzo estimado**: bajo

---

## Lo que conviene conservar

1. **Reloj monotónico con `BOOT_COUNT` e idempotencia en `onDeadline()`**: `code/timer/TimerEngine.kt:134-143`, `code/timer/TimerEngine.kt:283-295` y `code/core/di/TimerModule.kt:49-54` protegen `endsAtElapsed` frente a cambios de hora sin reinicio y reprograman la alarma si llega adelantada.
2. **Recompensas y retos derivados de Room y no de eventos efímeros**: `code/service/RewardSync.kt:22-26` y `code/service/ChallengeSync.kt:27-42` observan el historial persistido (`totalWorkSeconds`, `allSessions`), de modo que las sesiones cerradas con la app muerta siguen otorgando recompensas sin perderse.
3. **Cronómetro del widget en `elapsedRealtime` y refresco de notificación ante cambio de hora/pantalla**: `code/widget/TimerWidget.kt:250` evita desajustes de hora de pared en el widget, y `code/service/TimerService.kt:44-52` / `112-117` corrige el cronómetro de la notificación al cambiar la hora o encender la pantalla mientras el servicio está activo.

---

## Escenarios de prueba faltantes

### Pruebas unitarias / instrumentadas
1. **Arranque en frío de `TimerEffects` + `TimerEngine.onDeadline()` (con sonidos normales y Pro `labSounds`)**: simular proceso muerto justo al vencer la sesión, lanzando `TimerEffects.start()` y `onDeadline()` en paralelo. *Resultado esperado*: `TimerEffects` recibe el evento sin pérdida, espera a que el sonido termine de cargar en `SoundPool` y reproduce audio y vibración exactamente una vez.
2. **Recuperación de `TagTracker` y `PlaceTracker` cuando la última sesión acaba con el proceso cerrado**: restaurar un snapshot vencido cuya sesión es la última del plan (`Idle → Active → Finished`). *Resultado esperado*: la sesión guardada en Room recibe tanto su `tagId` como su `placeId`.
3. **`StudyRoomRepository.onStop()` / `TimerEngine.reset()` sin red**: inyectar un borrado remoto que no completa nunca y llamar a `engine.reset()`. *Resultado esperado*: `engine.state` pasa a `Idle` de inmediato sin quedar bloqueado y `StudyRoomRepository.lock` queda libre.
4. **`TimerEngine.follow()` con desfase de reloj > 2 s al cruzar límite de sesión**: motor local en sesión `0` con 5 s restantes mientras la sala reporta sesión `1`. *Resultado esperado*: la sesión `0` no se descarta silenciosamente (se registra o concluye según política definida) y no se duplican registros.
5. **`TimerEngine.start()` y `follow()` cuando `TimerServiceLauncher` lanza `ForegroundServiceStartNotAllowedException`**: simular fallo del lanzador en segundo plano. *Resultado esperado*: no hay crash, el estado pasa a `Active`, se emite `PlanStarted` y al reabrir el flujo principal se reintenta iniciar el servicio.
6. **`LocalPlan` (Wear) ante retroceso de reloj en pausa y concurrencia `collect()`/`acknowledge()`**: atrasar el reloj durante pausa y ejecutar `resume()`; en otro test, entrelazar `collect()` y `acknowledge()`. *Resultado esperado*: `pausedTotal >= 0`, no se completan sesiones futuras y ningún pomodoro offline se pierde del JSON pendiente.
7. **Restauración de > 16 sesiones vencidas en `TimerEngine`**: plan de 24 pomodoros (47 sesiones) vencido con colectores lentos de `events`. *Resultado esperado*: `restoreLocked()` termina sin interbloquear el `mutex` y registra las 47 sesiones una sola vez.
8. **Reinicio (`!sameBoot`) con hora de pared atrasada respecto al snapshot**: `Fixture` con `boot = 2` y `wallShift = -120_000L`. *Resultado esperado*: el plan no se borra de forma irrecuperable ni completa sesiones futuras.
9. **Cierre de sesión tras retroceso de hora de pared en el mismo arranque**: `wallShift = -3_600_000L` antes de `onDeadline()`. *Resultado esperado*: el registro en `SessionRepository` cumple `endedAtMillis >= startedAtMillis` y mantiene `actualSeconds` correcto.

### Pruebas manuales en dispositivo/emulador (Android 14–16 y Wear OS)
10. **Alarma en frío con pantalla apagada (sin `kill` sintético en test unitario)**: matar el proceso (`kill -9`) 2 min antes de terminar un pomodoro con sonido y vibración activos (probar también con sonidos de laboratorio Pro) y esperar a la alarma. *Resultado esperado*: suena completo el audio elegido y vibra el patrón completo, incluso en la última sesión del plan.
11. **Doze profundo en plan 25/5 (con y sin `SCHEDULE_EXACT_ALARM`)**: forzar Doze (`adb shell dumpsys deviceidle force-idle`) durante un pomodoro de 25 min seguido de descanso de 5 min; repetir revocando `SCHEDULE_EXACT_ALARM` y encendiendo la pantalla 10 s antes del fin. *Resultado esperado*: el descanso de 5 min no se retrasa 4 min ni queda silencioso, y al encender la pantalla el contador nunca se congela en `00:00`.
12. **Inicio desde reloj Wear OS con teléfono bloqueado en segundo plano**: dejar la app del teléfono en segundo plano (o cerrada), bloquear el teléfono y pulsar **Iniciar** en el reloj. *Resultado esperado*: la app del teléfono no crashea, el plan arranca sincronizado y avisa al terminar.
13. **Acciones del widget (Pausar/Saltar/Detener) inmediatamente tras matar el proceso**: ejecutar `kill -9` sobre el proceso y pulsar **Pausar** o **Detener** en el widget antes de que pasen 10 s. *Resultado esperado*: la acción surte efecto de inmediato y actualiza el widget sin errores de servicio en segundo plano.
14. **Actualización de la app y cambio de zona horaria con recordatorio de racha activo**: activar recordatorio, ejecutar `adb install -r` y cambiar la zona horaria del dispositivo (`adb shell service call alarm ...` / Ajustes), sin abrir la app. *Resultado esperado*: `dumpsys alarm` muestra la alarma de `StreakReminderReceiver` reprogramada para la hora elegida en la nueva zona.
15. **Transición de plan autónomo en Wear OS tras finalizar plan en el teléfono y desconexión en el Tile**: correr `LocalPlan` mientras el teléfono pasa a `IDLE`, detener `LocalPlan` y comprobar Tile y complicación; luego iniciar un plan en el teléfono, desconectar Bluetooth y esperar a pasar `endsAt`. *Resultado esperado*: no reaparece ningún temporizador fantasma del teléfono y el Tile se detiene en `0:00` sin contar en negativo.
