# Auditoría 3: confiabilidad del temporizador (22 de diciembre de 2026, versión 1.12)

Modelo elefante–pez dorado. Claude leyó el motor y encontró tres fallos; los confirmó con pruebas
unitarias que fallaban y los corrigió. Probó en el emulador la actualización de la app, la muerte
del proceso, el cambio de hora y el reinicio ([`escenarios.md`](escenarios.md)). Luego escribió
[`brief.md`](brief.md). Gemini (`agy`, sesión nueva, solo lectura) revisó el código como pez dorado
con [`prompts/`](prompts/). Informe: [`informe.md`](informe.md), con 15 hallazgos y una lista de
pruebas faltantes. Claude verificó cada hallazgo contra el código antes de corregirlo.

## Encontrado antes de la revisión (con prueba unitaria que fallaba)

| Fallo | Qué se hizo |
|---|---|
| Si Android cerraba la app y la alarma la despertaba al terminar la sesión, no sonaba ni vibraba (se trataba como "terminó con la app cerrada") | Si terminó hace menos de 1 min, se avisa (`LATE_ALERT_WINDOW_MILLIS`) |
| Un cambio de hora de más de 60 s con la app cerrada se tomaba como reinicio: movía el fin de la sesión; atrasar la hora descartaba el plan | El plan guarda `Settings.Global.BOOT_COUNT`; mismo arranque = `elapsedRealtime` vale y la hora de pared no importa |
| El cronómetro de la notificación (hora de pared) quedaba mal tras cambiar la hora | Se vuelve a publicar con `ACTION_TIME_CHANGED` y al encender la pantalla |

## Hallazgos de Gemini aplicados

| # | Hallazgo | Qué se hizo |
|---|---|---|
| 1 | El aviso tras despertar a la app cerrada podía no sonar: sonido aún cargando, evento emitido antes de suscribirse, `goAsync` liberado antes de sonar | `TimerEffects` se suscribe en el acto (`CoroutineStart.UNDISPATCHED`) y espera a que cargue el sonido (hasta 2 s); el receptor de la alarma mantiene el teléfono despierto 4 s |
| 2 | En Doze las alarmas "allow while idle" pueden atrasarse minutos; el `delay` no avanza con el CPU dormido; el reloj podía quedarse en 00:00 | Con permiso de alarma exacta, `setAlarmClock` (como el temporizador del sistema; se reprograma si cambia la hora). Al encender la pantalla y al abrir la app se revisa si la sesión ya terminó |
| 3 | Sin red, Detener en una sala se quedaba colgado | Las escrituras de la sala no esperan al servidor (Firestore las aplica en local y las sube después) |
| 4 | Iniciar desde el reloj o desde una sala con la app en segundo plano cerraba la app (`ForegroundServiceStartNotAllowedException`) | El motor captura el fallo; `start()` devuelve si pudo arrancar el servicio (el mosaico abre la app si no) |
| 5 | Si el servicio no pudo arrancar, la notificación no volvía al abrir la app | `MainActivity.onStart` arranca el servicio si hay plan |
| 6 | Botones de notificación, widget y ventana flotante con `PendingIntent.getService` (bloqueado desde segundo plano) | Nuevo `TimerActionReceiver` (broadcast) |
| 7 | Reloj: plan propio sin alarma tras reiniciar, pausa con la hora atrasada, carreras, vibración doble | Receptor de `BOOT_COMPLETED`/`MY_PACKAGE_REPLACED`, pausa acotada a ≥ 0, `@Synchronized`, vibra solo si cambió de sesión |
| 8 | En una sala, si la sala ya iba en la sesión siguiente, la de aquí se saltaba sin registrarse | Se da por terminada y se registra (con su pomodoro y recompensas) |
| 9 | Plan recuperado que termina de golpe: la sesión quedaba sin etiqueta ni lugar | El evento lleva la semilla del plan; etiqueta y lugar salen de lo guardado; suscripción en el acto |
| 10 | Mosaico del reloj contaba en negativo sin conexión; reaparecía un plan del teléfono ya terminado | Línea de tiempo con "00:00" desde el fin; se guarda siempre lo último del teléfono |
| 11 | Recordatorio de racha perdido al actualizar o cambiar la hora o la zona; la liga no cambiaba de semana con la app abierta | Receptor con `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`; la semana se recalcula cada 15 min |
| 12 | Reloj Wear desfasado tras cambiar la hora; fin antes del inicio con la hora atrasada; reinicio con la hora atrasada descartaba el plan | `WearSync` reenvía al cambiar la hora; el inicio se deduce de la duración; tras reiniciar se tolera hasta 1 h hacia atrás |
| 13 | Más de 16 sesiones al recuperar podían frenar el candado; el mosaico no recuperaba el plan antes de actuar | Buffer de 64 eventos (y ningún receptor de eventos llama al motor: no hay bloqueo); `ensureRestored()` en el mosaico |
| 14 | `FileTimerStore.load()` impedía recuperar el respaldo `.bak` de `AtomicFile` | Lee con `readFully()` directamente |
| 15 | No Molestar parpadeaba al recuperar el plan; el sonido de concentración podía quedar mudo al reanudar | `FocusDnd` recupera el plan antes de observar; el hilo del sonido decide salir con el mismo candado que `play()` |

Descartado: la parte del 11 sobre la zona horaria fija del `Clock` (el proveedor es
`SystemZoneClock`, que la lee en cada llamada).

## No aplicado

- **8 (resto)**: marcas de tiempo del servidor en las salas y unir una sala con un plan propio en
  curso. Cambia el protocolo de la sala.
- **13A**: `PlanStarted` si se detiene justo entre que empieza y se emite. Ventana de microsegundos.
- **14B**: sesiones duplicadas si el proceso muere entre guardar la sesión y guardar el plan. Pide
  un índice único en Room (migración).
- **7 (resto)**: el plan propio del reloj sigue en hora de pared (`RTC_WAKEUP`).
- Efecto visible del punto 2: con permiso de alarma exacta, Android muestra el ícono de alarma y la
  "próxima alarma" (el fin de la sesión) en la barra de estado y la pantalla de bloqueo. Aceptado
  por el autor el 22/12/2026: se queda así.
