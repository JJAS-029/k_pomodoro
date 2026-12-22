# Lab Pomodoro 1.12 — brief para la auditoría de confiabilidad del temporizador

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).
Todo lo que necesitas está aquí, en `escenarios.md` y en `code/`.

## 1. Qué es la app
Temporizador Pomodoro para Android (Kotlin, Compose, Hilt, Room, DataStore, Firebase). El usuario
arma un plan de 1 a 4 horas (pomodoros, descansos cortos y largos) y lo deja correr con la pantalla
apagada, la app en segundo plano o el teléfono en la mesa. Cada sesión completada da recompensas
(elementos químicos, rachas, medallas), así que **perder, duplicar o registrar mal una sesión** es un
fallo visible para el usuario, igual que **no avisar** (sonido y vibración) al terminar una sesión.

## 2. Cómo funciona el temporizador
- `code/timer/TimerEngine.kt`: máquina de estados (singleton). El fin de sesión se guarda como marca
  de `elapsedRealtime` (`endsAtElapsed`). Dos vías llaman a `onDeadline()`: un `delay` interno y una
  alarma exacta `ELAPSED_REALTIME_WAKEUP` con `setExactAndAllowWhileIdle`
  (`code/service/AlarmDeadlineScheduler.kt`, `TimerAlarmReceiver.kt`).
- Cada cambio se guarda en un archivo (`code/service/FileTimerStore.kt`, AtomicFile en
  `noBackupFilesDir`). Si Android cierra el proceso, `ensureRestored()` lo recupera al despertar
  (app, servicio, alarma, arranque del teléfono o actualización: `TimerRestoreReceiver.kt`).
- Servicio en primer plano `code/service/TimerService.kt` (`START_STICKY`, tipo `specialUse`) con
  notificación de cronómetro (`TimerNotifications.kt`), efectos de fin de sesión
  (`TimerEffects.kt`: sonido, vibración, No Molestar), widget (`code/widget/`), mosaico de ajustes
  rápidos (`TimerTileService.kt`), reloj Wear OS (`code/wear/WearSync.kt`,
  `code/wear-app/`) y salas de estudio compartidas por Firebase
  (`code/data/room/StudyRoomRepository.kt`, `code/timer/RoomLink.kt`, `TimerEngine.follow`).
- Pruebas del motor: `code/test/TimerEngineTest.kt` (reloj simulado; `Fixture.kill()` simula que
  Android cierra el proceso).

## 3. Ya corregido en esta auditoría (antes de tu revisión; revísalo también)
1. Si Android había cerrado la app y la alarma la despertaba al terminar la sesión, la sesión se
   cerraba como "terminó con la app cerrada" (`late = true`): **sin sonido ni vibración**. Ahora,
   si terminó hace menos de 1 min, avisa (`LATE_ALERT_WINDOW_MILLIS`).
2. El reinicio del teléfono se detectaba por la diferencia entre hora de pared y `elapsedRealtime`:
   un cambio de hora > 60 s (manual o de la red) con el proceso cerrado movía el fin de la sesión, y
   atrasar la hora descartaba el plan. Ahora el plan guarda `Settings.Global.BOOT_COUNT`.
3. La notificación usa la hora de pared para su cronómetro: ahora se vuelve a publicar con
   `ACTION_TIME_CHANGED` y al encender la pantalla.

## 4. Qué se audita
1. **Proceso cerrado por Android** (poca memoria, fabricantes agresivos, "deslizar" la app):
   ¿se recupera el plan? ¿se avisa a tiempo? ¿se registra cada sesión una sola vez?
2. **Doze y reposo**: ¿la alarma llega a tiempo? ¿qué pasa sin el permiso de alarma exacta
   (Android 14+ no lo concede por defecto)? ¿el `delay` del motor sirve como respaldo?
3. **Cambio de hora, zona horaria y horario de verano**: historial, rachas por día, recordatorios.
4. **Reinicio del teléfono y actualización de la app a mitad del plan.**
5. **Condiciones de carrera**: alarma y `delay` a la vez, botones de la notificación, widget,
   mosaico, reloj y sala a la vez; `Mutex`; eventos emitidos fuera del candado.
6. **Sincronización con el reloj Wear OS y con las salas**: estados contradictorios, reloj sin
   teléfono, sala que se cae.
7. **Restricciones de Android 14–16**: servicio en primer plano desde segundo plano, `specialUse`,
   `BOOT_COMPLETED`, permisos de notificaciones y alarmas exactas revocados.

## 5. Lo que ya se probó
Ver `escenarios.md` (emulador Android 15 y pruebas unitarias).

## 6. Lo que no se debe reportar
- Rendimiento, batería, diseño visual, textos, estilo de código: son otras auditorías.
- Seguridad de Firebase (reglas, datos personales): es la auditoría siguiente.
- "Agregar más pruebas" sin decir qué escenario concreto fallaría.
- Lo que solo pasa si el usuario detiene la app con "Forzar detención" en los ajustes (Android
  cancela sus alarmas a propósito); sí cuenta qué ve al volver a abrirla.
