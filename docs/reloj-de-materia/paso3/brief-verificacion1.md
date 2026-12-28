# Lab Pomodoro 1.13 · Paso 3 del "reloj de materia": verificación de correcciones

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).

App Android (Kotlin, Compose, Room, Hilt). El "reloj de materia" muestra un átomo en lugar del
matraz del temporizador; por defecto es el próximo elemento básico que se va a ganar (secreto, "?")
y se revela al ganarlo. Los premios se sortean antes y se reservan (`PrizeBook`); `syncRewards`
(llamado por `RewardSync` cuando cambia el enfoque guardado) entrega lo reservado.

Una revisión anterior (`informe_anterior.md`) encontró 12 problemas. Se corrigieron así:
- #1, #9: `retrying { }` en `TimerViewModel` relanza `CancellationException` y reintenta 3 veces
  con espera antes de rendirse; `TimerScreenState.atomMode` hace que la pantalla deje un hueco (no
  el matraz) mientras el átomo carga.
- #2, #4: `LabRepository.inventoryVersion` sube al restaurar un respaldo (`replacingInventory`);
  `prizes` y `nextPrize` la incluyen en su llave; el secreto pendiente se olvida sin celebrar.
- #3, #5, #6: la revelación ya no se deduce en pantalla ni del enfoque guardado. `reserveNextPrize`
  devuelve `NextPrize(index, element)` (número de premio). `TimerViewModel.atom()` recuerda en
  `secret` el secreto más antiguo que se mostró; cuando `LabRepository.basicGranted` (conteo real de
  premios básicos entregados, flujo de Room) supera su número, pone el elemento en `reveal` (un
  `MutableStateFlow` del ViewModel) hasta que la pantalla llama a `revealShown()`.
  `MatterClockDial` solo anima lo que recibe en `AtomUi.reveal`.
- #7: con fuente fija se busca entre todos los elementos descubiertos.
- #8: verificado: `ownedGlassware` se guarda como texto separado por comas (viaja en el respaldo).
- #10: la descripción de TalkBack incluye "¡ganado!" y la frase del cesio; un nodo con región en
  vivo aparece solo durante la revelación (para no anunciar cada cambio de porcentaje).
- #11, #12: búsqueda segura del elemento fijo; "Quitar del reloj" solo si el átomo está en uso;
  llave `onOpenPro` en `remember`.
Pruebas nuevas instrumentadas en `LabRepositoryTest.kt` (secreto = premio entregado; ganado sin
entregar; versión al restaurar). Pasan 163 unitarias y 8 instrumentadas; compila.

## Qué buscar
1. Si cada corrección resuelve de verdad el problema, sin crear otro. En especial la revelación:
   ¿puede celebrar un elemento que no se entregó, dejar de celebrar uno que sí, o celebrarlo dos
   veces? `secret` se lee y escribe dentro de la lambda de `combine` (efecto secundario) y `reveal`
   es a la vez entrada de ese `combine`: ¿bucles, carreras entre hilos, estado perdido si la
   pantalla no está suscrita (`WhileSubscribed`)?
2. Errores nuevos en el código cambiado.

## Qué NO reportar
- Estilo, nombres, comentarios en español. Ajustes estéticos.
- Que la ventana flotante, el widget, el reloj de pulsera y el modo ambiente no muestren el átomo.
