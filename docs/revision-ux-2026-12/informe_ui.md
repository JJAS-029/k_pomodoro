# Revisión de UI Visual — Lab Pomodoro

### 1. Casillas táctiles y tipografía por debajo del mínimo operable en la Tabla Periódica vertical
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `screens/es_4_table.png`, `screens/en_4_table.png` (rejilla central de 18 columnas); `code/ui/lab/LabScreen.kt:435-469`, `code/ui/components/ElementTile.kt:220-235`
- **Problema**: Encajar las 18 columnas en el ancho vertical del teléfono (~388 dp disponibles tras el margen horizontal de `12.dp`) deja cada casilla en ~19.6 × 19.6 dp (menos de la mitad del mínimo de 48 dp de Material 3) y los símbolos en ~8.8 sp. Además, los elementos no descubiertos (`Tc`, `Pm`, `Rf–Og`, `Np–Lr`) renderizan su texto a `alpha = 0.35f` sobre fondo oscuro con contraste muy bajo, y los marcadores del bloque f (periodos 6 y 7, grupo 3) son círculos de ~6.5 dp sin referencia numérica. Dificulta tocar un elemento específico y leer la tabla a cualquier usuario en orientación vertical.
- **Recomendación**: Añadir desplazamiento horizontal (`horizontalScroll`) o gesto de zoom/paneo (`transformable`) en `PeriodicTableGrid` con un tamaño mínimo de casilla de `36.dp`–`44.dp` (o ofrecer una vista compacta con acceso directo a vista ampliada/lista). Aumentar la opacidad del símbolo no descubierto en `ElementTile.kt:220` de `0.35f` a `0.55f` y reemplazar los puntos de `FBlockMarker` (`LabScreen.kt:474-485`) por etiquetas compactas `57–71` y `89–103`.
- **Esfuerzo estimado**: medio

---

### 2. Colisión del contador `+511` sobre `Ca` y solapamiento de la burbuja de elementos nuevos sobre el vaso
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/10_inicio_reposo.png`, `screens/17_modo_claro.png`, `screens/19_letra_grande_130.png` (cuadrante superior derecho); `code/ui/main/ElementBubble.kt:133-171`
- **Problema**: El contador `+511` se ubica en `Alignment.TopEnd` dentro del mismo `Box` de `76.dp` que contiene la ficha `Ca` (`44.dp`). Al 100 % pisa la esquina superior derecha de la ficha y con texto al 130 % (`screens/19_letra_grande_130.png`) tapa la letra `a` de `Ca`. Además, la pastilla inferior `¡512 elementos nuevos!` se superpone al borde superior derecho del vaso de precipitados, mezclándose con la ilustración. Afecta a usuarios que restauran respaldos o acumulan descubrimientos y a quienes usan fuente ampliada.
- **Recomendación**: Envolver la esfera en un `BadgedBox` de Material 3 para que el contador sobresalga del borde sin tapar `ElementTile` (retirando el recorte `clip(CircleShape)` del contenedor exterior del badge) y abreviar cifras altas a `99+`. Reubicar el aviso `¡N elementos nuevos!` fuera de la silueta del vaso (por ejemplo, como un chip o píldora compacta alineada en la franja superior a la altura de `GoalRing`, reduciendo la esfera a `56.dp`).
- **Esfuerzo estimado**: bajo

---

### 3. Recorte abrupto de contenido desplazable en el menú y en listas horizontales
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/12_menu_abajo.png` (encabezado `Este plan` cortado horizontalmente bajo el asa); `screens/10_inicio_reposo.png` y `screens/17_modo_claro.png` (cuarto chip cortado en `Re`); `screens/19_letra_grande_130.png` (tercer chip cortado en `Thesi`); `screens/es_3_plan.png` y `screens/en_3_plan.png` (botón `+ Guardar` cortado mostrando solo `+` y última etiqueta cortada en `Reading`); `screens/es_1_timer.png` y `screens/en_1_timer.png` (matraz derecho cortado en la repisa); `code/ui/main/MainScreen.kt:630, 894-901, 1296, 1366`, `code/ui/main/TagPicker.kt:64-66`, `code/ui/components/VesselShelf.kt:61-65`
- **Problema**: Las listas horizontales (`TagChips`, `TemplateRow`, `VesselShelf`) se colocan dentro de un `Column` con `padding(horizontal = 24.dp)`, lo que guillotina los elementos en una línea invisible a `24.dp` del borde de la pantalla en lugar de sangrar de borde a borde. En `screens/12_menu_abajo.png`, el `Column` con `verticalScroll` del menú recorta por la mitad los glifos de `Este plan` justo debajo del indicador de arrastre. Oculta la capacidad de desplazamiento y da apariencia de desbordamiento roto.
- **Recomendación**: Quitar el `padding(horizontal = 24.dp)` del `Column` contenedor en `MainContent` y `PlanEditorSheet` (aplicándolo a los bloques no desplazables) y dar `Modifier.fillMaxWidth()` con `contentPadding = PaddingValues(horizontal = 24.dp)` (o `Spacer(24.dp)` en los extremos de `Row`) a `TagChips`, `TemplateRow` y `VesselShelf`. En `LabMenu` (`MainScreen.kt:894-899`), añadir un encabezado fijo o `padding(top = 8.dp)` sobre el área desplazable con recorte limpio al entrar en scroll.
- **Esfuerzo estimado**: bajo

---

### 4. Uso de `surfaceVariant` en lugar de `surfaceContainer*` y radios de esquina desconectados de `LabShapes`
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_4_table.png`, `screens/en_4_table.png` (3 tarjetas KPI); `screens/es_5_element.png`, `screens/en_5_element.png` (tarjetas Descubierto, Propiedades y En tus recipientes); `screens/es_7_stats.png`, `screens/en_7_stats.png` (4 tarjetas KPI); `code/ui/theme/Theme.kt:40-53, 90-96`, `code/ui/lab/LabScreen.kt:356-357, 647-648, 793-794, 831-832`, `code/ui/stats/StatsScreen.kt:250`
- **Problema**: `Theme.kt` define la escala tonal `surfaceContainerLowest`–`Highest` (`#0A1008` a `#323630`) y `LabShapes` (`12.dp`, `20.dp`, `28.dp`), pero las tarjetas usan `surfaceVariant` (`#41493E`, igual a `outlineVariant`) y radios fijos (`16.dp` o `24.dp`). En modo oscuro, `#41493E` es demasiado claro para contenedores pasivos: en `screens/es_5_element.png` reduce el contraste de las etiquetas en `onSurfaceVariant` (`#C0C9BC`) dentro de las tarjetas, y en `screens/es_4_table.png` y `screens/es_7_stats.png` las tarjetas KPI pesan más visualmente que la tabla periódica y las gráficas.
- **Recomendación**: Sustituir `MaterialTheme.colorScheme.surfaceVariant` por `surfaceContainerHigh` (`#272B26`) en las tarjetas sobre fondo `background` (`StatCard`, `Tile`) y por `surfaceContainerHighest` (`#323630`) en tarjetas dentro de `ModalBottomSheet` (`DiscoveryCard`, `PropertiesCard`, tarjeta de recipiente). Reemplazar los `RoundedCornerShape(16.dp)` hardcodeados por `MaterialTheme.shapes.medium` (`20.dp`) para respetar la escala Expressive definida en `Theme.kt`.
- **Esfuerzo estimado**: bajo

---

### 5. Acumulación de seis botones `Filled` (`primary`) simultáneos en la hoja del Sintetizador
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_6_synth.png`, `screens/en_6_synth.png` (hoja "Fabricar tecnecio" / "Make technetium", columna derecha); `code/ui/lab/LabScreen.kt:986`
- **Problema**: Presentar seis botones `Button` rellenos con `colorScheme.primary` en columna contraviene la jerarquía de énfasis de Material 3, donde el botón `Filled` se reserva para una única acción primaria por pantalla o hoja. El bloque verde satura la mitad derecha y resta protagonismo a las ecuaciones químicas y cantidades disponibles (`×24`, `×17`).
- **Recomendación**: Cambiar `Button` por `FilledTonalButton` en `RecipeRow` (`LabScreen.kt:986`). Si se quiere guiar al usuario hacia la receta más conveniente (por ejemplo, la que usa los elementos con más repetidos), mantener `Button` únicamente en esa primera fila o añadirle un rótulo breve de recomendación.
- **Esfuerzo estimado**: bajo

---

### 6. Alturas desiguales en las tarjetas KPI de la cuadrícula 2×2 de Estadísticas
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/en_7_stats.png` (fila inferior de tarjetas: `100% finished without skipping` frente a `19 days streak`); `code/ui/stats/StatsScreen.kt:207-220, 249-256`
- **Problema**: Cada `Tile` dentro de los `Row` de `Summary` ajusta su altura de manera independiente. Cuando la descripción izquierda ocupa dos líneas (`finished without skipping`) y la derecha solo una (`streak`), la tarjeta derecha queda visiblemente más corta, dejando un escalón asimétrico. El mismo desajuste aparece en español al aumentar el tamaño de letra del sistema.
- **Recomendación**: Añadir `Modifier.height(IntrinsicSize.Min)` a ambos `Row` en `Summary` (`StatsScreen.kt:208, 213`) y pasar `Modifier.weight(1f).fillMaxHeight()` a cada `Tile`.
- **Esfuerzo estimado**: bajo

---

### 7. Colisión horizontal de títulos en la cuadrícula de Medallas de 4 columnas
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_9_medals.png`, `screens/en_9_medals.png` (primera fila: `Koala aprendiz` tocándose con `Koala constante`); `code/ui/medals/MedalViews.kt:362-392`
- **Problema**: `MedalGrid` divide el ancho en 4 columnas sin separación horizontal (`Arrangement.spacedBy` ausente en el `Row` de `MedalViews.kt:363`) ni padding horizontal interno en cada columna, y el texto no declara `overflow = TextOverflow.Ellipsis`. En español los nombres de celdas contiguas se pegan entre sí (`Koala aprendiz Koala constante`) y se vuelven difíciles de distinguir.
- **Recomendación**: Añadir `horizontalArrangement = Arrangement.spacedBy(8.dp)` en el `Row` (`MedalViews.kt:363`), `padding(horizontal = 2.dp, vertical = 4.dp)` en cada celda y `overflow = TextOverflow.Ellipsis` en el `Text` (`MedalViews.kt:381-388`). Reducir a 3 columnas (`COLUMNS = 3`) cuando el ancho disponible sea `< 380.dp` o `fontScale > 1.15f`.
- **Esfuerzo estimado**: bajo

---

### 8. Inconsistencia en controles de selección y falso affordance en los contadores de Medallas
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_9_medals.png`, `screens/en_9_medals.png` (píldoras `1 Oro`, `3 Plata`, `5 Bronce` sobre `Todas (17)`, `Ganadas (9)`, `En curso (8)`), frente a `screens/es_7_stats.png` (`ConnectedChoice`), `screens/10_inicio_reposo.png` (`TagChip`) y `screens/es_4_table.png` (`MasterySummary`); `code/ui/medals/MedalViews.kt:301-352`, `code/ui/main/TagPicker.kt:108-132`, `code/ui/lab/LabScreen.kt:727-748`
- **Problema**: En Medallas, los indicadores estáticos `1 Oro`, `3 Plata`, `5 Bronce` tienen exactamente la misma forma de cápsula con borde y punto de color que los chips interactivos `TagChip`, creando un falso affordance justo encima de tres `FilterChip` rectangulares reales. Además, en la pestaña contigua de la misma pantalla (`Tu progreso › Estadísticas`), un filtro excluyente de 3 opciones usa `ConnectedChoice` (M3 Expressive), mientras que Medallas usa `FilterChip` sueltos; y el orden de metales está invertido frente a Laboratorio (`Oro → Plata → Bronce` con círculos rellenos en `es_9_medals.png` vs. `Bronce → Plata → Oro` con cuadrados huecos en `es_4_table.png`).
- **Recomendación**: Retirar el borde de píldora a `1 Oro · 3 Plata · 5 Bronce` para mostrarlos como resumen tipográfico con el mismo formato y orden que `MasterySummary` (`Bronce · Plata · Oro`), o volverlos filtros funcionales. Sustituir los tres `FilterChip` de `MedalHeader` (`MedalViews.kt:328-352`) por `ConnectedChoice` para igualar el patrón de `StatsScreen`, y migrar `TagChip` (`TagPicker.kt:108`) a `FilterChip` de Material 3.
- **Esfuerzo estimado**: medio

---

### 9. Partículas de nieve invaden textos, se confunden con los puntos de progreso y desaparecen en modo claro
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/19_letra_grande_130.png` (copos cruzando `Sin etiqueta`, `Toca para ajustar este plan` y `☰`), `screens/es_1_timer.png` (copo sobre la `T` de `Trabajo` y junto a los 5 puntos de avance del plan), `screens/en_1_timer.png`, `screens/10_inicio_reposo.png`, `screens/17_modo_claro.png`; `code/ui/components/SeasonalBackdrop.kt:47`, `code/ui/main/MainScreen.kt:540`
- **Problema**: `SeasonalBackdrop` dibuja 26 círculos blancos con opacidad de hasta `0.70f` (`0.5f * 1.4f`) en todo el alto de la pantalla. Al pasar por detrás de textos y de chips sin fondo (`Color.Transparent`), ensucian la lectura y en `screens/es_1_timer.png` se confunden visualmente con los puntos de progreso del temporizador. En modo claro (`screens/17_modo_claro.png`), los copos blancos sobre `#F6FBF4` son prácticamente invisibles.
- **Recomendación**: Limitar las partículas al tercio/mitad superior (zona del vaso) mediante un desvanecimiento vertical antes de la altura del texto, bajar la opacidad máxima en oscuro a `0.25f` y en modo claro (`colorScheme.isLight`) pintar los copos con `colorScheme.primary.copy(alpha = 0.22f)` o `#8FA39A` al `0.30f`.
- **Esfuerzo estimado**: bajo

---

### 10. Colores hardcodeados fuera del esquema tonal de Material 3 y choque cromático en modo claro
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/es_9_medals.png`, `screens/en_9_medals.png` (arcos y badges `63%`, `19%` en índigo); `screens/es_4_table.png`, `screens/en_4_table.png` (barras "Siguiente básico" y "Siguiente raro"); `screens/17_modo_claro.png` (líquido verde neón frente al botón verde bosque); `code/ui/medals/MedalViews.kt:118-119, 162-167`, `code/ui/lab/LabScreen.kt:377-378`, `code/ui/main/MainScreen.kt:1444`
- **Problema**: Varios acentos ignoran la paleta tonal del tema (y el color dinámico de Material You): el índigo `#6366F1`/`#818CF8` de las medallas en progreso no existe en ningún otro lugar de la app; las barras de Laboratorio fijan `#80CBC4` y `#CE93D8`; y tanto el líquido en reposo como `GoalRing` al completarse (`MainScreen.kt:1444`) fijan `#39FF14`. En `screens/17_modo_claro.png`, el neón fosforescente del vaso choca con el verde bosque sobrio `#2F6B23` del botón `Iniciar` y pierde contraste si aparece en `GoalRing` sobre `#F6FBF4`.
- **Recomendación**: Usar `MaterialTheme.colorScheme.tertiary` (cian `#72D5E5` / `#006875`) para los arcos de medallas bloqueadas y la barra "Siguiente raro", y `colorScheme.primary` para "Siguiente básico" y `GoalRing` completado. En modo claro, ajustar el líquido en reposo a un verde orgánico coherente con `LabLightScheme` (p. ej. `#34A853` o `lerp(colorScheme.primary, Color(0xFF4CAF50), 0.55f)`).
- **Esfuerzo estimado**: bajo

---

### 11. Encabezados inconsistentes entre pantallas y uso de emojis del sistema en la pantalla Pro
- **Severidad**: 🟡 Mayor
- **Dónde**: `screens/14_pro.png` (título `Lab Pomodoro Pro ✓` en gris apagado y 7 emojis `🌙 🎧 🎨 ✨ 🔍 📄 🚫`), `screens/15_guia.png` (`Cómo funciona` en tamaño menor), frente a `screens/13_configuracion.png`, `screens/es_4_table.png`, `screens/es_7_stats.png`, `screens/16_estudiar_con_amigos.png`; `code/ui/pro/ProScreen.kt:115-123, 144-149`, `code/ui/guide/GuideScreen.kt:112-116`, `code/ui/settings/SettingsScreen.kt:293-305`
- **Problema**: La pantalla Pro usa emojis del sistema de estilos dispares (con `🎧` y `🔍` en bajo contraste sobre fondo oscuro) cuando la app ya posee iconos vectoriales monocromáticos de Material (`ic_moon`, `ic_headphones`, etc.), y pinta su título con `colorScheme.secondary` (`#BACBB4`) en vez de `colorScheme.primary` (`#98D686`) como todas las demás pantallas. `GuideScreen` usa `headlineSmall` en lugar de `headlineMedium`. Además, todas las pantallas secundarias reemplazan `TopAppBar` de M3 por un `Row` manual con un `TextButton` de texto `Listo` a la derecha, y en `13_configuracion.png` los iconos de `ListItem` usan `primary` mientras que en `11_menu.png` usan `onSurfaceVariant`.
- **Recomendación**: Sustituir los emojis de `BENEFITS` (`ProScreen.kt:115-123`) por `Icon` vectoriales de `24.dp` con `tint = MaterialTheme.colorScheme.primary`, cambiar el título de `ProScreen` a `colorScheme.primary` y unificar el encabezado en un componente compartido basado en `TopAppBar` de Material 3 (mismo tamaño tipográfico, color y botón de cierre/atrás). Unificar el tinte de iconos en `ListItem` entre Menú y Configuración.
- **Esfuerzo estimado**: medio

---

### 12. Desalineación de columnas entre tarjetas de la ficha del elemento y etiqueta "Raro" con apariencia de enlace
- **Severidad**: 🟢 Menor
- **Dónde**: `screens/es_5_element.png`, `screens/en_5_element.png` (tarjetas "Descubierto" y "Propiedades", y texto `Raro` / `Rare` junto al retrato de `Au`); `code/ui/lab/LabScreen.kt:627, 837, 876`
- **Problema**: `DiscoveryCard` asigna `labelWidth = 120.dp` (`LabScreen.kt:876`) y `PropertiesCard` asigna `150.dp` (`LabScreen.kt:837`), generando un desplazamiento de `30.dp` entre las columnas de valores de dos tarjetas consecutivas. Por otro lado, `Raro` / `Rare` se dibuja como texto plano en el azul de "Metal de transición" (`LabScreen.kt:627`), pareciendo un enlace clicable y chocando con el tono dorado de la ficha `Au` a su izquierda.
- **Recomendación**: Unificar `labelWidth = 148.dp` en `DiscoveryCard` y `PropertiesCard` para alinear verticalmente todos los valores. Mostrar la rareza dentro de una insignia tonal compacta (`Surface` con `RoundedCornerShape(8.dp)`, `colorScheme.secondaryContainer` y `onSecondaryContainer`, padding `horizontal = 8.dp, vertical = 2.dp`) en lugar de texto azul sin contenedor.
- **Esfuerzo estimado**: bajo

---

### 13. Fricciones de integración visual en la pantalla del temporizador (`☰` aislado, repisa marrón y choque de color en el nombre del elemento)
- **Severidad**: 🟢 Menor
- **Dónde**: `screens/10_inicio_reposo.png`, `screens/17_modo_claro.png`, `screens/es_1_timer.png`, `screens/en_1_timer.png` (encabezado del elemento, repisa y dock inferior); `code/ui/main/MainScreen.kt:872-882, 1070-1080`, `code/ui/components/VesselShelf.kt:74-81`
- **Problema**: En el dock inferior, el botón `☰` es un `IconButton` transparente al lado de botones `Filled`/`FilledTonal` de `56.dp`, descompensando el equilibrio de pesos de la barra. En `VesselShelf`, la tabla se dibuja como un rectángulo marrón plano (`#5D4037`), ajeno a la paleta tonal verde-oscura y al estilo metálico/vítreo del mechero. Y en `screens/es_1_timer.png` (`Trabajo · Praseodimio` verde junto a la ficha `Pr` magenta) y `screens/en_1_timer.png` (`Focus · Neodymium` lila junto a `Nd` magenta), dos colores saturados distintos compiten en la misma línea.
- **Recomendación**: Cambiar `☰` (`MainScreen.kt:872`) a `FilledTonalIconButton` (o `OutlinedIconButton` con borde `outlineVariant`) de `56.dp`. Reemplazar `#5D4037` en `VesselShelf.kt:80` por `MaterialTheme.colorScheme.outlineVariant` con un sutil brillo superior metálico. Pintar `Trabajo · Praseodimio` en `onSurface` y dejar la casilla `ElementTile` como único acento cromático de esa línea.
- **Esfuerzo estimado**: bajo

---

### 14. Gráficas de barras sin escala de referencia y bajo contraste del nivel 0 en el mapa de calor anual
- **Severidad**: 🟢 Menor
- **Dónde**: `screens/es_7_stats.png`, `screens/en_7_stats.png` (gráficas "Por día" y "Qué días te concentras más"); `screens/es_8_year.png`, `screens/en_8_year.png` ("Tu año"); `code/ui/stats/BarChart.kt:70-108`, `code/ui/stats/StatsScreen.kt:466-469`
- **Problema**: Las gráficas de barras carecen de líneas guía horizontales y de referencia del eje Y, por lo que no se puede estimar la magnitud de las barras no seleccionadas ni distinguir de un vistazo por qué dos gráficas de 7 días consecutivas muestran proporciones diferentes. En "Tu año", el nivel 0 (sin enfoque) usa `surfaceVariant` (`#41493E`), demasiado próximo en luminancia al nivel 1 (`primary` al `30 %`), y no hay leyenda de escala ni indicio de desplazamiento horizontal hacia meses previos.
- **Recomendación**: Añadir 2 líneas guía horizontales (`outlineVariant.copy(alpha = 0.35f)`) con una etiqueta discreta del pico máximo en `BarChart`. En `YearHeatmapView` (`StatsScreen.kt:467`), cambiar el color de nivel 0 a `surfaceContainerHigh` (`#272B26`) para separarlo del nivel 1 y agregar debajo una leyenda compacta ("Menos [5 cuadros] Más").
- **Esfuerzo estimado**: bajo

---

### 15. Bajo affordance en el bloque editable del plan en inicio y desalineación de puntos en la Guía
- **Severidad**: 🟢 Menor
- **Dónde**: `screens/10_inicio_reposo.png`, `screens/17_modo_claro.png`, `screens/19_letra_grande_130.png` (bloque `25:00` y `Toca para ajustar este plan`); `screens/15_guia.png` (indicador de 7 puntos abajo a la izquierda); `screens/16_estudiar_con_amigos.png` (estado sin sesión); `code/ui/main/MainScreen.kt:1013-1052`, `code/ui/guide/GuideScreen.kt:133-143`, `code/ui/room/StudyRoomScreen.kt:117-121`
- **Problema**: En la pantalla de inicio, el área clicable para editar el plan carece de contenedor, borde o icono de edición y depende de un texto tenue (`alpha = 0.7f`), mientras el saludo decorativo superior usa `bodyLarge` con mayor tamaño y peso visual que el resumen del plan; con letra grande (`19_letra_grande_130.png`) el saludo salta a dos líneas y reduce el espacio del vaso. En `screens/15_guia.png`, el `Row` de los 7 puntos de página no tiene `verticalAlignment = Alignment.CenterVertically`, dejando los 6 puntos inactivos (`7.dp`) alineados hacia arriba respecto al punto activo (`10.dp`). En `screens/16_estudiar_con_amigos.png`, el botón `Entrar con Google` queda flotando a la izquierda con ~70 % de pantalla vacía.
- **Recomendación**: En `IdlePanel`, bajar el saludo a `bodyMedium` (`maxLines = 1`) y convertir `Toca para ajustar este plan` en un `AssistChip` o `TextButton` compacto con icono de ajuste (`ic_tune` de `16.dp`) y color `primary`. En `GuideScreen.kt:133`, agregar `verticalAlignment = Alignment.CenterVertically` al `Row` de los puntos. En `StudyRoomScreen.kt:117-121`, envolver el estado `SignedOut` en una tarjeta tonal (`surfaceContainerHigh`, `padding(20.dp)`) con el botón `Entrar con Google` a `fillMaxWidth()`.
- **Esfuerzo estimado**: bajo

---

## Lo que conviene conservar

- **Combinación tipográfica `JetBrainsMono` + `SpaceGrotesk`** (`screens/10_inicio_reposo.png`, `screens/es_1_timer.png`, `code/ui/theme/Type.kt:21-38`): los dígitos monoespaciados de `64.sp` evitan saltos horizontales al descontar segundos y separan con claridad la cifra principal del texto descriptivo al mirar el teléfono de reojo sobre la mesa.
- **Paleta base dual en modo oscuro (`#10140E`) y claro (`#F6FBF4`)** (`screens/10_inicio_reposo.png`, `screens/17_modo_claro.png`, `screens/18_menu_claro.png`, `code/ui/theme/Theme.kt:23-87`): los fondos tintados en verde y los tonos de texto (`#DFE4DD` y `#191D18`) mantienen alto contraste de lectura y continuidad de marca entre ambos modos.
- **Uso funcional de componentes Material 3 Expressive vinculados al estado** (`screens/es_1_timer.png`, `screens/es_7_stats.png`, `code/ui/main/MainScreen.kt:825-846, 1455`, `code/ui/components/ConnectedChoice.kt:25-54`): el `ToggleButton` que cambia de forma al pausar/reanudar, los indicadores ondulados (`CircularWavyProgressIndicator` y `LinearWavyProgressIndicator`) coherentes con la temática del líquido y `ConnectedChoice` para rangos de tiempo comunican estado y selección sin depender únicamente del color.
