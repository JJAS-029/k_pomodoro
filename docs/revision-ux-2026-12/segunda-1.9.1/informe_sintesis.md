# Síntesis de revisión — Lab Pomodoro 1.9.1

Consolidación de los informes de UI ([ui.md](informe_ui.md)), UX ([ux.md](informe_ux.md)) y accesibilidad ([a11y.md](informe_a11y.md)), verificada contra [brief.md](brief.md), las capturas de `screens/` y el código de `code/`.

---

## 1. Hallazgos consolidados repetidos entre informes

Los 44 hallazgos individuales (`15 UI`, `14 UX`, `15 A11y`) se consolidan en 28 temas únicos. Los siguientes aparecieron en dos o tres informes y se fusionaron en el plan priorizado:

- **Contraste insuficiente con colores crudos del líquido en `SessionIndicator`, `PlanDotView`, `GuideScreen` y `PipScreen`** — `UI (#1)`, `A11y (#1)`.
- **Prevención y diferenciación visual débiles en acciones destructivas (`¿Detener el plan?`, `StudyRoomScreen`, saltar descanso, salir de ligas)** — `UI (#8)`, `UX (#2)`.
- **Recorte abrupto de carruseles horizontales dentro de márgenes y gestos ocultos sin señalización (`onLongClick` en etiquetas/plantillas, `+ Guardar`/`+ Etiqueta` cortados, `CurrentTag` sin affordance)** — `UI (#2)`, `UX (#7)`.
- **Hojas inferiores (`ModalBottomSheet`) pegadas a la barra de estado y menú `☰` desbordado que recorta `App` y `Liga`** — `UI (#3)`, `UX (#4)`.
- **Cabeceras manuales con `Atrás` a la derecha, título duplicado en `Apariencia` y selector de `Fondo de laboratorio` con círculos vacíos (`swatch = { null }`)** — `UI (#4)`, `UX (#13)`, `A11y (#12)`.
- **Guía ("Controles") desbordada, con formas de botones desactualizadas y lista de menú incompleta/inconsistente (`Config`)** — `UI (#7)`, `UX (#6)`.
- **Tabla periódica por defecto (`TableView.GRID`) inoperable en teléfono (`~19.6 dp`), sin persistir la vista elegida (`Ampliada`/`Lista`) y buscador sin affordance ni `label`** — `UI (#11)`, `UX (#10)`, `A11y (#6, #10)`.
- **Mapa de calor anual (`YearHeatmapView`): desplazamiento oculto a la izquierda, celdas pequeñas (`13×13 dp`), bajo contraste en niveles 0/1, recorte con letra grande y exploración TalkBack incompleta** — `UI (#15)`, `UX (#12)`, `A11y (#5, #6, #8)`.
- **Pantalla activa: ambigüedad y choque cromático en `Trabajo · [Elemento]` junto a `ElementTile`, redundancia entre puntos y repisa, y lectura duplicada en TalkBack** — `UI (#12)`, `UX (#3)`, `A11y (#7)`.
- **Medallas: acento índigo ajeno a la paleta, pastilla `%` sobre el ícono sin buen escalado, pista de barras < 3:1, estilos dispares de progreso y niveles diferenciados solo por color** — `UI (#13)`, `A11y (#5, #11, #12)`.
- **Pantalla Pro y sección `Tus datos · Pro` en Ajustes: lista plana/incompleta de beneficios, mezcla de superficies (`surfaceVariant`) e inconsistencia de controles Pro** — `UI (#10)`, `UX (#11)`.
- **Tarjetas KPI inconsistentes entre `Laboratorio` y `Tu progreso`, desalineación entre filas en inglés (`en_7_stats.png`) y semántica sin agrupar** — `UI (#14)`, `A11y (#13)`.

---

## 2. Hallazgos descartados, matizados o sin verificar

- **Matizado y parcialmente sin verificar — Cifra «¡512 elementos nuevos!» y tamaño táctil del botón de cierre en `ElementBubble` (`UX #1`)**: `UX` atribuye a la versión 1.9.1 el mensaje `"¡512 elementos nuevos!"` y describe el cierre como `"un ícono de 18 dp"` pidiendo aumentar el tamaño del botón. Al comprobar las capturas ([10_inicio_reposo.png](screens/10_inicio_reposo.png), [17_modo_claro.png](screens/17_modo_claro.png), [19_letra_grande_130.png](screens/19_letra_grande_130.png)), la burbuja ya no aparece al restaurar el respaldo de prueba, y `BackupRepository`/`LabRepository` no están en `code/`, por lo que el comportamiento durante la restauración queda **sin verificar**. Además, [ElementBubble.kt:187-194](code/ui/main/ElementBubble.kt#L187-L194) usa un `IconButton` de Material 3 (su área táctil ya es de `48×48 dp`; solo el glifo interior mide `18.dp`). **Lo que sí se confirma en código y se mantiene**: [ElementBubble.kt:181](code/ui/main/ElementBubble.kt#L181) sigue formateando `rewards.size` sin tope en `"¡%d elementos nuevos!"` incluyendo repetidos (en contradicción con la insignia `"99+"` de la línea 162), y la condición de carrera en [MainScreen.kt:687](code/ui/main/MainScreen.kt#L687) frente a [LabViewModel.kt:99-100](code/ui/lab/LabViewModel.kt#L99-L100) existe y borra `unseen` antes de resaltar la tabla.
- **Matizado — Desalineación de alturas KPI en `en_7_stats.png` (`UI #14`)**: las dos tarjetas de una misma fila ya miden lo mismo gracias a `IntrinsicSize.Min` + `fillMaxHeight()` ([StatsScreen.kt:216-228](code/ui/stats/StatsScreen.kt#L216-L228)). La diferencia real en [en_7_stats.png](screens/en_7_stats.png) es entre la fila 1 (1 línea de etiqueta) y la fila 2 (2 líneas en `"finished without skipping"`). Se mantiene en Pulido.
- **Matizado — Fugas de `LocalReduceMotion` en `rememberInfiniteTransition` vs `withFrameNanos` (`A11y #4`)**: las animaciones basadas en `rememberInfiniteTransition` ([MainScreen.kt:1275](code/ui/main/MainScreen.kt#L1275) y los `*WavyProgressIndicator`) sí se detienen cuando Android tiene `ANIMATOR_DURATION_SCALE == 0f`, pero siguen activas cuando el usuario solo activa el interruptor `"Reducir movimiento"` dentro de la app. En cambio, [VesselView.kt:165,202,225](code/ui/components/VesselView.kt#L165-L225) usa `withFrameNanos` y mantiene ondas táctiles, olas y chorro aunque se pida reducir movimiento. El hallazgo se conserva como bloqueador.
- **Sin verificar visualmente (confirmado en código) — Estados sin captura en `screens/`**: modo claro en `GuideScreen`, `MasteryTableDialog`, `LabScreen` y `StatsScreen`; estados `Lobby`/`InRoom` de `StudyRoomScreen`; pestaña `Cristalería` (`GlassShop`); pestaña `Liga` (`LeaguePanel`); `AmbientScreen` y `PipScreen`. Los defectos incluidos en el plan están respaldados por el código citado, pero su apariencia final en pantalla no tiene captura.
- **Sin verificar — Capa de servicios y canales externos (`UX`, `A11y`)**: notificaciones en curso, alarmas exactas en segundo plano, patrones de vibración, foco de audio con TalkBack, widget de inicio, Wear OS y anuncios reales en versión gratuita no están en `code/` ni `screens/`.

---

## 3. Contradicciones entre revisores y resolución

1. **Cabecera `Trabajo · [Elemento]` en la pantalla activa (`UI #12` vs `UX #3` vs `A11y #1`)**
   - `UI #12` señala el choque cromático entre el texto teñido del líquido y la ficha `ElementTile` pegada a la derecha (p. ej. rojo/naranja en `Sr`) y propone dejar `"Trabajo ·"` en `onBackground` o todo el rótulo en `onSurface`. `UX #3` advierte que el formato `Trabajo · Bismuto [Bi]` hace creer que Bismuto es el premio en progreso y pide separar el tipo de sesión del reactivo en un chip tocable. `A11y #1` da por correcto el contraste actual porque `MainScreen.kt:1162` usa `.readableOn`.
   - **Más sólida**: combinar `UX #3` y la opción neutra de `UI #12`. Mostrar `"Trabajo"` / `"Descanso"` en `onSurface` como título principal y mover `[Bi] Bismuto` a un chip secundario discreto (tocable para abrir su ficha) resuelve la ambigüedad conceptual, elimina el choque cromático adyacente y mantiene contraste óptimo en ambos temas.

2. **Barra de progreso general en `MedalHeader` (`UI #13` vs `A11y #4, #5`)**
   - `UI #13` recomienda sustituir la barra plana dibujada en `Canvas` ([MedalViews.kt:317-336](code/ui/medals/MedalViews.kt#L317-L336)) por `LinearWavyProgressIndicator` para igualarla con `Retos de la semana`. `A11y #4/#5` advierten que los indicadores ondulados actuales tienen pistas < 3:1 y mantienen animación continua bajo `LocalReduceMotion`.
   - **Más sólida**: usar `LinearProgressIndicator` estándar (o `LinearWavyProgressIndicator` únicamente con `trackColor = MaterialTheme.colorScheme.outline` y `waveSpeed = 0.dp` / `amplitude = { 0f }` si `LocalReduceMotion.current` está activo). Un `LinearProgressIndicator` con `trackColor = outline` evita sobrecargar la pestaña con demasiadas ondas y resuelve contraste y movimiento a la vez.

3. **Solución para el desbordamiento del menú `☰` (`UI #3` vs `UX #4`)**
   - `UI #3` pide mantener las entradas y fijar la fila `App` como pie persistente fuera del scroll (o compactar el `verticalPadding`) más `statusBarsPadding()` en la hoja. `UX #4` sugiere fusionar las 3 filas de `Laboratorio` en una sola y las 3 de `Tu progreso` en otra, además de quitar `Ajustar este plan` en reposo.
   - **Más sólida**: `UI #3` combinada con eliminar el duplicado `Ajustar este plan` en reposo (`UX #4`). Colapsar `Laboratorio` y `Tu progreso` quitaría atajos de un toque hacia `Sintetizador`, `Cristalería`, `Medallas` y `Liga`; quitar el duplicado en reposo, compactar ligeramente `MenuItem`, fijar `App` fuera del `verticalScroll` y respetar `statusBarsPadding()` hace todo visible sin añadir toques extra.

4. **Vista por defecto de la Tabla Periódica en teléfono (`UX #10` vs `A11y #6` vs `UI #5`)**
   - `UX #10` propone abrir en `Ampliada` cuando `maxWidth < 480.dp` y persistir la última vista; `A11y #6` propone persistir la última vista o iniciar en `LIST`/`ZOOM` con `fontScale > 1.15f` o TalkBack activo; `UI #5` mantiene el selector pero pide mover/colapsar el resumen superior y reducir el peso visual de `ConnectedChoice` frente a `PrimaryTabRow`.
   - **Más sólida**: integrar las tres: persistir la última vista en `SettingsRepository`, elegir por defecto `Ampliada` en pantallas angostas (`Lista` si TalkBack está activo o `fontScale > 1.15f`) dejando la vista panorámica `Tabla` a un toque, y compactar la mitad superior de `Laboratorio`.

5. **Severidad de las cabeceras manuales sin `TopAppBar` y `Atrás` a la derecha (`UI #4` Mayor vs `UX #13` Menor)**
   - `UI #4` lo clasifica como Mayor porque afecta a las 5 pantallas secundarias, hace desaparecer la cabecera con el scroll y contradice la navegación estándar de Android (`←` arriba a la izquierda). `UX #13` lo trata como Menor circunscrito a `Apariencia`.
   - **Más sólida**: la valoración de `UI #4` (Mayor). Resolverlo con un único composable `TopAppBar` reutilizable corrige todas las pantallas secundarias y al mismo tiempo alinea los títulos a `onSurface` (`UI #9`).

---

## 4. Plan priorizado

### Hacer ya (alto impacto, esfuerzo bajo o medio)

1. **Corregir contraste con colores crudos del líquido en `SessionIndicator`, `PlanDotView`, `GuideScreen` y `PipScreen`**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [17_modo_claro.png](screens/17_modo_claro.png) (bajo el reloj), [SessionIndicator.kt:57,67,104-105](code/ui/components/SessionIndicator.kt#L57-L105), [MainScreen.kt:1245-1262](code/ui/main/MainScreen.kt#L1245-L1262), [GuideScreen.kt:227,235,259-261](code/ui/guide/GuideScreen.kt#L227-L261), [PipScreen.kt:54](code/ui/pip/PipScreen.kt#L54).
   - **Cambio concreto**: pasar `currentColor`, `next.color` y `dot.color` en `SessionIndicator`/`PlanDotView` por `.readableOn(MaterialTheme.colorScheme.background, minRatio = 3f)`, y aplicar `.readableOn(background, minRatio = 4.5f)` a los textos de `GuideScreen` y al reloj de `PipScreen`.
   - **Esfuerzo**: bajo
   - **Revisores**: UI, A11y

2. **Corregir contraste de texto sobre líquido brillante en `ElementTile` y título metálico en `MasteryTableDialog`**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [es_5_element.png](screens/es_5_element.png) (casilla `Au`, texto `"Oro"`), [21_tabla_ampliada.png](screens/21_tabla_ampliada.png), [ElementTile.kt:252-259](code/ui/components/ElementTile.kt#L252-L259), [GlassStyle.kt:69-72](code/ui/components/GlassStyle.kt#L69-L72), [MasteryTableDialog.kt:49](code/ui/main/MasteryTableDialog.kt#L49).
   - **Cambio concreto**: en modo oscuro (`GlassStyle.kt:71`), bajar la luminosidad de `liquidTop` de `0.58f` a `0.38f–0.42f` (o añadir un velo oscuro detrás del texto y sombra en el nombre en `ElementTile.kt:255`) para alcanzar ≥ 4.5:1 en los 118 elementos; en `MasteryTableDialog.kt:49`, pasar `level.metalColor()` por `.readableOn(MaterialTheme.colorScheme.surfaceContainerHigh)`.
   - **Esfuerzo**: bajo
   - **Revisores**: A11y

3. **Corregir el estado invertido en TalkBack del botón principal Pausar/Continuar**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [es_1_timer.png](screens/es_1_timer.png) (dock inferior), [MainScreen.kt:876-897](code/ui/main/MainScreen.kt#L876-L897).
   - **Cambio concreto**: reemplazar el rol de conmutador (`ToggleButton` con etiqueta verbal dinámica) por un `Button` con forma animada según `timer.isPaused`, o sobrescribir la semántica con `role = Role.Button` y `stateDescription` explícito para que no anuncie *"Pausar, activado"* mientras corre.
   - **Esfuerzo**: bajo
   - **Revisores**: A11y

4. **Cerrar las fugas de `LocalReduceMotion` y observar cambios del sistema en caliente**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [ReduceMotion.kt:18-21](code/ui/components/ReduceMotion.kt#L18-L21), [VesselView.kt:165,202,225](code/ui/components/VesselView.kt#L165-L225), [MainScreen.kt:1274-1280,1547](code/ui/main/MainScreen.kt#L1274-L1547), [LabScreen.kt:436,884](code/ui/lab/LabScreen.kt#L436-L884), [StatsScreen.kt:623](code/ui/stats/StatsScreen.kt#L623), [MedalViews.kt:444](code/ui/medals/MedalViews.kt#L444), [Theme.kt:145](code/ui/theme/Theme.kt#L145).
   - **Cambio concreto**: congelar los 5 `*WavyProgressIndicator` (`waveSpeed = 0.dp`, `amplitude = { 0f }` o variante estática) cuando `LocalReduceMotion.current` sea `true`; en `VesselView.kt`, usar `moving` para `waving` y `drawPour`, y condicionar `touchModifier` a `interactive && !LocalReduceMotion.current`; omitir `rememberInfiniteTransition` en `MainScreen.kt:1274` bajo `LocalReduceMotion`; observar `ANIMATOR_DURATION_SCALE` en `ReduceMotion.kt` mediante `ContentObserver` o `LifecycleResumeEffect`; usar `MotionScheme.standard()` en `Theme.kt:145` cuando `LocalReduceMotion` esté activo.
   - **Esfuerzo**: medio
   - **Revisores**: A11y

5. **Corregir la condición de carrera y el texto engañoso de `ElementBubble`**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [ElementBubble.kt:154-186](code/ui/main/ElementBubble.kt#L154-L186), [MainScreen.kt:684-691](code/ui/main/MainScreen.kt#L684-L691), [LabViewModel.kt:97-102](code/ui/lab/LabViewModel.kt#L97-L102), [strings_elements.xml:118-122](code/values-es/strings_elements.xml#L118-L122).
   - **Cambio concreto**: eliminar `actions.onDismissDiscoveries()` dentro de `onOpen` en `MainScreen.kt:687` para que `LabViewModel.init` lea `lab.unseen.first()`, resalte los elementos recién ganados y luego los marque vistos; actualizar `el_banner_new_elements` a `"%d elementos obtenidos"` (o `"+%d al laboratorio"`), acotando el texto a `"Más de 99 elementos"` igual que la insignia `"99+"`.
   - **Esfuerzo**: bajo
   - **Revisores**: UX

6. **Diferenciar visualmente las acciones destructivas y proteger `Salir de las ligas` y salto de descanso**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [20_confirmar_detener.png](screens/20_confirmar_detener.png), [MainScreen.kt:856-867,902-904](code/ui/main/MainScreen.kt#L856-L904), [StudyRoomScreen.kt:226-232](code/ui/room/StudyRoomScreen.kt#L226-L232), [LeaguePanel.kt:310](code/ui/league/LeaguePanel.kt#L310), [TagPicker.kt:199](code/ui/main/TagPicker.kt#L199).
   - **Cambio concreto**: aplicar `contentColor = MaterialTheme.colorScheme.error` al botón destructivo (`Detener`, `Saltar`, `Salir`/`Cerrar` sala) y enfatizar `Seguir` con `FilledTonalButton`; añadir `AlertDialog` de confirmación antes de `onLeave()` en `LeaguePanel.kt:310` y antes de `onDelete()` en `TagPicker.kt:199`; al saltar un descanso en `MainScreen.kt:903`, ofrecer `Snackbar` breve con `Deshacer` (o confirmar si el descanso ya avanzó).
   - **Esfuerzo**: bajo
   - **Revisores**: UI, UX

7. **Corregir el recorte abrupto de carruseles horizontales y señalizar gestos ocultos**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [10_inicio_reposo.png](screens/10_inicio_reposo.png), [es_3_plan.png](screens/es_3_plan.png), [13b_apariencia.png](screens/13b_apariencia.png), [21_tabla_ampliada.png](screens/21_tabla_ampliada.png), [es_1_timer.png](screens/es_1_timer.png), [MainScreen.kt:658,1384,1456](code/ui/main/MainScreen.kt#L658-L1456), [TagPicker.kt:71-72,216-233](code/ui/main/TagPicker.kt#L71-L233), [SettingsScreen.kt:299,812,848](code/ui/settings/SettingsScreen.kt#L299-L848), [LabScreen.kt:311,540](code/ui/lab/LabScreen.kt#L311-L540).
   - **Cambio concreto**: sacar el `padding(horizontal = 24.dp)` (y `12.dp` en la tabla ampliada) de las filas con `horizontalScroll` para que sangren de borde a borde mediante `contentPadding = PaddingValues(horizontal = 24.dp)` (o `horizontalScroll(...).padding(horizontal = 24.dp)`); añadir pista `"Mantén presionado para editar o borrar"` en `TemplateRow` y `TagChips` dentro de `PlanEditorSheet`, y dar a `CurrentTag` aspecto de chip discreto con borde o ícono de edición.
   - **Esfuerzo**: medio
   - **Revisores**: UI, UX

8. **Respetar la barra de estado en `ModalBottomSheet` y evitar que el menú `☰` corte `App` y `Liga`**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [11_menu.png](screens/11_menu.png), [12_menu_abajo.png](screens/12_menu_abajo.png), [18_menu_claro.png](screens/18_menu_claro.png), [es_3_plan.png](screens/es_3_plan.png), [MainScreen.kt:847,948-991](code/ui/main/MainScreen.kt#L847-L991).
   - **Cambio concreto**: aplicar `Modifier.statusBarsPadding()` a los `ModalBottomSheet` largos para preservar las esquinas redondeadas superiores y añadir un `HorizontalDivider` cuando `scrollState.value > 0`; en `LabMenu`, omitir `Ajustar este plan` en `TimerUi.Idle` (ya visible en inicio), compactar el espaciado vertical de `MenuItem` y fijar la fila `App` como pie persistente fuera del `verticalScroll`.
   - **Esfuerzo**: bajo
   - **Revisores**: UI, UX

9. **Elevar contraste (≥ 3:1) en pistas de barras de progreso y celdas de `YearHeatmapView`**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [es_4_table.png](screens/es_4_table.png), [es_5_element.png](screens/es_5_element.png), [es_8_year.png](screens/es_8_year.png), [es_9_medals.png](screens/es_9_medals.png), [LabScreen.kt:436-440,884-889](code/ui/lab/LabScreen.kt#L436-L889), [StatsScreen.kt:357-361,432-435,479-481,623](code/ui/stats/StatsScreen.kt#L357-L623), [MedalViews.kt:327,444](code/ui/medals/MedalViews.kt#L327-L444).
   - **Cambio concreto**: pasar `trackColor = MaterialTheme.colorScheme.outline` a todos los `LinearWavyProgressIndicator` y `LinearProgressIndicator`; usar `outline` o borde `1.dp` en la pista de `MedalHeader` y en las celdas vacías de `YearHeatmapView`; en `LabScreen.kt:887`, pasar el color metálico de `MasteryProgress` por `.readableOn(surfaceContainerLow, minRatio = 3f)`.
   - **Esfuerzo**: bajo
   - **Revisores**: A11y

10. **Asegurar objetivos táctiles ≥ 48×48 dp en leyenda, plantillas, avatares de liga, sonido e idioma**
    - **Severidad**: 🟡 Mayor
    - **Dónde**: [es_4_table.png](screens/es_4_table.png), [es_3_plan.png](screens/es_3_plan.png), [LabScreen.kt:619-639](code/ui/lab/LabScreen.kt#L619-L639), [MainScreen.kt:1459-1491](code/ui/main/MainScreen.kt#L1459-L1491), [LeaguePanel.kt:248](code/ui/league/LeaguePanel.kt#L248), [FocusSoundPanel.kt:88-98](code/ui/sound/FocusSoundPanel.kt#L88-L98), [SettingsScreen.kt:607-639](code/ui/settings/SettingsScreen.kt#L607-L639).
    - **Cambio concreto**: añadir `Modifier.minimumInteractiveComponentSize()` o `heightIn(min = 48.dp)` a los chips de `Legend` (subiendo `verticalArrangement` a `8.dp`), chips de `TemplateRow`, avatares en `LeaguePanel` (`48.dp`), filas de `FocusSoundPanel` y filas de `LanguageSection`.
    - **Esfuerzo**: bajo
    - **Revisores**: A11y

11. **Corregir semántica TalkBack crítica: `ElementTile`, `StepperRow`, `label` en campos de texto y `liveRegion` en avisos**
    - **Severidad**: 🟡 Mayor
    - **Dónde**: [ElementTile.kt:134-143](code/ui/components/ElementTile.kt#L134-L143), [SettingsScreen.kt:251-253,650-686,783-796,877-883](code/ui/settings/SettingsScreen.kt#L650-L686), [LabScreen.kt:479-500,1102-1106](code/ui/lab/LabScreen.kt#L479-L500), [MainScreen.kt:613-621,676-715,1167,1171-1173,1202-1209,1500-1505,1617-1623](code/ui/main/MainScreen.kt#L1167-L1209), [TagPicker.kt:166-172](code/ui/main/TagPicker.kt#L166-L172), [LeaguePanel.kt:205,235-241,341](code/ui/league/LeaguePanel.kt#L235-L241), [CloudBackupSection.kt:149-163](code/ui/settings/CloudBackupSection.kt#L149-L163), [StatsScreen.kt:457-462](code/ui/stats/StatsScreen.kt#L457-L462).
    - **Cambio concreto**: cambiar `ElementTile.kt:143` a `clearAndSetSemantics { contentDescription = description }` (con cantidad explícita, familia, maestría y `"nuevo"`) y ocultar usos decorativos junto a texto (`MainScreen.kt:1167`, `LabScreen.kt:500,1102-1106`, `LeaguePanel.kt:341`, `StudyRoomScreen.kt:240`); añadir `liveRegion = Polite` al valor de `StepperRow` y `clearAndSetSemantics` a los textos `"−"`/`"+"`; añadir `label = { Text(...) }` a los 8 `OutlinedTextField`; añadir `liveRegion = Polite` a `FinishedPanel`, `"En pausa"`, `MedalBanner`, `ElementBubble`, estado vacío del buscador y mensajes de error/éxito.
    - **Esfuerzo**: medio
    - **Revisores**: A11y

12. **Actualizar la Guía (`ControlsPage` y recorrido corto de 3 pasos)**
    - **Severidad**: 🟡 Mayor
    - **Dónde**: [15_guia.png](screens/15_guia.png), [15b_guia_controles.png](screens/15b_guia_controles.png), [GuideScreen.kt:93-113,135-175,273-311](code/ui/guide/GuideScreen.kt#L93-L311).
    - **Cambio concreto**: añadir `HorizontalDivider` sobre la barra inferior del pager, actualizar `ControlButton` a forma píldora para pausa y `secondaryContainer` para botones laterales, sincronizar `ControlsPage` con `LabMenu` (agrupado en 3 bloques y cambiando `"Config"` por `"Ajustes"`), sustituir `ControlsPage` por una versión resumida de `SymbolsPage` + controles básicos en el modo corto `intro` para que quepa sin scroll, y mostrar `"Cerrar"`/`"Listo"` cuando `intro == false`.
    - **Esfuerzo**: bajo
    - **Revisores**: UI, UX

13. **Clarificar la pantalla activa y serializar avisos/celebraciones al terminar un pomodoro**
    - **Severidad**: 🟡 Mayor
    - **Dónde**: [es_1_timer.png](screens/es_1_timer.png), [17_modo_claro.png](screens/17_modo_claro.png), [MainScreen.kt:700-746,782-829,1153-1175,1202-1242](code/ui/main/MainScreen.kt#L700-L1242).
    - **Cambio concreto**: separar la fase (`"Trabajo"` en `onSurface`) del reactivo (`[Bi] Bismuto` en chip secundario tocable que abra su ficha), añadir línea escaneable `"Pomodoro X de Y · Termina HH:MM"`, condicionar `goalBanner` a `medals.isEmpty()` y priorizar una sola ráfaga de confeti por evento, y sumar en `FinishedPanel` una fila compacta con los elementos ganados y la racha del día.
    - **Esfuerzo**: medio
    - **Revisores**: UX, UI

14. **Mejorar `Este plan` y corregir inconsistencias de Pro y `Apariencia` en Ajustes**
    - **Severidad**: 🟡 Mayor
    - **Dónde**: [es_3_plan.png](screens/es_3_plan.png), [13b_apariencia.png](screens/13b_apariencia.png), [MainScreen.kt:1380-1429](code/ui/main/MainScreen.kt#L1380-L1429), [SettingsScreen.kt:418-478,441,504,568,854-862](code/ui/settings/SettingsScreen.kt#L418-L862).
    - **Cambio concreto**: en `PlanEditorSheet`, fijar botones `"Iniciar este plan"` / `"Listo"` al pie, explicar cuando `TRIM_LAST` acorte el último pomodoro (`"último de 20 min"`) y exponer también el acceso a `Metas` desde `Tu progreso › Estadísticas` (o `Ajustes › Temporizador`); en `SettingsScreen`, quitar `· Pro` del título `Tus datos` (`568`), hacer tocables hacia Pro los interruptores `Modo ambiente` (`422`) y `Colores del sistema` (`468`), eliminar el `SectionTitle("Apariencia")` duplicado (`441`) y omitir `leadingIcon` en `SwatchChooser` cuando `swatch(option) == null` (`854-862`).
    - **Esfuerzo**: medio
    - **Revisores**: UX, UI, A11y

15. **Añadir `heading()`, `selectableGroup()` y agrupación semántica en formularios y métricas**
    - **Severidad**: 🟡 Mayor
    - **Dónde**: [MainScreen.kt:571,1012,1457-1491](code/ui/main/MainScreen.kt#L1012-L1491), [LabScreen.kt:243,394-410,1040](code/ui/lab/LabScreen.kt#L243-L410), [StatsScreen.kt:141,257-270](code/ui/stats/StatsScreen.kt#L141-L270), [SettingsScreen.kt:302,377-478,643,689-701](code/ui/settings/SettingsScreen.kt#L643-L701), [ConnectedChoice.kt:31](code/ui/components/ConnectedChoice.kt#L31), [TagPicker.kt:71](code/ui/main/TagPicker.kt#L71).
    - **Cambio concreto**: aplicar `.semantics { heading() }` a títulos de pantalla y encabezados de sección (`MenuSection`, `Section`, `SectionTitle`, `SectionHeader`, `CraftableGroup`); incluir `description: String?` dentro de `SwitchRow`; añadir `Role.RadioButton`, `selected` y `onLongClickLabel` a `TemplateRow`; añadir `selectableGroup()` a `ConnectedChoice` y `TagChips`; envolver `StatCard` y `Tile` con `semantics(mergeDescendants = true)` y formatear `"90/118"` como `"90 de 118 elementos"`.
    - **Esfuerzo**: medio
    - **Revisores**: A11y

16. **Eliminar información dependiente solo del color en medallas, maestría, etiquetas y `PlanDotView`**
    - **Severidad**: 🟡 Mayor
    - **Dónde**: [es_4_table.png](screens/es_4_table.png), [es_9_medals.png](screens/es_9_medals.png), [MedalViews.kt:376-396](code/ui/medals/MedalViews.kt#L376-L396), [TagPicker.kt:179](code/ui/main/TagPicker.kt#L179), [SessionIndicator.kt:105-106](code/ui/components/SessionIndicator.kt#L105-L106).
    - **Cambio concreto**: en `MedalGrid`, añadir `mergeDescendants` y estado/metal en `semantics` (`"Ganada, oro"` / `"En curso, 67 %"` / `"Sin ganar"`) más marcas visuales (1/2/3 puntos o estrellas); en `ElementTile`, añadir indicador geométrico de nivel de maestría; en `TagPicker.kt:179`, reemplazar `"Color %1$d"` por nombres reales en un `string-array`; en `PlanDotView`, trazar `SKIPPED` con línea discontinua o diagonal.
    - **Esfuerzo**: medio
    - **Revisores**: A11y

---

### Siguiente versión (alto impacto, esfuerzo alto)

1. **Unificar navegación superior (`TopAppBar` M3), jerarquía de títulos y roles de superficie (`surfaceContainer*`) en toda la app**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [13_ajustes.png](screens/13_ajustes.png), [13b_apariencia.png](screens/13b_apariencia.png), [14_pro.png](screens/14_pro.png), [16_estudiar_con_amigos.png](screens/16_estudiar_con_amigos.png), [SettingsScreen.kt:301-325](code/ui/settings/SettingsScreen.kt#L301-L325), [LabScreen.kt:242-269](code/ui/lab/LabScreen.kt#L242-L269), [StatsScreen.kt:140-148,270](code/ui/stats/StatsScreen.kt#L140-L270), [ProScreen.kt:120-168,265](code/ui/pro/ProScreen.kt#L120-L265), [StudyRoomScreen.kt:85-93,276](code/ui/room/StudyRoomScreen.kt#L85-L276), [GlassShop.kt:213](code/ui/lab/GlassShop.kt#L213), [LeaguePanel.kt:264](code/ui/league/LeaguePanel.kt#L264), [MainScreen.kt:1189,1613](code/ui/main/MainScreen.kt#L1189-L1613), [MedalViews.kt:474](code/ui/medals/MedalViews.kt#L474).
   - **Cambio concreto**: crear un `TopAppBar` compartido dentro de `Scaffold` (flecha atrás `←` fija a la izquierda, título en `onSurface`, acciones a la derecha) para Ajustes, Laboratorio, Tu progreso, Pro y Estudiar con amigos; cambiar encabezados grandes de sección a `onSurface`; migrar todas las tarjetas restantes de `surfaceVariant` a `surfaceContainerLow`/`surfaceContainerHigh` con `MaterialTheme.shapes.medium`; envolver los 3 grupos de `13_ajustes.png` en tarjetas tonales con chevron `>`; agrupar los beneficios de `ProScreen` en 4–5 categorías (incluyendo las funciones hoy omitidas) dentro de una tarjeta y cambiar el `✓` del título por un badge `Activo`.
   - **Esfuerzo**: alto
   - **Revisores**: UI, UX

2. **Reorganizar `Laboratorio` (densidad superior, vista adaptativa persistida, tableta horizontal y flujo de Síntesis/Cristalería)**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [es_4_table.png](screens/es_4_table.png), [es_6_synth.png](screens/es_6_synth.png), [31_tableta_horizontal_laboratorio.png](screens/31_tableta_horizontal_laboratorio.png), [LabScreen.kt:194,242-295,367-370,457,537](code/ui/lab/LabScreen.kt#L242-L370), [GlassShop.kt:145-158](code/ui/lab/GlassShop.kt#L145-L158).
   - **Cambio concreto**: colapsar o reubicar el bloque `Stats` + `MasterySummary` + `RewardProgress` para dejar `PrimaryTabRow` justo bajo la cabecera y reducir el peso visual del selector `Tabla / Ampliada / Lista`; persistir la última vista en `SettingsRepository` iniciando en `Ampliada` en pantallas `< 480.dp` (o `Lista` con TalkBack/`fontScale > 1.15f`); ampliar `LAB_MAX_WIDTH` a `1120.dp` para la cuadrícula en tableta horizontal; mantener abierta `RecipesSheetContent` tras fusionar mientras queden recetas válidas y mostrar en el diálogo de compra de `GlassShop` qué elementos se descontarán.
   - **Esfuerzo**: alto
   - **Revisores**: UI, UX, A11y

3. **Escalado completo al 130–200 % y accesibilidad avanzada de `YearHeatmapView` y contenedores rígidos**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [19_letra_grande_130.png](screens/19_letra_grande_130.png), [es_8_year.png](screens/es_8_year.png), [es_5_element.png](screens/es_5_element.png), [StatsScreen.kt:503-582](code/ui/stats/StatsScreen.kt#L503-L582), [ElementTile.kt:230](code/ui/components/ElementTile.kt#L230), [LabScreen.kt:991-1000](code/ui/lab/LabScreen.kt#L991-L1000), [MainScreen.kt:996](code/ui/main/MainScreen.kt#L996), [GuideScreen.kt:222](code/ui/guide/GuideScreen.kt#L222), [LeaguePanel.kt:338,354](code/ui/league/LeaguePanel.kt#L338-L354).
   - **Cambio concreto**: en `YearHeatmapView`, derivar altura de cabecera y filas desde `measurer.measure("M", labelStyle)`, sustituir `.semantics` por `clearAndSetSemantics` con `customActions` (*"Día/Mes anterior"* y *"siguiente"*), añadir `liveRegion` al detalle y un degradado en el borde izquierdo + texto de ayuda cuando `scroll.value > 0`; escalar `ElementTile` en `ZOOM` y `ElementDetail` con `fontScale.coerceIn(1f, 1.5f)`; apilar `FactRow` en columna si `fontScale > 1.3f`; cambiar `width(76.dp)` en `MenuButton` por `weight(1f)`; quitar `height(220.dp)` fijo en `GuideScreen.kt:222`; cambiar `width(36.dp)` a `widthIn(min = 36.dp)` y añadir `TextOverflow.Ellipsis` en `LeaguePanel`.
   - **Esfuerzo**: alto
   - **Revisores**: A11y, UI, UX

---

### Pulido (menor impacto)

1. **Suavizar el borde derecho recortado de la repisa (`VesselShelf`)**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [es_1_timer.png](screens/es_1_timer.png), [17_modo_claro.png](screens/17_modo_claro.png), [VesselShelf.kt:63-84](code/ui/components/VesselShelf.kt#L63-L84).
   - **Cambio concreto**: aplicar máscara de desvanecimiento horizontal (`CompositingStrategy.Offscreen` + `BlendMode.DstIn` en los últimos `20.dp`) cuando `canScrollForward`/`canScrollBackward` sean verdaderos, o extender la repisa a todo el ancho de pantalla.
   - **Esfuerzo**: bajo
   - **Revisores**: UI

2. **Unificar vocabulario en `values-es/` y `values/`**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [12_menu_abajo.png](screens/12_menu_abajo.png), [13_ajustes.png](screens/13_ajustes.png), [14_pro.png](screens/14_pro.png), [strings_main.xml:15,36](code/values-es/strings_main.xml#L15-L36), [strings_settings.xml:306](code/values-es/strings_settings.xml#L306).
   - **Cambio concreto**: unificar `"Ajustes"` (en menú, título, guía y nota de `Este plan`), alinear `"Enfoque"`/`"Trabajo"` (y `Focus`/`work` en inglés), usar `"¡Plan completado!"` / `"Nuevo plan"` al cierre y reemplazar `"con tile y complicación"` por `"con tarjeta y acceso rápido en la carátula"`.
   - **Esfuerzo**: bajo
   - **Revisores**: UX

3. **Unificar estilos de chips y dar affordance al buscador de `Lista`**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [22_tabla_lista.png](screens/22_tabla_lista.png), [LabScreen.kt:479-485](code/ui/lab/LabScreen.kt#L479-L485), [TagPicker.kt:117-146](code/ui/main/TagPicker.kt#L117-L146), [SettingsScreen.kt:814-864](code/ui/settings/SettingsScreen.kt#L814-L864).
   - **Cambio concreto**: añadir `shape = CircleShape`, `leadingIcon = ic_search` y `trailingIcon` para limpiar cuando `query.isNotEmpty()` en el buscador de `ElementList`; unificar geometría y componente (`FilterChip` M3) entre etiquetas y selectores de `Apariencia`.
   - **Esfuerzo**: bajo
   - **Revisores**: UI

4. **Pulir Medallas (acento `tertiary`, posición del `%` y estilo de barra general)**
   - **Severidad**: 🟢 Menor
   - **Dónde**: [es_9_medals.png](screens/es_9_medals.png), [MedalViews.kt:122-123,165-179,317-336](code/ui/medals/MedalViews.kt#L122-L336).
   - **Cambio concreto**: sustituir el índigo `ArcDark`/`ArcLight` por `MaterialTheme.colorScheme.tertiary`, mover el porcentaje debajo del título de la medalla en `labelSmall` (mínimo `11.sp`, escalable) para no tapar el ícono del koala, y reemplazar la barra manual de `MedalHeader` por `LinearProgressIndicator` con `trackColor = outline`.
   - **Esfuerzo**: bajo
   - **Revisores**: UI, A11y

5. **Integrar el líquido en reposo con la paleta tonal y unificar tarjetas KPI**
   - **Severidad**: 🟢 Menor
   - **Dónde**: [10_inicio_reposo.png](screens/10_inicio_reposo.png), [en_7_stats.png](screens/en_7_stats.png), [MainScreen.kt:1634-1639](code/ui/main/MainScreen.kt#L1634-L1639), [LabScreen.kt:394-410](code/ui/lab/LabScreen.kt#L394-L410), [StatsScreen.kt:216-264](code/ui/stats/StatsScreen.kt#L216-L264).
   - **Cambio concreto**: derivar `restingVessel()` de `MaterialTheme.colorScheme.primary` (o un verde alineado como `#4CC758`) en lugar de `NeonGreen`; extraer un único `StatCard` compartido entre `LabScreen` y `StatsScreen` con altura mínima uniforme (`heightIn(min = 84.dp)`) o acortar `"finished without skipping"` en inglés.
   - **Esfuerzo**: bajo
   - **Revisores**: UI

6. **Aclarar alcance temporal en Estadísticas, estados vacíos activos y errores en `LeagueViewModel.signIn`**
   - **Severidad**: 🟢 Menor
   - **Dónde**: [es_7_stats.png](screens/es_7_stats.png), [es_8_year.png](screens/es_8_year.png), [StatsScreen.kt:168-200,299](code/ui/stats/StatsScreen.kt#L168-L200), [LeaguePanel.kt:149-151](code/ui/league/LeaguePanel.kt#L149-L151).
   - **Cambio concreto**: agrupar primero todas las secciones afectadas por el filtro (`Resumen`, `Por día`, `Por hora`, `Por etiqueta`, `Lugares`) y al final las globales (`Tu año`, `Diario`); marcar `"Hoy"` y añadir líneas guía con valor máximo en `BarChart`; añadir botón `"Iniciar un pomodoro"` y nota sobre cómo activar `Diario` en el estado vacío; propagar errores de `auth.signInWithGoogle` a `_error` en `LeagueViewModel.signIn`.
   - **Esfuerzo**: bajo
   - **Revisores**: UX

7. **Homogeneizar la lectura del reloj en reposo, modo ambiente y PiP**
   - **Severidad**: 🟢 Menor
   - **Dónde**: [MainScreen.kt:289-294,1060-1074,1111](code/ui/main/MainScreen.kt#L1060-L1074), [AmbientScreen.kt:69,94-99](code/ui/main/AmbientScreen.kt#L69-L99), [PipScreen.kt:48-59](code/ui/pip/PipScreen.kt#L48-L59).
   - **Cambio concreto**: añadir `idle: Boolean = false` a `ClockText` (*"Duración del primer pomodoro: ..."* en reposo; omitir minutos/segundos en 0), reutilizar `ClockText` en `AmbientScreen` y `PipScreen`, y evitar activar automáticamente el modo ambiente si hay un servicio asistivo activo (o mostrar un botón explícito para salir).
   - **Esfuerzo**: bajo
   - **Revisores**: A11y

8. **Limpiar focos redundantes en créditos/podcasts y agrupar `RewardBar` y `Challenges`**
   - **Severidad**: 🟢 Menor
   - **Dónde**: [SettingsScreen.kt:717-722](code/ui/settings/SettingsScreen.kt#L717-L722), [Podcasts.kt:87-115](code/ui/promo/Podcasts.kt#L87-L115), [LabScreen.kt:423-442](code/ui/lab/LabScreen.kt#L423-L442), [StatsScreen.kt:607-630](code/ui/stats/StatsScreen.kt#L607-L630).
   - **Cambio concreto**: usar `pointerInput { detectTapGestures(onLongPress = ...) }` en `AboutSection` para no anunciarlo como botón; dejar un solo `clickable` en `PodcastBanner`; agrupar `RewardBar` y cada reto de `Challenges` con `semantics(mergeDescendants = true)` y asignar `contentDescription` explícito a `"4/6"` (`"4 de 6"`) y `"✓"` (`"Completado"`).
   - **Esfuerzo**: bajo
   - **Revisores**: A11y

---

## 5. Los 3 cambios que más mejorarían la experiencia (si solo se pudieran hacer 3)

1. **Resolver los bloqueadores de contraste, TalkBack y movimiento reducido en el flujo principal (`SessionIndicator`/`ElementTile`/`MasteryTableDialog`, `ToggleButton` de pausa y fugas de `LocalReduceMotion`)**: corrige los cuatro bloqueadores de accesibilidad y visibilidad en la pantalla que el usuario consulta durante horas (modo claro, lectura de casillas brillantes, estado invertido en lector de pantalla y animaciones que siguen corriendo con movimiento reducido).
2. **Eliminar los recortes de carruseles y el desbordamiento de `ModalBottomSheet` / menú `☰`**: sacar el padding horizontal de los carruseles para que sangren a borde de pantalla, añadir `statusBarsPadding()` a las hojas largas y fijar la fila `App` en `LabMenu` quita de golpe los fallos visuales más notorios en cinco flujos cotidianos (`Inicio`, `Este plan`, `Apariencia`, `Tabla ampliada` y `Menú`).
3. **Blindar acciones destructivas y corregir `ElementBubble`**: diferenciar en color `error` los botones destructivos (`¿Detener el plan?`, `StudyRoomScreen`), añadir confirmación al salir de ligas y al borrar etiquetas (más deshacer al saltar descansos), y corregir la condición de carrera y el texto de `ElementBubble` evita pérdidas accidentales de progreso y restaura el resaltado de recompensas recién obtenidas.

---

## 6. Comparación con la revisión anterior

Comparación estricta de la versión actual (`1.9.1`) frente a [revision_anterior.md](../informe_sintesis.md) (`1.6`). Todo hallazgo resuelto solo en parte se clasifica en **Sigue pendiente** indicando lo que falta.

### Resuelto

- **Nieve de temporada (`SeasonalBackdrop`) contenida y atenuada**: reducida a `14` partículas en el 55 % superior con desvanecimiento antes del reloj, opacidad máxima `0.18f`, tinte `#8FA39A` en modo claro y apagado total bajo `LocalReduceMotion` ([SeasonalBackdrop.kt:31,42,64-68](code/ui/components/SeasonalBackdrop.kt#L31-L68), [10_inicio_reposo.png](screens/10_inicio_reposo.png), [17_modo_claro.png](screens/17_modo_claro.png)).
- **Postergación del diálogo de alarmas exactas al primer inicio**: ahora solo aparece tras completar el primer pomodoro o terminar el plan ([MainScreen.kt:246-254](code/ui/main/MainScreen.kt#L246-L254)).
- **Exclusión de elementos atenuados por filtros del orden de foco de TalkBack**: implementado en `PeriodicTableGrid` ([LabScreen.kt:565-566](code/ui/lab/LabScreen.kt#L565-L566)) y en `MedalGrid` ([MedalViews.kt:382](code/ui/medals/MedalViews.kt#L382)).
- **Emojis en `ProScreen` y tarjeta de estado sin sesión en `StudyRoomScreen`**: reemplazados por iconos vectoriales de `24.dp` (`contentDescription = null`, `tint = primary`) en [14_pro.png](screens/14_pro.png) ([ProScreen.kt:120-131,164](code/ui/pro/ProScreen.kt#L120-L164)); `StudyRoomScreen.SignedOut` ahora usa tarjeta `surfaceContainerHigh`, botón `fillMaxWidth()` y aviso explícito de que unirse es gratis y crear requiere Pro ([16_estudiar_con_amigos.png](screens/16_estudiar_con_amigos.png), [StudyRoomScreen.kt:121-132](code/ui/room/StudyRoomScreen.kt#L121-L132)).
- **Botón `"Ajustar plan"` en reposo, `GoalRing` y botón `☰` tonal**: `IdlePanel` ahora muestra una píldora tonal con `ic_tune` y verbo permanente ([10_inicio_reposo.png](screens/10_inicio_reposo.png), [MainScreen.kt:1122-1137](code/ui/main/MainScreen.kt#L1122-L1137)); `GoalRing` usa `primary`/`outline`, escala con `fontScale` y añade etiqueta `"Hoy"`/`"Sem."` ([MainScreen.kt:1534-1571](code/ui/main/MainScreen.kt#L1534-L1571)); `☰` pasó a `FilledTonalIconButton(56.dp)` ([MainScreen.kt:927-936](code/ui/main/MainScreen.kt#L927-L936)).
- **Accesibilidad y botones del Sintetizador y barras de recompensas**: `RecipeRow` usa `FilledTonalButton` con `el_fuse_a11y`, `Synthesizer` añade `el_synth_keep_note` y las barras dicen `"Siguiente elemento básico"` / `"Siguiente elemento raro"` ([es_6_synth.png](screens/es_6_synth.png), [es_4_table.png](screens/es_4_table.png), [LabScreen.kt:417-418,1018,1109-1111](code/ui/lab/LabScreen.kt#L417-L1111)).
- **Desglose de `Cristalería` e ícono grupal en `LabMenu`**: `Cristalería` ya aparece bajo `Laboratorio` y `Estudiar con amigos` usa `ic_group` ([11_menu.png](screens/11_menu.png), [MainScreen.kt:962,968](code/ui/main/MainScreen.kt#L962-L968)).

### Sigue pendiente

- **Confirmaciones en acciones destructivas**: se añadieron en `Detener` y `Saltar` trabajo ([20_confirmar_detener.png](screens/20_confirmar_detener.png)), pero **sigue faltando** confirmación en `Salir de las ligas` ([LeaguePanel.kt:310](code/ui/league/LeaguePanel.kt#L310)) y al borrar una etiqueta ([TagPicker.kt:199](code/ui/main/TagPicker.kt#L199)), además de aplicar color `error` a los botones destructivos de `LabDock` y `StudyRoomScreen`.
- **Burbuja de elementos ganados (`ElementBubble`)**: ya incluye botón visible de cierre, `CustomAccessibilityAction`, tope `"99+"` en la insignia y no aparece en las capturas de reposo; **falta** acotar y corregir el texto `el_banner_new_elements` (hoy cuenta repetidos sin tope), añadir `mergeDescendants`, migrar su superficie de `surfaceVariant`, y verificar `BackupRepository` (*sin verificar*).
- **Contrastes críticos y colores hardcodeados**: se corrigieron `ActivePanel` título, `StudyRoomScreen`, `LeaguePanel`, `GoalRing`, flecha de `SessionIndicator`, `ElementTile.faint` y barras de Laboratorio; **falta** aplicar `.readableOn(...)` en `SessionIndicator`/`PlanDotView`, `PipScreen.kt:54`, `GuideScreen.kt:227,235`, barra de `MasteryProgress` (`LabScreen.kt:887`) y `MasteryTableDialog.kt:49`; elevar a ≥ 3:1 las pistas de barras de progreso; añadir borde punteado a elementos no descubiertos; y reemplazar `NeonGreen` en reposo (`restingVessel`).
- **Semántica TalkBack y objetivos táctiles ≥ 48×48 dp en formularios, etiquetas y leyenda**: se corrigieron `SwitchRow`, `TagChip`, `CurrentTag` (altura `48.dp`), `TagDialog` (tamaño `48.dp`), `StepperRow` (`contentDescription`) y `RecipeRow`; **falta** llevar a `48 dp` `Legend`, `TemplateRow` y avatares de `LeaguePanel` (`44.dp`), añadir `RadioButton`/`selected`/`onLongClickLabel` y pista de pulsación larga en `TemplateRow`, dar apariencia tocable a `CurrentTag`, poner nombres reales a los colores en `TagDialog`, y meter las descripciones dentro de `SwitchRow`.
- **Anuncios accesibles y lectura natural del reloj**: se añadieron `ClockText`, `liveRegion` en `ActivePanel`/`goalBanner`/`FusionFlash` y timeouts ajustables; **falta** usar `ClockText` en `AmbientScreen` y `PipScreen`, corregir el fraseo en reposo (`"Quedan..."`), añadir `liveRegion` en `FinishedPanel`/`"En pausa"`/`MedalBanner`/`ElementBubble`/errores y permitir cierre al tocar en `goalBanner`/`FusionFlash`.
- **Hoja `"Este plan"`**: se separó el subtítulo de `Metas`; **falta** exponer `Metas` también fuera de `Este plan`, añadir botón fijo `"Listo"`/`"Iniciar"`, explicar el recorte de `TRIM_LAST` en el resumen (`5 pomodoros · 2 h`) y mantener visible `+ Etiqueta`.
- **Claridad en sesión activa y descubribilidad en Configuración**: **falta** texto legible de reojo (`"Pomodoro 1 de 5 · Termina..."`) y separar `"Trabajo"` del reactivo en `ActivePanel`, aclarar la diferencia entre puntos y repisa, quitar `· Pro` del título `"Tus datos"` ([SettingsScreen.kt:568](code/ui/settings/SettingsScreen.kt#L568)) y mencionar diario y cuenta regresiva en el subtítulo de `Temporizador`.
- **Codificación exclusiva por color**: se añadieron flechas `▲`/`▼` en ligas, tamaño menor en `PENDING` y forma distinta en `FBlockMarker`; **falta** reemplazar los puntos de `FBlockMarker` por `57–71` y `89–103`, diferenciar `CURRENT` vs `SKIPPED` en `PlanDotView`, y añadir señales no cromáticas en maestría y medallas.
- **Recortes de scroll y alturas KPI**: se igualó la altura dentro de cada fila en `StatsScreen.Summary` y se corrigió la colisión de títulos en `MedalGrid`; **falta** dar sangrado de borde a borde a `TagChips`, `TemplateRow`, `PaletteChooser`/`SwatchChooser`, `PeriodicTableGrid(zoomed)` y `VesselShelf`, evitar el recorte superior/inferior en `LabMenu`, igualar alturas entre filas KPI en inglés y bajar `MedalGrid` a 3 columnas con letra grande.
- **Gráfica `BarChart`**: se eliminó la duplicación en 7 días, se pasó a 2 letras sin semántica redundante, se elevó `muted` a `0.6f` y se añadieron `customActions` + `liveRegion`; **falta** añadir líneas guía horizontales y referencia de escala Y.
- **Tabla Periódica en vertical**: se incorporaron las vistas `Ampliada` (`48.dp`) y `Lista` con buscador ([21_tabla_ampliada.png](screens/21_tabla_ampliada.png), [22_tabla_lista.png](screens/22_tabla_lista.png)); **falta** persistir la vista elegida, abrir en `Ampliada`/`Lista` por defecto en teléfono o con TalkBack/letra grande, y permitir escalado de texto en `ZOOM`.
- **Soporte transversal de `LocalReduceMotion`**: ya cubre confeti, lluvia, nieve, inclinación, shimmer, llama, repisa y flotado de burbuja; **falta** congelar los 5 `*WavyProgressIndicator`, `waving`/`drawPour`/`ripples` en `VesselView`, `rememberInfiniteTransition` en `MainScreen.kt:1274`, `MotionScheme.expressive()` en `Theme.kt:145` y observar `ANIMATOR_DURATION_SCALE` en caliente.
- **Accesibilidad de `YearHeatmapView`**: se añadió resumen mensual en `semantics`, nivel 0 en `surfaceContainerHighest` y leyenda `"Menos … Más"`; **falta** `clearAndSetSemantics`, navegación TalkBack por días/meses (`customActions`), `liveRegion` en el detalle, contraste ≥ 3:1 en nivel 0/1 y alturas escalables con `fontScale`.
- **Reflow y escalado de texto (130–200 %)**: se habilitó scroll y altura fija del vaso en `MainScreen`, `heightIn` en `LabDock`, escala en `GoalRing` y `maxLines = 2` en `MenuButton`; **falta** quitar `width(76.dp)` en `MenuButton`, alturas fijas en `YearHeatmapView` y `GuideScreen.kt:222`, `width(150.dp)` en `FactRow`, `width(36.dp)` sin elipsis en `LeaguePanel` y el bloqueo de `fontScale` en `ElementTile`.
- **Onboarding y sincronización de la Guía**: existe versión corta `intro` de 3 pasos, botón `"Anterior"`, descripción `"Paso X de Y"` y puntos alineados; **falta** sincronizar `ControlsPage` con `LabMenu` (omite `Cristalería`, `Liga`, `Plan`, `Ambiente` y dice `"Config"`), evitar el desbordamiento en [15b_guia_controles.png](screens/15b_guia_controles.png), actualizar las formas de `ControlButton` y usar `"Cerrar"`/`"Listo"` al reabrirla.
- **Migración de `surfaceVariant` a `surfaceContainer*`**: completada en `LabScreen`, `StatsScreen` y `StudyRoomScreen.SignedOut`; **falta** en `GlassShop.kt:213`, `ProScreen.kt:265`, `StudyRoomScreen.kt:276`, `LeaguePanel.kt:264`, `MainScreen.kt:1189,1613`, `MedalViews.kt:474`, `Podcasts.kt:88` y `ElementBubble.kt:174`.
- **Consistencia en Medallas y Retos**: se retiró el borde de píldora al resumen y se migraron los filtros a `ConnectedChoice`; **falta** sustituir el índigo `#6366F1`/`#818CF8` por `tertiary`, igualar orden de metales con `MasterySummary` y compactar/enriquecer el texto repetido en `Retos de la semana`.
- **Encabezados compartidos y transparencia en Pro**: **falta** unificar todas las pantallas secundarias en un `TopAppBar` M3 compartido, completar la lista de beneficios de `ProScreen` y unificar el tinte de iconos entre Menú y Configuración.
- **Reordenación de `ElementDetail`**: se subió `"En tus recipientes"` + `"Usar en todos mis recipientes"`, se alinearon `DiscoveryCard` y `PropertiesCard` en `150.dp` y `"Raro"` pasó a insignia tonal; **falta** subir también el botón secundario `"Fabricar en el sintetizador"` ([LabScreen.kt:828](code/ui/lab/LabScreen.kt#L828)).
- **Limpieza semántica en componentes clave**: resuelta en `MenuButton`, `MedalHeader`, `VesselShelf` y `AmbientScreen`; **falta** `mergeDescendants` y `stateDescription`/metal en celdas de `MedalGrid`.
- **Contexto en `MasterySummary` e integración de la repisa**: **falta** hacer tocable `MasterySummary` para mostrar umbrales y reemplazar el marrón fijo `#5D4037` de `VesselShelf.kt:82` por `outlineVariant`.
- **Unificación de terminología global**: **falta** alinear `"Ajustes"` / `"Configuración"` / `"Config"`, `"plan"` / `"experimento"`, `"Focus"` / `"work"` y `"tile y complicación"`.

### Nuevo

- **Estado invertido en TalkBack del botón principal `ToggleButton` Pausar/Continuar** ([MainScreen.kt:876-897](code/ui/main/MainScreen.kt#L876-L897)).
- **Contraste insuficiente de texto sobre líquido brillante en `ElementTile` (modo oscuro) y título metálico de `MasteryTableDialog` (modo claro)** ([es_5_element.png](screens/es_5_element.png), [GlassStyle.kt:71](code/ui/components/GlassStyle.kt#L71), [MasteryTableDialog.kt:49](code/ui/main/MasteryTableDialog.kt#L49)).
- **Condición de carrera al abrir la tabla desde `ElementBubble`** (`onDismissDiscoveries()` borra `unseen` antes de que `LabViewModel.init` lo lea para resaltar las casillas nuevas: [MainScreen.kt:687](code/ui/main/MainScreen.kt#L687), [LabViewModel.kt:99-100](code/ui/lab/LabViewModel.kt#L99-L100)).
- **Hojas inferiores (`ModalBottomSheet`) pegadas a la barra de estado perdiendo esquinas redondeadas y desbordamiento de `LabMenu` que corta `App` y `Liga`** ([11_menu.png](screens/11_menu.png), [18_menu_claro.png](screens/18_menu_claro.png), [es_3_plan.png](screens/es_3_plan.png)).
- **Exceso de densidad superior y doble selector horizontal (`PrimaryTabRow` + `ConnectedChoice`) en `Laboratorio`, más subaprovechamiento del ancho en tableta horizontal (`LAB_MAX_WIDTH = 840.dp`)** ([es_4_table.png](screens/es_4_table.png), [31_tableta_horizontal_laboratorio.png](screens/31_tableta_horizontal_laboratorio.png)).
- **Defectos de la nueva estructura de Ajustes por grupos y `Apariencia`**: botón `Atrás` a la derecha, título `Apariencia` duplicado, círculos vacíos tipo radio sin marcar en `Fondo de laboratorio` (`swatch = { null }`), 3 filas sueltas sin tarjetas/chevron en `13_ajustes.png`, e interruptores Pro inconsistentes (`Modo ambiente` y `Colores del sistema` deshabilitados sin redirigir a Pro) ([13_ajustes.png](screens/13_ajustes.png), [13b_apariencia.png](screens/13b_apariencia.png)).
- **Uso excesivo de `primary` en títulos de pantalla/sección, tres estilos dispares de chips y buscador de `ElementList` sin lupa ni botón de borrar** ([22_tabla_lista.png](screens/22_tabla_lista.png)).
- **Ausencia de `heading()`, `label` persistente en 8 `OutlinedTextField`, `selectableGroup()` en `ConnectedChoice`/`TagChips`, `liveRegion` en `StepperRow` y duplicación de lectura en `ElementTile`**.
- **Solapamiento de avisos/confeti al completar un pomodoro (`MedalBanner` sobre `goalBanner`, 4 ráfagas sobrescribiéndose) y `FinishedPanel` sin resumen de premios ni racha** ([MainScreen.kt:700-746,782-829,1202-1242](code/ui/main/MainScreen.kt#L700-L1242)).
- **Fricción en `Cristalería` y `Sintetizador`**: `GlassShop` no detalla qué elementos descontará al comprar ([GlassShop.kt:145-158](code/ui/lab/GlassShop.kt#L145-L158)) y `RecipesSheetContent` cierra la hoja tras cada fusión ([LabScreen.kt:369](code/ui/lab/LabScreen.kt#L369)).
- **Alcance temporal ambiguo al desplazar Estadísticas, estados vacíos pasivos (`Diario` invisible) y fallo silencioso en `LeagueViewModel.signIn`** ([StatsScreen.kt:168-200](code/ui/stats/StatsScreen.kt#L168-L200), [LeaguePanel.kt:149-151](code/ui/league/LeaguePanel.kt#L149-L151)).
- **Pastilla `%` tapando el ícono del koala en Medallas y convivencia de barra degradada manual con barras onduladas** ([es_9_medals.png](screens/es_9_medals.png), [MedalViews.kt:165-179,317-336](code/ui/medals/MedalViews.kt#L165-L336)).
- **Focos redundantes en `AboutSection`/`PodcastBanner`, falta de agrupación y lectura de `"4/6"` como fecha en `Challenges`, y modo ambiente automático sin detectar TalkBack** ([SettingsScreen.kt:721](code/ui/settings/SettingsScreen.kt#L721), [Podcasts.kt:91,112](code/ui/promo/Podcasts.kt#L91-L112), [StatsScreen.kt:617](code/ui/stats/StatsScreen.kt#L617), [MainScreen.kt:289-294](code/ui/main/MainScreen.kt#L289-L294)).
