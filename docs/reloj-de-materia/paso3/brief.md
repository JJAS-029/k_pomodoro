# Lab Pomodoro 1.13 · Paso 3 del "reloj de materia": brief para revisión de errores

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).

## 1. Contexto
App Android (Kotlin, Compose, Room, DataStore, Hilt) de temporizador Pomodoro con tema de química.
Cada 25 min de enfoque **acumulado** (solo pomodoros completados) se gana un elemento básico y cada
60 min uno raro. Los premios se sortean antes y se reservan (`PrizeBook` en `PrizeStore.kt`), y
`LabRepository.syncRewards` (llamado desde `RewardSync.kt` cada vez que cambia el enfoque guardado)
entrega exactamente lo reservado. Los pasos 1 y 2 (ya revisados) dejaron la lógica y la vista
`AtomView`.

Este paso 3 conecta el "reloj de materia" (un átomo en lugar del matraz del temporizador):
- **Modelo** (`MatterClock.kt`, `cambios.diff` › `AppSettings`, `SettingsRepository`): ajustes
  `timerDisplay` (matraz/átomo), `atomStyle` (Bohr/nube), `atomSource` (el que vas a ganar / al azar
  / fijo) y `atomElement`. El modelo de Bohr se compra con 40 repetidos (clave `ATOM_BOHR` en
  `ownedGlassware`); la nube viene con Pro. Con Pro y sin Bohr se ve la nube. Los ajustes viajan en
  el respaldo (se exportan todas las claves salvo unas pocas: `SettingsRepository_respaldo_extracto.kt`).
- **Temporizador** (`TimerViewModel.kt`): `nextPrize` reserva el próximo elemento básico
  (`LabRepository.reserveNextPrize`) junto con el enfoque guardado; `atom()` arma `AtomUi`:
  elemento (secreto = el próximo premio), `formed` = avance hacia el siguiente elemento (enfoque
  guardado + lo que va del pomodoro, lleno hasta completarlo), `ring` = avance de la sesión,
  `earned` = elementos básicos ganados (cuando sube, se revela el secreto).
- **Hallazgo #8 del paso 1**: `prizes` (premios de la sesión de trabajo en curso) leía el enfoque
  guardado una sola vez al empezar la sesión, sin coordinarse con `syncRewards`; ahora se combina
  con el flujo `totalWork` y se recalcula cuando cambia (las reservas existentes se respetan).
- **Pantalla** (`MatterClockDial.kt`, `cambios.diff` › `MainScreen`): disco oscuro, anillo de la
  sesión, átomo, símbolo "?" o el del elemento; al subir `earned` con un secreto a la vista, fotón y
  revelación 4 s; partículas alfa en radiactivos; cesio con frase especial. Sin mechero; la ventana
  flotante, el widget, el reloj de pulsera y el modo ambiente siguen con el matraz.
- **Laboratorio** (`MatterClockShop.kt`, `AtomPreviewCard.kt`, `cambios.diff` › `GlassShop`,
  `LabViewModel`, `LabScreen`, `LabNavHost`): compra de Bohr (lo pone en uso), tarjeta de la nube
  (Pro), selectores; en la ficha, "Usar en el reloj de materia" fija el elemento.
- Pruebas: `MatterClockTest.kt`. Todo compila, 164 pruebas pasan, lint sin errores. Probado en
  emulador: al completar un pomodoro se reveló Fe y la app entregó Fe.

## 2. Qué buscar
1. **Premios**: ¿puede el átomo secreto revelar un elemento distinto del que se entrega? Carreras
   entre `nextPrize`, `prizes`, `syncRewards` y `reservePrizes`/`reserveNextPrize` (orden, índices,
   reservas que se pisan o quedan huérfanas, premios raros, retos). ¿Queda bien el hallazgo #8?
2. **Lógica de `atom()`**: `formed`, `ring`, `seed` (el descanso debe seguir con el elemento del
   pomodoro anterior), `pool` en reposo, `hidden`, pausas, plan terminado, sesiones de más de 25 min.
3. **Revelación en `MatterClockDial`**: falsos positivos (cambiar de modo, restaurar un respaldo,
   cambiar de fuente, recomposición, rotar la pantalla) o revelaciones perdidas.
4. **Ajustes**: `activeTimerDisplay`/`activeAtomStyle` al perder Pro, al restaurar un respaldo en
   otro teléfono, valores inválidos; compra de Bohr (doble toque, repetidos insuficientes).
5. **Compose y rendimiento**: `AtomUi` se recalcula cada segundo; trabajo de más, estados que no se
   reinician, `LaunchedEffect` con llaves incorrectas.
6. **Accesibilidad**: descripción de TalkBack, reducir movimiento.
7. **Pruebas** que faltan.

## 3. Qué NO reportar
- Estilo, nombres, comentarios en español. Ajustes estéticos.
- `AtomView.kt` y `PrizeStore.kt` van de referencia (ya revisados), salvo que el uso nuevo los rompa.
- Que la ventana flotante, el widget, el reloj de pulsera y el modo ambiente no muestren el átomo
  (decidido así).
