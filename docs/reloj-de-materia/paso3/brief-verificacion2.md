# Lab Pomodoro 1.13 · Paso 3 del "reloj de materia": segunda verificación (revelación rediseñada)

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).

App Android (Kotlin, Compose, Room, Hilt). El "reloj de materia" muestra un átomo en lugar del
matraz; con la fuente "el que vas a ganar" muestra en secreto ("?") el próximo elemento básico y,
al entregarlo, lo celebra (fotón y símbolo). Los premios se sortean antes y se reservan
(`PrizeBook`, `PrizeStore`); `syncRewards` (llamado por `RewardSync` cuando cambia el enfoque
guardado) entrega lo reservado.

La verificación anterior (`informe_anterior.md`) encontró problemas nuevos en la revelación, que
vivía en memoria del ViewModel. Se rediseñó:
- La revelación vive en `LabRepository`, bajo su `mutex`, guardada en `PrizeStore` (claves
  `SECRET` = número de premio secreto a la vista + 1, `REVEAL` = elemento por celebrar):
  - `reserveNextPrize(total, showSecret)` marca el secreto si se ve (si ya había uno sin entregar,
    lo conserva).
  - `syncRewards` pone `REVEAL` si entrega justo ese número (salvo al ponerse al día) y borra
    `SECRET` si ya se entregó.
  - `pendingReveal` (StateFlow) / `revealShown()`; `forgetSecret()` borra secreto y celebración.
  - `replacingInventory` (restaurar respaldo) borra todo (`prizes.clear()`) y sube `inventoryVersion`.
- `TimerViewModel`: `atomDisplay` (átomo activo, secreto visible = átomo + fuente NEXT);
  `nextPrize` pasa `showSecret`; un colector llama a `forgetSecret()` cuando el secreto deja de
  verse; `AtomUi.reveal` viene de `lab.pendingReveal`; `revealShown()` llama al repositorio.
  `retrying` ya no espera tras el último intento; un fallo en `prizes` da `null` (no "sin
  premio"); si no se pudo reservar el próximo premio, se muestra el matraz.
- `MatterClockDial`: al recibir `reveal` lo copia a un estado local, avisa `onRevealShown` de una
  vez (no se repite si se sale a medias) y lo muestra 5.6 s; la región en vivo de TalkBack es el
  mismo nodo del reloj, solo durante la revelación.
- `MainScreen`: con el átomo activo (aunque cargue) no se muestra el elemento del líquido.
Pruebas instrumentadas nuevas en `LabRepositoryTest.kt` (12 pasan) y 163 unitarias.

## Qué buscar
1. Si el rediseño resuelve los problemas nuevos 1–8 del informe anterior (marca cada uno).
2. Errores nuevos: ¿puede celebrarse un elemento no entregado, perderse uno entregado con el
   secreto a la vista, o celebrarse dos veces? Orden entre `forgetSecret` (colector de ajustes) y
   `reserveNextPrize(showSecret = true)` al cambiar de fuente; `PrizeBook.purgeDelivered` con las
   claves nuevas; `pendingReveal` inicial leído en el constructor; hilos.

## Qué NO reportar
- Estilo, nombres, comentarios en español. Ajustes estéticos.
- Que la ventana flotante, el widget, el reloj de pulsera y el modo ambiente no muestren el átomo.
