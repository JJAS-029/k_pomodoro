## Estado de cada hallazgo anterior

| # | ¿Resuelto? | Evidencia |
|---|---|---|
| 1 | Sí | [TimerViewModel.kt] › `retrying` relanza `CancellationException` y se usa en `prizes` (L207) y `nextPrize` (L221). |
| 2 | Sí | [LabRepository.kt] › `replacingInventory` incrementa `inventoryVersion`; [TimerViewModel.kt] › `prizes` y `nextPrize` la incluyen en la llave y `atom` (L394-396) descarta `secret` al cambiar de versión. |
| 3 | Sí | [LabRepository.kt] › `reserveNextPrize` devuelve `NextPrize(granted + pending, element)` bajo `mutex`; [TimerViewModel.kt] › `atom` compara `next.granted > s.index` contra `lab.basicGranted` (conteo real en Room). |
| 4 | Parcial | [TimerViewModel.kt] › `atom` olvida `secret` si `s.version != next.version`, pero persiste una carrera en [LabRepository.kt] › `replacingInventory` (Room emite `basicGranted` antes de subir `version`) y un `reveal` ya pendiente no se limpia al restaurar (ver problema nuevo #2). |
| 5 | Sí | [TimerViewModel.kt] › `secret`/`reveal` y [MatterClockDial.kt] › `MatterClockDial` conservan la revelación tras rotación y modo ambiente (mientras viva el proceso; ver problemas nuevos #3 y #6). |
| 6 | Sí | [TimerViewModel.kt] › `atom` no borra `secret` cuando `chosen` deja de ser `null` al actualizarse `inventoryItems` antes de `nextPrize`, por lo que `reveal` se activa al llegar `next.granted > s.index`. |
| 7 | Sí | [TimerViewModel.kt] › `atom` filtra `pool` por `planSeed` solo para `AtomSource.RANDOM` y usa `Long.MAX_VALUE` para `AtomSource.FIXED`. |
| 8 | Sin verificar | `SettingsRepository.kt` no está incluido en `codigo/`; [brief.md] afirma que `ownedGlassware` se guarda como texto separado por comas, pero no es verificable aquí. |
| 9 | Sí | [TimerViewModel.kt] › `TimerScreenState.atomMode`, `retrying` (L431-442) y [cambios_pantallas.diff] (`MainScreen.kt` › `MainContent` L606-611) evitan el destello del matraz con `Spacer` y reintentan 3 veces. |
| 10 | Sí | [MatterClockDial.kt] › `MatterClockDial` usa `R.string.atom_revealed` y `R.string.atom_cesium` en `caption`/`description` y añade un nodo con `LiveRegionMode.Polite` durante la revelación. |
| 11 | Sí | [MatterClockShop.kt] › `MatterClockSettings` busca con `state.items.any { it.element.atomicNumber == z && it.discovered }`. |
| 12 | Sí | [cambios_pantallas.diff] (`LabScreen.kt` › `LabScreen` L215 y `LabContent` L391-395) añade `onOpenPro` a `remember` y exige `state.timerDisplay == TimerDisplay.ATOM` en `inClock`. |

## Problemas nuevos

### 1. `secret` nunca se limpia al cambiar a matraz o a fuente `FIXED`/`RANDOM`: dispara revelaciones fuera de lugar o de sesiones pasadas
- **Severidad**: 🔴 Error
- **Dónde**: [TimerViewModel.kt] › `state` y [TimerViewModel.kt] › `atom`
- **Problema**: `secret` solo se borra al cambiar `version` o al dispararse `reveal`.
  - **Cambio a matraz (`FLASK`)**: si el usuario tenía `ATOM` + `NEXT` (`secret = Secret(0, Fe, 0)`), cambia a `TimerDisplay.FLASK` y completa uno o varios pomodoros en matraz (`basicGranted` sube a `1` y `Fe` ya se entregó y se vio), `atom()` nunca se llamó y `secret` permaneció intacto. Al volver más tarde a `TimerDisplay.ATOM` (incluso en `FIXED` o `RANDOM`), `atom()` evalúa `next.granted > s.index` y celebra «Hierro · ¡ganado!» por un elemento antiguo.
  - **Cambio de fuente (`NEXT` → `FIXED`/`RANDOM`)**: si el usuario cambia a un elemento fijo (p. ej. Carbono) o aleatorio antes de completar el pomodoro, al terminar la sesión `next.granted` sube y `atom()` interrumpe a Carbono disparando el fotón y «Hierro · ¡ganado!», aunque no se mostró ningún secreto durante la sesión.
- **Recomendación**: Limpiar `secret = null` y `reveal.value = null` cuando `settings.activeTimerDisplay != TimerDisplay.ATOM`, y limpiar `secret` cuando cambie explícitamente `settings.atomSource` o `settings.atomElement` hacia una configuración que sí tiene elemento visible (sin borrarlo simplemente porque `chosen != null`, para conservar la corrección de #6).

### 2. Carrera en `replacingInventory` y `reveal` sin limpiar permiten falsos positivos al restaurar un respaldo
- **Severidad**: 🔴 Error
- **Dónde**: [LabRepository.kt] › `replacingInventory`, [TimerViewModel.kt] › `nextPrize` y [TimerViewModel.kt] › `atom`
- **Problema**:
  1. En `replacingInventory`, `replace()` confirma los nuevos datos en Room *antes* de ejecutar `version.update { it + 1 }`. Si el respaldo aumenta `basicGranted` (p. ej. `0 → 5`), `lab.basicGranted` puede emitir `5` antes de que `inventoryVersion` pase a `1`. El `combine` de `nextPrize` emite `NextAtom(total, granted = 5, version = 0, null)` hacia `mapLatest`, que queda suspendido esperando `mutex`. Al liberarse `mutex`, esa corrutina pendiente se reanuda en orden FIFO; si termina `reserveNextPrize` antes de que la nueva emisión con `version = 1` la cancele en `mapLatest`, `nextPrize` publica `(granted = 5, version = 0)`. Mientras `state` siga suscrito (ventana de 5 s de `WhileSubscribed`), `atom()` ve `s.version == next.version` y `5 > 0`, fijando `reveal.value = s.element` (un secreto previo al respaldo que nunca se entregó).
  2. Si `reveal.value` ya era no nulo al restaurar (p. ej. un premio terminó en modo ambiente o en Ajustes antes de restaurar), `secret` ya es `null` y nunca se limpia `reveal`, celebrando el elemento viejo al volver a `MainScreen`.
- **Recomendación**: Devolver `version` (y `granted`) leídos atómicamente bajo el mismo `mutex` dentro de `reserveNextPrize` (o incrementar `version` antes de `replace()`), y llevar `lastVersion` en `TimerViewModel` para limpiar tanto `secret` como `reveal.value = null` ante cualquier cambio de `inventoryVersion`.

### 3. Doble celebración si el usuario navega fuera, rota la pantalla o entra en modo ambiente durante los 5,6 s de la revelación
- **Severidad**: 🟡 Riesgo
- **Dónde**: [MatterClockDial.kt] › `MatterClockDial` y [TimerViewModel.kt] › `revealShown`
- **Problema**: `revealShown()` solo se llama al finalizar `PHOTON_MILLIS` (1,6 s) + `REVEAL_MILLIS` (4 s). Si tras ver el fotón y el elemento revelado (p. ej. a los 2 s) el usuario toca el aviso para abrir el Laboratorio, va a Ajustes, gira el dispositivo o entra en modo ambiente, `MatterClockDial` se desmonta y cancela `LaunchedEffect(reveal)` sin llamar a `revealShown()`. `TimerViewModel.reveal` mantiene el elemento y, al volver a `MainScreen` (incluso minutos después), repite el fotón y celebra el mismo elemento una segunda vez.
- **Recomendación**: Llevar en `TimerViewModel` el tiempo/ciclo de vida de la revelación una vez que la UI notifica que empezó a mostrarse (p. ej. auto-limpiar tras los 5,6 s o al desmontar si ya transcurrió el fotón) en lugar de depender únicamente del fin de `LaunchedEffect` en pantalla.

### 4. Efecto secundario `reveal.value = s.element` dentro de `combine` emite un estado intermedio con `reveal = null` y oculta la revelación si `next.prize` falla
- **Severidad**: 🟡 Riesgo
- **Dónde**: [TimerViewModel.kt] › `atom`
- **Problema**: Cuando `next.granted > s.index`, `atom()` muta `reveal.value = s.element` (L399) y reemplaza `secret` con el siguiente premio (L412), pero construye `AtomUi(..., reveal = revealed)` usando el parámetro `revealed` de la evaluación actual (`null`). Esto publica un estado intermedio con el siguiente átomo secreto al 0 % antes de que `reveal` dispare la reevaluación de `combine`. Además, si en ese ciclo `next.prize` es `null` (tras fallo de `retrying`), L410 devuelve `null` después de haber consumido `secret` y fijado `reveal.value`, mostrando `Spacer` en lugar del elemento revelado.
- **Recomendación**: Sacar la transición `secret → reveal` de la lambda de `combine` (o usar `val currentReveal = revealed ?: newlyRevealed` en el mismo retorno) y usar `currentReveal` como respaldo en `val element = chosen ?: next.prize?.element ?: currentReveal ?: return null`.

### 5. Agotar los 3 reintentos de `retrying` deja el reloj atascado en un hueco vacío (`Spacer`) y activa el indicador rosa de «sin premio» en `prizes`
- **Severidad**: 🟡 Riesgo
- **Dónde**: [TimerViewModel.kt] › `prizes`, `nextPrize`, [TimerViewModel.kt] › `retrying` y [cambios_pantallas.diff] (`MainScreen.kt` L609-611)
- **Problema**:
  1. Si `reserveNextPrize` falla los 3 intentos (esperando además 3 s tras el último intento fallido), `nextPrize` emite `NextAtom(..., prize = null)`. Por el `.distinctUntilChanged()` previo a `mapLatest`, no reintenta hasta que cambie `totalWork`, `basicGranted`, `inventoryVersion` o `activeTimerDisplay`; en modo `NEXT`, la pantalla queda atascada mostrando un hueco vacío (`Spacer`).
  2. En `prizes`, un fallo de `retrying` se convierte en `emptyList()` (L207), activando `sessionPrizes?.isEmpty() == true` (L314) y tiñendo el líquido de rosa («sin premio») en pomodoros que sí dan premio.
- **Recomendación**: Omitir el `delay` tras el último intento en `retrying` (`if (attempt < RETRIES - 1)`), mantener `null` en `prizes` cuando `retrying` falle para no confundirlo con `emptyList()`, y ofrecer una señal de reintento para `nextPrize` cuando `prize == null` al volver a la pantalla.

### 6. `secret` y `reveal` solo viven en memoria del `ViewModel`: se pierde la revelación si el proceso muere con la app cerrada
- **Severidad**: 🟡 Riesgo
- **Dónde**: [TimerViewModel.kt] › `secret`, `reveal`
- **Problema**: Aunque el comentario indica que `secret` se guarda en el `ViewModel` «para celebrarlo aunque el pomodoro termine con la app cerrada», ambos campos son solo memoria RAM del `ViewModel`. Si Android mata el proceso en segundo plano o el usuario cierra la app mientras el servicio completa el pomodoro y `RewardSync` entrega el premio, al reabrir la app `secret` y `reveal` inician en `null` y el premio secreto nunca se celebra.
- **Recomendación**: Si debe sobrevivir al cierre del proceso, persistir el secreto pendiente (`index`, `atomicNumber`, `version`) en `PrizeStore`/SharedPreferences (limpiándolo en `replacingInventory`) en lugar de depender solo de campos en memoria.

### 7. Nodo `liveRegion` condicional de 0×0 duplica el foco de TalkBack durante la revelación
- **Severidad**: 🟢 Menor
- **Dónde**: [MatterClockDial.kt] › `MatterClockDial`
- **Problema**: Durante `reveal != null`, `Box(modifier)` expone dos nodos semánticos con descripción: un `Box` sin tamaño (`liveRegion = LiveRegionMode.Polite; contentDescription = caption`) y el `Column` principal (`contentDescription = description`). Al recorrer la pantalla con TalkBack durante la revelación, el foco se detiene en el nodo invisible y luego vuelve a leer la misma frase en el `Column`; además, montar condicionalmente un nodo 0×0 con `liveRegion` en vez de cambiar el texto de un nodo ya montado puede comportarse de forma desigual entre versiones de TalkBack.
- **Recomendación**: Mantener una región en vivo dedicada sin añadir un segundo foco redundante (o anunciar la revelación sin exponer un `Box` 0×0 navegable junto al `Column`).

### 8. `ActivePanel` muestra brevemente el elemento del líquido mientras el átomo está cargando
- **Severidad**: 🟢 Menor
- **Dónde**: [cambios_pantallas.diff] (`MainScreen.kt` › `MainContent` L641-644)
- **Problema**: Mientras `atomMode == true` y `atom == null` (cargando `nextPrize` o tras error), la parte superior oculta el matraz usando `atomMode`, pero `ActivePanel` comprueba `if (atom != null)` y deja visible el elemento del líquido en el panel inferior durante ese instante.
- **Recomendación**: Cambiar `if (atom != null)` por `if (atomMode)` en `MainScreen.kt` L642.
