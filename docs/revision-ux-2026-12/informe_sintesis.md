# Síntesis de revisión — Lab Pomodoro

Consolidación de los informes de UI ([informe_ui.md](informe_ui.md)), UX ([informe_ux.md](informe_ux.md)) y accesibilidad ([informe_a11y.md](informe_a11y.md)), verificada contra [brief.md](brief.md), las capturas de `screens/` y el código de `code/`.

---

## 1. Hallazgos consolidados repetidos entre informes

Los 45 hallazgos individuales se reducen a 25 temas únicos. Los siguientes aparecieron en dos o tres informes y se fusionaron en el plan priorizado:

- **Tabla periódica inoperable en vertical (~19.6 dp, texto diminuto, bajo contraste en no descubiertos y bloque f sin rangos)** — `UI (#1)`, `UX (#12)`, `A11y (#1, #8, #9, #10)`.
- **Burbuja de elementos ganados (`+511` / `¡512 elementos nuevos!`): solo descartable por arrastre, solapamiento con `Ca` y el vaso, cifra engañosa tras restaurar y semántica fragmentada** — `UI (#2)`, `UX (#2)`, `A11y (#3, #8)`.
- **Nieve de temporada (`SeasonalBackdrop`) invadiendo texto, confundiéndose con puntos de avance y degradando el contraste local** — `UI (#9)`, `UX (#7)`, `A11y (#9)`.
- **Contrastes deficientes con colores dinámicos/hardcodeados (`ActivePanel`, `GoalRing`, `StudyRoomScreen`, `LeaguePanel`, `MasteryProgress`, barras de Laboratorio y Medallas)** — `UI (#10, #13)`, `A11y (#5, #9)`.
- **Bloque editable del plan en inicio (`Toca para ajustar este plan`): bajo affordance, desaparición del verbo al personalizar y contraste < 4.5:1 en modo claro** — `UI (#15)`, `UX (#3)`, `A11y (#9)`.
- **Controles de etiquetas, plantillas y formularios con gestos ocultos (`onLongClick`), objetivos < 48 dp y sin semántica TalkBack** — `UI (#8)`, `UX (#3, #4)`, `A11y (#7, #12)`.
- **Gráficas de barras (`BarChart`): duplicación en "7 días", iniciales de eje ambiguas, sin escala Y, bajo contraste en barras atenuadas e inaccesibles por barra en TalkBack** — `UI (#14)`, `UX (#12)`, `A11y (#6)`.
- **Mapa de calor anual (`YearHeatmapView`): inaccesible para TalkBack, celdas de `13×13 dp`, nivel 0 próximo al nivel 1, sin leyenda y alturas fijas en etiquetas** — `UI (#14)`, `A11y (#2, #8)`.
- **Cuadrícula y cabecera de Medallas: títulos pegados entre columnas, falso affordance en contadores de metal, filtros inconsistentes y texto repetitivo en retos** — `UI (#7, #8)`, `UX (#14)`.
- **Guía inicial de 7 pasos: demasiado larga para onboarding, desactualizada frente al menú, puntos desalineados y sin botón "Anterior" ni descripción accesible** — `UI (#11, #15)`, `UX (#5)`, `A11y (#15)`.
- **Pantalla Pro y "Estudiar con amigos": emojis en lugar de vectores (bajo contraste y verbalizados por TalkBack), lista incompleta de beneficios Pro y requisito Pro no anticipado** — `UI (#11, #15)`, `UX (#13)`, `A11y (#15)`.
- **Ficha del elemento (`ElementDetail`): acciones enterradas abajo, columnas desalineadas (`120.dp` vs `150.dp`) y "Raro" con aspecto de enlace** — `UI (#12)`, `UX (#12)`.

---

## 2. Hallazgos descartados, matizados o sin verificar

- **Descartado (premisa errónea) — "Proporciones diferentes" entre las dos gráficas de 7 días (`UI #14`)**: `UI` afirma que en [screens/es_7_stats.png](screens/es_7_stats.png) y [screens/en_7_stats.png](screens/en_7_stats.png) las gráficas "Por día" y "Qué días te concentras más" muestran proporciones distintas. Al revisar [code/ui/stats/BarChart.kt:45,87](code/ui/stats/BarChart.kt#L45-L87) y [code/ui/stats/StatsScreen.kt:286-311](code/ui/stats/StatsScreen.kt#L286-L311), ambas usan la misma altura (`140.dp`) y grafican exactamente los mismos 7 valores diarios en el rango de 7 días (martes = `2 h 5 min` al 100 %). En las capturas, la segunda gráfica parece más baja únicamente porque su mitad inferior queda recortada por el borde de la pantalla. Se mantiene lo válido del hallazgo (falta de líneas guía/escala Y y duplicación de gráficas en 7 días).
- **Matizado — `SeasonalBackdrop` y `rememberGlassShimmer` clasificados bajo `withFrameNanos` (`A11y #4`)**: `A11y` lista [code/ui/components/SeasonalBackdrop.kt:27-51](code/ui/components/SeasonalBackdrop.kt#L27-L51) y [code/ui/components/GlassStyle.kt:109](code/ui/components/GlassStyle.kt#L109) junto a las animaciones que ignoran `ANIMATOR_DURATION_SCALE == 0f`. En realidad ambos usan `rememberInfiniteTransition`, que sí respeta `MotionDurationScale` en Compose. Los componentes que efectivamente ignoran "Quitar animaciones" por usar `withFrameNanos` o `SensorManager` son [code/ui/components/VesselView.kt:154](code/ui/components/VesselView.kt#L154), [code/ui/components/Confetti.kt:96](code/ui/components/Confetti.kt#L96), [code/ui/components/RainBackground.kt:33](code/ui/components/RainBackground.kt#L33) y [code/ui/components/LiquidTilt.kt:71](code/ui/components/LiquidTilt.kt#L71). Aun así, conviene omitir nieve y shimmer cuando `LocalReduceMotion` esté activo para no dejar partículas congeladas sobre textos.
- **Sin verificar — Flujo interno de restauración de respaldos (`UX #2`)**: el síntoma (`¡512 elementos nuevos!` al restaurar) está confirmado por [brief.md](brief.md) §6 y [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), y [code/ui/settings/SettingsViewModel.kt:87](code/ui/settings/SettingsViewModel.kt#L87) invoca `backups.importBytes(bytes)`. Sin embargo, `BackupRepository` y `LabRepository` no están incluidos en `code/`, por lo que el punto exacto donde emitir `markAllSeen()` al importar queda **sin verificar**.
- **Sin verificar — Componentes fuera de `code/` y `screens/` (`A11y #11`, `UX`)**: notificaciones en curso, alarmas, patrones de vibración (`service/`), Wear OS, widget de inicio y anuncios en versión gratuita no tienen código ni capturas en este paquete.

---

## 3. Contradicciones entre revisores y resolución

1. **Contraste de `onSurfaceVariant` sobre `surfaceVariant` en modo oscuro (`UI #4` vs `A11y` "Lo que conviene conservar" #3)**
   - `UI` señala que `surfaceVariant` (`#41493E`) reduce el contraste de las etiquetas en `#C0C9BC` dentro de las tarjetas; `A11y` afirma que ese par supera 4.5:1.
   - **Más sólida**: la recomendación de `UI #4`. El cálculo de `A11y` es correcto (`#C0C9BC` sobre `#41493E` da ~5.5:1, por encima del mínimo AA), pero `surfaceVariant` coincide con `outlineVariant` ([code/ui/theme/Theme.kt:40-43](code/ui/theme/Theme.kt#L40-L43)) y da peso excesivo a contenedores pasivos. Pasar a `surfaceContainerHigh` (`#272B26`) eleva el contraste a > 9:1 y usa la escala tonal M3 ya definida.

2. **Solución y tamaño mínimo en la Tabla Periódica (`UI #1` vs `UX #12` vs `A11y #1, #9`)**
   - `UI` propone celdas de `36–44 dp` y `alpha = 0.55f` para no descubiertos; `UX` propone `34–40 dp` con scroll horizontal o interruptor de zoom; `A11y` exige `≥ 48 dp` (o vista alternativa "Lista / Buscar") y `alpha = 0.62f` (≥ 4.5:1).
   - **Más sólida**: `A11y #1/#9` combinada con `UX #12`. Mantener la vista panorámica solo como mapa visual y ofrecer una **vista alternativa "Lista / Buscar"** (`ListItem` ≥ `48 dp`) más modo ampliable con celdas `≥ 48 dp` satisface a usuarios de una mano, baja visión y motricidad fina; `alpha = 0.62f` (con borde punteado para no descubiertos) sí alcanza 4.5:1.

3. **Visibilidad y opacidad de la nieve en modo claro y oscuro (`UI #9` vs `UX #7` vs `A11y #4, #9`)**
   - `UI` recomienda `0.25f` en oscuro y hacer visible la nieve en modo claro con `primary` al `0.22f` o `#8FA39A` al `0.30f`; `UX` pide `≤ 0.18f` y `12–16` partículas; `A11y` pide `≤ 0.20f` detrás del vaso y desactivarla con "Quitar animaciones".
   - **Más sólida**: `UX #7` + `A11y #4/#9`. Restringir la caída únicamente a la zona superior detrás del recipiente (con degradado antes del reloj), limitar la opacidad a `≤ 0.18f` en ambos temas (usando un gris-verde suave en claro solo sobre el área del vaso) y apagarla bajo `LocalReduceMotion`.

4. **Emojis en la pantalla Pro (`UI #11` vs `A11y #15`)**
   - `A11y` propone mantener los emojis ocultándolos con `clearAndSetSemantics {}`; `UI` propone sustituirlos por `Icon` vectoriales monocromáticos de Material (`24.dp`, `tint = primary`).
   - **Más sólida**: `UI #11`. Reemplazar los emojis por `Icon(..., contentDescription = null)` elimina la verbalización ruidosa en TalkBack y corrige simultáneamente el bajo contraste de `🎧`/`🔍` y la incoherencia visual.

5. **Color del texto `Trabajo · Praseodimio` (`UI #13` vs `UX #6` vs `A11y #5`)**
   - `A11y` plantea ajustar dinámicamente la luminosidad del color del elemento hasta ≥ 4.5:1 o usar `onSurface`; `UI` recomienda usar `onSurface` directamente; `UX` pide separar visualmente el estado ("Trabajo") del reactivo.
   - **Más sólida**: `UI #13` + `UX #6`. Pintar el texto en `onSurface` y presentar el reactivo como etiqueta secundaria junto a `ElementTile` elimina de raíz todos los fallos de contraste de elementos oscuros (`C`, `At`, `I`, `In`) y claros (`Mg`), resuelve el choque verde/magenta de [screens/es_1_timer.png](screens/es_1_timer.png) y aclara que el elemento no es el premio de esa sesión.

6. **Contadores `1 Oro · 3 Plata · 5 Bronce` en Medallas (`UI #8` vs `UX #15`)**
   - `UI` duda entre quitarles el borde de píldora o volverlos filtros funcionales; `UX` advierte que repetir la escala metálica entre Maestría y Medallas añade carga cognitiva.
   - **Más sólida**: quitar el borde de píldora y mostrarlos como resumen tipográfico no interactivo (sin añadir un segundo nivel de filtros encima de `Todas / Ganadas / En curso`).

---

## 4. Plan priorizado

### Hacer ya (alto impacto, esfuerzo bajo o medio)

1. **Confirmación para detener o saltar sesiones y acciones destructivas**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [screens/es_1_timer.png](screens/es_1_timer.png) (dock inferior), [code/ui/main/MainScreen.kt:822-851](code/ui/main/MainScreen.kt#L822-L851), [code/ui/main/TimerViewModel.kt:384-390](code/ui/main/TimerViewModel.kt#L384-L390), [code/ui/league/LeaguePanel.kt:307](code/ui/league/LeaguePanel.kt#L307), [code/ui/main/TagPicker.kt:174](code/ui/main/TagPicker.kt#L174).
   - **Cambio concreto**: abrir `AlertDialog` antes de ejecutar `engine.reset()` al tocar `ic_stop`, antes de `engine.skip()` si la sesión es de trabajo con más de 1 minuto transcurrido, y antes de salir de ligas o borrar una etiqueta.
   - **Esfuerzo**: bajo
   - **Revisores**: UX

2. **Rediseñar la burbuja de elementos ganados (`ElementBubble`) y evitar su disparo tras restaurar respaldo**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), [screens/17_modo_claro.png](screens/17_modo_claro.png), [screens/19_letra_grande_130.png](screens/19_letra_grande_130.png) (cuadrante superior derecho), [code/ui/main/ElementBubble.kt:106-172](code/ui/main/ElementBubble.kt#L106-L172), [code/ui/main/MainScreen.kt:648-664](code/ui/main/MainScreen.kt#L648-L664).
   - **Cambio concreto**: añadir botón visible de cierre de `48×48 dp` (`contentDescription = "Descartar aviso"`), agrupar con `semantics(mergeDescendants = true)` y `CustomAccessibilityAction("Descartar")`, sacar el contador del área de `ElementTile` usando `BadgedBox` (abreviando a `99+`), reubicar la píldora fuera del contorno del vaso, ajustar el texto a "N recompensas nuevas" cuando incluya repetidos y marcar historial restaurado como visto al completar una restauración (*capa de repositorio sin verificar*).
   - **Esfuerzo**: bajo
   - **Revisores**: UI, UX, A11y

3. **Contener y atenuar la nieve de temporada (`SeasonalBackdrop`)**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), [screens/17_modo_claro.png](screens/17_modo_claro.png), [screens/19_letra_grande_130.png](screens/19_letra_grande_130.png), [screens/es_1_timer.png](screens/es_1_timer.png), [code/ui/components/SeasonalBackdrop.kt:35-55](code/ui/components/SeasonalBackdrop.kt#L35-L55).
   - **Cambio concreto**: reducir de 26 a `12–16` partículas, limitar su caída a la mitad superior detrás del recipiente con desvanecimiento vertical antes del reloj/textos y bajar la opacidad máxima a `≤ 0.18f` (en modo claro, usar un tinte gris-verde suave a `≤ 0.18f` solo en la zona superior).
   - **Esfuerzo**: bajo
   - **Revisores**: UI, UX, A11y

4. **Corregir contrastes críticos y colores hardcodeados fuera del esquema tonal**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [screens/es_1_timer.png](screens/es_1_timer.png), [screens/17_modo_claro.png](screens/17_modo_claro.png), [screens/es_4_table.png](screens/es_4_table.png), [screens/es_5_element.png](screens/es_5_element.png), [code/ui/main/MainScreen.kt:1049,1074,1444-1445](code/ui/main/MainScreen.kt#L1049-L1445), [code/ui/components/ElementTile.kt:220](code/ui/components/ElementTile.kt#L220), [code/ui/components/SessionIndicator.kt:56-66](code/ui/components/SessionIndicator.kt#L56-L66), [code/ui/room/StudyRoomScreen.kt:245-253](code/ui/room/StudyRoomScreen.kt#L245-L253), [code/ui/league/LeaguePanel.kt:184-185,321](code/ui/league/LeaguePanel.kt#L184-L321), [code/ui/lab/LabScreen.kt:377-378,756-773](code/ui/lab/LabScreen.kt#L377-L773).
   - **Cambio concreto**: pintar `ActivePanel` y `PipScreen` en `onSurface`; quitar `alpha = 0.7f` de `"Toca para ajustar este plan"`; subir `faint` en `ElementTile.kt:220` a `0.62f` (≥ 4.5:1) con borde punteado en no descubiertos; usar `outline` en la pista de `GoalRing` y flecha de `SessionIndicator`; reemplazar `#39FF14` en `GoalRing` por `colorScheme.primary` (y armonizar el líquido en reposo en modo claro); definir variantes claro/oscuro ≥ 4.5:1 para estados de `StudyRoomScreen`, zonas `Promote`/`Demote` de `LeaguePanel` y metales de `MasteryProgress`; usar `primary` y `tertiary` en las barras de Laboratorio.
   - **Esfuerzo**: medio
   - **Revisores**: A11y, UI

5. **Semántica TalkBack y tamaño táctil mínimo `48×48 dp` en formularios, etiquetas, leyenda y recetas**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), [screens/es_1_timer.png](screens/es_1_timer.png), [screens/es_3_plan.png](screens/es_3_plan.png), [screens/es_4_table.png](screens/es_4_table.png), [screens/es_6_synth.png](screens/es_6_synth.png), [code/ui/settings/SettingsScreen.kt:635-679](code/ui/settings/SettingsScreen.kt#L635-L679), [code/ui/main/TagPicker.kt:108-207](code/ui/main/TagPicker.kt#L108-L207), [code/ui/main/MainScreen.kt:1367-1385](code/ui/main/MainScreen.kt#L1367-L1385), [code/ui/lab/LabScreen.kt:513-533,973-988](code/ui/lab/LabScreen.kt#L513-L988), [code/ui/league/LeaguePanel.kt:242-248](code/ui/league/LeaguePanel.kt#L242-L248).
   - **Cambio concreto**: añadir `contentDescription` contextual a `−`/`+` en `StepperRow` y a cada botón `Fusionar` en `RecipeRow`; convertir `SwitchRow` en fila `toggleable(role = Role.Switch)` con `Switch(onCheckedChange = null)`; migrar `TagChip` y `Legend` a `FilterChip` (o aplicar `minimumInteractiveComponentSize()`) y dar a `CurrentTag` estilo de chip compacto con `heightIn(min = 48.dp)` e ícono de edición; añadir `selected`, `Role.RadioButton` y `onLongClickLabel` en `TagChip` y `TemplateRow` (más pista escrita o acción explícita de edición/borrado); envolver cada color de `TagDialog` en un objetivo `48×48 dp` con nombre de color y `selected`; asegurar `48×48 dp` en avatares de `JoinForm`.
   - **Esfuerzo**: bajo
   - **Revisores**: A11y, UX, UI

6. **Anuncios accesibles en cambios de sesión, lectura natural del reloj y timeouts ajustables**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [code/ui/main/MainScreen.kt:200-208,993-999,1065-1093](code/ui/main/MainScreen.kt#L200-L1093), [code/ui/lab/LabScreen.kt:167-172,992-1017](code/ui/lab/LabScreen.kt#L167-L1017).
   - **Cambio concreto**: asignar `contentDescription` en lenguaje natural a `ClockText` (*"24 minutos y 41 segundos restantes"* sin `liveRegion`), añadir `LiveRegionMode.Polite` a un banner visual/hablado de transición de sesión, a `goalBanner` y a `FusionFlash`, y calcular los `delay` de cierre automático con `AccessibilityManager.getRecommendedTimeoutMillis()` permitiendo cierre al tocar.
   - **Esfuerzo**: bajo
   - **Revisores**: A11y

7. **Clarificar edición del plan en inicio y separar cambios temporales de metas en "Este plan"**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), [screens/es_3_plan.png](screens/es_3_plan.png), [screens/en_3_plan.png](screens/en_3_plan.png), [code/ui/main/MainScreen.kt:1013-1052,1299-1338](code/ui/main/MainScreen.kt#L1013-L1338).
   - **Cambio concreto**: en `IdlePanel`, bajar el saludo a `bodyMedium` (`maxLines = 1`), dar al botón `"Toca para ajustar este plan"` aspecto de `AssistChip` o `TextButton` con `ic_tune` y conservar siempre el verbo de acción (`"Ajustar plan"` / `"Plan ajustado · Editar"`). En `PlanEditorSheet`, sacar `Meta diaria` y `Meta semanal` (o separarlas explícitamente como permanentes), añadir un botón fijo `"Aplicar"` / `"Listo"`, desglosar el último pomodoro cuando haya recorte (p. ej. `4×25 min + 1×20 min`) y mantener visible el acceso `+ Etiqueta`.
   - **Esfuerzo**: medio
   - **Revisores**: UX, UI, A11y

8. **Postergar el diálogo de alarmas exactas al primer inicio**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [code/ui/main/MainScreen.kt:231-263](code/ui/main/MainScreen.kt#L231-L263).
   - **Cambio concreto**: no abrir el `AlertDialog` de alarmas exactas justo al arrancar el primer pomodoro; mostrarlo como tarjeta no bloqueante al concluir la primera sesión o antes de iniciar en reposo, con texto de máximo 2 frases.
   - **Esfuerzo**: bajo
   - **Revisores**: UX

9. **Claridad en sesión activa y descubribilidad en Menú y Configuración**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [screens/es_1_timer.png](screens/es_1_timer.png), [screens/11_menu.png](screens/11_menu.png), [screens/13_configuracion.png](screens/13_configuracion.png), [code/ui/main/MainScreen.kt:908-913,1067-1087](code/ui/main/MainScreen.kt#L908-L1087), [code/ui/main/TimerViewModel.kt:235,279](code/ui/main/TimerViewModel.kt#L235-L279), [code/ui/settings/SettingsScreen.kt:553](code/ui/settings/SettingsScreen.kt#L553), [code/values-es/strings_settings.xml:246](code/values-es/strings_settings.xml#L246).
   - **Cambio concreto**: añadir en `ActivePanel` una línea compacta legible de reojo (`"Pomodoro 1 de 5 · Sigue: descanso 5 min"`), separar visualmente `"Trabajo"` del reactivo `[Pr] Praseodimio`, alinear la metáfora de llenado/vaciado en la repisa y evaluar toque rápido sobre reloj/indicador para `AdjustPlanSheet` (o acceso directo a Sonido). En `LabMenu`, incluir `"Cristalería"` bajo Laboratorio y usar un ícono grupal para `"Estudiar con amigos"`. En `SettingsScreen.kt:553`, quitar `· Pro` del título `"Tus datos"` (dejarlo solo en exportar CSV) y mencionar diario y cuenta regresiva en el subtítulo de `"Temporizador"`.
   - **Esfuerzo**: medio
   - **Revisores**: UX

10. **Eliminar codificación exclusiva por color en ligas, puntos de avance y tabla periódica**
    - **Severidad**: 🟡 Mayor
    - **Dónde**: [screens/es_1_timer.png](screens/es_1_timer.png), [screens/es_4_table.png](screens/es_4_table.png), [code/ui/league/LeaguePanel.kt:299-304,311-343](code/ui/league/LeaguePanel.kt#L299-L343), [code/ui/components/SessionIndicator.kt:96-110](code/ui/components/SessionIndicator.kt#L96-L110), [code/ui/lab/LabScreen.kt:474-485](code/ui/lab/LabScreen.kt#L474-L485).
    - **Cambio concreto**: añadir iconos `↑` / `↓` con `contentDescription` en zonas de ascenso/descenso de `LeaguePanel`; diferenciar `DONE`, `PENDING` y `SKIPPED` por forma en `PlanDotView`; reemplazar los puntos de `FBlockMarker` por etiquetas `57–71` y `89–103`.
    - **Esfuerzo**: bajo
    - **Revisores**: A11y, UI

11. **Corregir recortes de scroll, alturas desiguales en KPI de Estadísticas y colisión de títulos en Medallas**
    - **Severidad**: 🟡 Mayor
    - **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), [screens/12_menu_abajo.png](screens/12_menu_abajo.png), [screens/es_1_timer.png](screens/es_1_timer.png), [screens/es_3_plan.png](screens/es_3_plan.png), [screens/en_7_stats.png](screens/en_7_stats.png), [screens/es_9_medals.png](screens/es_9_medals.png), [code/ui/main/MainScreen.kt:630,894-899,1296](code/ui/main/MainScreen.kt#L630-L1296), [code/ui/stats/StatsScreen.kt:207-220](code/ui/stats/StatsScreen.kt#L207-L220), [code/ui/medals/MedalViews.kt:362-392](code/ui/medals/MedalViews.kt#L362-L392).
    - **Cambio concreto**: dar sangrado de borde a borde (`contentPadding = PaddingValues(horizontal = 24.dp)` o `Spacer(24.dp)`) a `TagChips`, `TemplateRow` y `VesselShelf`, y añadir margen superior limpio al scroll de `LabMenu`; poner `Modifier.height(IntrinsicSize.Min)` y `fillMaxHeight()` en las filas de `Summary` en `StatsScreen`; añadir `Arrangement.spacedBy(8.dp)`, `overflow = TextOverflow.Ellipsis` y paso a 3 columnas con `fontScale > 1.15f` en `MedalGrid`.
    - **Esfuerzo**: bajo
    - **Revisores**: UI, UX

12. **Eliminar duplicación en "7 días" y mejorar legibilidad de `BarChart`**
    - **Severidad**: 🟡 Mayor
    - **Dónde**: [screens/es_7_stats.png](screens/es_7_stats.png), [screens/en_7_stats.png](screens/en_7_stats.png), [code/ui/stats/StatsScreen.kt:280-311](code/ui/stats/StatsScreen.kt#L280-L311), [code/ui/stats/BarChart.kt:50-123](code/ui/stats/BarChart.kt#L50-L123).
    - **Cambio concreto**: ocultar "Qué días te concentras más" cuando `stats.range == StatsRange.WEEK`, usar abreviaturas de 2 letras (`Lu Ma Mi Ju Vi Sá Do`), elevar la opacidad de `muted` a `0.65f` (≥ 3:1), añadir 2 líneas guía con valor máximo, y limpiar la semántica redundante de las letras del eje con `clearAndSetSemantics {}`.
    - **Esfuerzo**: bajo
    - **Revisores**: UX, A11y, UI

---

### Siguiente versión (alto impacto, esfuerzo alto)

1. **Hacer operable y accesible la Tabla Periódica en orientación vertical**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [screens/es_4_table.png](screens/es_4_table.png), [screens/en_4_table.png](screens/en_4_table.png), [code/ui/lab/LabScreen.kt:435-469](code/ui/lab/LabScreen.kt#L435-L469), [code/ui/components/ElementTile.kt:228-235](code/ui/components/ElementTile.kt#L228-L235).
   - **Cambio concreto**: conservar la rejilla de 18 columnas como vista panorámica opcional y añadir un modo ampliado con paneo/zoom bidireccional (`≥ 48 dp` por celda) más un selector de vista **"Lista / Buscar"** con `ListItem` de `≥ 48 dp` que respete el escalado de fuente del sistema.
   - **Esfuerzo**: alto
   - **Revisores**: UI, UX, A11y

2. **Soporte transversal de reducción de movimiento (`LocalReduceMotion`)**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [code/ui/components/VesselView.kt:151-161](code/ui/components/VesselView.kt#L151-L161), [code/ui/components/Confetti.kt:93-116](code/ui/components/Confetti.kt#L93-L116), [code/ui/components/RainBackground.kt:32-34](code/ui/components/RainBackground.kt#L32-L34), [code/ui/components/LiquidTilt.kt:43-80](code/ui/components/LiquidTilt.kt#L43-L80), [code/ui/lab/LabScreen.kt:602-617](code/ui/lab/LabScreen.kt#L602-L617), [code/ui/medals/MedalViews.kt:410-423](code/ui/medals/MedalViews.kt#L410-L423).
   - **Cambio concreto**: proveer `LocalReduceMotion` desde `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` más un interruptor "Reducir movimiento" en Apariencia; cuando esté activo, congelar `VesselView` (solo nivel estático), desactivar `rememberLiquidTilt` y la rotación 3D de fichas/medallas, y omitir `ConfettiBurst`, `RainBackground`, `SeasonalBackdrop`, parpadeo de `BunsenBurner` y `rememberGlassShimmer`.
   - **Esfuerzo**: alto
   - **Revisores**: A11y

3. **Accesibilidad completa e interactividad en gráficas `Canvas` (`YearHeatmapView` y `BarChart`)**
   - **Severidad**: 🔴 Bloqueador
   - **Dónde**: [screens/es_8_year.png](screens/es_8_year.png), [screens/es_7_stats.png](screens/es_7_stats.png), [code/ui/stats/StatsScreen.kt:463-548](code/ui/stats/StatsScreen.kt#L463-L548), [code/ui/stats/BarChart.kt:57-80](code/ui/stats/BarChart.kt#L57-L80).
   - **Cambio concreto**: en `YearHeatmapView`, añadir `semantics` con resumen hablado, navegación accesible por mes/días sin depender de celdas de `13×13 dp`, cambiar nivel 0 a `surfaceContainerHigh` y agregar leyenda ("Menos … Más"). En `BarChart`, exponer selección de barras vía `customActions` ("Barra anterior / siguiente") o nodos accesibles por barra en gráficos cortos.
   - **Esfuerzo**: alto
   - **Revisores**: A11y, UI

4. **Reflow y escalado de texto del sistema (130–200 %) en pantallas principales**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [screens/19_letra_grande_130.png](screens/19_letra_grande_130.png), [code/ui/main/MainScreen.kt:626-635,866,941-952,1449](code/ui/main/MainScreen.kt#L626-L1449), [code/ui/components/ElementTile.kt:229](code/ui/components/ElementTile.kt#L229), [code/ui/stats/StatsScreen.kt:482,491](code/ui/stats/StatsScreen.kt#L482-L491).
   - **Cambio concreto**: habilitar `verticalScroll` en `MainContent` vertical con `heightIn(min = 140.dp)` en `Vessel`; reemplazar `height(DOCK_HEIGHT)` por `heightIn(min = DOCK_HEIGHT)`; escalar `GoalRing` con `fontScale`; sustituir `width(76.dp)` y `maxLines = 1` en `MenuButton` por `weight(1f)` y `maxLines = 2`; quitar alturas fijas (`16.dp`/`18.dp`) en etiquetas de `YearHeatmapView`; permitir escalado de fuente en los textos de `ElementTile` en modo tarjeta/lista.
   - **Esfuerzo**: alto
   - **Revisores**: A11y

5. **Rediseño del onboarding inicial y sincronización de la Guía**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [screens/15_guia.png](screens/15_guia.png), [code/ui/guide/GuideScreen.kt:89-149,265-280](code/ui/guide/GuideScreen.kt#L89-L280).
   - **Cambio concreto**: reducir el recorrido automático inicial de 7 a 3 pasos esenciales (dejar la referencia completa en `Menú › Guía`), actualizar los íconos y entradas de `ControlsPage()` para que coincidan con `LabMenu()`, añadir botón `"Anterior"`, descripción accesible `"Paso X de Y"` y `verticalAlignment = Alignment.CenterVertically` en los puntos de página.
   - **Esfuerzo**: alto
   - **Revisores**: UX, UI, A11y

---

### Pulido (menor impacto)

1. **Migrar tarjetas de `surfaceVariant` a `surfaceContainer*` y unificar radios con `LabShapes`**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [screens/es_4_table.png](screens/es_4_table.png), [screens/es_5_element.png](screens/es_5_element.png), [screens/es_7_stats.png](screens/es_7_stats.png), [code/ui/lab/LabScreen.kt:356-357,647-648,793-794,831-832](code/ui/lab/LabScreen.kt#L356-L832), [code/ui/stats/StatsScreen.kt:250](code/ui/stats/StatsScreen.kt#L250).
   - **Cambio concreto**: usar `surfaceContainerHigh` en tarjetas sobre `background` y `surfaceContainerHighest` dentro de `ModalBottomSheet`, y reemplazar `RoundedCornerShape(16.dp)` por `MaterialTheme.shapes.medium`.
   - **Esfuerzo**: bajo
   - **Revisores**: UI

2. **Jerarquía de botones y claridad terminológica en Sintetizador y textos de la app**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [screens/es_6_synth.png](screens/es_6_synth.png), [screens/es_4_table.png](screens/es_4_table.png), [code/ui/lab/LabScreen.kt:949-986](code/ui/lab/LabScreen.kt#L949-L986), [code/values-es/strings_elements.xml:54-55,111-114](code/values-es/strings_elements.xml#L54-L114).
   - **Cambio concreto**: cambiar los 6 `Button` de `RecipeRow` a `FilledTonalButton` (dejando `Button` a lo sumo en la primera receta recomendada), añadir nota aclaratoria de que llegar a `0` no borra el descubrimiento ni la maestría, estandarizar los verbos ("Fusionar", "Enfoque"/"Trabajo") y cambiar a `"Siguiente elemento básico"` / `"Siguiente elemento raro"`.
   - **Esfuerzo**: bajo
   - **Revisores**: UI, UX

3. **Consistencia en Medallas y Retos semanales**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [screens/es_9_medals.png](screens/es_9_medals.png), [code/ui/medals/MedalViews.kt:118-119,162-167,301-352](code/ui/medals/MedalViews.kt#L118-L352), [code/ui/stats/StatsScreen.kt:589-593](code/ui/stats/StatsScreen.kt#L589-L593).
   - **Cambio concreto**: retirar el borde de píldora a `1 Oro · 3 Plata · 5 Bronce` (igualando formato y orden con `MasterySummary`), sustituir los 3 `FilterChip` por `ConnectedChoice`, cambiar el índigo `#6366F1` de arcos/badges a `colorScheme.tertiary`, y mostrar qué elemento raro entregó cada reto cumplido (o compactar el texto repetido).
   - **Esfuerzo**: medio
   - **Revisores**: UI, UX

4. **Encabezados compartidos, iconos vectoriales y transparencia en Pro y "Estudiar con amigos"**
   - **Severidad**: 🟡 Mayor
   - **Dónde**: [screens/14_pro.png](screens/14_pro.png), [screens/16_estudiar_con_amigos.png](screens/16_estudiar_con_amigos.png), [code/ui/pro/ProScreen.kt:115-159](code/ui/pro/ProScreen.kt#L115-L159), [code/ui/room/StudyRoomScreen.kt:117-121](code/ui/room/StudyRoomScreen.kt#L117-L121).
   - **Cambio concreto**: sustituir los emojis de `BENEFITS` por `Icon` vectoriales de `24.dp` (`contentDescription = null`, `tint = primary`), cambiar el título de `ProScreen` a `primary`, completar la lista con todas las funciones marcadas `· Pro`, unificar el encabezado de pantallas secundarias en un `TopAppBar` M3 compartido y el tinte de iconos de lista entre Menú y Configuración. En `StudyRoomScreen.SignedOut`, envolver el estado en una tarjeta tonal con botón `fillMaxWidth()` y avisar que unirse es gratis pero crear una sala requiere Pro.
   - **Esfuerzo**: medio
   - **Revisores**: UI, UX, A11y

5. **Reordenar y alinear la ficha del elemento (`ElementDetail`)**
   - **Severidad**: 🟢 Menor
   - **Dónde**: [screens/es_5_element.png](screens/es_5_element.png), [code/ui/lab/LabScreen.kt:627-690,837,876](code/ui/lab/LabScreen.kt#L627-L876).
   - **Cambio concreto**: subir el bloque `"En tus recipientes"` y las acciones (`Usar en todos mis recipientes` / `Fabricar en el sintetizador`) justo debajo de `MasteryProgress`, unificar `labelWidth = 148.dp` en `DiscoveryCard` y `PropertiesCard`, y mostrar la rareza en una insignia tonal (`secondaryContainer`) en lugar de texto plano azul.
   - **Esfuerzo**: bajo
   - **Revisores**: UX, UI

6. **Excluir elementos atenuados por filtros del orden de foco de TalkBack**
   - **Severidad**: 🟢 Menor
   - **Dónde**: [code/ui/lab/LabScreen.kt:431-434,461](code/ui/lab/LabScreen.kt#L431-L461), [code/ui/medals/MedalViews.kt:370-377](code/ui/medals/MedalViews.kt#L370-L377).
   - **Cambio concreto**: aplicar `Modifier.semantics { invisibleToUser() }` y `clickable(enabled = shown)` (u omitir de la composición) a medallas excluidas y casillas de familias no seleccionadas.
   - **Esfuerzo**: bajo
   - **Revisores**: A11y

7. **Limpieza semántica en `MenuButton`, `MedalHeader`, `MedalGrid`, `VesselShelf` y `AmbientScreen`**
   - **Severidad**: 🟢 Menor
   - **Dónde**: [screens/11_menu.png](screens/11_menu.png), [code/ui/main/MainScreen.kt:940-954](code/ui/main/MainScreen.kt#L940-L954), [code/ui/medals/MedalViews.kt:316-327,371-390](code/ui/medals/MedalViews.kt#L316-L390), [code/ui/components/VesselShelf.kt:53-83](code/ui/components/VesselShelf.kt#L53-L83), [code/ui/main/AmbientScreen.kt:67](code/ui/main/AmbientScreen.kt#L67).
   - **Cambio concreto**: aplicar `clearAndSetSemantics {}` al texto inferior de `MenuButton` y cambiar `"Config"` por `"Ajustes"`; añadir `ProgressBarRangeInfo` a la barra de `MedalHeader`, `mergeDescendants` + `stateDescription` a celdas de `MedalGrid`, `clearAndSetSemantics {}` (o resumen) a `VesselShelf`, y `onClickLabel = "Volver al temporizador"` a `AmbientScreen`.
   - **Esfuerzo**: bajo
   - **Revisores**: A11y

8. **Contexto en `GoalRing` y `MasterySummary`, e integración visual de `☰` y la repisa**
   - **Severidad**: 🟢 Menor
   - **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), [screens/es_1_timer.png](screens/es_1_timer.png), [screens/es_4_table.png](screens/es_4_table.png), [code/ui/main/MainScreen.kt:872-882,1439-1474](code/ui/main/MainScreen.kt#L872-L1474), [code/ui/components/VesselShelf.kt:80](code/ui/components/VesselShelf.kt#L80), [code/ui/lab/LabScreen.kt:727](code/ui/lab/LabScreen.kt#L727).
   - **Cambio concreto**: añadir etiqueta mínima `"Hoy"` / `"Sem."` bajo `GoalRing`; hacer tocable `MasterySummary` para mostrar los umbrales (5/10/15 y 2/4/6 en sintéticos); cambiar `☰` a `FilledTonalIconButton` de `56.dp` y reemplazar `#5D4037` en `VesselShelf` por `outlineVariant`.
   - **Esfuerzo**: bajo
   - **Revisores**: UX, UI

---

## 5. Los 3 cambios que más mejorarían la experiencia (si solo se pudieran hacer 3)

1. **Hacer operable la Tabla Periódica en vertical (`PeriodicTableGrid` + vista "Lista / Buscar")**: es el bloqueador unánime de los tres revisores (`UI`, `UX`, `A11y`). Pasar de casillas fijas de `~19.6 dp` a un modo ampliable o vista alternativa en lista con objetivos `≥ 48 dp` y contraste `≥ 4.5:1` en elementos sin descubrir desbloquea la mecánica central de colección para cualquier persona en orientación vertical.
2. **Pedir confirmación al detener o saltar un pomodoro activo (`LabDock`)**: con un esfuerzo mínimo evita el fallo más destructivo del uso diario —perder un plan entero o un pomodoro casi completado (junto con su racha y elemento) por un toque accidental a `8.dp` del botón de pausa.
3. **Corregir la burbuja de elementos ganados (`ElementBubble`) y no dispararla al restaurar respaldos**: resuelve simultáneamente un bloqueador de accesibilidad (WCAG 2.5.7, hoy solo descartable por arrastre), el solapamiento grave sobre `Ca` y el vaso (especialmente con letra grande) y la cifra engañosa `¡512 elementos nuevos!` que aparece al recuperar un respaldo.
