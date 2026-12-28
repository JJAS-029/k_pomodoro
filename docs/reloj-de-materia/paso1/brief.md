# Lab Pomodoro 1.13 · Paso 1 del "reloj de materia": brief para revisión de errores

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).

## 1. Contexto
App Android (Kotlin, Compose, Room, Hilt) de temporizador Pomodoro con tema de química. Cada 25 min
de enfoque acumulado se gana un elemento básico y cada 60 min uno raro (`Rewards.kt`). La 1.13 añade
un modo opcional en que el matraz del temporizador se cambia por un átomo animado:
- **Modelo de Bohr**: núcleo y electrones por capa (2, 8, 18…), a partir de la configuración
  electrónica real de PubChem (`configuraciones.md`).
- **Nube cuántica** (Pro): muestras de la densidad |ψ|² del orbital de valencia del elemento.
- **Átomo sorpresa**: muestra el siguiente elemento básico que se va a ganar; se sortea antes y se
  reserva, para que al ganarlo salga ese mismo.

Este paso 1 solo agrega la lógica (sin pantallas):
- `ElectronStructure.kt`: despliega la configuración ("[Xe]6s1 4f14 5d10") en subniveles; capas;
  subnivel de valencia (el del bloque del elemento con sus electrones reales; si está vacío, el
  último según Madelung).
- `OrbitalSampler.kt`: muestreo por rechazo de |ψ|² hidrogenoide (Laguerre + armónicos reales),
  un juego de puntos por orbital ocupado (regla de Hund), reordena ejes para que el orbital se vea
  de frente, radio del 95 %. Se llamará una vez por elemento, fuera del hilo principal, y se
  guardará en caché.
- `PrizeStore.kt` › `PrizeBook`: reserva y entrega de premios, sacada de `LabRepository`.
- `LabRepository.kt`: usa `PrizeBook`; nueva `reserveNextPrize()`.
- Pruebas: `ElectronStructureTest.kt`, `OrbitalSamplerTest.kt`, `PrizeBookTest.kt` (todas pasan).
- `cambios_data.diff`: el diff de `LabRepository` y `PrizeStore` frente a la versión anterior.
- `TimerViewModel_reservePrizes_extracto.kt`: cómo se usa hoy `reservePrizes` (el líquido muta al
  elemento que se va a ganar al final de un pomodoro).

## 2. Qué buscar
1. **Errores de lógica**: casos de borde en el parseo (núcleos, espacios, configuraciones teóricas,
   Z = 1, 2, 118), en la regla de valencia y en los recuentos.
2. **Física**: fórmulas de la parte radial, Laguerre, armónicos, nodos; si la forma de cada
   orbital sería correcta; si el muestreo puede sesgarse (máximo subestimado, caja que corta).
3. **Rendimiento**: costo de `cloud()` para los elementos más caros (n = 7, f), número de intentos,
   memoria; riesgos si se llama en el hilo principal.
4. **Concurrencia y consistencia de premios**: `reserveNextPrize` frente a `reservePrizes`,
   `syncRewards` y `grantChallengeReward`; ¿puede entregarse un elemento distinto del mostrado?
   ¿Reservas huérfanas que nunca se borran? ¿Qué pasa al restaurar un respaldo (cambia el número
   de premios entregados)?
5. **Pruebas**: qué falta probar o qué prueba podría pasar por casualidad.

## 3. Qué NO reportar
- Estilo, nombres o comentarios en español.
- Las pantallas (aún no existen) ni el resto de la app.
