# Escenarios probados (22/12/2026)

Emulador Android 15 (API 35, imagen de producción, sin root), build 1.12 con los arreglos del
punto 3 del brief. Plan en curso: pomodoro de 25 min.

| Escenario | Cómo | Resultado |
|---|---|---|
| Actualizar la app a mitad del plan | `adb install -r` (dispara `MY_PACKAGE_REPLACED`) | Plan recuperado, misma alarma |
| Android mata el proceso | `run-as … kill -9 <pid>` (build de depuración) | El servicio (`START_STICKY`) vuelve a los ~10 s; alarma y notificación intactas |
| Cambio de hora +1 h y proceso muerto | `cmd alarm set-time`, `auto_time 0`, `kill -9` | Alarma en el mismo `elapsedRealtime` (antes del arreglo 2 se habría adelantado 1 h) |
| Reinicio del teléfono | Arranque en frío del emulador | `BOOT_COMPLETED` → plan recuperado, notificación de vuelta, alarma traducida al nuevo arranque (mismo fin en hora de pared) |
| Alarma exacta | `dumpsys alarm` | `ELAPSED_WAKEUP`, `exactAllowReason=permission`, `flags=0x5` (permitida en reposo) |

No probado en el emulador (cubierto solo por pruebas unitarias o sin cubrir):
- Alarma que despierta a la app cerrada justo al terminar (prueba
  `si la alarma despierta a la app cerrada justo al terminar, avisa con sonido`).
- Doze real con horas de reposo; alarma sin permiso de alarma exacta.
- Zona horaria y horario de verano durante un plan.
- Reloj Wear OS y salas de estudio.

Pruebas del motor: 28 en `code/test/TimerEngineTest.kt`, todas pasan.

## Después de los arreglos (22/12/2026)

| Escenario | Resultado |
|---|---|
| Fin de sesión con la pantalla apagada | Cambió de sesión a la hora exacta; la siguiente alarma quedó 25 min después al milisegundo (09:21:09.106 → 09:46:09.106) |
| Alarma | Ahora de despertador (`setAlarmClock`): `Next wake from idle`, `flags=0x3`; aparece el ícono de alarma en la barra de estado |
| Pausar y continuar desde la notificación | Funcionan por el nuevo receptor (`TimerActionReceiver`); la pausa congela el tiempo y continuar reprograma la alarma |
| Pruebas del motor | 34 (6 nuevas por los hallazgos de Gemini, 3 por los fallos encontrados antes), todas pasan |
