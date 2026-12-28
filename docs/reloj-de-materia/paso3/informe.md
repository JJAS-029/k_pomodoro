## Hallazgos

### 1. `runCatching` dentro de `mapLatest` atrapa `CancellationException` y emite `null` / `emptyList()`
- **Severidad**: 🔴 Error
- **Dónde**: [TimerViewModel.kt] › `nextPrize` (L219-225) y `prizes` (L199-214)
- **Problema**: Cuando llega un nuevo valor mientras `lab.reserveNextPrize` o `lab.reservePrizes` está suspendido (esperando `mutex` o Room), `mapLatest` cancela la ejecución previa lanzando `CancellationException`. `runCatching` la captura y devuelve `null` (en `nextPrize`) o `emptyList()` (en `prizes`). Como `stateIn` colecta hacia un `MutableStateFlow` (cuyo `emit` no suspende ni comprueba cancelación), el valor de respaldo se emite antes de iniciar el nuevo cálculo:
  - En `nextPrize`, emitir `total to null` hace que `atom()` devuelva `null` (si `chosen == null`), desmonta `MatterClockDial` en `MainScreen` (mostrando el matraz) y reinicia todo el estado `remember` (`seenEarned`, `lastSecret`, `reveal`), perdiendo la revelación.
  - En `prizes`, emitir `id to emptyList()` cumple `sessionPrizes?.isEmpty() == true` y activa brevemente el indicador rosa de «sin premio» en `VesselUi`.
- **Recomendación**: Relanzar `CancellationException` explícitamente:
  ```kotlin
  try {
      lab.reserveNextPrize(it)
  } catch (e: CancellationException) {
      throw e
  } catch (_: Exception) {
      null
  }
  ```
  Aplicar el mismo patrón en `prizes`.

### 2. Tras restaurar un respaldo con el mismo `totalWorkSeconds`, el átomo secreto revela un elemento distinto del entregado
- **Severidad**: 🔴 Error
- **Dónde**: [LabRepository.kt] › `replacingInventory` y [TimerViewModel.kt] › `nextPrize`
- **Problema**: `replacingInventory` borra todas las reservas en `PrizeStore` (`prizes.clear()`). Si el respaldo restaurado tiene el mismo `totalWorkSeconds` que antes de restaurar, `totalWork` (`distinctUntilChanged()`) no reemite y `nextPrize` (`SharingStarted.Eagerly`) conserva el elemento anterior cuya reserva ya no existe. Al completar el siguiente pomodoro, `syncRewards` no halla reserva, sortea un elemento nuevo y lo entrega, mientras `MatterClockDial` revela `lastSecret` (el elemento viejo). Lo mismo aplica a `prizes` si hay una sesión activa.
- **Recomendación**: Incrementar un `MutableStateFlow<Long>` de versión en `LabRepository.replacingInventory` e incluirlo en el `combine` de `nextPrize` y `prizes` para volver a reservar en `PrizeStore` tras cualquier restauración.

### 3. Carrera entre `RewardSync.syncRewards` y `TimerViewModel.nextPrize` puede revelar un elemento aún no ganado
- **Severidad**: 🔴 Error
- **Dónde**: [LabRepository.kt] › `reserveNextPrize` y [TimerViewModel.kt] › `nextPrize`
- **Problema**: `RewardSync` y `TimerViewModel` colectan `sessions.totalWorkSeconds` por separado. Si `RewardSync` procesa primero el salto `0 -> 1500` y `syncRewards(1500)` entrega `BASIC_0` (p. ej. Fe, dejando `basicGranted = 1` en BD), mientras `nextPrize` ejecuta `reserveNextPrize(0)` con el valor anterior (p. ej. al activar el modo átomo o inicializar `TimerViewModel` en ese instante), `reserveNextPrize(0)` lee `granted = 1`, obtiene `pending = 0` y devuelve `BASIC_1` (p. ej. O) emparejado con `total = 0` (`earned = 0`). Al llegar `totalWork = 1500`, `earned` pasa a `1` y `MatterClockDial` revela `O` (`BASIC_1`, que todavía no se ha ganado) en lugar de `Fe`. Asimismo, si alguna vez `basicGranted > totalWorkSeconds / 1500`, `earned` subirá sin entrega real y revelará un premio no entregado.
- **Recomendación**: Devolver desde `reserveNextPrize` un objeto con el índice/conteo coherente bajo el mismo `mutex` (o derivar `earned` del conteo real de `BASIC_REWARD` en BD en vez de `totalWorkSeconds / 1500` desacoplado de las entregas).

### 4. Falso positivo de revelación al restaurar un respaldo con más enfoque acumulado
- **Severidad**: 🔴 Error
- **Dónde**: [MatterClockDial.kt] › `MatterClockDial`
- **Problema**: La revelación se decide comparando `atom.earned > seenEarned && lastSecret != null`. Mientras el usuario va a Ajustes y restaura un respaldo, `MainScreen` permanece en el back stack conservando `seenEarned` y `lastSecret` en `remember`. Si el respaldo tiene mayor `totalWorkSeconds` (`earned` sube), al volver a `MainScreen` se dispara el fotón y se muestra «¡ganado!» con el `lastSecret` anterior a la restauración, que nunca fue entregado.
- **Recomendación**: Emitir los eventos de revelación desde el dominio/repositorio (cuando `syncRewards` entrega con `catchUp == false`) o pasar un token de restauración que actualice `seenEarned` sin activar `reveal`.

### 5. Revelación perdida al rotar la pantalla o al estar en modo ambiente
- **Severidad**: 🔴 Error
- **Dónde**: [MatterClockDial.kt] › `MatterClockDial` y [cambios.diff] (`MainScreen.kt` L453-456)
- **Problema**: `seenEarned`, `lastSecret` y `reveal` viven en `remember` local del composable:
  - Si ocurre una rotación o cambio de configuración durante la revelación, `reveal` vuelve a `null` y `seenEarned` se inicializa ya con el `earned` nuevo, cortando la revelación.
  - Si el pomodoro termina mientras está activo el modo ambiente (que según el brief muestra el matraz y desmonta `MainContent`/`MatterClockDial`; la condición exacta del `if` previo a L453 queda sin verificar), al salir del modo ambiente `MatterClockDial` se recrea con `seenEarned == atom.earned` y nunca muestra la revelación.
- **Recomendación**: Mantener el estado/evento de revelación pendiente en `TimerViewModel` (consumiéndolo cuando la animación termina) en lugar de detectarlo únicamente con `remember` en la UI.

### 6. Revelación perdida por carrera entre `inventoryItems` y `nextPrize` cuando `RANDOM`/`FIXED` cae al átomo secreto
- **Severidad**: 🔴 Error
- **Dónde**: [TimerViewModel.kt] › `atom` y [MatterClockDial.kt] › `MatterClockDial`
- **Problema**: Con la tabla vacía (p. ej. usuario Pro en modo `RANDOM` o `FIXED` sin elemento), `pool` está vacío y `atom()` muestra el premio secreto (`hidden = true`, `element = Fe`, `earned = 0`). Al terminar el plan (`TimerState.Finished`, donde `pool` ya no filtra por `planSeed`), si `syncRewards` inserta Fe en Room antes de que `nextPrize` termine `reserveNextPrize`, `inventoryItems` emite `[Fe]` mientras `next` sigue en `(0, Fe)`: `chosen` pasa a ser `Fe`, `hidden` cambia a `false` con `earned = 0`, y `MatterClockDial` borra `lastSecret = null`. Instantes después llega `earned = 1` desde `nextPrize`, pero al ser `lastSecret == null` no se dispara la revelación.
- **Recomendación**: Desacoplar la revelación del estado `hidden` en `remember`, basándola en el evento de entrega de `LabRepository` cuando el elemento mostrado antes del fin de sesión era el secreto.

### 7. Fijar un elemento recién obtenido durante un plan activo lo ignora y muestra el átomo secreto («?»)
- **Severidad**: 🟡 Riesgo
- **Dónde**: [TimerViewModel.kt] › `atom`
- **Problema**: `pool` filtra por `VesselReagents.pool(items, active?.planSeed ?: Long.MAX_VALUE)` para todas las fuentes, incluida `AtomSource.FIXED`. Si durante un plan activo (p. ej. en un descanso) el usuario gana o sintetiza un elemento nuevo y pulsa «Usar en el reloj de materia» en su ficha, `firstObtainedAtMillis > planSeed` lo excluye de `pool`, `MatterClock.chosen` devuelve `null` y el reloj muestra «?» durante todo el resto del plan.
- **Recomendación**: Filtrar `pool` por `planSeed` solo para `AtomSource.RANDOM`; para `AtomSource.FIXED`, buscar en todos los elementos descubiertos (`VesselReagents.pool(items, Long.MAX_VALUE)`).

### 8. Posible pérdida de `ATOM_BOHR` al restaurar respaldo si `ownedGlassware` usa `stringSetPreferencesKey` (sin verificar)
- **Severidad**: 🟡 Riesgo
- **Dónde**: [SettingsRepository_respaldo_extracto.kt] › `importFromBackup` y [cambios.diff] (`SettingsRepository.kt` L12)
- **Problema**: `importFromBackup` solo escribe `Boolean`, `Int`, `Long`, `Float` y `String`; cualquier `Set<String>` se descarta silenciosamente. `SettingsRepository.kt` importa `stringSetPreferencesKey`; si `Keys.OWNED_GLASSWARE` usa ese tipo (sin verificar, no figura en el extracto), restaurar un respaldo en otro teléfono descartará `ATOM_BOHR` y dejará el reloj de materia bloqueado si no hay Pro.
- **Recomendación**: Verificar el tipo de `Keys.OWNED_GLASSWARE`; si es `stringSetPreferencesKey`, añadir soporte para `Set<String>` en `importFromBackup` (y en el serializador del respaldo).

### 9. Destello del matraz al cargar `nextPrize` y bloqueo en matraz ante un error transitorio
- **Severidad**: 🟡 Riesgo
- **Dónde**: [TimerViewModel.kt] › `nextPrize`, [TimerViewModel.kt] › `atom` y [cambios.diff] (`MainScreen.kt` L602-624)
- **Problema**: Al abrir la app con Átomo activo o cambiar de Matraz a Átomo, `settings` emite `TimerDisplay.ATOM` antes de que `nextPrize` complete `lab.reserveNextPrize` (su estado inicial y al desactivar es `null`). Mientras tanto `atom()` devuelve `null` y `MainScreen` pinta el matraz con el mechero. Además, si `reserveNextPrize` falla una vez con una excepción real, `nextPrize` emite `(total, null)` y `distinctUntilChanged()` impide cualquier reintento hasta que cambie `totalWork`, dejando al usuario atascado en el matraz en modo `NEXT`.
- **Recomendación**: Modelar en `TimerScreenState` si el modo activo es Átomo independientemente de si `AtomUi` ya cargó (para no mostrar el matraz durante la carga) y no fijar un fallo transitorio sin reintento.

### 10. TalkBack omite el anuncio de revelación («¡ganado!») y la frase especial del cesio
- **Severidad**: 🟡 Riesgo
- **Dónde**: [MatterClockDial.kt] › `MatterClockDial` (y L135-147)
- **Problema**: `Column(modifier.clearAndSetSemantics { contentDescription = description })` suprime toda la semántica de los `Text` internos. Al revelarse el premio (`reveal != null`), el texto visible dice «%1$s · ¡ganado!», pero TalkBack solo expone «Reloj de materia: %1$s, formado al 100 %» y carece de `liveRegion`, por lo que nunca anuncia que se ganó el elemento; tampoco lee `R.string.atom_cesium` cuando el elemento es cesio.
- **Recomendación**: Construir `description` incluyendo `R.string.atom_revealed` cuando `reveal != null` (y `R.string.atom_cesium` si corresponde) y añadir `liveRegion = LiveRegionMode.Polite` cuando cambie `reveal`.

### 11. Posible `IndexOutOfBoundsException` al indexar `state.items[z - 1]`
- **Severidad**: 🟡 Riesgo
- **Dónde**: [MatterClockShop.kt] › `MatterClockSettings`
- **Problema**: `state.atomElement.takeIf { z -> z in 1..118 && state.items[z - 1].discovered }` supone que `state.items` siempre tiene 118 elementos ordenados por `atomicNumber - 1`. Si `items` llega vacío (p. ej. estado por defecto de `LabUi()`, antes de poblar BD o en tests/previews) o en otro orden, lanza `IndexOutOfBoundsException`.
- **Recomendación**: Cambiar a `state.atomElement.takeIf { z -> state.items.any { it.element.atomicNumber == z && it.discovered } }`.

### 12. Ficha muestra «Quitar del reloj de materia» estando activo el matraz, y `remember(viewModel)` omite `onOpenPro`
- **Severidad**: 🟢 Menor
- **Dónde**: [cambios.diff] (`LabScreen.kt` › `LabScreen` L214 y `LabContent` L388-395)
- **Problema**:
  1. `inClock` evalúa solo `state.atomSource == AtomSource.FIXED && state.atomElement == z`, sin comprobar `state.timerDisplay == TimerDisplay.ATOM`. Si el usuario fijó un elemento y luego volvió al matraz, la ficha sigue mostrando «Quitar del reloj de materia»; al pulsarlo cambia `atomSource` a `NEXT` y mantiene el matraz, en lugar de permitir volver a activarlo.
  2. `val atomActions = remember(viewModel)` captura `onOpenPro` sin declararlo como llave de `remember`.
- **Recomendación**: Definir `inClock = state.timerDisplay == TimerDisplay.ATOM && state.atomSource == AtomSource.FIXED && state.atomElement == z` y usar `remember(viewModel, onOpenPro)`.

## Pruebas que faltan

1. **Coherencia de reservas y entregas en `LabRepository`**: verificar que `reserveNextPrize`, `reservePrizes` y `syncRewards` entregan exactamente el mismo elemento en ambos órdenes de ejecución (`syncRewards` antes y después de reservar), con sesiones > 25 min y tras `replacingInventory`.
2. **Lógica de `TimerViewModel.atom()`**: verificar `formed`, `ring`, `hidden`, `excited`, `animate` y estabilidad de `seed` entre `Idle`, trabajo, descanso (manteniendo el elemento del pomodoro previo), pausa, `Finished`, sesiones > 25 min y elementos fijados obtenidos durante un plan activo.
3. **Revelación y accesibilidad en `MatterClockDial`**: verificar que se revela el elemento secreto al subir `earned`, que no hay falsos positivos al restaurar respaldos ni al cambiar de fuente, que la revelación sobrevive a rotación/recreación y que respeta `LocalReduceMotion` y TalkBack.
4. **Persistencia y respaldo en `SettingsRepository`**: verificar saneamiento de valores inválidos (`timer_display`, `atom_style`, `atom_source` desconocidos, `atom_element` fuera de `0..118`) y viaje de ida y vuelta `exportForBackup` → `importFromBackup` incluyendo `ATOM_BOHR` en `ownedGlassware`.
5. **Compra de `ATOM_BOHR` en `LabViewModel.buy()`**: verificar descuento de 40 repetidos y activación automática de `BOHR` + `ATOM`, rechazo con repetidos insuficientes y protección contra doble toque concurrente (sin verificar en el diff si `buy()` evita cobrar 80 repetidos).

## Lo que está bien

- En el flujo normal, `LabRepository.reserveNextPrize` y `reservePrizes` comparten `Mutex` y `PrizeBook` reservando primero los premios pendientes, por lo que el hallazgo #8 recalcula `prizes` al cambiar `totalWork` respetando las reservas previas sin alterar los premios entregados por `syncRewards`.
- `AppSettings.activeTimerDisplay` y `AppSettings.activeAtomStyle` degradan correctamente al perder Pro o sin Bohr comprado, y `SettingsRepository` sanea claves de enum inválidas y números atómicos fuera de `0..118`.
- `MatterClockDial` lee el reloj de animación únicamente en fase de dibujo (`Canvas` / `AtomView`) sin recomponer a 60 fps y respeta `LocalReduceMotion` deteniendo el giro, el fotón y las partículas alfa.
