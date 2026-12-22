# Auditoría de diseño adaptable — Lab Pomodoro 1.12

## Hallazgos

### 1. Botón «Restaurar de archivo» partido letra por letra en columna vertical
- **Severidad**: 🔴 Bloqueador
- **Configuración**: letra200 / chico
- **Dónde**: `screens/letra200/05_ajustes_Cuenta_y_datos_1.png` (mitad inferior derecha), `screens/letra200/05_ajustes_Cuenta_y_datos_2.png` (mitad superior derecha), `screens/chico/05_ajustes_Cuenta_y_datos_0.png` (parte inferior); `code/ui/settings/SettingsScreen.kt:247-250` (mismo patrón de `Row` sin envoltura en `code/ui/settings/CloudBackupSection.kt:145-151` y `code/ui/main/MainScreen.kt:1557-1560`, sin verificar en captura).
- **Problema**: `Guardar en archivo` y `Restaurar de archivo` comparten un `Row` fijo. Con letra al 200 %, el primer botón consume casi todo el ancho y comprime al segundo contra el borde derecho hasta partir su texto letra por letra (`R / e / s / t / a / u / r / a / r / d / e / a / r / c / h / iv / o`) a lo largo de más de una pantalla, dejándolo ilegible. En `chico` (360 dp) ya genera dos botones hermanos de alturas distintas (1 línea frente a 2).
- **Recomendación**: Reemplazar `Row` por `FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp))` en `DataSection` (`SettingsScreen.kt:247`), y aplicar el mismo cambio a `CloudBackupSection.kt:145` y `MainScreen.kt:1557`.
- **Esfuerzo estimado**: bajo

### 2. Barra inferior flotante (`LabDock`) superpuesta sobre los chips de etiquetas en inicio
- **Severidad**: 🔴 Bloqueador
- **Configuración**: letra200
- **Dónde**: `screens/letra200/01_inicio.png` (franja inferior); `code/ui/main/MainScreen.kt:681-695` y `790-796`.
- **Problema**: `LabDock` («Iniciar» + botón de menú) se superpone en el `Box` raíz sobre la columna desplazable. Con letra al 200 %, antes de desplazar, el dock tapa casi por completo la fila de etiquetas (`Química` y `Tesis` apenas asoman detrás y a la derecha del botón de menú), generando solapamiento visual e impidiendo distinguir o tocar las etiquetas sin advertir que la pantalla admite desplazamiento.
- **Recomendación**: Cuando `scrolls` sea `true` (`MainScreen.kt:591`), estructurar la pantalla vertical como un `Column` donde la zona desplazable use `Modifier.weight(1f)` y `LabDock` viva debajo (con `HorizontalDivider` o fondo `MaterialTheme.colorScheme.background`), en lugar de superponerlo flotante sobre el contenido.
- **Esfuerzo estimado**: bajo

### 3. Fila de «Maestría» colapsada con caracteres encimados e ilegibles en «Oro»
- **Severidad**: 🔴 Bloqueador
- **Configuración**: letra200
- **Dónde**: `screens/letra200/09_lab_0.png` (franja media horizontal «Maestría»); `code/ui/lab/LabScreen.kt:901-906`.
- **Problema**: `MasterySummary` coloca el título y los tres contadores (`0 Bronce`, `30 Plata`, `0 Oro`) en un único `Row` con `spacedBy(16.dp)`. Al 200 %, `Plata` se parte en `Pla / ta` y `0 Oro` queda aplastado contra el borde derecho (`O`, `0` y `o` superpuestos en ~1 carácter de ancho), volviendo ilegible el dato.
- **Recomendación**: Cambiar el `Row` de `MasterySummary` (`LabScreen.kt:901`) por `FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp))`, manteniendo cada `MasteryCount` como unidad inseparable (`softWrap = false`).
- **Esfuerzo estimado**: bajo

### 4. Eje horizontal de horas truncado a valores erróneos (`0`, `6`, `1`, `1`)
- **Severidad**: 🔴 Bloqueador
- **Configuración**: letra200 / chico
- **Dónde**: `screens/letra200/06_stats_2.png` y `screens/chico/06_stats_2.png` (eje X de «A qué hora rindes más»); `code/ui/stats/BarChart.kt:154-169` y `code/ui/stats/StatsScreen.kt:364`.
- **Problema**: `BarChart` restringe cada etiqueta del eje al ancho de una sola barra (`Box(Modifier.weight(1f))`, `maxLines = 1`). Con 24 barras, cada ranura mide ~13–15 dp: en `chico` se recorta silenciosamente la unidad `h` (`0`, `6`, `12`, `18` frente a `0 h`, `6 h`, `12 h`, `18 h` en `screens/tableta/06_stats_1.png`), y en `letra200` tanto `12 h` como `18 h` se truncan a `1`, dejando el eje de horas ilegible y engañoso.
- **Recomendación**: En `BarChart.kt:154-169`, sustituir el `Row` de 24 cajas `weight(1f)` por un `Layout` personalizado (o `drawText` con `TextMeasurer` en un `Canvas` inferior) que mida cada etiqueta no vacía con su ancho intrínseco y la centre sobre la coordenada `x` de su barra (acotada a `0..(width - labelWidth)`).
- **Esfuerzo estimado**: medio

### 5. Pestañas (`PrimaryTabRow`) partidas a mitad de palabra en Laboratorio y Tu progreso
- **Severidad**: 🟡 Mayor
- **Configuración**: letra200 / chico
- **Dónde**: `screens/letra200/06_stats_0.png`, `07_medallas_0.png`, `08_liga_0.png` (`Estadí / sticas`, `Medall / as`); `screens/chico/06_stats_0.png`, `07_medallas_0.png`, `08_liga_0.png` (`Estadístic / as`); `screens/letra200/09_lab_0..3.png`, `11_sintetizador_0..2.png`, `12_cristaleria_0..2.png` (`Tabla / periódic / a`, `Sintetiz / ador`, `Cristale / ría`); `code/ui/stats/StatsScreen.kt:158-162` y `code/ui/lab/LabScreen.kt:270-274`.
- **Problema**: `PrimaryTabRow` divide el ancho en tres columnas iguales. Incluso al 100 % en `chico`, `Estadísticas` se parte dejando `as` huérfano; al 200 % se rompen cinco de las seis pestañas entre ambas pantallas, y en Laboratorio la cabecera fija más tres líneas de pestañas consumen casi un tercio de la altura útil de pantalla.
- **Recomendación**: Usar `PrimaryScrollableTabRow` cuando `LocalDensity.current.fontScale > 1.15f` o el ancho disponible sea `< 400.dp` (con `maxLines = 1, softWrap = false` en cada `Tab`), manteniendo `PrimaryTabRow` cuando las tres etiquetas quepan en una línea.
- **Esfuerzo estimado**: bajo

### 6. `ConnectedChoice` parte palabras con letras huérfanas y desnivela alturas entre opciones
- **Severidad**: 🟡 Mayor
- **Configuración**: letra200
- **Dónde**: `screens/letra200/09_lab_0.png`, `09_lab_1.png` (`Tabla | Ampliad / a | Lista`); `screens/letra200/07_medallas_1.png` (`Todas (17) | Ganada / s (9) | En / curso / (8)`); `code/ui/components/ConnectedChoice.kt:32-55`.
- **Problema**: Cada `ToggleButton` recibe `weight(1f)` sin igualar altura ni cambiar de disposición con letra grande. Al 200 %, `Ampliada` y `Ganadas` se parten con letras huérfanas y los botones con 2–3 líneas crecen en vertical por encima o por debajo de sus vecinos, rompiendo la alineación del control segmentado. (Las cinco opciones de hora del recordatorio en `code/ui/settings/SettingsScreen.kt:428` comparten este componente; no aparecen en captura por estar apagado el interruptor: sin verificar).
- **Recomendación**: En `ConnectedChoice.kt:32`, añadir `Modifier.height(IntrinsicSize.Min)` al `Row` y `Modifier.fillMaxHeight()` a cada `ToggleButton`; cuando `LocalDensity.current.fontScale >= 1.5f` y `options.size >= 3` (o las etiquetas no quepan sin partir palabra), renderizar las opciones en un `FlowRow` o `Column` con `FilterChip` o botones de ancho completo.
- **Esfuerzo estimado**: medio

### 7. `StepperRow` parte palabras y desalinea verticalmente los controles `− / +`
- **Severidad**: 🟡 Mayor
- **Configuración**: letra200
- **Dónde**: `screens/letra200/03_plan_0.png` (`Pomodor / o`), `03_plan_2.png` y `03_plan_3.png` (`(pomodoro / s)`), `screens/letra200/05_ajustes_Temporizador_0.png` (`Pomodor / o`), `05_ajustes_Temporizador_1.png` y `2.png` (`(pomodoro / s)`); `code/ui/settings/SettingsScreen.kt:687-724`.
- **Problema**: La etiqueta y el grupo `− valor +` compiten por una sola fila. Al 200 %, el bloque `− 25 min +` supera la mitad del ancho y comprime la etiqueta hasta romper `Pomodoro` y `(pomodoros)`. Además, al superar el texto del valor el `widthIn(min = 72.dp)`, los botones `−` quedan en zigzag vertical entre filas consecutivas.
- **Recomendación**: En `StepperRow` (`SettingsScreen.kt:695`), cuando `LocalDensity.current.fontScale > 1.3f`, cambiar a `Column`: mostrar la etiqueta a todo lo ancho arriba y la fila `− valor +` debajo (el mismo criterio que ya usa `FactRow` en `LabScreen.kt:1055`).
- **Esfuerzo estimado**: bajo

### 8. Botones apilados con 0 dp de separación vertical en Ajustes
- **Severidad**: 🟡 Mayor
- **Configuración**: letra200 / chico
- **Dónde**: `screens/letra200/05_ajustes_Apariencia_3.png` y `05_ajustes_Apariencia_4.png` (sección «Atajos», tres botones tocándose); `screens/letra200/05_ajustes_Cuenta_y_datos_4.png` y `screens/chico/05_ajustes_Cuenta_y_datos_2..4.png` (correo `ciencia.koala@gmail.com` pegado entre botones en «Acerca de»); `code/ui/settings/SettingsScreen.kt:565-573` y `808-812`.
- **Problema**: Los `OutlinedButton` de *Atajos* y los botones/correo de *Acerca de* están directamente en la `Column` sin `Spacer`. Al 100 % los separaba únicamente el relleno táctil implícito de 48 dp; al 200 %, los botones superan 48 dp de altura visual y sus bordes se tocan a 0 dp, dejando objetivos táctiles pegados.
- **Recomendación**: Agrupar los botones de *Atajos* (`SettingsScreen.kt:565-573`) en `Column(verticalArrangement = Arrangement.spacedBy(8.dp))` con `Spacer(Modifier.height(8.dp))` debajo del párrafo introductorio, y añadir `Spacer(Modifier.height(8.dp))` antes y después de `SUGGESTIONS_EMAIL` en `SettingsScreen.kt:808-810`.
- **Esfuerzo estimado**: bajo

### 9. Cuadrícula de Medallas fija en 4 columnas trunca 14 de 17 títulos al 200 % y 2 en pantalla chica
- **Severidad**: 🟡 Mayor
- **Configuración**: letra200 / chico
- **Dónde**: `screens/letra200/07_medallas_1.png`, `07_medallas_2.png` (`Koala apren...`, `Seman / a de ...`, etc.); `screens/chico/07_medallas_1.png`, `07_medallas_2.png` (`Koala investigad...`, `Koala coleccioni...`); `code/ui/medals/MedalViews.kt:373-445` y `548`.
- **Problema**: `COLUMNS = 4` es constante sin considerar ancho ni `fontScale`. En `letra200`, 14 de las 17 medallas quedan cortadas con `...`, `Semana` se parte como `Seman / a de ...` y los textos de columnas contiguas casi se tocan; en `chico` (360 dp) ya se truncan dos títulos y otros quedan muy próximos (`maratonista` / `madrugador`).
- **Recomendación**: En `MedalGrid` (`MedalViews.kt:373`), usar `BoxWithConstraints` y calcular las columnas según `maxWidth` y `LocalDensity.current.fontScale`: `2` si `fontScale >= 1.5f`, `3` si `maxWidth < 360.dp` o `fontScale > 1.15f`, y `4` en el resto.
- **Esfuerzo estimado**: bajo

### 10. Indicadores de página recortados (y punto activo partido por la mitad) en la barra inferior de la Guía
- **Severidad**: 🟡 Mayor
- **Configuración**: letra200
- **Dónde**: `screens/letra200/15_guia_2.png` a `screens/letra200/15_guia_6.png` (barra inferior, centro entre `Anterior` y `Siguiente`); `code/ui/guide/GuideScreen.kt:155-184`.
- **Problema**: En las páginas 2 a 6, el ancho de `Anterior` + `Siguiente` al 200 % deja menos espacio del necesario para los 7 puntos del indicador central: desaparecen los puntos 6 y 7 en páginas 2–5, y en `screens/letra200/15_guia_6.png` el 6.º punto (activo) queda partido por la mitad contra el borde izquierdo del botón `Siguiente`.
- **Recomendación**: En `GuideScreen.kt:155-184`, cuando `LocalDensity.current.fontScale >= 1.4f`, ubicar la fila de puntos centrada encima de la fila de botones `Anterior` / `Siguiente` (o mostrar un contador `"${pager.currentPage + 1}/${pages.size}"` en el centro).
- **Esfuerzo estimado**: bajo

### 11. Títulos truncados en `ScreenHeader` por restricción a una línea
- **Severidad**: 🟡 Mayor
- **Configuración**: letra200
- **Dónde**: `screens/letra200/13_pro_0..2.png` (`Lab Pomod...` junto al badge `Activo`), `screens/letra200/14_salas_0..1.png` (`Estudiar con amig...`); `code/ui/components/ScreenHeader.kt:48-55` y `code/ui/pro/ProScreen.kt:179-182`.
- **Problema**: `ScreenHeader` fija `maxLines = 1, overflow = TextOverflow.Ellipsis`. Al 200 %, desaparece «Pro» del título de `Lab Pomodoro Pro` al competir con `Activo`, y se trunca `Estudiar con amigos` aunque no tiene acciones a la derecha.
- **Recomendación**: En `ScreenHeader.kt:52`, permitir `maxLines = if (LocalDensity.current.fontScale > 1.3f) 2 else 1` y añadir `padding(vertical = 8.dp)` en el `Row` para mantener separación vertical si el título pasa a dos líneas.
- **Esfuerzo estimado**: bajo

### 12. Tarjetas de métricas con palabras partidas y alturas desiguales
- **Severidad**: 🟡 Mayor
- **Configuración**: letra200 / chico
- **Dónde**: `screens/letra200/09_lab_0.png` (`element / os`, `de / enfoqu / e` y 3.ª tarjeta más alta), `screens/chico/09_lab_0.png` (3.ª tarjeta más alta), `screens/letra200/06_stats_0.png` (`completado / s sin saltar`); `code/ui/lab/LabScreen.kt:397-435` y `code/ui/stats/StatsScreen.kt:235-287`.
- **Problema**: En Laboratorio, `Stats` agrupa 3 `StatCard` en un `Row` sin `IntrinsicSize.Min`: incluso en `chico` la 3.ª tarjeta queda más alta que las otras dos, y en `letra200` dos tarjetas parten palabras con letras huérfanas y desalinean notablemente la fila. En Estadísticas, la cuadrícula 2×2 iguala alturas, pero al 200 % parte `completados` dejando `s` huérfana.
- **Recomendación**: En `LabScreen.kt:398`, añadir `Modifier.height(IntrinsicSize.Min)` al `Row` y `Modifier.fillMaxHeight()` a cada `StatCard`; cuando `fontScale >= 1.5f`, mostrar las 3 tarjetas apiladas en `Column` (o en 2 filas: 2 arriba y 1 de ancho completo abajo). En `StatsScreen.kt:237`, pasar `Summary` a 1 columna cuando `fontScale >= 1.7f` (o activar `Hyphens.Auto` en `Tile`).
- **Esfuerzo estimado**: bajo

### 13. Etiquetas sin separación horizontal colisionan con su control derecho (`Switch`, «Escuchar» y Maestría)
- **Severidad**: 🟡 Mayor
- **Configuración**: letra200 / chico
- **Dónde**: `screens/chico/05_ajustes_Temporizador_3.png` (`Mantener la pantalla encendida` tocando el `Switch`), `screens/letra200/05_ajustes_Cuenta_y_datos_3.png` (`ciencia ficciónEscuchar` pegado sin hueco), `screens/letra200/10_ficha_0.png` (`Maestría: Plata` rozando `Obtenido 13 / veces`); `code/ui/settings/SettingsScreen.kt:737-753`, `SettingsScreen.kt:780-800` y `code/ui/lab/LabScreen.kt:932-941`.
- **Problema**: Tres filas basadas en `Row` + `Modifier.weight(1f)` carecen de separación horizontal antes del control derecho, provocando que el texto toque literalmente el `Switch`, la acción `Escuchar` o el contador de obtenciones (y en `10_ficha_0.png` que `veces` casi toque la barra ondulada inferior).
- **Recomendación**: Añadir `horizontalArrangement = Arrangement.spacedBy(12.dp)` en `SwitchRow` (`SettingsScreen.kt:737`) y en las filas de podcast (`SettingsScreen.kt:780`); en `MasteryProgress` (`LabScreen.kt:932`), añadir `spacedBy(8.dp)` y apilar `Obtenido N veces` en una segunda línea si `LocalDensity.current.fontScale > 1.3f`.
- **Esfuerzo estimado**: bajo

### 14. Nombre del elemento partido con letra huérfana («Hidrógen / o») en la cabecera de la ficha
- **Severidad**: 🟡 Mayor
- **Configuración**: letra200
- **Dónde**: `screens/letra200/10_ficha_0.png` (zona superior derecha junto a la ficha `H`); `code/ui/lab/LabScreen.kt:764-801`.
- **Problema**: `ElementDetail` coloca en un `Row` la tarjeta `ElementTile` escalada a `180.dp` (`120.dp * 1.5f`) junto al nombre en `headlineSmall` al 200 %, dejando menos de 170 dp para el texto. Incluso un nombre de 9 letras como `Hidrógeno` se parte en `Hidrógen / o`, y nombres más largos (`Rutherfordio`, `Darmstatio`) se romperán aún más.
- **Recomendación**: En `LabScreen.kt:764`, cuando `LocalDensity.current.fontScale > 1.3f`, apilar `ElementTile` (centrado, tamaño `120.dp`–`140.dp`) encima de la columna con el nombre, categoría y rareza.
- **Esfuerzo estimado**: bajo

### 15. Insignia «40%» dentro de `MedalBadge` escala al 200 % y tapa al koala
- **Severidad**: 🟡 Mayor
- **Configuración**: letra200
- **Dónde**: `screens/letra200/15_guia_7.png` (cuarta medalla en la fila inferior); `code/ui/medals/MedalViews.kt:175-189` y `code/ui/guide/GuideScreen.kt:406`.
- **Problema**: `MedalBadge` usa `.sp` (`(size.value * 0.16f).coerceIn(8f, 11f).sp`) para la píldora de porcentaje dentro de una medalla de tamaño fijo `48.dp`. Al 200 %, `40%` crece hasta cubrir casi todo el círculo interno y tapa por completo la ilustración del koala.
- **Recomendación**: En `MedalViews.kt:179`, expresar el tamaño en proporción fija a `size` mediante `with(LocalDensity.current) { (size * 0.18f).toSp() }` (igual que `ElementTile.kt:245`), o pasar `showPercent = false` en `GuideScreen.kt:406` y mostrar el porcentaje debajo.
- **Esfuerzo estimado**: bajo

### 16. Sintetizador y Cristalería desaprovechan más de la mitad del ancho en tableta
- **Severidad**: 🟡 Mayor
- **Configuración**: tableta
- **Dónde**: `screens/tableta/11_sintetizador_0..2.png` (mitad derecha vacía) y `screens/tableta/12_cristaleria_0..2.png` (tarjetas de ~1070 dp con ~60–65 % de vacío interior a la derecha); `code/ui/lab/LabScreen.kt:1113-1121` y `code/ui/lab/GlassShop.kt:86-147`.
- **Problema**: El Laboratorio expande su contenedor a `LAB_MAX_WIDTH = 1120.dp` en tableta, pero `CraftableGroup` limita el máximo a `5` columnas de `96.dp` (~512 dp totales), dejando vacío más del 50 % derecho y alargando el scroll. En `GlassShop`, las tarjetas siguen en una sola columna estirada a todo lo ancho con el contenido agrupado en el tercio izquierdo.
- **Recomendación**: En `LabScreen.kt:1115`, calcular `columns = ((maxWidth + gap) / (96.dp + gap)).toInt().coerceAtLeast(if (maxWidth < 360.dp) 4 else 5)`. En `GlassShop.kt:86`, limitar el listado a `readableWidth()` o disponer las `ShopCard` en una cuadrícula de 2 columnas cuando `maxWidth >= 700.dp`.
- **Esfuerzo estimado**: bajo

### 17. Pantalla principal en tableta: botón «Iniciar» sobredimensionado y mechero diminuto pegado al borde
- **Severidad**: 🟡 Mayor
- **Configuración**: tableta
- **Dónde**: `screens/tableta/01_inicio.png` (esquina inferior izquierda y franja inferior derecha); `code/ui/main/MainScreen.kt:621-627` y `698-704`.
- **Problema**: En disposición horizontal (`wide`), `BunsenBurner` mantiene un tamaño fijo de `120.dp × 60.dp` debajo de un recipiente de ~550 dp y queda pegado al borde inferior. A la derecha, `bottomArea` toma `fillMaxWidth(1f - WIDE_VESSEL_WEIGHT)` (~704 dp) sin límite máximo, estirando el botón `Iniciar` a más de 600 dp para una palabra y separándolo con un hueco vertical amplio del reloj y los chips.
- **Recomendación**: En `MainScreen.kt:698-704`, limitar `LabDock` con `widthIn(max = 420.dp)` centrado dentro de la columna derecha (o colocarlo debajo de `panelBlock` dentro de la columna centrada) y escalar `BunsenBurner` en proporción al ancho de la columna del recipiente con margen inferior explícito (`padding(bottom = 8.dp)`).
- **Esfuerzo estimado**: medio

### 18. Lista del menú cortada abruptamente sobre la sección fija «App» sin divisor
- **Severidad**: 🟢 Menor
- **Configuración**: letra200 / chico / tableta
- **Dónde**: `screens/letra200/02_menu_0.png` (`crear otros` cortado a ~2 dp sobre `App`), `screens/chico/02_menu_0.png` (`Cristalería` tocando `App`), `screens/tableta/02_menu_0.png` (borde superior de `Medallas` asomando sobre `App`); `code/ui/main/MainScreen.kt:1014-1037`.
- **Problema**: A diferencia de `PlanEditorSheet` (`MainScreen.kt:1583`), `LabMenu` no separa con un divisor la lista desplazable del bloque fijo `App`, generando cortes abruptos de texto/íconos justo encima del encabezado verde `App`.
- **Recomendación**: Insertar `HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)` entre el `Column` desplazable (`MainScreen.kt:1034`) y `MenuSection(stringResource(R.string.main_menu_section_app))` (`MainScreen.kt:1036`).
- **Esfuerzo estimado**: bajo

### 19. Resumen del plan alineado a la izquierda al envolver en dos líneas en inicio
- **Severidad**: 🟢 Menor
- **Configuración**: letra200
- **Dónde**: `screens/letra200/01_inicio.png` (debajo de `25:00`: `5 pomodoros · 2 h de / trabajo`); `code/ui/main/MainScreen.kt:1171-1179`.
- **Problema**: Los dos `Text` del resumen del plan dentro de `IdlePanel` omiten `textAlign = TextAlign.Center`, por lo que al saltar a dos líneas se alinean a la izquierda mientras el saludo, el reloj y el resto de controles están centrados.
- **Recomendación**: Añadir `textAlign = TextAlign.Center` a ambos `Text` en `MainScreen.kt:1171-1179`.
- **Esfuerzo estimado**: bajo

### 20. Fichas del Sintetizador demasiado chicas al 200 % y nombres diminutos en la tabla de tableta
- **Severidad**: 🟢 Menor
- **Configuración**: letra200 / tableta
- **Dónde**: `screens/letra200/11_sintetizador_0..2.png` (cuadrículas de 5 columnas) y `screens/tableta/09_lab_0..3.png` (celdas de la tabla de 18 columnas); `code/ui/lab/LabScreen.kt:1115` y `code/ui/components/ElementTile.kt:77, 268-274`.
- **Problema**: `ElementTile` calcula su tipografía a partir del tamaño `dp` de la casilla (sin `fontScale`). Al mantener `5` columnas en `letra200` (frente a `4` en `chico`), las fichas del Sintetizador miden ~66 dp y los nombres (`Rutherfordio`, `Roentgenio`) resultan diminutos para quien aumentó la letra al 200 %. En `tableta/09_lab`, las casillas de 18 columnas apenas superan `CARD_SIZE = 56.dp`, dibujando nombres largos pegados al borde lateral.
- **Recomendación**: En `LabScreen.kt:1115`, reducir a `3` columnas cuando `LocalDensity.current.fontScale >= 1.5f` para ampliar cada ficha (~110 dp). En `ElementTile.kt:77`, subir `CARD_SIZE` de `56.dp` a `64.dp` para que la tabla completa de 18 columnas muestre solo número, símbolo y cantidad sin nombres diminutos.
- **Esfuerzo estimado**: bajo

### 21. Íconos flotando a mitad de bloque y poco espacio entre beneficios multilínea en Pro
- **Severidad**: 🟢 Menor
- **Configuración**: letra200
- **Dónde**: `screens/letra200/13_pro_0..2.png` (tarjeta de beneficios); `code/ui/pro/ProScreen.kt:201-207`.
- **Problema**: Al 200 %, cada beneficio ocupa 3–5 líneas; como `Row` usa `verticalAlignment = Alignment.CenterVertically` y `padding(vertical = 6.dp)`, la separación entre ítems se confunde con el interlineado y cada ícono queda centrado a mitad del texto.
- **Recomendación**: Usar `verticalAlignment = Alignment.Top` en `ProScreen.kt:202` (con `padding(top = 4.dp)` en el `Icon`) e incrementar la separación vertical entre ítems a `10.dp` cuando `LocalDensity.current.fontScale > 1.3f`.
- **Esfuerzo estimado**: bajo

### 22. Relleno vertical apretado en chips al 200 % y en página 2 de la Guía en pantalla chica
- **Severidad**: 🟢 Menor
- **Configuración**: letra200 / chico
- **Dónde**: `screens/letra200/05_ajustes_Apariencia_1..2.png` (chips `Transparente`, `Ninguno`, `Azul (gas)`), `screens/letra200/03_plan_0.png` (chip `Rápido` con `1 h · 25/5 min` rozando la curva inferior), `screens/chico/15_guia_2.png` (última línea apoyada sobre el divisor inferior); `code/ui/settings/SettingsScreen.kt:869, 907`, `code/ui/main/MainScreen.kt:1625-1637` y `code/ui/guide/GuideScreen.kt:232, 239`.
- **Problema**: Al 200 %, los `FilterChip` de Apariencia dejan ~1–2 px bajo las descendentes (`p`, `g`, `j`), y el `CircleShape` de las plantillas en `03_plan` acerca el borde curvo a los extremos de la 2.ª línea. En `chico/15_guia_2.png`, la altura fija de `190.dp` en ambos matraces empuja la última línea contra el divisor inferior antes de desplazar.
- **Recomendación**: Añadir `Modifier.padding(vertical = 4.dp)` al `label` de `FilterChip` (`SettingsScreen.kt:874, 912`), cambiar `CircleShape` a `RoundedCornerShape(16.dp)` en `TemplateRow` (`MainScreen.kt:1625`), y reducir el alto de `VesselView` en `LabPage` (`GuideScreen.kt:232, 239`) a `150.dp` cuando la altura disponible sea `< 700.dp`.
- **Esfuerzo estimado**: bajo

### 23. Botones multilínea alineados a la izquierda y ancho fijo de etiqueta en Propiedades de tableta
- **Severidad**: 🟢 Menor
- **Configuración**: letra200 / tableta
- **Dónde**: `screens/letra200/05_ajustes_Cuenta_y_datos_0.png`, `08_liga_0.png` (`Iniciar sesión con / Google`), `screens/letra200/05_ajustes_Apariencia_4.png` (botones de *Atajos*) y `screens/tableta/10_ficha_1.png` (`Configuración / electrónica` en 2 líneas con medio ancho de tarjeta libre); `code/ui/settings/CloudBackupSection.kt:122`, `code/ui/league/LeaguePanel.kt:244`, `code/ui/settings/SettingsScreen.kt:565-573` y `code/ui/lab/LabScreen.kt:489, 1067`.
- **Problema**: Los `Text` dentro de botones carecen de `textAlign = TextAlign.Center`, por lo que al envolver en dos líneas quedan cargados a la izquierda dentro de la píldora. En `tableta/10_ficha_1.png`, `FACT_LABEL_WIDTH = 150.dp` fuerza el salto de línea en `Configuración electrónica` pese a haber espacio libre a la derecha.
- **Recomendación**: Agregar `textAlign = TextAlign.Center` a los `Text` de botones con etiquetas largas, y ampliar `FACT_LABEL_WIDTH` (`LabScreen.kt:489`) a `190.dp` en tarjetas anchas (`>= 480.dp`).
- **Esfuerzo estimado**: bajo

---

## Lo que conviene conservar

1. **Contenedor `readableWidth` y hojas modales acotadas en tableta (`code/ui/components/ReadableWidth.kt:18-19`)**: en `04_ajustes`, `05_ajustes_*`, `06_stats`, `07_medallas`, `08_liga`, `10_ficha`, `13_pro`, `14_salas` y `15_guia`, `ScreenHeader` y el contenido comparten el mismo ancho centrado de `640.dp`, evitando líneas largas y controles separados de sus etiquetas.
2. **Adaptaciones explícitas a `fontScale` en vistas complejas**: el cambio automático a lista con buscador en la tabla periódica (`code/ui/lab/LabScreen.kt:506`, `screens/letra200/09_lab_1..3.png`), el apilado vertical en `FactRow` con `fontScale > 1.3f` (`code/ui/lab/LabScreen.kt:1055`, `screens/letra200/10_ficha_1..2.png`) y el tamaño de celdas calculado a partir de la altura medida del texto en `YearHeatmapView` (`code/ui/stats/StatsScreen.kt:531-533`, `screens/letra200/06_stats_4.png`) impiden solapamientos al 200 %.
3. **Soporte de pantalla chica (`360 × 640 dp`) y márgenes de sistema**: `01_inicio`, `03_plan`, `04_ajustes`, `05_ajustes_Apariencia`, `09_lab` (con vista ampliada por defecto en `< 480 dp`), `10_ficha`, `11_sintetizador`, `12_cristaleria`, `13_pro` y `14_salas` muestran su contenido sin recortes ni invasión de la barra de gestos inferior gracias a `safeDrawingPadding` y `navigationBarsPadding`.

---

## Pantalla × configuración

| Pantalla | `letra200` | `chico` | `tableta` |
|---|:---:|:---:|:---:|
| `01_inicio` — Pantalla principal en reposo | ❌ | ✅ | ⚠️ |
| `02_menu` — Menú (hoja inferior) | ⚠️ | ⚠️ | ⚠️ |
| `03_plan` — Editor del plan | ❌ | ✅ | ✅ |
| `04_ajustes` — Ajustes (grupos) | ✅ | ✅ | ✅ |
| `05_ajustes_Temporizador` — Ajustes: Temporizador | ❌ | ⚠️ | ✅ |
| `05_ajustes_Apariencia` — Ajustes: Apariencia | ❌ | ✅ | ✅ |
| `05_ajustes_Cuenta_y_datos` — Ajustes: Cuenta y datos | ❌ | ⚠️ | ✅ |
| `06_stats` — Estadísticas | ❌ | ⚠️ | ✅ |
| `07_medallas` — Progreso: Medallas | ❌ | ⚠️ | ✅ |
| `08_liga` — Progreso: Liga* | ⚠️ | ⚠️ | ✅ |
| `09_lab` — Laboratorio: Tabla periódica | ❌ | ✅ | ✅ |
| `10_ficha` — Ficha de elemento (Hidrógeno) | ⚠️ | ✅ | ✅ |
| `11_sintetizador` — Laboratorio: Sintetizador* | ❌ | ✅ | ⚠️ |
| `12_cristaleria` — Laboratorio: Cristalería | ❌ | ✅ | ⚠️ |
| `13_pro` — Lab Pomodoro Pro | ⚠️ | ✅ | ✅ |
| `14_salas` — Estudiar con amigos* | ⚠️ | ✅ | ✅ |
| `15_guia` — Guía «Cómo funciona» (7 páginas) | ❌ | ⚠️ | ✅ |

*\*Cobertura parcial en las capturas: `08_liga` y `14_salas` solo muestran el estado sin sesión iniciada (tabla de posiciones y sala activa: sin verificar); `11_sintetizador` no muestra la hoja de recetas abierta (sin verificar).*
