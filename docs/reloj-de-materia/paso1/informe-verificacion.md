## Estado de cada hallazgo anterior

| # | ¿Resuelto? | Evidencia (archivo › función) |
|---|---|---|
| 1 | Sí | [OrbitalSampler.kt](`OrbitalSampler.kt`) › `sample`, `radialSampler`, `angularMax` — sustituye el rechazo 3D por muestreo esférico separable (CDF inversa de $r^2 R^2$ en 4 000 pasos y rechazo en $S^2$ con tasa $\ge 13.7\,\%$), eliminando la subestimación del pico y el truncado en `6s`/`7s`/`7p`. |
| 2 | Sí | [PrizeStore.kt](`PrizeStore.kt`) › `PrizeBook.take`, `PrizeBook.release` y [LabRepository.kt](`LabRepository.kt`) › `syncRewards`, `grant` — `take` solo consulta la reserva; `syncRewards` acumula en `delivered` (limpiándolo al iniciar la transacción) y solo invoca `book.release` si `db.withTransaction` termina sin error. |
| 3 | Sí | [LabRepository.kt](`LabRepository.kt`) › `reserveNextPrize` — recibe `totalWorkSeconds`, calcula `pending = RewardSchedule.pending(totalWorkSeconds, granted, 0).basic` y reserva `granted..granted + pending`, coincidiendo en el índice `granted + pending` con `reservePrizes`. |
| 4 | Parcial | [PrizeStore.kt](`PrizeStore.kt`) › `PrizeStore.clear`, `PrefsPrizeStore.clear` y [BackupRepository.kt](`BackupRepository.kt`) › `apply` — en restauración secuencial sin concurrencia ni cierre abrupto borra las reservas, pero `apply` no coordina con `LabRepository.mutex` y `prizes.clear()` ocurre fuera de la transacción de Room (con `apply()` asíncrono en `SharedPreferences`); además `syncRewards` no purga claves `< granted`. |
| 5 | Parcial | [OrbitalSampler.kt](`OrbitalSampler.kt`) › `cloud`, [OrbitalSampler.kt](`OrbitalSampler.kt`) › `sample` — el costo de CPU bajó drásticamente con el muestreo esférico (aunque mantiene trabajo redundante por orbital), pero sigue sin anotación `@WorkerThread` ni barrera `withContext(Dispatchers.Default)`. |
| 6 | Sí | [OrbitalSampler.kt](`OrbitalSampler.kt`) › `maxRadius`, [OrbitalSampler.kt](`OrbitalSampler.kt`) › `radialSampler` — amplía el dominio esférico hasta `3.0 * n * n + 12` (`159` en `n = 7`, cola residual $< 10^{-4}$) sin recorte cúbico; validado en [OrbitalSamplerTest.kt](`OrbitalSamplerTest.kt`). |
| 7 | Sí | [ElectronStructure.kt](`ElectronStructure.kt`) › `all`, `subshells` — construye los 118 elementos de una vez en un `by lazy` sincronizado por defecto e inmutable tras publicarse. |
| 9 | Sí | [OrbitalSampler.kt](`OrbitalSampler.kt`) › `depthAxis`, [OrbitalSampler.kt](`OrbitalSampler.kt`) › `faceViewer` — eje de profundidad fijo alineado con los 16 armónicos de `angular` y rotaciones cíclicas de determinante $+1$ (`(z, x, y)` para `depth == 0`, `(y, z, x)` para `depth == 2`). |
| 10 | Sí | [OrbitalSamplerTest.kt](`OrbitalSamplerTest.kt`) › `` `cada orbital queda de frente, con los lobulos fuera de la profundidad` `` — verifica `2p_x`, `2p_y` (`depth == 0`) y `3d_xy` (`depth == 2`), cubriendo las tres ramas de `faceViewer`. |
| 11 | Sí | [OrbitalSampler.kt](`OrbitalSampler.kt`) › `cloud`, [OrbitalSampler.kt](`OrbitalSampler.kt`) › `faceViewer`, `radius95` y [OrbitalSamplerTest.kt](`OrbitalSamplerTest.kt`) — añade `require(pointsPerOrbital > 0)`, permutación in-place y `radius95` sobre `FloatArray`. |

## Problemas nuevos

### 1. Carrera y falta de atomicidad entre `BackupRepository.apply` y `LabRepository` al limpiar `PrizeStore`
- **Severidad**: 🟡 Riesgo
- **Dónde**: [BackupRepository.kt](`BackupRepository.kt`) › `apply`, [LabRepository.kt](`LabRepository.kt`) › `syncRewards`, `reservePrizes`, `reserveNextPrize` y [PrizeStore.kt](`PrizeStore.kt`) › `PrefsPrizeStore.clear`
- **Problema**: `BackupRepository` y `LabRepository` usan `Mutex` independientes y `prizes.clear()` se ejecuta *después* de que `db.withTransaction` confirma en Room:
  - En cuanto `db.withTransaction` termina en la línea 200, Room invalida `sessions` y `discoveries` y notifica a los colectores antes de la línea 202 (`prizes.clear()`). Si en esa ventana se ejecuta `syncRewards()`, lee `granted` del respaldo restaurado pero toma la reserva vieja de `PrefsPrizeStore` y entrega un premio del perfil anterior. Si se ejecuta `reserveNextPrize()` o `reservePrizes()`, muestra un elemento reservado y acto seguido `prizes.clear()` borra esa reserva recién creada, provocando que al completar el pomodoro se entregue otro elemento distinto.
  - A la inversa, `reserveNextPrize()` y `reservePrizes()` leen `discoveryDao.countBySource(...)` fuera de una transacción y suspenden en `currentCounts()`. Si `apply()` restaura la BD (`granted = 3`) y llama a `prizes.clear()` mientras `reserveNextPrize()` estaba suspendido con `granted = 10` (estado previo), al reanudar escribe `BASIC_10` *después* del `clear()`, dejando una reserva huérfana y desactualizada.
  - Además, `PrefsPrizeStore.clear()` usa `prefs.edit { clear() }` (`apply()` asíncrono): un cierre del proceso tras el commit de Room y antes de volcar `prize_reservations.xml` conserva las reservas previas a la restauración.
- **Recomendación**: Guardar las reservas en una tabla de `LabDatabase` y vaciarla dentro del mismo `db.withTransaction` de `BackupRepository.apply()`; si se mantienen en `SharedPreferences`, coordinar la restauración y la limpieza bajo un único mecanismo de exclusión compartido con `LabRepository` y usar `commit = true` en `clear()`.

### 2. `reservePrizes` omite reservar y descontar en `counts` los premios ya ganados pendientes (`0 until before`)
- **Severidad**: 🟡 Riesgo
- **Dónde**: [LabRepository.kt](`LabRepository.kt`) › `reservePrizes`
- **Problema**: Si hay recompensas pendientes sin sincronizar (`before.basic > 0` o `before.rare > 0`, p. ej. `basicGranted = 0`, `totalWorkSeconds = 1500`, `sessionSeconds = 1500` → `before.basic = 1`, `after.basic = 2`), `reservePrizes` inicia el bucle en `i = before.basic` sin pasar primero por `0 until before.basic` (ni `0 until before.rare`). Si `reservePrizes` se invoca antes que `reserveNextPrize` y `syncRewards`:
  - No reserva `BASIC_0` ni suma a `counts` lo que ya estuviera reservado en `BASIC_0` (o `RARE_0`).
  - Si `BASIC_0` ya había reservado un elemento faltante `Z` (`counts[Z] == 0`), `ElementPicker` vuelve a verlo con conteo `0` al sortear `BASIC_1` y puede repetir `Z` aun quedando otros elementos básicos sin descubrir. Lo mismo ocurre con los raros cuando `before.rare > 0`.
- **Recomendación**: Antes de los bucles `before until after`, ejecutar `book.reserve(...)` y actualizar `counts[z]` para `0 until before.basic` y `0 until before.rare` (sin agregarlos a `result`), alineándolo con `reserveNextPrize`.

### 3. Posibles claves huérfanas si `syncRewards` se cancela o el proceso termina tras el commit
- **Severidad**: 🟡 Riesgo
- **Dónde**: [LabRepository.kt](`LabRepository.kt`) › `syncRewards` y [PrizeStore.kt](`PrizeStore.kt`) › `PrefsPrizeStore.remove`
- **Problema**: Si la corrutina de `syncRewards` se cancela justo al volver de `db.withTransaction` después del commit de SQLite, o si el proceso muere antes de que `prefs.edit { remove(key) }` (`apply()` asíncrono) escriba en disco, la línea 75 no llega a persistir el borrado. Como `syncRewards` solo libera los índices entregados en esa ejecución y nunca limpia índices `< basicFrom` / `< rareFrom`, esas claves quedan en `prize_reservations.xml` indefinidamente (no causan entregas duplicadas porque `granted` ya avanzó, pero acumulan basura).
- **Recomendación**: Mover las reservas a una tabla de Room para borrarlas en la misma transacción, o purgar periódicamente en `syncRewards` toda clave con índice menor que `granted`.

### 4. Cálculos redundantes en `OrbitalSampler.cloud` / `sample` para subniveles con varios orbitales
- **Severidad**: 🟢 Menor
- **Dónde**: [OrbitalSampler.kt](`OrbitalSampler.kt`) › `cloud`, [OrbitalSampler.kt](`OrbitalSampler.kt`) › `sample` y [OrbitalSampler.kt](`OrbitalSampler.kt`) › `angularMax`
- **Problema**: En elementos con `5f` de hasta 7 orbitales ocupados (p. ej. `Z = 95..102`), `cloud()` llama a `sample()` 7 veces con el mismo `(n, l)`: reconstruye la misma CDF radial de 4 000 pasos 7 veces (24 000 evaluaciones repetidas de `radial`/`laguerre`) y recalcula `angularMax` sobre una malla de `91 × 180 = 16 380` direcciones con `cos`/`sin` en cada llamada a `cloud()` (114 660 evaluaciones por llamada), aunque los 16 armónicos de `angular` son constantes.
- **Recomendación**: Construir `radialSampler(valence.n, valence.l)` una sola vez en `cloud()` antes del `.map` y cachear en `lazy` la tabla de 16 máximos de `angularMax`.

### 5. Cobertura de prueba incompleta en `PrizeBookTest` para la limpieza al restaurar
- **Severidad**: 🟢 Menor
- **Dónde**: [PrizeBookTest.kt](`PrizeBookTest.kt`) › `` `restaurar borra todas las reservas` ``
- **Problema**: En los archivos provistos en `codigo/`, la prueba solo ejercita `InMemoryPrizeStore.clear()` directamente (sin pasar por `BackupRepository.apply()` ni `PrefsPrizeStore`), y no se observan pruebas de integración para `LabRepository.syncRewards()` (rollback de transacción) ni para `reserveNextPrize(totalWorkSeconds)` con premios pendientes (sin verificar si existen en otros archivos fuera de `codigo/`).
- **Recomendación**: Añadir pruebas sobre `BackupRepository.apply()` (verificando que limpia `PrizeStore`) y sobre `LabRepository` (`reserveNextPrize` vs `reservePrizes` con `pending > 0`, y reintento tras fallo en `db.withTransaction`).
