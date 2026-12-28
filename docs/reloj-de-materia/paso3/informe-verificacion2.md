## Estado de cada hallazgo anterior

| # | ¿Resuelto? | Evidencia |
|---|---|---|
| 1 | Parcial | `TimerViewModel.kt` › `atomDisplay` (L214-216) e `init` (L231-236) llaman a `LabRepository.kt` › `forgetSecret` (L76-80) al salir de `ATOM` + `NEXT`, pero existe carrera entre `init` y `nextPrize` (`reserveNextPrize`), y `TimerViewModel.kt` › `atom` (L428) sigue pasando `reveal = revealed` incluso en `FIXED`/`RANDOM` (ver problema nuevo #2). |
| 2 | Parcial | `LabRepository.kt` › `replacingInventory` (L145-152) limpia `prizes`, pone `reveal.value = null` e incrementa `version` bajo `mutex`, eliminando la carrera previa de `basicGranted` en `atom()`. Sin embargo, `version.update` dispara `TimerViewModel.kt` › `nextPrize` (L224-228) con `totalWork` todavía obsoleto, lo que aún puede provocar celebraciones falsas o bloquear celebraciones futuras tras restaurar (ver problema nuevo #1). |
| 3 | Sí | `MatterClockDial.kt` › `MatterClockDial` (L68-75) copia `atom.reveal` a estado local y llama de inmediato a `onRevealShown` (`TimerViewModel.kt` › `revealShown` L433-435 › `LabRepository.kt` › `revealShown` L68-71), evitando repetir la celebración al salir a medias (con efecto secundario en rotación: ver problema nuevo #7). |
| 4 | Parcial | La transición `secret → reveal` salió de `combine` y ahora ocurre en `LabRepository.kt` › `syncRewards` (L111, L129-132), eliminando el efecto secundario y el estado intermedio. Sin embargo, `TimerViewModel.kt` › `atom` (L418) sigue sin usar `revealed` como respaldo si `next.prize == null` y `state` (L381) pone `atomMode = false`, ocultando la revelación tras el matraz (ver problema nuevo #5). |
| 5 | Sí | `TimerViewModel.kt` › `retrying` (L445) omite el `delay` tras el último intento, `prizes` (L210) devuelve `null` en fallo (evitando el indicador rosa) y `state` (L381) + `MainScreen.diff` (`MainScreen.kt` › `MainContent` L606-611) caen al matraz en vez de quedar en `Spacer` (aunque `nextPrize` sigue sin señal de reintento automático). |
| 6 | Sí | `LabRepository.kt` › `reserveNextPrize` (L203), `syncRewards` (L130) y constructor (L59) persisten y recuperan `SECRET`/`REVEAL` en `PrizeStore.kt` › `PrefsPrizeStore` (L42-50) (ver riesgos nuevos #3 y #6). |
| 7 | Sí | `MatterClockDial.kt` › `MatterClockDial` (L100-106) eliminó el `Box` 0×0 y aplica `liveRegion = LiveRegionMode.Polite` únicamente sobre el `Column` principal durante `reveal != null`. |
| 8 | Sí | `MainScreen.diff` (`MainScreen.kt` › `MainContent` L641-644) oculta el elemento del líquido en `ActivePanel` con `if (atomMode || atom != null)`. |

## Problemas nuevos

### 1. `totalWork` obsoleto al restaurar un respaldo bloquea celebraciones futuras o celebra un premio restaurado
- **Severidad**: 🔴 Error
- **Dónde**: `LabRepository.kt` › `replacingInventory` (L145-152), `reserveNextPrize` (L190-206); `TimerViewModel.kt` › `nextPrize` (L224-228); `BackupRepository.kt` › `apply` (L194-205)
- **Problema**: `replacingInventory` incrementa `version` de forma síncrona (L150) antes de que Room vuelva a emitir `sessions.totalWorkSeconds`. Como `nextPrize` usa `SharingStarted.Eagerly` y escucha `inventoryVersion`, dispara `reserveNextPrize(key.total, showSecret = true)` con el `totalWork` anterior a la restauración mientras `reserveNextPrize` lee `granted` ya actualizado de Room (L191):
  - **Respaldo con menos enfoque (pérdida de celebraciones)**: el usuario tenía `ATOM` + `NEXT` con 10 h y restaura un respaldo de 1 h (`granted = 2`). `nextPrize` llama primero a `reserveNextPrize(10 h, showSecret = true)`, que calcula `pending ≈ 18`, reserva `BASIC_2..BASIC_20` y guarda `SECRET = 21` (índice `20`). Al llegar el `totalWork` real (`1 h`), `reserveNextPrize(1 h, showSecret = true)` calcula `index = 2`, pero L203 comprueba solo `if (shown == null || shown < granted)` (`20 < 2` es falso) y deja `SECRET` atascado en `20`. Los premios `#2..#19` nunca se celebran ni limpian `SECRET`.
  - **Respaldo con más enfoque y premios pendientes (celebración falsa)**: el usuario tenía `totalWork = 0` y restaura un respaldo con 25 min y `granted = 0` (1 premio sin entregar, `<= 12`). `nextPrize` llama primero a `reserveNextPrize(0, showSecret = true)` y guarda `SECRET = 1` (índice `0`). Al emitir Room los 25 min, `RewardSync` ejecuta `syncRewards(25 min)`, coincide `0 == secret` y celebra un premio del respaldo que nunca estuvo a la vista.
  - Además, `BackupRepository.apply` (L205) llama a `settings.importFromBackup` *después* de `replacingInventory`, por lo que `nextPrize` puede ejecutarse con el modo de pantalla anterior al respaldo.
- **Recomendación**: Leer el total de trabajo directamente de Room dentro de `LabRepository.reserveNextPrize` (bajo el mismo `mutex` que `discoveryDao`), corregir L203 a `if (shown == null || shown < granted || shown > index)`, e importar los ajustes del respaldo antes de liberar/incrementar `inventoryVersion`.

### 2. Carrera entre `forgetSecret()` y `reserveNextPrize(showSecret = true)`, y revelación visible en `FIXED`/`RANDOM`
- **Severidad**: 🔴 Error
- **Dónde**: `TimerViewModel.kt` › `atomDisplay` (L214-216), `nextPrize` (L224-228), `init` (L231-236) y `atom` (L428)
- **Problema**: `atomDisplay` es un `Flow` frío recolectado por dos corrutinas independientes sin orden garantizado: `nextPrize` (con `mapLatest`, iniciada antes que `init`) e `init` (con `collect` secuencial).
  - **Al pasar a `NEXT` (`FLASK`/`FIXED` → `NEXT`, o `NEXT` → `FIXED` → `NEXT`)**: `nextPrize` cancela la llamada previa y ejecuta `reserveNextPrize(showSecret = true)` escribiendo `SECRET`; si el colector de `init` aún procesa la emisión anterior con `secret = false` y adquiere `mutex` después, `forgetSecret()` borra `SECRET`. Como `atomDisplay` ya quedó en `(true, true)`, `reserveNextPrize` no se repite y el premio visto como `?` se entrega sin celebrarse.
  - **Al salir de `NEXT` (`NEXT` → `FIXED`/`FLASK`)**: si `init` ejecuta `forgetSecret()` antes de que `mapLatest` cancele una llamada en curso a `reserveNextPrize(showSecret = true)` (p. ej. tras cambiar `totalWork` o en reintento), esta puede escribir `SECRET` de nuevo y disparar `pendingReveal` al terminar el pomodoro.
  - Además, `atom()` (L428) pasa `reveal = revealed` sin verificar `settings.atomSource == AtomSource.NEXT`. Si el ViewModel arranca en `FIXED`/`RANDOM` con un `REVEAL` persistido (o por la carrera anterior) y `nextPrize` emite antes de que termine `init` › `forgetSecret()`, `MatterClockDial` captura el elemento y reproduce los 5,6 s de celebración sobre un átomo fijo o aleatorio.
- **Recomendación**: Eliminar el colector separado de `init` y serializar ambos comportamientos dentro del mismo `mapLatest` de `nextPrize` (llamar a `lab.forgetSecret()` cuando `!on`, y limpiar `SECRET`/`REVEAL` dentro de `reserveNextPrize` —o antes bajo el mismo flujo— cuando `!showSecret`). En `TimerViewModel.atom()`, usar `reveal = if (settings.atomSource == AtomSource.NEXT) revealed else null`.

### 3. Acceso síncrono a disco de `SharedPreferences` en el hilo principal
- **Severidad**: 🟡 Riesgo
- **Dónde**: `LabRepository.kt` › constructor (L59) y `replacingInventory` (L148); `PrizeStore.kt` › `PrefsPrizeStore.get` (L44) y `PrefsPrizeStore.clear` (L48); `BackupRepository.kt` › `apply` (L194)
- **Problema**:
  - `LabRepository` (L59) inicializa `reveal` llamando a `prizes.get(REVEAL_KEY)` en el constructor, justo después de que `PrefsPrizeStore` abra `"prize_reservations"`. Al construirse el singleton en el hilo principal (inyección en `TimerViewModel` o `RewardSync`), `prefs.getInt` bloquea el hilo principal hasta que se lee el XML de disco (infracción de StrictMode y retraso en el arranque).
  - `PrefsPrizeStore.clear()` (L48) usa `commit = true` (escritura síncrona en disco), y ni `BackupRepository.apply` ni `LabRepository.replacingInventory` cambian a `Dispatchers.IO`: al salir de `db.withTransaction`, la corrutina vuelve al dispatcher del llamador (habitualmente `Dispatchers.Main`, sin verificar porque el ViewModel de ajustes no está en `codigo/`) y ejecuta el `commit` en el hilo de UI.
- **Recomendación**: Mover las operaciones de `PrefsPrizeStore` (al menos `clear()` con `commit = true` y la carga inicial de `pendingReveal`) a `Dispatchers.IO`, cargando el estado inicial de `reveal` de forma asíncrona en lugar de leer `SharedPreferences` en el constructor.

### 4. `nextPrize` con `SharingStarted.Eagerly` marca un nuevo `SECRET` sin que `MainScreen` esté visible y puede sobrescribir una revelación pendiente
- **Severidad**: 🟡 Riesgo
- **Dónde**: `TimerViewModel.kt` › `nextPrize` (L224-228); `LabRepository.kt` › `syncRewards` (L128-132) y `reserveNextPrize` (L201-204)
- **Problema**: Aunque `state` usa `SharingStarted.WhileSubscribed(5_000)`, `nextPrize` usa `SharingStarted.Eagerly`. Si el usuario tiene `ATOM` + `NEXT`, entra en modo ambiente o cambia a otra app/pantalla (sin desmontar `TimerViewModel`) y completa el pomodoro #0 (Hierro), `syncRewards` borra `SECRET` y guarda `REVEAL = Hierro`. De inmediato, `nextPrize` reacciona en segundo plano y llama a `reserveNextPrize(showSecret = true)`, guardando `SECRET` para el premio #1 (Cobre) que el usuario nunca vio en pantalla. Si termina un segundo pomodoro antes de volver a `MainScreen`, `syncRewards` sobrescribe `REVEAL` con Cobre: se pierde la celebración de Hierro y se celebra un elemento que nunca estuvo en secreto.
- **Recomendación**: Usar `SharingStarted.WhileSubscribed(5_000)` en `nextPrize` (o pasar `showSecret = true` solo mientras la pantalla principal esté suscrita/visible, y no registrar un nuevo `SECRET` mientras exista un `pendingReveal` sin mostrar).

### 5. Un fallo en `nextPrize` tras entregar un premio oculta la revelación pendiente y deja la pantalla en el matraz sin reintento
- **Severidad**: 🟡 Riesgo
- **Dónde**: `TimerViewModel.kt` › `state` (L378-381), `atom` (L418) y `nextPrize` (L224-228)
- **Problema**: Si justo al entregarse un premio secreto (`lab.pendingReveal` ya contiene el elemento ganado), la nueva llamada a `reserveNextPrize` falla los 3 reintentos de `retrying`, `next.prize` queda en `null`. En `atom()` (L418), `chosen ?: next.prize?.element ?: return null` ignora `revealed` y devuelve `null`; `atomMode` (L381) pasa a `false` y la UI cambia al matraz, ocultando la celebración ya lista. Además, por `distinctUntilChanged()` en `nextPrize`, no vuelve a intentar reservar hasta que cambie `totalWork`, `basicGranted`, `inventoryVersion` o los ajustes.
- **Recomendación**: Usar `revealed` como respaldo en `atom()` (`val element = chosen ?: next.prize?.element ?: revealed ?: return null`) y mantener `atomMode` en `true` si `revealed != null`; añadir un disparador de reintento cuando `next.prize == null` al volver a la pantalla.

### 6. Posible borrado de `SECRET` y `REVEAL` al arrancar en frío si `settingsRepository.settings` emite un estado inicial por defecto
- **Severidad**: 🟡 Riesgo
- **Dónde**: `TimerViewModel.kt` › `atomDisplay` (L214-216) e `init` (L231-236) (`SettingsRepository.kt` sin verificar)
- **Problema**: No es verificable en `codigo/` si `settingsRepository.settings` es un `StateFlow` con un `AppSettings()` por defecto (donde `activeTimerDisplay != ATOM` o `atomSource != NEXT`) antes de leer de disco. Si emite ese valor por defecto al arrancar el proceso, `init` recibirá primero `secret = false` y ejecutará `lab.forgetSecret()`, borrando de `PrizeStore` el `REVEAL` ganado mientras la app estaba cerrada antes de que se carguen los ajustes reales.
- **Recomendación**: Confirmar que `settingsRepository.settings` no emita valores placeholder antes de cargar preferencias (o ignorar emisiones no cargadas antes de invocar `forgetSecret()`).

### 7. Rotar el dispositivo durante los 5,6 s de la revelación la interrumpe en seco
- **Severidad**: 🟢 Menor
- **Dónde**: `MatterClockDial.kt` › `MatterClockDial` (L68-78)
- **Problema**: `reveal` se guarda con `remember` (no `rememberSaveable`), mientras que `LaunchedEffect(atom.reveal)` llama de inmediato a `revealStarted()`, limpiando `LabRepository.pendingReveal`. Si el usuario rota la pantalla (con recreación de composición/Activity) a los 0,5 s de empezar el fotón, `reveal` se reinicia a `null` y `atom.reveal` ya es `null`, cortando el resto de la celebración.
- **Recomendación**: Guardar el número atómico revelado en `rememberSaveable` (p. ej. `Int?`, restaurando `PeriodicTable[it]`) o mantener una ventana breve en `TimerViewModel` para sobrevivir a cambios de configuración sin repetir la animación al navegar fuera.
