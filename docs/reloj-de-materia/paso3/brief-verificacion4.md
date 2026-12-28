# Lab Pomodoro 1.13 · Paso 3 del "reloj de materia": cuarta verificación (final)

Documento del "elefante" para un revisor "goldfish" sin contexto previo.

Contexto igual que en `informe_anterior.md`. Cambios tras ese informe:
- Problemas 1 y 2: la celebración en curso la lleva `TimerViewModel` (`showing`): la pantalla
  (`MatterClockDial`) avisa `onRevealShown` al empezar; el ViewModel guarda el elemento, borra
  `pendingReveal` del repositorio y lo sigue mostrando `ATOM_REVEAL_MILLIS` (5,6 s); llamadas
  repetidas mientras se muestra se ignoran. `MatterClockDial` ya no tiene estado propio de la
  revelación (solo anima el fotón al cambiar `atom.reveal`), así que al girar la pantalla continúa
  y al salir y volver no se repite. `atomMode = átomo activo && (atom != null || next == null)`.
- Problema 3: `reserveNextPrize(showSecret) { total }` lee el enfoque de Room dentro del mutex.
  El orden de `importFromBackup` tras `replacingInventory` se deja (si falla la base de datos no
  deben cambiar los ajustes); al emitir los ajustes nuevos, `nextPrize` corrige el secreto.
- Problema 4: `nextPrize` usa `WhileSubscribed(0, 0)`; y `LabViewModel` (Cristalería) llama a
  `lab.forgetSecret()` al quitar el átomo o elegir otra fuente, aunque la pantalla principal no
  esté a la vista.
- 14 pruebas instrumentadas y 163 unitarias pasan; probado en emulador: al terminar un pomodoro de
  25 min sale el fotón con el premio y luego el siguiente secreto al 0 %.

## Qué buscar
1. Si cada problema 1–4 del informe anterior quedó resuelto (tabla).
2. Solo errores nuevos reales introducidos por estos cambios, con escenario concreto y probable.

## Qué NO reportar
- Estilo, nombres, comentarios en español, ajustes estéticos, rendimiento menor.
- Que la ventana flotante, el widget, el reloj de pulsera y el modo ambiente no muestren el átomo.
- SharedPreferences en el hilo principal (aceptado).
