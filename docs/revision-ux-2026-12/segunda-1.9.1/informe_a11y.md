# Auditoría de Accesibilidad — Lab Pomodoro 1.9.1

Alcance revisado: `brief.md`, capturas en `screens/` y código UI/recursos en `code/` (WCAG 2.2 AA y accesibilidad Android/Jetpack Compose). La capa de servicios en segundo plano (notificaciones de fin de sesión, patrones de vibración, foco de audio con TalkBack y háptica en Wear OS) no está en `code/`: **sin verificar**.

---

## 1. Contraste fallido en íconos de sesión y puntos de avance con colores crudos del líquido

- **Severidad**: 🔴 Bloqueador
- **Dónde**: `screens/17_modo_claro.png` (centro, debajo del reloj `24:02`, ícono de taza de descanso corto), `code/ui/components/SessionIndicator.kt:57`, `code/ui/components/SessionIndicator.kt:67`, `code/ui/components/SessionIndicator.kt:104-105`, `code/ui/main/MainScreen.kt:1246-1250`, `code/ui/guide/GuideScreen.kt:227`, `code/ui/guide/GuideScreen.kt:235`, `code/ui/guide/GuideScreen.kt:259-261`, `code/ui/pip/PipScreen.kt:54`
- **Problema**: `ActiveIndicator` pasa el color crudo `active.vessel.liquid` y `active.upNext.color` a `SessionIndicator` y `PlanDotView` sin pasarlos por `readableOn(...)` (a diferencia del título en `MainScreen.kt:1162`). En `17_modo_claro.png`, el ícono celeste de la taza del descanso corto (~`#7FC8F8`) sobre el fondo `#F6FBF4` ronda **1.6:1** (WCAG 1.4.11 exige ≥ 3:1). En modo claro, elementos claros de `code/ui/components/ElementLooks.kt:60` (`Mg #F7F7F7`), `:95` (`Ag #F0F0F0`) o `:127` (`Au #FFC94A`) caen a **1.0:1–1.5:1** en el ícono actual y en los puntos `DONE`/`CURRENT`; en modo oscuro (`#10140E`), elementos oscuros como `C #3A3A3A` (`ElementLooks.kt:54`) o `At #3E1A5E` (`ElementLooks.kt:133`) caen a **1.3:1–1.6:1**. El mismo fallo ocurre en texto de `GuideScreen.kt:227,235` (`WorkColor`/`ShortColor`) y en el reloj de `PipScreen.kt:54` (WCAG 1.4.3 exige ≥ 4.5:1 / 3:1). Afecta a personas con baja visión y a cualquiera que use modo claro o exteriores con luz solar.
- **Recomendación**: Aplicar `.readableOn(MaterialTheme.colorScheme.background, minRatio = 3f)` en `SessionIndicator` (`currentColor`, `next.color`, `dot.color`) y `.readableOn(MaterialTheme.colorScheme.background, minRatio = 4.5f)` en los textos de `GuideScreen.kt:227,235` y el reloj de `PipScreen.kt:54`.
- **Esfuerzo estimado**: bajo

---

## 2. Texto con contraste insuficiente sobre líquido brillante en `ElementTile` y título metálico en `MasteryTableDialog`

- **Severidad**: 🔴 Bloqueador
- **Dónde**: `screens/es_5_element.png` (casilla `Au` arriba a la izquierda, texto `"Oro"`), `screens/21_tabla_ampliada.png` y `screens/31_tableta_horizontal_laboratorio.png` (casillas `H`, `B`, `F`, `Cl`, `Si`, `Au`), `code/ui/components/ElementTile.kt:252-259`, `code/ui/components/GlassStyle.kt:69-72`, `code/ui/main/MasteryTableDialog.kt:49`
- **Problema**: En modo oscuro, `ElementTile` pinta el símbolo en `Color.White` y el nombre en blanco al `85 %` sin sombra (`shadow = null`, línea 255) sobre `liquidTop` (`Color.hsl(h, s, 0.58f, 0.85f)`). En tonos amarillos, lima o cian —como Oro (`H=44°, S=0.85, L=0.58` ≈ `#EFBF39`, luminancia ~0.56), halógenos (`H=46°`) y metaloides (`H=96°`)— el texto `"Oro"` y los símbolos sobre el líquido quedan en **~1.6:1–2.2:1** (WCAG 1.4.3 exige ≥ 4.5:1 para texto normal y ≥ 3:1 para texto grande en negrita). Además, `MasteryTableDialog.kt:49` usa `level.metalColor()` (`SilverColor #D8DEE4`, `GoldColor #FFC94A`) directamente como color del título del diálogo; en modo claro sobre superficie `#EAEFE8`, Plata da **~1.2:1** y Oro **~1.4:1**, volviendo ilegible el encabezado.
- **Recomendación**: En `ElementTile.kt`, oscurecer `liquidTop` en modo oscuro (p. ej. bajar luminosidad de `0.58f` a `0.38f–0.42f` en `GlassStyle.kt:71`) o añadir un velo oscuro sutil detrás de la franja del símbolo/nombre y sombra en el nombre para garantizar ≥ 4.5:1 en los 118 elementos. En `MasteryTableDialog.kt:49`, aplicar `.readableOn(MaterialTheme.colorScheme.surfaceContainerHigh)` al color del título.
- **Esfuerzo estimado**: bajo

---

## 3. Botón principal Pausar/Continuar anuncia estado invertido en TalkBack

- **Severidad**: 🔴 Bloqueador
- **Dónde**: `screens/es_1_timer.png` y `screens/17_modo_claro.png` (botón verde central del dock inferior), `code/ui/main/MainScreen.kt:876-897`
- **Problema**: El control principal del temporizador activo usa `ToggleButton(checked = !timer.isPaused)` mientras el `Icon` interno cambia su `contentDescription` entre `"Pausar"` y `"Continuar"`. En TalkBack, un `ToggleButton` anuncia su estado marcado: cuando el temporizador está corriendo (`checked = true`), se lee *"Pausar, botón de activación, activado"* (lo opuesto a la realidad: suena a que está pausado); al pausar (`checked = false`), se lee *"Continuar, desactivado"*. Esto desorienta a usuarios de lectores de pantalla en la acción más frecuente de la app (WCAG 4.1.2).
- **Recomendación**: Reemplazar el rol de conmutador por una acción explícita: usar un `Button` (manteniendo la forma animada según `timer.isPaused`) o sobrescribir la semántica del `ToggleButton` con `role = Role.Button` y `stateDescription = stringResource(if (timer.isPaused) R.string.main_paused else ...)` evitando combinar etiqueta verbal dinámica con estado `checked`.
- **Esfuerzo estimado**: bajo

---

## 4. "Reducir movimiento" / "Quitar animaciones" deja activas varias animaciones continuas y no detecta cambios del sistema en caliente

- **Severidad**: 🔴 Bloqueador
- **Dónde**: `screens/es_4_table.png`, `screens/es_5_element.png`, `screens/es_9_medals.png`, `screens/en_1_timer.png`, `code/ui/components/ReduceMotion.kt:18-21`, `code/ui/components/VesselView.kt:143,155,165-177,202,225`, `code/ui/main/MainScreen.kt:1274-1280,1547`, `code/ui/lab/LabScreen.kt:436,884`, `code/ui/stats/StatsScreen.kt:623`, `code/ui/medals/MedalViews.kt:444`, `code/ui/theme/Theme.kt:145`
- **Problema**: A pesar de la promesa en `13b_apariencia.png` (`set_reduce_motion_desc`), con `LocalReduceMotion.current == true` siguen corriendo animaciones continuas (WCAG 2.3.3): (1) los 5 `CircularWavyProgressIndicator` / `LinearWavyProgressIndicator` mantienen el desplazamiento continuo de la onda; (2) `VesselView.kt:202` pasa `waving = animate || interactive` en vez de `moving`, la línea 225 dibuja el chorro animado (`drawPour`) comprobando `animate` en vez de `moving` y la línea 165 mantiene activas las ondas táctiles (`ripples`); (3) `MainScreen.kt:1274-1280` mantiene `rememberInfiniteTransition` al mutar premios en el último 20 % del pomodoro; (4) `ReduceMotion.kt:20` usa `remember(resolver)` y solo consulta `ANIMATOR_DURATION_SCALE` una vez al iniciar la app, por lo que activar "Quitar animaciones" en Android sin reiniciar la app no surte efecto; (5) `Theme.kt:145` usa siempre `MotionScheme.expressive()` con resortes y rebotes. Afecta a personas con trastornos vestibulares, migrañas o sensibilidad al movimiento.
- **Recomendación**: En todos los `*WavyProgressIndicator`, pasar `waveSpeed = if (LocalReduceMotion.current) 0.dp else ...` y `amplitude = { if (LocalReduceMotion.current) 0f else ... }` (o renderizar la variante lineal/circular estática). En `VesselView.kt`, usar `moving` para `waving`, `drawPour` y condicionar `touchModifier` a `interactive && !LocalReduceMotion.current`. En `MainScreen.kt:1274`, omitir `rememberInfiniteTransition` si `LocalReduceMotion.current` es `true`. En `ReduceMotion.kt`, observar `ANIMATOR_DURATION_SCALE` con un `ContentObserver` (o `LifecycleResumeEffect`). En `Theme.kt:145`, cambiar a `MotionScheme.standard()` cuando `LocalReduceMotion.current` sea `true`.
- **Esfuerzo estimado**: medio

---

## 5. Pistas de barras de progreso y celdas del mapa anual por debajo de 3:1

- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_4_table.png` (barras `"Siguiente elemento básico/raro"`), `screens/es_5_element.png` (barra de maestría), `screens/es_8_year.png` (mapa `"Tu año"` y `"Por etiqueta"`), `screens/es_9_medals.png` (barras de retos y barra general de medallas), `code/ui/lab/LabScreen.kt:436-440,884-889`, `code/ui/stats/StatsScreen.kt:357-361,432-435,479-481,623`, `code/ui/medals/MedalViews.kt:327,444`
- **Problema**: A diferencia de `GoalRing` (`MainScreen.kt:1535`), ninguna otra barra de progreso especifica `trackColor`, heredando `secondaryContainer`: en modo oscuro (`#3C4B37` sobre `#10140E`) da **2.0:1** (sobre hoja `#191D18`, **1.8:1**); en modo claro (`#D6E8D0` sobre `#F6FBF4`) da **1.2:1**. En `MedalViews.kt:327`, la pista usa `Color.Gray.copy(alpha = 0.18f)` (**~1.3:1** oscuro / **~1.2:1** claro). En `LabScreen.kt:887`, el trazo de progreso en `SilverColor` / `GoldColor` sobre fondo claro da **1.3:1–1.5:1**. En `YearHeatmapView` (`StatsScreen.kt:479-481`), las celdas vacías (`surfaceContainerHighest`) contra el fondo dan **1.5:1** en oscuro y **1.2:1** en claro, y el nivel 1 (`accent` al 30 %) da **~2.1:1** contra el fondo y **~1.4:1** contra vacío. Incumple WCAG 1.4.11 (≥ 3:1 en componentes gráficos informativos).
- **Recomendación**: Pasar `trackColor = MaterialTheme.colorScheme.outline` (5.8:1 oscuro / 4.2:1 claro) a todos los `LinearWavyProgressIndicator` y `LinearProgressIndicator`, y usar `MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)` o un borde de `1.dp` en `MedalViews.kt:327` y en las celdas vacías de `YearHeatmapView`. En `LabScreen.kt:887`, pasar el color de la barra por `.readableOn(MaterialTheme.colorScheme.surfaceContainerLow, minRatio = 3f)`.
- **Esfuerzo estimado**: bajo

---

## 6. Objetivos táctiles inferiores a 48×48 dp en filtros de leyenda, tabla por defecto, mapa anual y selectores

- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_4_table.png` (tabla periódica y chips de leyenda al pie), `screens/es_3_plan.png` (chips de `Plantillas`), `screens/es_8_year.png` (cuadrícula `"Tu año"`), `code/ui/lab/LabScreen.kt:537,619-639`, `code/ui/stats/StatsScreen.kt:487-524`, `code/ui/main/MainScreen.kt:1459-1491`, `code/ui/league/LeaguePanel.kt:248`, `code/ui/sound/FocusSoundPanel.kt:88-98`, `code/ui/settings/SettingsScreen.kt:607-639`
- **Problema**: Varios controles interactivos quedan por debajo del mínimo recomendado de 48×48 dp (Android Accessibility / WCAG 2.5.8): (1) chips de `Legend` (`LabScreen.kt:619-639`) miden ~30 dp de alto con solo `6.dp` de separación y sin `minimumInteractiveComponentSize()`; (2) la tabla periódica abre por defecto en `TableView.GRID` con celdas de ~19.6×19.6 dp en un teléfono de 411 dp (`LabScreen.kt:537`); (3) cada día en `YearHeatmapView` mide 13×13 dp (paso 16 dp); (4) chips de `TemplateRow` (~44 dp) y avatares en `LeaguePanel.kt:248` (`44.dp`) omiten `minimumInteractiveComponentSize()`; (5) la fila `"Sin sonido"` en `FocusSoundPanel.kt:88-98` (sin descripción) mide ~36 dp de alto, y las filas clicables de `SettingsScreen.kt:607-639` solo tienen `padding(vertical = 6.dp)`. Afecta a personas con temblores, movilidad reducida o dedos grandes.
- **Recomendación**: Añadir `Modifier.minimumInteractiveComponentSize()` o `heightIn(min = 48.dp)` a los chips de `Legend` (aumentando `verticalArrangement` a `8.dp`), `TemplateRow`, avatares de `LeaguePanel`, filas de `FocusSoundPanel` y filas de `LanguageSection`. En `LabScreen.kt:284`, recordar la última vista elegida o iniciar en `LIST`/`ZOOM` si `fontScale > 1.15f` o si TalkBack está activo (`LocalAccessibilityManager`).
- **Esfuerzo estimado**: bajo

---

## 7. `ElementTile` duplica y fragmenta la lectura en TalkBack

- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_1_timer.png` (junto a `"Trabajo · Bismuto"`), `screens/es_6_synth.png` (filas de recetas en `"Fabricar tecnecio"`), `screens/22_tabla_lista.png`, `code/ui/components/ElementTile.kt:134-143,232-293`, `code/ui/main/MainScreen.kt:1167`, `code/ui/lab/LabScreen.kt:500,1102-1106`, `code/ui/league/LeaguePanel.kt:341`, `code/ui/room/StudyRoomScreen.kt:240`, `code/values-es/strings_elements.xml:35`
- **Problema**: `ElementTile` usa `.semantics { contentDescription = description }` en el `Box` sin limpiar sus descendientes (`clearAndSetSemantics`). Cuando no es clicable (como en `ActivePanel`, `RecipeRow`, `LeaguePanel` o `StudyRoomScreen`), TalkBack se detiene en el contenedor y luego vuelve a detenerse en cada `Text` hijo (`"19"`, `"K"`, `"×16"`): en `es_6_synth.png`, cada receta genera ~12–14 paradas antes del botón `"Fusionar"` (que ya anuncia la receta completa). Cuando es clicable (`PeriodicTableGrid`, `ElementList`, `Synthesizer`), Compose concatena la descripción con todos los hijos (p. ej. *"Hidrógeno, 17, 1, H, ×17, 1. Hidrógeno, No metal · tienes 17"*). Además, `el_tile_quantity` (`"%1$s, %2$d"`) no aclara qué es el número ni incluye familia, nivel de maestría ni estado "nuevo".
- **Recomendación**: Cambiar `ElementTile.kt:143` a `.clearAndSetSemantics { contentDescription = description }` enriqueciendo `description` con cantidad explícita (`"tienes %2$d"`), nivel de maestría (si ≥ Bronce) y `"nuevo"` si `highlighted == true`. En usos puramente decorativos junto a texto que ya nombra al elemento (`MainScreen.kt:1167`, `LabScreen.kt:500`, la fórmula visual de `RecipeRow` en `LabScreen.kt:1102-1106`, `LeaguePanel.kt:341`, `StudyRoomScreen.kt:240`), envolver con `Modifier.clearAndSetSemantics {}`.
- **Esfuerzo estimado**: bajo

---

## 8. Mapa de calor anual (`YearHeatmapView`): recorte con letra grande y exploración inaccesible en TalkBack

- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_8_year.png` y `screens/30_tableta_vertical_estadisticas.png` (sección `"Tu año"`), `code/ui/stats/StatsScreen.kt:503-582`
- **Problema**: (1) Las etiquetas `"L"`, `"M"`, `"V"` están dentro de `Box(Modifier.height(cell + gap))` = **16 dp fijos** (línea 507) y los meses se dibujan en una banda fija de **18 dp** (`top = 18.dp.toPx()`, línea 528) usando `labelSmall` (`lineHeight = 16.sp`). Al 130 % de tamaño de letra (`lineHeight ≈ 20.8 dp`), las letras de día se recortan y los meses se montan sobre la primera fila de cuadros (WCAG 1.4.4). (2) `Row(Modifier.semantics { contentDescription = summary })` (línea 503) no usa `clearAndSetSemantics`, por lo que TalkBack lee el resumen de 12 meses y después `"L"`, `"M"`, `"V"` por separado. (3) El pie dice `"Toca un día para ver su enfoque"`, pero no hay `customActions` para recorrer días con TalkBack (a diferencia de `BarChart.kt:71-80`) ni `liveRegion = LiveRegionMode.Polite` en el `Text` de detalle (línea 570).
- **Recomendación**: Escalar la altura de fila y de cabecera de meses con `LocalDensity.current.fontScale` (o medir `labelStyle` con `measurer.measure("M", labelStyle).size.height` para derivar `top` y `cell`). Reemplazar `.semantics` de la línea 503 por `.clearAndSetSemantics { contentDescription = summary; customActions = ... }` añadiendo acciones `"Día anterior"` / `"Día siguiente"` (o `"Mes anterior"` / `"Mes siguiente"`) y `semantics { liveRegion = LiveRegionMode.Polite }` en el `Text` de la línea 570.
- **Esfuerzo estimado**: medio

---

## 9. `StepperRow` no anuncia el valor actualizado al pulsar +/− en TalkBack

- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_3_plan.png` (controles `−` y `+` de horas, duraciones y metas), `code/ui/settings/SettingsScreen.kt:650-686`
- **Problema**: Al pulsar `+` o `−` en cualquier `StepperRow` (tanto en la hoja `"Este plan"` como en `Configuración › Temporizador` y `GoalDialog`), el `Text` central del valor (`"25 min"`, `"2 h"`, `"0"`) carece de `liveRegion`, por lo que TalkBack no lee el nuevo valor y obliga al usuario a navegar manualmente al texto central tras cada pulsación (WCAG 4.1.3). Además, `OutlinedIconButton` con `semantics { contentDescription = less }` y un hijo `Text("−")` fusiona ambos textos y lee *"Disminuir Pomodoro, menos, botón"*.
- **Recomendación**: Añadir `Modifier.semantics { liveRegion = LiveRegionMode.Polite }` al `Text` del valor (`SettingsScreen.kt:678`) y usar `clearAndSetSemantics { contentDescription = less }` (o `Text("−", Modifier.clearAndSetSemantics {})`) en los dos `OutlinedIconButton`.
- **Esfuerzo estimado**: bajo

---

## 10. Campos de texto sin `label` persistente y avisos críticos sin `liveRegion`

- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/22_tabla_lista.png` (buscador), `code/ui/lab/LabScreen.kt:479-494`, `code/ui/main/TagPicker.kt:166-172`, `code/ui/main/MainScreen.kt:613-621,676-715,1171-1173,1202-1209,1500-1505,1617-1623`, `code/ui/settings/SettingsScreen.kt:251-253,783-796,877-883`, `code/ui/settings/CloudBackupSection.kt:149-163`, `code/ui/league/LeaguePanel.kt:205,235-241`, `code/ui/stats/StatsScreen.kt:457-462`
- **Problema**: Ocho `OutlinedTextField` usan solo `placeholder` —y dos (`ReviewCodeDialog` en `SettingsScreen.kt:783` y `JoinForm` en `LeaguePanel.kt:235`) ni siquiera tienen `placeholder` ni `label`—. Al escribir o al abrir un campo precargado (editar etiqueta, renombrar lugar, apodo `"Koala 123"`), desaparece la pista visual y TalkBack pierde la etiqueta del campo (WCAG 3.3.2 / 4.1.2). Asimismo, mensajes dinámicos relevantes carecen de `liveRegion = LiveRegionMode.Polite` (WCAG 4.1.3): `"¡Experimento completado!"` (`FinishedPanel`, `MainScreen.kt:1204`), `"En pausa"` (`MainScreen.kt:1172`), `ElementBubble` (`MainScreen.kt:676`), `MedalBanner` (`MainScreen.kt:700`), errores de cuenta/respaldo/liga/código y el estado vacío `"Sin resultados"` del buscador (`LabScreen.kt:488`). Para usuarios sordos con "Reducir movimiento" activo (sin confeti) y teléfono sobre la mesa, el fin de sesión tampoco tiene un aviso visual destacado persistente (notificaciones/vibración en `service/`: **sin verificar**).
- **Recomendación**: Añadir `label = { Text(...) }` a los 8 `OutlinedTextField` (igual que `StudyRoomScreen.kt:148,165`). Añadir `Modifier.semantics { liveRegion = LiveRegionMode.Polite }` a `FinishedPanel` título, `"En pausa"`, `ElementBubble` (al estabilizarse), `MedalBanner`, mensajes de error/éxito en `MainScreen`/`SettingsScreen`/`CloudBackupSection`/`LeaguePanel` y estado vacío de `ElementList`.
- **Esfuerzo estimado**: medio

---

## 11. Textos que ignoran la escala de fuente del sistema y anchos/altos fijos al 130–200 %

- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/19_letra_grande_130.png` (casilla `Sr` junto a `"Trabajo · Estroncio"`), `screens/es_5_element.png` (tabla `Propiedades`), `screens/12_menu_abajo.png` (fila inferior `"App"`), `screens/es_9_medals.png` (porcentajes `67%`, `20%`), `code/ui/components/ElementTile.kt:230`, `code/ui/lab/LabScreen.kt:460,991-1000`, `code/ui/main/MainScreen.kt:996`, `code/ui/medals/MedalViews.kt:169`, `code/ui/guide/GuideScreen.kt:222`, `code/ui/league/LeaguePanel.kt:338,354`
- **Problema**: `ElementTile.kt:230` calcula el tamaño de fuente con `with(density) { (size * f).toSp() }`, que divide entre `fontScale` y anula el tamaño de letra del sistema: en `19_letra_grande_130.png` `"Sr"` permanece minúsculo y en `21_tabla_ampliada.png` (`48.dp`) el número atómico (~9 dp) y la insignia `×N` (~8.2 dp) nunca crecen (WCAG 1.4.4). En `MedalViews.kt:169`, el porcentaje está acotado a `8..11 sp`. En `LabScreen.kt:997`, `FactRow` fija `width(150.dp)` en la columna izquierda; con letra al 150–200 % parte palabras como `"Electronegatividad"` y comprime los valores. En `MainScreen.kt:996`, los 4 botones inferiores del menú fijan `width(76.dp)` con `maxLines = 2` sin elipsis; en `GuideScreen.kt:222`, `Row(Modifier.height(220.dp))` encierra texto escalable; en `LeaguePanel.kt:338,354`, el puesto fija `width(36.dp)` y el nombre usa `maxLines = 1` sin `overflow = TextOverflow.Ellipsis`.
- **Recomendación**: Escalar el `size` de `ElementTile` en `TableView.ZOOM` y en `ElementDetail` con `fontScale.coerceIn(1f, 1.5f)` (en `LIST` el texto ya escala en el `ListItem`). En `FactRow`, apilar etiqueta y valor en `Column` cuando `LocalDensity.current.fontScale > 1.3f` (o usar `weight(0.45f)`/`weight(0.55f)`). En `MenuButton` (`MainScreen.kt:996`), usar `Modifier.weight(1f)` en la `Row` en lugar de `width(76.dp)`. En `MedalViews.kt:169`, elevar el mínimo a `11.sp` y permitir escalado. En `LeaguePanel.kt:338,354`, cambiar `width(36.dp)` por `widthIn(min = 36.dp)` y agregar `overflow = TextOverflow.Ellipsis`.
- **Esfuerzo estimado**: medio

---

## 12. Información dependiente solo del color en tabla, maestría, medallas, etiquetas y selector de fondo

- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_4_table.png` (tabla periódica, fila `Maestría`, chips de leyenda), `screens/es_9_medals.png` (medallas ganadas y fila `1 Oro · 3 Plata · 5 Bronce`), `screens/13b_apariencia.png` (`Fondo de laboratorio`), `code/ui/lab/LabScreen.kt:554-568,615-640,851-862`, `code/ui/medals/MedalViews.kt:306-315,376-396`, `code/ui/main/TagPicker.kt:179`, `code/ui/components/SessionIndicator.kt:105-106`, `code/ui/settings/SettingsScreen.kt:504,855-861`, `code/values-es/strings_main.xml:362`
- **Problema**: Varios estados y categorías se comunican únicamente por matiz (WCAG 1.4.1): (1) en `es_4_table.png`, las 11 familias (varias con matices próximos para daltonismo rojo-verde/azul-violeta) y los 3 niveles de maestría (`0 Bronce`, `30 Plata`, `0 Oro`) usan formas idénticas diferenciadas solo por color; (2) en `es_9_medals.png`, las medallas de bronce/plata/oro solo cambian de color y en `MedalGrid` ni visualmente ni en TalkBack se distingue el metal ni si una medalla al 0 % está ganada o bloqueada; (3) en `TagDialog` (`TagPicker.kt:179`), los colores se describen como `"Color 1"`..`"Color N"` sin nombre de color; (4) en `SessionIndicator.kt:105-106`, `CURRENT` (aro de 2 dp en color) y `SKIPPED` (aro de 1 dp gris) casi no se diferencian sin color; (5) en `13b_apariencia.png`, `Fondo de laboratorio` pasa `swatch = { null }`, dibujando un círculo vacío (`○`) idéntico a un botón de opción sin marcar incluso en la opción activa (`Ninguno`).
- **Recomendación**: En `MedalGrid`, añadir al `semantics` de cada celda el estado (`"Ganada, medalla de oro"` / `"En curso, 67 %"` / `"Sin ganar, 0 %"`) y diferenciar visualmente los niveles (p. ej. 1/2/3 estrellas o puntos en el aro). En `ElementTile`, añadir una marca sutil de nivel de maestría (1/2/3 puntos o borde doble en oro) e incluir familia y maestría en `contentDescription`. En `TagPicker.kt:179`, sustituir `"Color %1$d"` por un `string-array` con nombres reales (`"Azul"`, `"Naranja"`, `"Rojo"`, etc.). En `PlanDotView`, dibujar `SKIPPED` con trazo discontinuo o una línea diagonal. En `SettingsScreen.kt:854`, omitir `leadingIcon` en `SwatchChooser` cuando `swatch(option) == null`.
- **Esfuerzo estimado**: medio

---

## 13. Ausencia total de encabezados semánticos (`heading()`) y semántica incompleta en plantillas, interruptores y grupos

- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/11_menu.png`, `screens/es_3_plan.png`, `screens/13b_apariencia.png`, `screens/es_7_stats.png`, `code/ui/main/MainScreen.kt:571,1012,1457-1491`, `code/ui/lab/LabScreen.kt:243,394-410,1040`, `code/ui/lab/GlassShop.kt:163`, `code/ui/stats/StatsScreen.kt:141,257-264,267`, `code/ui/settings/SettingsScreen.kt:302,377-478,643,689-701`, `code/ui/components/ConnectedChoice.kt:31`, `code/ui/main/TagPicker.kt:71`
- **Problema**: Ningún archivo en `code/` usa `semantics { heading() }`: en pantallas largas (`LabMenu`, `StatsScreen`, `SettingsScreen`, `LabScreen`), TalkBack no permite saltar entre secciones mediante el control de lectura "Encabezados" (WCAG 1.3.1 / 2.4.10). Adicionalmente: (1) `TemplateRow` (`MainScreen.kt:1457-1476`) omite `role = Role.RadioButton`, `selected` y `onLongClickLabel` (a diferencia de `TagChip` justo debajo); (2) en `SettingsScreen.kt:377-478`, las descripciones de los `SwitchRow` están fuera del `Row` con `toggleable`, obligando a dos barridos y separando el interruptor de su explicación; (3) `ConnectedChoice.kt:31` y `TagChips` (`TagPicker.kt:71`) omiten `Modifier.selectableGroup()`, por lo que TalkBack no informa *"1 de 3"* en los grupos de opciones; (4) `StatCard` (`LabScreen.kt:394`) y `Tile` (`StatsScreen.kt:257`) no usan `semantics(mergeDescendants = true)`, fragmentando valor y etiqueta (y leyendo `"90/118"` como `"90 barra 118"`).
- **Recomendación**: Añadir `.semantics { heading() }` a los títulos de pantalla y a `MenuSection`, `Section`, `SectionTitle`, `SectionHeader` y `CraftableGroup`. Añadir parámetro opcional `description: String? = null` dentro de `SwitchRow` para leer etiqueta, descripción y estado en un solo foco. En `TemplateRow`, añadir `role = Role.RadioButton`, `semantics { this.selected = selected }` y `onLongClickLabel`. Añadir `Modifier.selectableGroup()` a `ConnectedChoice` y `TagChips`. Envolver `StatCard` y `Tile` con `semantics(mergeDescendants = true)` y formatear `"90/118"` con `contentDescription` (`"90 de 118 elementos"`).
- **Esfuerzo estimado**: medio

---

## 14. Lectura inconsistente del reloj en reposo, modo ambiente y ventana flotante (PiP)

- **Severidad**: 🟢 Menor
- **Dónde**: `screens/10_inicio_reposo.png`, `code/ui/main/MainScreen.kt:1060-1074,1111`, `code/ui/main/AmbientScreen.kt:69,94-99`, `code/ui/pip/PipScreen.kt:48-59`, `code/values-es/strings_main.xml:373`
- **Problema**: En reposo (`10_inicio_reposo.png`), `IdlePanel` reutiliza `ClockText`, haciendo que TalkBack anuncie *"Quedan 25 minutos y 0 segundos"* aunque ningún plan ha empezado (y en activo, cuando minutos o segundos son 0, lee *"0 segundos"* / *"0 minutos"*). En sentido inverso, `AmbientScreen.kt:94-99` y `PipScreen.kt:48-59` no usan `ClockText`, por lo que TalkBack lee el reloj literalmente como *"24 dos puntos 41"*. Además, `AmbientScreen.kt:69` aplica `clickable` al `Box` raíz, fusionando toda la pantalla en un solo nodo, y el temporizador de inactividad (`MainScreen.kt:289-294`) no considera la exploración táctil de TalkBack antes de bajar el brillo al `5 %`.
- **Recomendación**: Añadir un parámetro booleano `idle: Boolean = false` a `ClockText` (en reposo: *"Duración del primer pomodoro: %1$s"*; en activo: omitir minutos o segundos cuando sean 0) y reutilizar `ClockText` en `AmbientScreen` y `PipScreen`. En `MainScreen.kt:289`, no activar automáticamente el modo ambiente si `accessibility?.calculateRecommendedTimeoutMillis(...)` indica servicio asistivo activo o al menos mostrar un botón explícito de salir en TalkBack.
- **Esfuerzo estimado**: bajo

---

## 15. Foco redundante en créditos/banner de podcast y falta de agrupación en barras de recompensas y retos

- **Severidad**: 🟢 Menor
- **Dónde**: `screens/es_4_table.png` (barras `"Siguiente elemento"`), `screens/es_9_medals.png` (`"Retos de la semana"`), `code/ui/settings/SettingsScreen.kt:717-722`, `code/ui/promo/Podcasts.kt:87-115`, `code/ui/lab/LabScreen.kt:423-442`, `code/ui/stats/StatsScreen.kt:607-630`
- **Problema**: (1) En `SettingsScreen.kt:721`, el texto de versión/créditos tiene `combinedClickable(onClick = {}, onLongClick = ...)` para el código de revisión de Play; TalkBack lo anuncia como control clicable que no hace nada al tocarlo. (2) En `PodcastBanner` (`Podcasts.kt:91,112`), un `TextButton` clicable se anida dentro de un `Surface.clickable` con la misma URL, duplicando el foco en TalkBack. (3) En `RewardBar` (`LabScreen.kt:425`) y `Challenges` (`StatsScreen.kt:609`), cada bloque carece de `semantics(mergeDescendants = true)`, dividiendo título, contador y barra en 3–4 paradas; además, en `Challenges` (`StatsScreen.kt:617`), `"4/6"` y `"✓"` no tienen `contentDescription`, por lo que en TalkBack en español `"4/6"` suele leerse como fecha (*"4 de junio"*).
- **Recomendación**: En `AboutSection`, mover el `onLongClick` a `pointerInput { detectTapGestures(onLongPress = ...) }` para no anunciarlo como botón. En `PodcastBanner`, dejar un único `clickable` (quitar el del `Surface` o usar un `Text` visual en vez de `TextButton`). En `RewardBar` y `Challenges`, agrupar cada tarjeta con `semantics(mergeDescendants = true)` y asignar `contentDescription` explícito a `"4/6"` (`"4 de 6"`) y `"✓"` (`"Completado"`).
- **Esfuerzo estimado**: bajo

---

## Lo que conviene conservar

- **Vistas alternativas para la tabla periódica (`TableView.ZOOM` y `TableView.LIST`)**: `code/ui/lab/LabScreen.kt:284-322` (`screens/21_tabla_ampliada.png`, `screens/22_tabla_lista.png`) ofrece casillas de 48×48 dp con desplazamiento horizontal y una lista con buscador por nombre, símbolo o número, lo que hace accesible consultar los 118 elementos con una mano, letra grande o TalkBack.
- **Acciones personalizadas en gráficas y descarte alternativo en `ElementBubble`**: `code/ui/stats/BarChart.kt:66-90` expone `customActions` (*"Barra anterior"* / *"Barra siguiente"*) con `liveRegion` en el valor destacado, y `code/ui/main/ElementBubble.kt:144-195` provee tanto `CustomAccessibilityAction` como un botón `IconButton` visible de cierre para no depender exclusivamente del gesto de arrastre (WCAG 2.5.1).
- **Adaptación de diseño para letra grande, tabletas y tiempos de lectura asistiva**: `code/ui/main/MainScreen.kt:561,656` activa el desplazamiento vertical y una altura fija de recipiente cuando `fontScale > 1.15f` (`screens/19_letra_grande_130.png`), `code/ui/components/ReadableWidth.kt` centra el contenido en tabletas (`screens/30_tableta_vertical_estadisticas.png`) y `MainScreen.kt:218` / `LabScreen.kt:182` respetan `LocalAccessibilityManager.current.calculateRecommendedTimeoutMillis(...)` en avisos temporales.
