# Auditoría de accesibilidad — Lab Pomodoro

## Hallazgos

### 1. Celdas de la tabla periódica por debajo del tamaño táctil mínimo
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `screens/es_4_table.png` (rejilla central), `screens/en_4_table.png` (rejilla central), `code/ui/lab/LabScreen.kt:435-466`
- **Problema**: La tabla fuerza 18 columnas en el ancho de pantalla con `padding(horizontal = 12.dp)` y `gap = 2.dp`. En un teléfono de 1080 px (~411 dp de ancho), cada celda clicable mide aproximadamente **19.6×19.6 dp**, muy por debajo del mínimo de 48×48 dp de Android e incluso por debajo del mínimo estricto de 24×24 dp de WCAG 2.5.8. Afecta a personas con motricidad fina reducida, temblor, baja visión o uso con una mano, generando toques erróneos constantes sobre 118 elementos adyacentes.
- **Recomendación**: Permitir desplazamiento bidireccional con zoom en `PeriodicTableGrid` fijando un mínimo de `48.dp` por celda en vista ampliada, o añadir un selector de vista alternativo ("Lista / Buscar") en `LabScreen` donde cada elemento sea un `ListItem` de al menos `48.dp` de alto.
- **Esfuerzo estimado**: medio

---

### 2. Mapa de calor anual inaccesible para TalkBack y con objetivos táctiles de 13×13 dp
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `screens/es_8_year.png` (sección "Tu año"), `code/ui/stats/StatsScreen.kt:463-548`
- **Problema**: `YearHeatmapView` dibuja los 365 días en un `Canvas` con `pointerInput { detectTapGestures }` (`StatsScreen.kt:488-500`) sin `semantics` ni `contentDescription`. Para usuarios de TalkBack, la gráfica es invisible e inoperable y no pueden activar ningún día pese a que el texto inferior indica *"Toca un día para ver su enfoque"*. Además, cada día ocupa solo **13×13 dp** (`cell = 13.dp`, `gap = 3.dp`), impidiendo la selección precisa a usuarios con dificultad motriz.
- **Recomendación**: Añadir `Modifier.semantics` al contenedor de `YearHeatmapView` con un resumen hablado (días activos y resumen por mes) y ofrecer una navegación accesible alternativa (por ejemplo, botones "Mes anterior / Mes siguiente" de `48.dp` o una lista desplegable por mes) que permita consultar los días sin depender de toques de `13.dp` sobre `Canvas`.
- **Esfuerzo estimado**: medio

---

### 3. Burbuja de elementos ganados solo descartable por arrastre y con semántica fragmentada
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `screens/10_inicio_reposo.png` y `screens/19_letra_grande_130.png` (esquina superior derecha, "¡512 elementos nuevos!"), `code/ui/main/ElementBubble.kt:106-172`
- **Problema**: `ElementBubble` únicamente llama a `onDismiss()` al arrastrarla más de `bubblePx * 1.2f` con `detectDragGestures` (`ElementBubble.kt:118-131`). No existe botón de cierre ni acción personalizada de accesibilidad, lo que incumple WCAG 2.5.7 (Dragging Movements): usuarios de TalkBack, Switch Access o movilidad reducida no pueden descartar la burbuja sin abrir la tabla periódica. Además, el `Box` clicable, el `ElementTile` interior, el contador `+511` y la etiqueta inferior son nodos separados sin `mergeDescendants`, fragmentando la lectura.
- **Recomendación**: Añadir un botón de cierre de `48×48 dp` (o un `IconButton` con `contentDescription = "Descartar aviso"`) y aplicar `semantics(mergeDescendants = true)` al conjunto con una única `contentDescription` (p. ej. *"512 elementos nuevos. Toca para ver en la tabla periódica"*) y `customActions = listOf(CustomAccessibilityAction("Descartar") { onDismiss(); true })`.
- **Esfuerzo estimado**: bajo

---

### 4. Animaciones continuas con `withFrameNanos` y sensores de inclinación ignoran "Quitar animaciones"
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `screens/es_1_timer.png` (copos de nieve, líquido y llama), `code/ui/components/VesselView.kt:151-161,311`, `code/ui/components/Confetti.kt:93-116`, `code/ui/components/RainBackground.kt:32-34`, `code/ui/components/LiquidTilt.kt:43-80`, `code/ui/lab/LabScreen.kt:602-617`, `code/ui/medals/MedalViews.kt:410-423`, `code/ui/components/SeasonalBackdrop.kt:27-51`
- **Problema**: Los bucles manuales por cuadro (`withFrameNanos`) de `VesselView` (olas, burbujas, vapor, hervor, parpadeo `sin(t * 9f)`), `ConfettiBurst` (70–140 piezas), `RainBackground` (90 gotas con paralaje) y `rememberLiquidTilt` (inclinación del líquido y rotación 3D de tarjetas de elemento y medalla por acelerómetro) ignoran por completo la preferencia del sistema `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` ("Quitar animaciones"). Tampoco existe un ajuste en la app para reducir movimiento. Afecta a personas con sensibilidad vestibular, migraña o déficit de atención (WCAG 2.3.3).
- **Recomendación**: Proveer un `LocalReduceMotion` calculado a partir de `Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f` (más un interruptor opcional "Reducir movimiento" en Apariencia). Cuando esté activo: congelar `VesselView` (solo dibujar el nivel de líquido estático), desactivar `rememberLiquidTilt` (`enabled = false`), omitir `ConfettiBurst`, `RainBackground`, `SeasonalBackdrop`, el parpadeo de `BunsenBurner` y el destello `rememberGlassShimmer` (`code/ui/components/GlassStyle.kt:109`).
- **Esfuerzo estimado**: medio

---

### 5. Contraste insuficiente en textos e indicadores con colores dinámicos (elementos, estados de sala, ligas y maestría)
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_5_element.png` ("Raro" y barra de maestría), `code/ui/main/MainScreen.kt:1074,1444`, `code/ui/pip/PipScreen.kt:54`, `code/ui/components/ElementLooks.kt:54,83,97,101,133`, `code/ui/room/StudyRoomScreen.kt:238-253`, `code/ui/lab/LabScreen.kt:756-773,1024-1036`, `code/ui/league/LeaguePanel.kt:184-185,321`
- **Problema**: Varios textos y barras toman colores decorativos directamente sin garantizar 4.5:1 (WCAG 1.4.3) ni 3:1 para gráficos (WCAG 1.4.11), afectando a personas con baja visión:
  - En modo oscuro (`#10140E`): `ActivePanel` y `PipScreen` usan `active.vessel.liquid` sin ajuste: Carbono `#3A3A3A` (~1.6:1), Ástato `#3E1A5E` (~1.3:1), Yodo `#6A1B9A` (~2.0:1) e Indio `#4B3FD6` (~2.6:1). En `LeaguePanel`, `Promote #2E7D32` (~3.2:1) y `Demote #C62828` (~2.9:1). En `StudyRoomScreen`, `OFFLINE #6E7681` (~3.5:1). En `LabScreen.kt:627`, `ACTINIDE` (`hsl(246, 0.72, 0.62)`) queda en ~3.2:1.
  - En modo claro (`#F6FBF4`): `StudyRoomScreen` usa los mismos colores brillantes (`FOCUS #39FF14` ~1.2:1, `BREAK #FFC107` ~1.5:1, `PAUSED #7FC8FF` ~1.6:1, `WAITING #9AA3AE` ~2.4:1); `GoalRing` completado usa `#39FF14` (~1.3:1); `MasteryProgress` usa `SilverColor #D8DEE4` (~1.3:1) y `GoldColor #FFC94A` (~1.5:1) para texto y barra; y `ActivePanel` con `lerp(liquid, Black, 0.4f)` deja Magnesio `#F7F7F7` en `#949494` (~2.9:1).
- **Recomendación**: Añadir una función utilitaria que ajuste la luminosidad de colores dinámicos hasta alcanzar ≥4.5:1 en texto y ≥3:1 en componentes gráficos respecto al fondo activo (o renderizar el texto en `onSurface` y reservar el color del elemento para el icono/muestra). Definir paletas distintas para modo claro y oscuro en `StudyRoomScreen.statusLabel()`, `LeaguePanel` (`Promote`/`Demote`), `GoalRing` y `Mastery.metalColor()`.
- **Esfuerzo estimado**: medio

---

### 6. Gráficas de barras (`BarChart`) no operables por barra con TalkBack y etiquetas de eje desconectadas
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_7_stats.png` (secciones "Por día" y "Qué días te concentras más"), `code/ui/stats/BarChart.kt:50-123`
- **Problema**: `BarChart` detecta toques mediante `pointerInput { detectTapGestures }` (`BarChart.kt:74-79`), por lo que usuarios de TalkBack no pueden seleccionar barras individuales. El `Column` padre define `semantics { contentDescription = ... }` sin `mergeDescendants = true`, generando una lectura redundante y ruidosa: primero lee hasta 24 o 30 barras concatenadas en una sola frase, luego lee el texto destacado y después recorre letra por letra las iniciales del eje (`L`, `M`, `M`, `J`, `V`, `S`, `D`) sin relación con los datos. Además, las barras no destacadas usan `primary.copy(alpha = 0.38f)` (`BarChart.kt:51`), quedando por debajo de 3:1 sobre `#10140E` (~2.4:1) y `#F6FBF4` (~2.1:1).
- **Recomendación**: Añadir `customActions` ("Barra anterior" / "Barra siguiente") o exponer botones/nodos accesibles por barra en gráficos cortos, ocultar las iniciales del eje con `Modifier.clearAndSetSemantics {}` y aplicar `mergeDescendants = true` al encabezado y gráfica. Subir la opacidad de `muted` a `0.65f` (o usar `secondaryContainer` con borde de `outline` ≥3:1).
- **Esfuerzo estimado**: medio

---

### 7. Controles de formulario y acciones repetidas sin etiquetas o estados semánticos para TalkBack
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_3_plan.png` (filas de ajuste y plantillas), `screens/es_6_synth.png` (hoja "Fabricar tecnecio"), `screens/10_inicio_reposo.png` (etiquetas), `code/ui/settings/SettingsScreen.kt:635-679`, `code/ui/main/MainScreen.kt:1367-1385`, `code/ui/main/TagPicker.kt:108-132,161-170`, `code/ui/lab/LabScreen.kt:973-988`
- **Problema**:
  - `StepperRow` (`SettingsScreen.kt:651-664`): los botones `−` y `+` no indican qué campo modifican; TalkBack repite *"menos, botón"* / *"más, botón"* en las 7 filas seguidas de `PlanEditorSheet` y `SettingsScreen`.
  - `SwitchRow` (`SettingsScreen.kt:669-679`): `Text` y `Switch` son nodos separados; el interruptor no anuncia su etiqueta ni toda la fila es activable.
  - `TagChip` (`TagPicker.kt:108-132`) y `TemplateRow` (`MainScreen.kt:1369-1385`): usan `combinedClickable` sin estado `selected`, sin `Role.RadioButton` y sin `onLongClickLabel` (la edición de etiquetas y el borrado de plantillas por pulsación larga son indescubribles para TalkBack).
  - `TagDialog` (`TagPicker.kt:161-170`): los 8 selectores de color son `Box` clicables sin `contentDescription` ni estado `selected`.
  - `RecipeRow` (`LabScreen.kt:986`): los 6 botones de `RecipesSheetContent` anuncian todos el mismo texto *"Fusionar"* sin identificar qué pareja de elementos consumen.
- **Recomendación**: Añadir `contentDescription` con el nombre del campo en los botones de `StepperRow` (p. ej. *"Reducir Pomodoro"* / *"Aumentar Pomodoro"*); convertir `SwitchRow` en una fila con `Modifier.toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)` y `Switch(onCheckedChange = null)`; añadir `semantics { selected = ...; role = Role.RadioButton }` y `onLongClickLabel` en `TagChip` y `TemplateRow`; dar nombre de color (p. ej. *"Azul"*, *"Naranja"*) y `selected` a los botones de `TagDialog`; y asignar `contentDescription` contextual al botón `Fusionar` (p. ej. *"Fusionar carbono y rubidio para fabricar tecnecio"*).
- **Esfuerzo estimado**: bajo

---

### 8. Escalado de texto del sistema bloqueado en `ElementTile` y solapamientos al 130 % o más
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/19_letra_grande_130.png` (burbuja `+511`, anillo `4/6`, columna principal), `screens/es_5_element.png` (tarjeta de propiedades), `code/ui/components/ElementTile.kt:228-229`, `code/ui/main/ElementBubble.kt:94,133-152`, `code/ui/main/MainScreen.kt:626-635,866,941,950,1449`, `code/ui/stats/StatsScreen.kt:482,491`, `code/ui/lab/LabScreen.kt:837`
- **Problema**: Incumple WCAG 1.4.4 (Resize Text) y 1.4.10 (Reflow):
  - En `19_letra_grande_130.png`, el badge `+511` (`11.sp`) dentro de la burbuja fija de `76.dp` invade la casilla `Ca` y tapa parte de las letras; el anillo `GoalRing` fijo de `52.dp` aprieta `4/6` contra la onda (y se desbordaría con dos dígitos o fuente al 150–200 %).
  - `MainContent` en vertical (`MainScreen.kt:626-635`) carece de `verticalScroll`: al crecer el texto en `19_letra_grande_130.png`, el saludo pasa a 2 líneas y comprime el recipiente; con letra al 150–200 % o con cuenta regresiva + repisa + consejo de descanso, el contenido queda recortado.
  - `ElementTile.kt:229` calcula los tamaños de texto con `with(density) { (size * f).toSp() }`, anulando el escalado de fuente del sistema en todas las casillas y tarjetas del sintetizador (donde el nombre mide ~8 dp fijos).
  - `YearHeatmapView` (`height(16.dp)` fijo para días y `18.dp` para meses), `MenuButton` (`width(76.dp)`, `maxLines = 1` sin `overflow`) y el botón del dock (`height(56.dp)` fija) recortan texto al aumentar la fuente.
- **Recomendación**: Sustituir `height(DOCK_HEIGHT)` por `heightIn(min = DOCK_HEIGHT)` en `MainScreen.kt:866`; escalar el diámetro de `GoalRing` con `LocalDensity.current.fontScale` (o usar `defaultMinSize(52.dp)`); mover el badge `+N` de `ElementBubble` fuera del `ElementTile` o a la pastilla de texto inferior; habilitar `verticalScroll` en `MainContent` vertical con `heightIn(min = 140.dp)` en `Vessel`; quitar el `width(76.dp)` fijo de `MenuButton` usando `Modifier.weight(1f)` y `maxLines = 2`; y reemplazar la altura fija de `16.dp` en las etiquetas de `YearHeatmapView`.
- **Esfuerzo estimado**: medio

---

### 9. Contraste bajo en texto secundario atenuado, elementos sin descubrir, pistas de progreso y nieve sobre texto
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/17_modo_claro.png` ("Toca para ajustar este plan" y pista del anillo `4/6`), `screens/es_4_table.png` (celdas sin descubrir como `Tc`, `Rf`–`Og`), `screens/es_1_timer.png` y `screens/19_letra_grande_130.png` (copos detrás del texto), `code/ui/main/MainScreen.kt:1049,1445`, `code/ui/components/ElementTile.kt:220-222`, `code/ui/components/SessionIndicator.kt:56-66`, `code/ui/components/SeasonalBackdrop.kt:47`
- **Problema**:
  - `"Toca para ajustar este plan"` (`MainScreen.kt:1049`) usa `onSurfaceVariant.copy(alpha = 0.7f)`: sobre `#F6FBF4` en modo claro la razón de contraste cae a **~4.0:1** (por debajo de 4.5:1 para `labelMedium` de 12 sp).
  - En `ElementTile.kt:220`, los símbolos sin descubrir usan `onSurface.copy(alpha = 0.35f)` en oscuro y `0.4f` en claro, dando **~2.5:1–2.6:1** (poco legibles en `es_4_table.png`).
  - La pista del `GoalRing` usa `outlineVariant` (`MainScreen.kt:1445`): **~1.6:1** en modo claro (`#C0C9BC` sobre `#F6FBF4`) y **~2.0:1** en oscuro (`#41493E` sobre `#10140E`), debajo del 3:1 de WCAG 1.4.11. En `SessionIndicator.kt:60,66`, la flecha usa `alpha = 0.5f` y los iconos `current`/`next` no se oscurecen en modo claro.
  - En `es_1_timer.png` y `19_letra_grande_130.png`, los copos de `SeasonalBackdrop` (`Color.White.copy(alpha = 0.5f * p.scale)`, hasta 0.7) cruzan justo detrás de texto blanco (`Trabajo · Praseodimio`, `Sin etiqueta`), reduciendo el contraste local a **~1.5:1**.
- **Recomendación**: Usar `MaterialTheme.colorScheme.onSurfaceVariant` sin reducir alpha en `MainScreen.kt:1049` (~9.0:1 en claro); elevar `faint` en `ElementTile.kt:220` a `alpha = 0.62f` (≥4.5:1) y marcar las celdas sin descubrir con borde punteado; usar `outline` (≥3:1) en la pista de `GoalRing` y la flecha de `SessionIndicator`; oscurecer los tintes de `SessionIndicator` en modo claro; y limitar `SeasonalBackdrop` al área del recipiente o bajar su opacidad máxima a `0.20f`.
- **Esfuerzo estimado**: bajo

---

### 10. Información codificada solo por color en ligas, indicador de sesión y tabla periódica
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_1_timer.png` (fila de 5 puntos), `screens/es_4_table.png` (tabla y bloque f), `code/ui/league/LeaguePanel.kt:299-304,311-343`, `code/ui/components/SessionIndicator.kt:96-110`, `code/ui/lab/LabScreen.kt:474-485`, `code/ui/components/ElementTile.kt:109-116`, `code/ui/components/GlassStyle.kt:90`
- **Problema**: Incumple WCAG 1.4.1 (Use of Color), afectando a personas con daltonismo (especialmente rojo-verde) y usuarios de TalkBack:
  - En `LeaguePanel`, las filas de zona de ascenso (`#2E7D32`) y descenso (`#C62828`) solo cambian el color del número y el tinte de fondo, sin icono ni texto indicador.
  - En `PlanDotView`, `DONE` y `PENDING` son círculos rellenos idénticos de `9.dp` diferenciados únicamente por color (`dot.color` vs `outline`); con elementos grises/metálicos (Al, Ag, Pb, C) son prácticamente indistinguibles.
  - En la tabla periódica (`es_4_table.png`), las 11 familias y los niveles de maestría dependen solo del color; los marcadores del bloque f (`FBlockMarker`) son dos puntos de color sin rango numérico; y los metales emblemáticos (`Au`, `Ag`, `Cu`, `GlassStyle.kt:90`) rompen la codificación por color de su propia familia (`Metal de transición`).
- **Recomendación**: En `LeaguePanel`, añadir iconos `↑` / `↓` con `contentDescription` ("Zona de ascenso" / "Zona de descenso") o subtítulos de grupo; en `PlanDotView`, diferenciar estados por forma (p. ej. `DONE` más grande o con marca interna, `SKIPPED` con guion/cruz); en `FBlockMarker`, mostrar los rangos `"57–71"` y `"89–103"`; en `ElementTile` en tamaño tarjeta/ficha, añadir una insignia o texto del nivel de maestría además del color del borde.
- **Esfuerzo estimado**: bajo

---

### 11. Falta de anuncios accesibles en cambios de sesión y avisos efímeros con tiempo fijo no ajustable
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/ui/main/MainScreen.kt:200-208,699-713,993-999,1065-1093`, `code/ui/lab/LabScreen.kt:167-172,992-1017` (notificaciones y vibración en segundo plano en `service/`: **sin verificar**)
- **Problema**:
  - Cuando la app está abierta y termina una sesión (trabajo → descanso → fin de plan) o se pausa, no hay `liveRegion` ni anuncio explícito para TalkBack, y tampoco un banner visual de transición prominente para usuarios sordos con el teléfono sobre la mesa (`brief.md` §2). Además, `ClockText` (`MainScreen.kt:994`) pasa `"24:41"` sin `contentDescription` hablada, por lo que TalkBack puede leerlo como hora del día en lugar de minutos y segundos restantes.
  - `FusionFlash` (`LabScreen.kt:169`) se oculta automáticamente tras **1.8 s** y `goalBanner` (`MainScreen.kt:205,1508`) tras **4.5 s**, sin `LiveRegionMode` y sin consultar `AccessibilityManager.getRecommendedTimeoutMillis()` (WCAG 2.2.1 Timing Adjustable y 4.1.3 Status Messages).
  - La accesibilidad de las notificaciones del sistema, alarmas y patrones de vibración en `service/` queda **sin verificar** (el directorio `service/` no está incluido en `code/`).
- **Recomendación**: Asignar `contentDescription` en lenguaje natural a `ClockText` (p. ej. *"24 minutos y 41 segundos restantes"*), sin `liveRegion` para evitar anuncios cada segundo; añadir `liveRegion = LiveRegionMode.Polite` en un banner breve de cambio de sesión (`Trabajo`, `Descanso corto`, `En pausa`, `Experimento completado`), en `goalBanner` y en `FusionFlash`; y calcular los `delay` de cierre automático con `accessibilityManager.getRecommendedTimeoutMillis(ms, FLAG_CONTENT_TEXT)` permitiendo también cerrar al tocar.
- **Esfuerzo estimado**: bajo

---

### 12. Objetivos táctiles por debajo de 48×48 dp en etiquetas, leyenda de familias y selector de color
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_1_timer.png` ("Química"), `screens/10_inicio_reposo.png` (chips de etiquetas), `screens/es_4_table.png` (leyenda de familias), `code/ui/main/TagPicker.kt:108-132,163-169,191-207`, `code/ui/lab/LabScreen.kt:513-533`, `code/ui/league/LeaguePanel.kt:242-248`
- **Problema**: Múltiples controles clicables hechos con `Row`/`Box`/`Surface` omiten el tamaño mínimo táctil de 48×48 dp de Android: `CurrentTag` (~28 dp de alto), los 8 colores de `TagDialog` (`28×28 dp`), los chips de `Legend` (~30 dp de alto), `TagChip` (~34 dp de alto) y los avatares de `JoinForm` (`44×44 dp`). Afecta a personas con dificultad motriz o uso en movimiento.
- **Recomendación**: Aplicar `Modifier.minimumInteractiveComponentSize()` o `Modifier.heightIn(min = 48.dp)` en `CurrentTag`, `TagChip`, los chips de `Legend` y los avatares de `JoinForm` (o migrar `TagChip` y `Legend` a `FilterChip` de Material 3); en `TagDialog`, envolver cada círculo visual de `28.dp` en un `Box` clicable de `48×48 dp`.
- **Esfuerzo estimado**: bajo

---

### 13. Duplicación en botones del menú y `Canvas` informativos sin semántica en repisa y medallas
- **Severidad**: 🟢 Menor
- **Dónde**: `screens/11_menu.png` y `screens/18_menu_claro.png` (fila inferior "App"), `screens/es_1_timer.png` (repisa), `screens/es_9_medals.png` (barra y cuadrícula de medallas), `code/ui/main/MainScreen.kt:940-954`, `code/ui/components/VesselShelf.kt:53-83`, `code/ui/medals/MedalViews.kt:316-327,371-390`
- **Problema**:
  - `MenuButton` (`MainScreen.kt:940-954`) coloca `contentDescription = label` en el `Icon` y repite el mismo `Text(label)` debajo sin `clearAndSetSemantics`, provocando doble lectura en TalkBack (*"Config, botón"* seguido de *"Config"*); además *"Config"* es una abreviatura ambigua al leerse en voz alta.
  - La barra de avance general en `MedalHeader` (`MedalViews.kt:316-327`) es un `Canvas` sin `semantics`, y cada celda de `MedalGrid` (`371-390`) no declara `stateDescription` ("Ganada" / "En curso") ni fusiona el porcentaje con el título.
  - `VesselShelf` (`VesselShelf.kt:53-83`) es un `LazyRow` de `Canvas` sin descripción ni exclusión semántica.
- **Recomendación**: En `MenuButton`, marcar el `Text` inferior con `Modifier.clearAndSetSemantics {}` y cambiar `main_dock_settings` de `"Config"` a `"Ajustes"` (o `"Configuración"` en `contentDescription`); en `MedalHeader`, añadir `semantics { progressBarRangeInfo = ProgressBarRangeInfo(earned.toFloat(), 0f..medals.size.toFloat()) }`; en `MedalGrid`, usar `semantics(mergeDescendants = true) { stateDescription = ... }`; en `VesselShelf`, añadir `clearAndSetSemantics {}` (si `SessionIndicator` cubre el avance) o una `contentDescription` resumen de sesiones completadas y saltadas.
- **Esfuerzo estimado**: bajo

---

### 14. Elementos atenuados por filtros siguen activos en el orden de foco de TalkBack
- **Severidad**: 🟢 Menor
- **Dónde**: `screens/es_4_table.png` (tabla periódica), `screens/es_9_medals.png` (filtros de medallas), `code/ui/lab/LabScreen.kt:431-434,461`, `code/ui/medals/MedalViews.kt:370-377`
- **Problema**: Al activar un filtro en Medallas ("Ganadas" / "En curso") o resaltar una familia en la tabla periódica, los elementos excluidos solo reducen su opacidad a `0.15f`–`0.16f`, pero permanecen enfocables y clicables en el árbol de accesibilidad. Para usuarios de TalkBack, el filtro no reduce los elementos recorridos ni indica cuáles corresponden a la selección.
- **Recomendación**: En `MedalGrid`, ocultar de la composición o marcar con `Modifier.semantics { invisibleToUser() }` y `clickable(enabled = shown)` las medallas que no pasan el filtro; en `PeriodicTableGrid`, cuando `focus != null`, aplicar `invisibleToUser()` a las casillas de otras familias (o anunciar el número de coincidencias y permitir recorrer solo esa familia).
- **Esfuerzo estimado**: bajo

---

### 15. Guía inicial sin indicador accesible ni botón "Anterior", modo ambiente sin etiqueta de acción y emojis verbalizados en Pro
- **Severidad**: 🟢 Menor
- **Dónde**: `screens/15_guia.png` (barra inferior), `screens/14_pro.png` (lista de beneficios), `code/ui/guide/GuideScreen.kt:121-149`, `code/ui/main/AmbientScreen.kt:63-68`, `code/ui/pro/ProScreen.kt:153-159`
- **Problema**:
  - En `GuideScreen`, los 7 puntos de página no tienen `contentDescription` (*"Paso 1 de 7"*) y no existe botón *"Anterior"* para retroceder sin gesto de deslizamiento horizontal (dificulta navegación por teclado o Switch Access, WCAG 2.5.1).
  - En `AmbientScreen.kt:67`, el `Box` clicable que sale del modo ambiente carece de `onClickLabel`.
  - En `ProScreen.kt:155`, los emojis decorativos (`🌙`, `🎧`, `🎨`, `✨`, `🔍`, `📄`, `🚫`) se leen en voz alta antes de cada beneficio, añadiendo ruido a TalkBack.
- **Recomendación**: En `GuideScreen`, añadir `semantics { contentDescription = "Paso ${pager.currentPage + 1} de ${pages.size}" }` al indicador de puntos y un `TextButton` *"Anterior"* cuando `pager.currentPage > 0`; en `AmbientScreen.kt:67`, pasar `onClickLabel = "Volver al temporizador"`; en `ProScreen.kt:155`, añadir `Modifier.clearAndSetSemantics {}` al `Text(icon)`.
- **Esfuerzo estimado**: bajo

---

## Lo que conviene conservar

1. **`SessionIndicator` con semántica agrupada (`code/ui/components/SessionIndicator.kt:53`, `code/ui/main/MainScreen.kt:1164-1171`)**: agrupa el indicador simbólico con `mergeDescendants = true`, marca los iconos internos con `contentDescription = null` y entrega a TalkBack una descripción verbal completa del número de sesión y la siguiente actividad.
2. **Roles y dimensiones táctiles en controles de selección y dock principal (`code/ui/sound/FocusSoundPanel.kt:86-100`, `code/ui/components/ConnectedChoice.kt:36-41`, `code/ui/main/MainScreen.kt:822-883,978`)**: `FocusSoundPanel` usa `selectableGroup` + `selectable(role = Role.RadioButton)` en la fila completa con `RadioButton(onClick = null)`, `ConnectedChoice` asigna `Role.RadioButton` a cada opción, y los botones del dock (`56.dp`) superan el mínimo táctil de `48×48 dp` con `contentDescription` en todos sus iconos.
3. **Contraste de la paleta tonal base y textos alternativos en `ElementTile` y `KoalaAvatar` (`code/ui/theme/Theme.kt:23-87`, `code/ui/components/ElementTile.kt:134-143`, `code/ui/components/KoalaAvatar.kt:24`)**: los pares base de `LabDarkScheme` y `LabLightScheme` (`onBackground`/`background`, `onSurfaceVariant`/`surfaceVariant`, `onPrimary`/`primary`) superan 4.5:1 en ambos temas, `ElementTile` construye `contentDescription` con nombre, estado de descubrimiento y cantidad, y `KoalaAvatar` incluye descripción localizada.
