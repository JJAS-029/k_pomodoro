## Hallazgos

### 1. Subestimación severa de `max` y riesgo de truncado en el muestreo por rechazo 3D
- **Severidad**: 🔴 Error
- **Dónde**: [OrbitalSampler.kt](`OrbitalSampler.kt`) › `sample`
- **Problema**: En orbitales con $n$ alto y $l$ bajo (`6s`, `7s`, `7p`), el pico real de $|\psi|^2$ se concentra en un volumen minúsculo cerca del núcleo mientras la caja cúbica `[-box, box]³` es enorme:
  - En `7s` (Fr Z=87, Ra Z=88): `box = 111.8`, volumen de caja $V \approx 1.12 \times 10^7$, y el pico real en $r = 0$ es $|\psi_{7,0}(0)|^2 = 7^2 = 49$ dentro del primer lóbulo $r < 1.84$ ($V_{\text{núcleo}} \approx 26.1$). Con `MAX_PROBES = 20_000`, el número esperado de sondas en $r < 1.84$ es $\approx 0.047$ (>95 % de probabilidad de no tocarlo). Esto deja `max` subestimado entre 10× y 1000×, saturando a probabilidad 1 las capas internas y sesgando la distribución.
  - Por el contrario, cuando una sonda sí cae cerca del pico (o en `7p`, cuyo pico interior en $r \approx 1.75$ alcanza $|\psi|^2 \approx 114$ frente a una densidad media en la caja de $0.0756$), la tasa de aceptación cae a $\approx 7.4 \times 10^{-5}$ (`7s`) o $\approx 5.1 \times 10^{-4}$ (`7p`). Con `pointsPerOrbital >= 300–500` se agota `MAX_TRIES = 4_000_000` por orbital y `sample` devuelve silenciosamente menos puntos de los pedidos (`out.copyOf(...)`).
- **Recomendación**: Factorizar el muestreo en coordenadas esféricas ($|\psi_{n,l,m}|^2 dV = [r^2 R_{n,l}(r)^2 dr]\,[Y_{l,m}(\theta,\phi)^2 d\Omega]$): muestrear $r$ en 1D mediante CDF inversa sobre una malla fina en $[0, r_{\max}]$ (el factor $r^2$ elimina el pico en el origen y da cero rechazos), muestrear la dirección unitaria sobre $S^2$ por rechazo 2D con `angular[l][m]²` (máximo exacto conocido o en malla, tasa de aceptación $\ge 15\,\%$ independiente de $n$) y multiplicar $(x, y, z) = r \cdot \hat{u}$.

### 2. Pérdida de reserva y entrega de un premio distinto del mostrado si falla o se cancela la transacción
- **Severidad**: 🔴 Error
- **Dónde**: [LabRepository.kt](`LabRepository.kt`) › `syncRewards`, `grant` y [PrizeStore.kt](`PrizeStore.kt`) › `PrizeBook.take`
- **Problema**: Dentro de `db.withTransaction`, `grant()` llama a `book.take()`, que borra inmediatamente la clave en `PrefsPrizeStore` (`SharedPreferences`), *antes* de las llamadas `suspend` a Room (`inventoryDao.add`, `discoveryDao.insert`) y antes del commit. Si la corrutina se cancela en `give()` o la transacción de SQLite hace rollback por error, el hallazgo no se guarda en BD pero la reserva ya fue borrada. Al reintentar `syncRewards()`, `book.take()` encuentra `null` y sortea un elemento distinto del que se mostró en el átomo sorpresa o el matraz.
- **Recomendación**: Guardar las reservas en una tabla de Room dentro de `LabDatabase` para que lectura/borrado de la reserva y `give()` compartan la misma transacción SQLite; alternativamente, consultar `store.get(key)` dentro de `db.withTransaction`, acumular las claves consumidas y ejecutar `store.remove(key)` únicamente *después* de que `db.withTransaction` termine sin error (manteniéndolo dentro de `mutex.withLock`).

### 3. Desfase entre `reserveNextPrize` y `reservePrizes` cuando hay recompensas pendientes sin sincronizar
- **Severidad**: 🔴 Error
- **Dónde**: [LabRepository.kt](`LabRepository.kt`) › `reserveNextPrize`, `reservePrizes`
- **Problema**: `reserveNextPrize()` reserva siempre el índice `granted = discoveryDao.countBySource(BASIC_REWARD)` sin tener en cuenta `totalWorkSeconds`. En cambio, `reservePrizes()` calcula `before = RewardSchedule.pending(totalWorkSeconds, basicGranted, rareGranted)` y reserva desde `basicGranted + before.basic`. Si acaba de completarse un pomodoro y `totalWorkSeconds` ya se actualizó pero `syncRewards()` aún no terminó (`before.basic == 1`), `reserveNextPrize()` devuelve `BASIC_{granted}` (el premio de la sesión anterior) mientras `reservePrizes()` devuelve `BASIC_{granted + 1}` (el de la sesión nueva), mostrando elementos distintos.
- **Recomendación**: Pasar `totalWorkSeconds: Long` a `reserveNextPrize(totalWorkSeconds)` para calcular `nextIndex = granted + RewardSchedule.pending(totalWorkSeconds, granted, 0).basic` (actualizando `counts` con las reservas previas `granted until nextIndex` si `before.basic > 0`), o garantizar que `syncRewards(totalWorkSeconds)` se ejecute antes de consultar la siguiente reserva.

### 4. Reservas huérfanas y elementos desactualizados al restaurar un respaldo
- **Severidad**: 🔴 Error
- **Dónde**: [PrizeStore.kt](`PrizeStore.kt`) › `PrizeStore`, `PrefsPrizeStore` y [LabRepository.kt](`LabRepository.kt`)
- **Problema**: `PrefsPrizeStore` guarda las reservas en `SharedPreferences("prize_reservations")`, fuera de `LabDatabase`, y `PrizeStore` carece de métodos de limpieza:
  - Si se restaura un respaldo más avanzado (local `grantedBasic = 3` con `BASIC_3` reservado; respaldo con 20 `BASIC_REWARD` ya en BD), `syncRewards()` empieza en el índice 20 y `BASIC_3` (y cualquier `RARE_*` anterior) queda huérfano para siempre.
  - Si se restaura un respaldo más antiguo (local `grantedBasic = 10` con `BASIC_10` reservado; respaldo con `grantedBasic = 3`), `BASIC_10` queda huérfano y, al llegar al premio #10, entregará un elemento sorteado con el inventario anterior a la restauración.
  - Si el respaldo tiene el mismo `grantedBasic` pero distinto inventario, se reutiliza la reserva vieja de `SharedPreferences`.
- **Recomendación**: Mover las reservas a una tabla de `LabDatabase` (para que restaurar la BD las reemplace o vacíe automáticamente), o añadir `clear()` a `PrizeStore` e invocarlo al restaurar un respaldo (además de purgar índices `< granted` en `syncRewards()`).

### 5. Costo alto de CPU en `cloud()` para orbitales pesados y ausencia de resguardo de hilo
- **Severidad**: 🟡 Riesgo
- **Dónde**: [OrbitalSampler.kt](`OrbitalSampler.kt`) › `cloud`, `sample`
- **Problema**: En lantánidos/actínidos con `5f` lleno o semilleno (`Z = 95..102`, 7 orbitales ocupados), solo las sondas iniciales consumen $7 \times 20{,}000 = 140{,}000$ llamadas a `density()`, más ~1 millón de intentos adicionales para 1000 puntos por orbital (p. ej. `5f_z³` tiene tasa de aceptación $\approx 0.0048$). En `6d` (hasta 5 orbitales) o `7p` (hasta 3), si `max` se acerca al pico real, cada orbital puede acercarse a `MAX_TRIES = 4_000_000` (hasta 12M–20M evaluaciones de `hypot`/`pow`/`exp`/`laguerre`). Aunque el comentario advierte no llamarlo en el hilo principal, no hay anotación `@WorkerThread` ni barrera de dispatcher que prevenga un ANR si se invoca desde UI.
- **Recomendación**: Reemplazar el rechazo 3D por muestreo esférico separable (hallazgo #1, ~100×–1000× más rápido) y anotar `cloud()` con `@WorkerThread` o exponer un envoltorio `suspend` con `withContext(Dispatchers.Default)`.

### 6. La caja `box = 2.2 * n * n + 4` recorta la cola externa en `n = 7` (`7s`, `7p`)
- **Severidad**: 🟡 Riesgo
- **Dónde**: [OrbitalSampler.kt](`OrbitalSampler.kt`) › `sample`
- **Problema**: Para `7s` ($n = 7, l = 0$), $\langle r \rangle = 1.5 n^2 = 73.5$ y $\sigma_r \approx 25.0$. La semicara de la caja (`box = 111.8`) queda a solo $\langle r \rangle + 1.53\,\sigma_r$, recortando ~2–3 % de la cola radial externa. En `7p_x`, `7p_y` y `7p_z`, cuyos lóbulos apuntan perpendicularmente a las caras del cubo, las puntas se cortan planas en $\pm 111.8$ y `radius95` queda ligeramente subestimado.
- **Recomendación**: Con muestreo esférico (hallazgo #1), usar un radio máximo $r_{\max} \ge 3.0 n^2 + 6$ (o integrar hasta $1 - \text{CDF}(r) < 10^{-4}$), eliminando el recorte cúbico sin penalizar el rendimiento.

### 7. Publicación insegura de `cache` ante acceso concurrente en `ElectronStructure`
- **Severidad**: 🟡 Riesgo
- **Dónde**: [ElectronStructure.kt](`ElectronStructure.kt`) › `subshells`
- **Problema**: `ElectronStructure` es un `object` global cuyo `cache` es un `Array<List<Subshell>?>` sin sincronización ni semántica `volatile`. Como `OrbitalSampler.cloud()` se llama fuera del hilo principal mientras `shells()`/`subshells()` (modelo de Bohr) puede ejecutarse desde el hilo principal u otra corrutina, escribir `cache[atomicNumber] = inner + own` (un `ArrayList` con campos no `final`) sin barrera de memoria permite que otro hilo lea una lista parcialmente publicada (`size == 0` o `elementData == null` → `NullPointerException` o `NoSuchElementException` en `maxOf`/`maxWith`).
- **Recomendación**: Cambiar `cache` a `AtomicReferenceArray<List<Subshell>?>(PeriodicTable.SIZE + 1)`.

### 8. Carrera entre `sessions.totalWorkSeconds.first()` y `syncRewards` al iniciar un pomodoro
- **Severidad**: 🟡 Riesgo
- **Dónde**: [TimerViewModel_reservePrizes_extracto.kt](`TimerViewModel_reservePrizes_extracto.kt`) › `prizes`
- **Problema**: Al pasar el temporizador a una nueva sesión `WORK`, `prizes` lee `sessions.totalWorkSeconds.first()` y llama a `lab.reservePrizes(...)` sin coordinación con `syncRewards()`. Si en una transición automática entre sesiones `totalWorkSeconds` todavía no refleja la sesión recién terminada cuando `syncRewards()` ya insertó el hallazgo (o al revés), `reservePrizes()` evalúa `pending()` con un par `(totalWorkSeconds, grantedBasic)` inconsistente: puede devolver lista vacía cuando sí habrá premio, o reservar un índice corrido en +1.
- **Recomendación**: Sincronizar `syncRewards` con la lectura de `totalWorkSeconds` antes de reservar los premios de la sesión en curso, o derivar `totalWorkSeconds` y el conteo de entregas de forma coordinada tras persistir la sesión anterior.

### 9. `faceViewer` reorienta cada orbital por separado con varianza muestral ruidosa
- **Severidad**: 🟡 Riesgo
- **Dónde**: [OrbitalSampler.kt](`OrbitalSampler.kt`) › `cloud`, [OrbitalSampler.kt](`OrbitalSampler.kt`) › `faceViewer`
- **Problema**: `faceViewer()` se aplica de forma independiente a cada orbital `m`:
  - Si las pantallas dibujan todos los orbitales del subnivel superpuestos (sin verificar), `d_xy`, `d_xz` y `d_yz` colapsan sobre el mismo plano `xz` y `p_x` y `p_y` pueden quedar ambos horizontales, perdiendo su ortogonalidad 3D.
  - Incluso si se dibuja un solo orbital a la vez, en orbitales con dos ejes delgados iguales (`p_x`, `p_y`, `p_z`, `d_z²`, `f_z³`), `minBy { spread[it] }` elige el eje de profundidad por ruido muestral, haciendo que `p_y` salga horizontal o vertical al azar según la semilla, y permutar dos ejes cambia la orientación (reflexión).
- **Recomendación**: Si se superponen orbitales, no permutar ejes individualmente; si se muestran uno por uno, elegir la rotación (determinante +1) de forma determinista según `(l, m)` en lugar de depender de la varianza muestral.

### 10. La prueba de orientación del orbital `p` pasa aunque `faceViewer` no haga nada
- **Severidad**: 🟢 Menor
- **Dónde**: [OrbitalSamplerTest.kt](`OrbitalSamplerTest.kt`) › `` `el orbital p queda de frente, con los lobulos fuera de la profundidad` ``
- **Problema**: La prueba verifica únicamente `cloud(6, 800).orbitals[0]`, que es $2p_x$. En $2p_x$ el eje largo ya es `x` y `y` ya es un eje delgado desde el muestreo original (`plane / depth ≈ 4 > 2`), por lo que la aserción pasa incluso si se elimina `faceViewer()`.
- **Recomendación**: Probar `cloud(6, 800).orbitals[1]` ($2p_y$, donde originalmente `y` es el eje largo y sin `faceViewer` se cumple `depth > plane`) y un orbital `d` con eje delgado en `z` (p. ej. `3d_xy` en `Z = 21`).

### 11. Falta de validación de `pointsPerOrbital` y asignaciones evitables en `OrbitalSampler`
- **Severidad**: 🟢 Menor
- **Dónde**: [OrbitalSampler.kt](`OrbitalSampler.kt`) › `cloud`, [OrbitalSampler.kt](`OrbitalSampler.kt`) › `faceViewer`, `radius95`
- **Problema**: `cloud(z, 0)` ejecuta `MAX_PROBES` (20 000 por orbital) sin producir puntos, y `pointsPerOrbital < 0` lanza `NegativeArraySizeException` sin mensaje claro. Además, `faceViewer()` duplica el `FloatArray` en vez de permutarlo in-place y `radius95()` hace boxing de todos los radios en `List<Float>` con `flatMap`/`map`/`sorted`.
- **Recomendación**: Añadir `require(pointsPerOrbital > 0)` en `cloud()`, permutar ejes in-place en `faceViewer()` y calcular `radius95()` sobre un `FloatArray` primitivo con `sort()`.

---

## Pruebas que faltan

1. **Integración de `LabRepository` (`reserveNextPrize`, `reservePrizes`, `syncRewards` y `grantChallengeReward`)**: comprobar que `reserveNextPrize` y `reservePrizes` coinciden en el siguiente premio básico (incluso con recompensas pendientes sin sincronizar), que `syncRewards` entrega ese mismo elemento y que `grantChallengeReward` no altera las reservas vigentes.
2. **Rollback/cancelación en `LabRepository.syncRewards`**: forzar un fallo o cancelación dentro de `db.withTransaction` tras `book.take()` y verificar que al reintentar `syncRewards` se entrega el elemento originalmente reservado.
3. **Restauración de respaldo con reservas previas en `PrizeStore`**: comprobar que cuando el número de premios entregados en BD sube o baja respecto al estado previo, no quedan claves huérfanas ni se entrega un elemento reservado antes de restaurar.
4. **Completitud y distribución estadística de `OrbitalSampler.cloud` en orbitales altos (`6s`, `7s`, `7p`, `6d`, `5f`)**: con `pointsPerOrbital >= 500`, verificar que todos los orbitales devuelven el conteo completo sin truncar y que $\langle r \rangle$ coincide con el valor teórico $\frac{1}{2}(3n^2 - l(l+1))$ dentro de tolerancia estadística.
5. **Nodos de orbitales `f`, `orbitalName` y casos de borde de `ElectronStructure`**: verificar planos nodales de `5f` (p. ej. `xyz` en $x=0$, $y=0$, $z=0$), `valence(z) in subshells(z)` para los 118 elementos (incluyendo `Z = 89` Ac) y el rechazo con `IllegalArgumentException` para `Z = 0`, `Z = 119` y `pointsPerOrbital <= 0`.

---

## Lo que está bien

1. **Fórmulas base de `OrbitalSampler`**: los 16 armónicos esféricos reales (`s`, `p`, `d`, `f`), su orden respecto a `orbitalName`, la parte radial $R_{n,l}(r)$ y la recurrencia de Laguerre $L_k^a(\rho)$ son matemáticamente correctos y evitan la división por cero en el origen (`coerceAtLeast(1e-9)`).
2. **Parseo y regla de valencia en `ElectronStructure`**: el despliegue recursivo de gases nobles, el cálculo de capas y el respaldo por regla de Madelung cubren los 118 elementos de `configuraciones.md`, incluidas las excepciones (Cr, Cu, Pd, La, Ce, Gd, Au, Ac, Th, Lr) y la anotación `(calculated)` de Z=109.
3. **Aislamiento de retos semanales y serialización en `LabRepository`**: `grantChallengeReward()` usa `DiscoverySource.CHALLENGE` sin desplazar los índices `BASIC_n`/`RARE_n`, y todas las operaciones de premios y síntesis de `LabRepository` están serializadas bajo un único `Mutex`.
