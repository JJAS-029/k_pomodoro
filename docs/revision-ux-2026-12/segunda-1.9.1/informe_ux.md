## Lo que entiendo de la app solo con las capturas

Lab Pomodoro es un temporizador Pomodoro con estética de laboratorio de química donde el usuario inicia un plan de bloques de trabajo y descanso desde una pantalla principal con un recipiente sobre un mechero, el reloj grande, el resumen del plan y etiquetas para clasificar la actividad. Antes de empezar, se puede tocar «Ajustar plan» para elegir plantillas, horas totales, duración de pomodoros/descansos, etiqueta y metas diarias o semanales; durante el plan, el mechero se enciende, el líquido del recipiente se reduce con el nombre de un elemento químico y aparecen controles de detener, pausar/reanudar, saltar y menú (☰). Al acumular minutos de enfoque se desbloquean elementos de la tabla periódica (básicos cada 25 min y raros cada 60 min o por retos semanales), que se consultan en «Laboratorio» en vista de tabla, ampliada o lista, con una ficha de propiedades y maestría (Bronce, Plata, Oro). Los elementos repetidos se usan en el «Sintetizador» para sumar sus números atómicos y fabricar elementos faltantes, y también existe una pestaña de «Cristalería» para recipientes y mecheros. En «Tu progreso» se consultan estadísticas por día, hora, calendario anual, etiquetas y un diario de notas, además de retos semanales, medallas con un koala y una liga semanal; en el menú también hay sonidos de concentración, modo ambiente, salas para estudiar con amigos (con cuenta de Google), ajustes, guía y una versión Pro.

## Diferencias con el brief

- **Elemento en el recipiente vs. elemento ganado**: El brief indica que durante el plan se muestra el elemento que «tiñe» el líquido, pero viendo las capturas (`Trabajo · Bismuto [Bi]` en [screens/es_1_timer.png](screens/es_1_timer.png)) no queda claro si ese elemento es una recompensa en progreso o un elemento ya coleccionado usado como adorno.
- **Repisa de recipientes vs. puntos de avance**: En [screens/es_1_timer.png](screens/es_1_timer.png) aparecen 5 puntos bajo el reloj y más de 8 recipientes en la repisa inferior sin etiqueta que explique que los puntos son solo pomodoros y la repisa incluye también los descansos.
- **Economía de Cristalería**: El brief describe Cristalería como una tienda que se paga con elementos repetidos, pero las capturas disponibles no muestran esa pantalla ni indican en la tabla periódica o en la ficha de elemento que los repetidos sirven como moneda ahí.
- **Primera vez en 3 pasos vs. guía de 7 pasos**: En [screens/15_guia.png](screens/15_guia.png) se ven 7 puntos (la guía completa del menú), sin distinguir desde la interfaz que existe una versión corta de 3 pasos al primer inicio.
- **Cómo se alimentan el Diario, las Metas, los Lugares y la Liga**: El brief menciona estas funciones, pero en la pantalla principal en reposo ([screens/10_inicio_reposo.png](screens/10_inicio_reposo.png)) no aparece el anillo de metas ni forma visible de escribir en el Diario, y las capturas no permiten entender el funcionamiento de Liga ni de Lugares.
- **Canales externos (widget, notificación, ventana flotante, Wear OS y anuncios)**: Solo aparecen mencionados como texto en [screens/14_pro.png](screens/14_pro.png), no en los flujos visibles; su comportamiento fuera de la app queda sin verificar en capturas.

---

## Hallazgos

### 1. Burbuja de recompensas acumula cifras irreales («¡512 elementos nuevos!») y borra el resaltado antes de abrir la tabla

- **Severidad**: 🔴 Bloqueador
- **Dónde**: [code/ui/main/ElementBubble.kt:86-88](code/ui/main/ElementBubble.kt#L86-L88), [code/ui/main/ElementBubble.kt:154-186](code/ui/main/ElementBubble.kt#L154-L186), [code/values-es/strings_elements.xml:118-122](code/values-es/strings_elements.xml#L118-L122), [code/ui/main/MainScreen.kt:684-691](code/ui/main/MainScreen.kt#L684-L691), [code/ui/lab/LabViewModel.kt:97-102](code/ui/lab/LabViewModel.kt#L97-L102)
- **Problema**: `ElementBubble` cuenta cada registro no visto de `discoveries` (incluyendo repetidos y acumulaciones de varias sesiones o restauraciones) y muestra el total sin tope en `¡%d elementos nuevos!` (`strings_elements.xml:118-122`), mientras la insignia de la esfera se topa en `"99+"` (`ElementBubble.kt:162`). Esto permite mensajes contradictorios e imposibles frente a una tabla de 118 elementos (como «¡512 elementos nuevos!»), genera desconfianza en el progreso y distrae en la parte superior del temporizador hasta descartarse manualmente con arrastre o un ícono de 18 dp (`ElementBubble.kt:187-194`). Además, al tocar la burbuja, `MainScreen.kt:687` ejecuta `onDismissDiscoveries()` (`lab.markAllSeen()`) **antes** de navegar a `LabScreen`, donde `LabViewModel.init` (`LabViewModel.kt:99`) lee `lab.unseen.first()` para resaltar los elementos recién ganados; por condición de carrera, la tabla abre sin resaltarlos.
- **Recomendación**:
  1. En `ElementBubble`, distinguir entre descubrimientos realmente nuevos y copias obtenidas, cambiando `el_banner_new_elements` a un texto preciso como `"%d elementos obtenidos"` (o `"+%d al laboratorio"`) y agrupando por sesión/lote; limitar el texto visible igual que la insignia si supera 99 (`"Más de 99 elementos"`).
  2. Eliminar la llamada `actions.onDismissDiscoveries()` dentro de `onOpen` en `MainScreen.kt:687` para que `LabViewModel.init` lea primero `lab.unseen.first()`, resalte las casillas ganadas y luego llame `lab.markAllSeen()`.
  3. Aumentar el botón de cierre de `ElementBubble` (`ElementBubble.kt:187`) o añadir autocierre opcional durante sesiones activas para que no bloquee la pantalla de trabajo.
- **Esfuerzo estimado**: bajo

### 2. Prevención y recuperación de errores débiles en acciones destructivas (Detener, Saltar descanso y Salir de la liga)

- **Severidad**: 🔴 Bloqueador
- **Dónde**: [screens/20_confirmar_detener.png](screens/20_confirmar_detener.png) (centro), [code/ui/main/MainScreen.kt:853-868](code/ui/main/MainScreen.kt#L853-L868), [code/ui/main/MainScreen.kt:902-904](code/ui/main/MainScreen.kt#L902-L904), [code/ui/league/LeaguePanel.kt:310](code/ui/league/LeaguePanel.kt#L310)
- **Problema**: En el diálogo `¿Detener el plan?` (`screens/20_confirmar_detener.png`), «Seguir» y «Detener» son dos `TextButton` idénticos en verde, sin color de error en la acción destructiva, facilitando confirmar por inercia cuando se consulta el teléfono de reojo. En el dock activo (`MainScreen.kt:902-904`), tocar «Saltar» durante un descanso salta inmediatamente sin confirmación ni opción de deshacer, lanzando el siguiente pomodoro por accidente. Y en la pestaña Liga (`LeaguePanel.kt:310`), tocar `Salir de las ligas` abandona la liga semanal al instante sin diálogo de confirmación ni deshacer (a diferencia de `StudyRoomScreen.kt:222-234`, que sí confirma).
- **Recomendación**:
  1. En `LabDock` (`MainScreen.kt:856-867`), aplicar `color = MaterialTheme.colorScheme.error` al texto de `Detener` / `Saltar` y dar mayor peso visual a `Seguir` (`FilledTonalButton`).
  2. Al saltar un descanso (`MainScreen.kt:903`), mostrar un `Snackbar` breve con acción `Deshacer` (o confirmar si el descanso ya avanzó más de unos segundos).
  3. En `LeaguePanel.kt:310`, añadir un `AlertDialog` de confirmación antes de ejecutar `onLeave()` explicando que perderá su puesto de la semana.
- **Esfuerzo estimado**: bajo

### 3. Dos indicadores de avance en conflicto (puntos vs. repisa) y cabecera «Trabajo · [Elemento]» ambigua

- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/es_1_timer.png](screens/es_1_timer.png) (zona media e inferior), [screens/17_modo_claro.png](screens/17_modo_claro.png), [code/ui/main/MainScreen.kt:609-612](code/ui/main/MainScreen.kt#L609-L612), [code/ui/main/MainScreen.kt:1153-1175](code/ui/main/MainScreen.kt#L1153-L1175), [code/ui/components/VesselReagents.kt:15-27](code/ui/components/VesselReagents.kt#L15-L27), [code/ui/main/TimerViewModel.kt:255-286](code/ui/main/TimerViewModel.kt#L255-L286)
- **Problema**: Durante un plan activo el usuario ve dos representaciones distintas de su progreso sin texto de apoyo: 5 puntos (solo pomodoros) y una repisa desplazable con 9 recipientes (trabajo + descansos). De un vistazo sobre la mesa no se entiende por qué los conteos no coinciden ni en qué pomodoro va ni a qué hora termina el plan (ese dato solo aparece entrando a `☰ › Plan`, `AdjustPlanSheet.kt:46-57`). Además, `Trabajo · Bismuto [Bi]` induce a creer que se está ganando Bismuto en esa sesión, cuando en realidad es un elemento ya obtenido que solo decora el recipiente (`VesselReagents.kt:16-26`).
- **Recomendación**:
  1. Mostrar texto breve y escaneable junto al indicador de sesión, por ejemplo `"Pomodoro 1 de 5 · Termina 12:55"`, manteniendo los puntos y reduciendo la redundancia visual entre puntos y repisa (p. ej., diferenciar descansos en la repisa con menor altura/taza o dejar la repisa como avance visual secundario).
  2. Separar visualmente el elemento decorativo del título de la sesión: dejar `"Trabajo"` (o `"Enfoque"`) como título principal y mostrar `[Bi] Bismuto` en un chip discreto o secundario tocable que abra su ficha (o explique que es el reactivo actual del recipiente).
- **Esfuerzo estimado**: medio

### 4. Menú `☰` desbordado corta la fila «App» y esconde funciones clave del plan en curso

- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/11_menu.png](screens/11_menu.png) (borde inferior), [screens/18_menu_claro.png](screens/18_menu_claro.png) (borde inferior), [code/ui/main/MainScreen.kt:942-992](code/ui/main/MainScreen.kt#L942-L992)
- **Problema**: El menú inferior concentra toda la navegación en 10–11 filas más 4 botones circulares. En [screens/11_menu.png](screens/11_menu.png) los botones de `App` (`Ajustes`, `Guía`, `Pro`, `Entrar`) aparecen cortados por el borde inferior; durante un plan activo ([screens/18_menu_claro.png](screens/18_menu_claro.png)) quedan totalmente ocultos y se corta también `Liga`. Esto ocurre porque `LabMenu` duplica como 6 filas independientes las pestañas que ya existen dentro de `Laboratorio` (3 pestañas) y `Tu progreso` (3 pestañas), y además repite `Ajustar este plan` en reposo aunque ya hay un botón `Ajustar plan` en la pantalla principal ([screens/10_inicio_reposo.png](screens/10_inicio_reposo.png)).
- **Recomendación**:
  1. En `LabMenu` (`MainScreen.kt:959-974`), eliminar `Ajustar este plan` cuando `timer is TimerUi.Idle` (ya está visible en la pantalla principal) y consolidar `Laboratorio` (1 fila con subtítulo `"Tabla periódica, sintetizador y cristalería"`) y `Tu progreso` (1 fila con subtítulo `"Estadísticas, medallas y liga"`), o usar un diseño compacto de 2 columnas para que toda la hoja quepa sin desplazamiento y la fila `App` sea 100 % visible al abrir `☰`.
  2. Mostrar un indicador (punto o texto breve) en `Sonido` cuando hay un sonido activo y en `☰` si hay medallas o recompensas sin revisar.
- **Esfuerzo estimado**: bajo

### 5. Hoja «Este plan» mezcla ajustes temporales con metas permanentes, oculta el único acceso inicial a Metas y carece de botón para cerrar o iniciar

- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/es_3_plan.png](screens/es_3_plan.png), [screens/en_3_plan.png](screens/en_3_plan.png), [code/ui/main/MainScreen.kt:719-726](code/ui/main/MainScreen.kt#L719-L726), [code/ui/main/MainScreen.kt:1363-1429](code/ui/main/MainScreen.kt#L1363-L1429)
- **Problema**: La hoja `Este plan` declara que los cambios son temporales, pero incluye al final las `Metas` permanentes (`MainScreen.kt:1420-1427`), que además no existen en `Configuración` ni en `Tu progreso`. Como el anillo `GoalRing` solo aparece en la pantalla principal cuando hay una meta > 0 (`MainScreen.kt:720`), un usuario nuevo que no abra `Ajustar plan` y baje hasta el fondo nunca descubre que existen metas diarias/semanales. Al mismo tiempo, la hoja no ofrece un botón `Listo` ni `Iniciar plan`, obligando a cerrar manualmente la hoja y luego volver a tocar `Iniciar`. Finalmente, el resumen `"5 pomodoros · 2 h de trabajo"` (`screens/es_3_plan.png`) parece un error aritmético (5 × 25 min = 2 h 05 min) porque el ajuste de recorte del último pomodoro (`TRIM_LAST`, `SettingsScreen.kt:351-364`) no se explica ahí.
- **Recomendación**:
  1. Añadir un botón fijo al pie de `PlanEditorSheet` (`MainScreen.kt:1380-1429`) con `"Iniciar este plan"` (primario) y `"Listo"` (secundario) para evitar el paso extra al ajustar antes de empezar.
  2. Exponer la configuración de Metas también en `Tu progreso › Estadísticas` (o `Configuración › Temporizador`) para que no dependa únicamente del final de `Este plan`.
  3. Cuando `TRIM_LAST` acorte el último pomodoro, indicarlo en una línea breve del resumen (p. ej., `"último de 20 min"`).
- **Esfuerzo estimado**: medio

### 6. Guía de uso desactualizada respecto al menú real, recortada en el paso de controles y sobrecargada para el primer inicio

- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/15_guia.png](screens/15_guia.png), [screens/15b_guia_controles.png](screens/15b_guia_controles.png) (parte inferior), [code/ui/guide/GuideScreen.kt:93-113](code/ui/guide/GuideScreen.kt#L93-L113), [code/ui/guide/GuideScreen.kt:135-175](code/ui/guide/GuideScreen.kt#L135-L175), [code/ui/guide/GuideScreen.kt:292-311](code/ui/guide/GuideScreen.kt#L292-L311), [code/values-es/strings_progress.xml:182](code/values-es/strings_progress.xml#L182)
- **Problema**: En [screens/15b_guia_controles.png](screens/15b_guia_controles.png) (paso 3 de 3 en la primera vez y paso 4 de 7 en la guía completa), la lista `"En el menú"` desborda el alto de la pantalla cortando el último ícono por la mitad, omite `Cristalería`, `Liga`, `Plan` y `Ambiente`, y llama `"Config"` a la pantalla que en el menú se llama `"Ajustes"` y en su título `"Configuración"`. Además, en la guía corta de 3 pasos (`GuideScreen.kt:93-102`) se le pide al usuario nuevo memorizar 12 controles/menús antes de haber iniciado su primer pomodoro, pero se omite `SymbolsPage` (los íconos `matraz → taza 5'` y los puntos). Cuando la guía se reabre desde `☰ › Guía`, los botones siguen diciendo `"Saltar"` y `"Empezar"` (`GuideScreen.kt:135,174`) en lugar de `"Cerrar"`/`"Listo"`.
- **Recomendación**:
  1. En `GuideScreen.kt:93-102`, reducir la guía de primera vez a 3 pantallas sin scroll: (1) Bienvenida y recipiente, (2) Cómo leer una sesión (versión resumida de `SymbolsPage` + controles básicos de play/pausa/stop), (3) Recompensas y dónde está `☰`.
  2. Sincronizar `ControlsPage` (`GuideScreen.kt:299-310`) con las secciones reales de `LabMenu` (resumidas en 3 bloques: Este plan, Laboratorio, Tu progreso) y cambiar `"Config"` por `"Ajustes"` o `"Configuración"`.
  3. Mostrar `"Cerrar"`/`"Listo"` cuando `intro == false` en `GuideScreen.kt:135,174`.
- **Esfuerzo estimado**: bajo

### 7. Gestos e interacciones ocultas sin señalización visual (etiquetas, plantillas y etiqueta activa)

- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png) (fila de etiquetas), [screens/es_3_plan.png](screens/es_3_plan.png) (fila de plantillas y etiquetas), [screens/es_1_timer.png](screens/es_1_timer.png) (`• Química`), [code/ui/main/TagPicker.kt:68-92](code/ui/main/TagPicker.kt#L68-L92), [code/ui/main/TagPicker.kt:216-233](code/ui/main/TagPicker.kt#L216-L233), [code/ui/main/MainScreen.kt:1456-1493](code/ui/main/MainScreen.kt#L1456-L1493)
- **Problema**: Editar o borrar una etiqueta (`TagPicker.kt:83`) y borrar una plantilla (`MainScreen.kt:1465`) dependen exclusivamente de una pulsación larga sin ningún aviso visible en reposo ni en `Este plan` (el aviso de etiquetas solo aparece dentro de la hoja de cambio durante un plan activo, `strings_main.xml:207`). Además, en [screens/es_3_plan.png](screens/es_3_plan.png) el chip `+ Guardar` queda cortado mostrando solo `+` y en [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png) el chip `+ Etiqueta` queda totalmente fuera de pantalla a la derecha. Por último, `• Química` bajo el reloj en [screens/es_1_timer.png](screens/es_1_timer.png) parece texto estático aunque es tocable para cambiar de etiqueta (`CurrentTag`, `TagPicker.kt:216-233`).
- **Recomendación**:
  1. En `CurrentTag` (`TagPicker.kt:216-233`), dar apariencia de chip discreto (borde sutil o ícono pequeño de flecha/edición) para comunicar interactividad.
  2. Añadir una línea corta de ayuda debajo de `TemplateRow` y `TagChips` dentro de `PlanEditorSheet` (`"Mantén presionado para editar o borrar"`) y colocar el botón `+` / `Gestionar` de forma visible o con degradado lateral que indique scroll horizontal.
- **Esfuerzo estimado**: bajo

### 8. Inconsistencia de vocabulario en navegación y conceptos principales

- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/12_menu_abajo.png](screens/12_menu_abajo.png) («Ajustes»), [screens/13_ajustes.png](screens/13_ajustes.png) («Configuración»), [screens/15b_guia_controles.png](screens/15b_guia_controles.png) («Config»), [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png) («Ajustar plan»), [screens/18_menu_claro.png](screens/18_menu_claro.png) («Plan»), [screens/en_1_timer.png](screens/en_1_timer.png) («Focus») vs. [screens/en_3_plan.png](screens/en_3_plan.png) («work»), [code/values-es/strings_main.xml:15,36](code/values-es/strings_main.xml#L15-L36), [code/values-es/strings_settings.xml:306](code/values-es/strings_settings.xml#L306)
- **Problema**: El mismo destino recibe tres nombres distintos (`Ajustes`, `Configuración` y `Config`). La acción principal cambia de vocabulario sin transición: en reposo y durante la sesión se habla de `plan` y `Trabajo` (o `enfoque` en estadísticas), pero al terminar cambia a `¡Experimento completado!` y `Nuevo experimento` (`strings_main.xml:15,36`). En [screens/14_pro.png](screens/14_pro.png) también se usa el anglicismo técnico `"con tile y complicación"` (`strings_settings.xml:306`), poco comprensible para el público estudiantil general.
- **Recomendación**: Unificar un glosario en `values-es/` (y su par en `values/`): usar siempre `Ajustes` (menú, título de pantalla, guía y texto de `Este plan`), mantener `Enfoque` o `Trabajo` de forma uniforme en español e inglés, usar `"Nuevo plan"` (o mantener `"¡Plan completado!"`) en el botón de cierre, y sustituir `"con tile y complicación"` en `set_pro_benefit_watch` por `"con tarjeta y acceso rápido en la carátula"`.
- **Esfuerzo estimado**: bajo

### 9. Estímulos simultáneos que se pisan al terminar un pomodoro y resumen final incompleto

- **Severidad**: 🟡 Mayor
- **Dónde**: [code/ui/main/MainScreen.kt:213-221](code/ui/main/MainScreen.kt#L213-L221), [code/ui/main/MainScreen.kt:246-254](code/ui/main/MainScreen.kt#L246-L254), [code/ui/main/MainScreen.kt:676-758](code/ui/main/MainScreen.kt#L676-L758), [code/ui/main/MainScreen.kt:782-829](code/ui/main/MainScreen.kt#L782-L829), [code/ui/main/MainScreen.kt:1202-1242](code/ui/main/MainScreen.kt#L1202-L1242)
- **Problema**: Al terminar una sesión pueden dispararse a la vez: 4 ráfagas de confeti que sobrescriben el mismo estado `celebration` (`MainScreen.kt:783-827`), el banner de medallas (`MedalBanner`, `Alignment.TopCenter`) superpuesto físicamente sobre `goalBanner` (`Alignment.TopCenter`, sin exclusión mutua), la tarjeta de nota (`NoteCard`) y el diálogo de alarmas exactas (`askExactAlarm`). En contraste, cuando termina el plan completo (`FinishedPanel`, `MainScreen.kt:1202-1242`), solo muestra el conteo de pomodoros/minutos y una frase, sin resumir qué elementos, medallas o avance de racha se consiguieron en ese plan.
- **Recomendación**:
  1. En `MainContent` (`MainScreen.kt:700-746`), mostrar `goalBanner` solo cuando `medals.isEmpty()` (encolando los avisos en orden: meta → medalla → burbuja) y priorizar una sola ráfaga de confeti por evento.
  2. En `FinishedPanel` (`MainScreen.kt:1202-1242`), incorporar una fila compacta con los elementos obtenidos durante el plan y el estado de la racha del día, reduciendo la necesidad de perseguir banners flotantes.
- **Esfuerzo estimado**: medio

### 10. Tabla periódica por defecto casi intocable en teléfono y reglas poco claras entre inventario, repetidos y maestría

- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/es_4_table.png](screens/es_4_table.png) (centro), [screens/es_6_synth.png](screens/es_6_synth.png), [code/ui/lab/LabScreen.kt:284](code/ui/lab/LabScreen.kt#L284), [code/ui/lab/LabScreen.kt:369](code/ui/lab/LabScreen.kt#L369), [code/ui/lab/LabScreen.kt:537](code/ui/lab/LabScreen.kt#L537), [code/ui/lab/GlassShop.kt:145-158](code/ui/lab/GlassShop.kt#L145-L158)
- **Problema**: En teléfono vertical ([screens/es_4_table.png](screens/es_4_table.png)), la vista por defecto (`TableView.GRID`) comprime 18 columnas en casillas de ~18 dp, imposibles de tocar con precisión; además, la preferencia de vista (`Ampliada` o `Lista`) no se guarda entre visitas (`rememberSaveable`, `LabScreen.kt:284`). Por otro lado, la economía de duplicados genera duda: el Sintetizador permite consumir hasta la última unidad de un elemento (`el_synth_keep_note`) y cierra la hoja tras cada fusión (`LabScreen.kt:369`), mientras Cristalería dice que nunca gasta el último pero no detalla en el diálogo de compra (`GlassShop.kt:147-158`) qué elementos exactos descontará.
- **Recomendación**:
  1. Persistir en `SettingsRepository` la última vista elegida (`Tabla` / `Ampliada` / `Lista`) y, en pantallas angostas (`maxWidth < 480.dp`), ofrecer `Ampliada` como vista inicial o abrir un zoom rápido al tocar una zona de la tabla.
  2. En `GlassShop.kt:147-158`, listar en el diálogo de confirmación un resumen breve de qué elementos se descontarán (p. ej., `"Se descontarán de P, Al, Mg…"`).
  3. En `RecipesSheetContent` (`LabScreen.kt:367-370`), mantener abierta la hoja mientras queden recetas válidas si el usuario quiere fusionar varias veces seguidas.
- **Esfuerzo estimado**: medio

### 11. Comportamiento inconsistente de funciones Pro en Ajustes y sección «Tus datos · Pro» que oculta respaldo gratuito

- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/13_ajustes.png](screens/13_ajustes.png), [screens/14_pro.png](screens/14_pro.png), [code/ui/settings/SettingsScreen.kt:228-238](code/ui/settings/SettingsScreen.kt#L228-L238), [code/ui/settings/SettingsScreen.kt:372-478](code/ui/settings/SettingsScreen.kt#L372-L478), [code/ui/settings/SettingsScreen.kt:568](code/ui/settings/SettingsScreen.kt#L568), [code/ui/pro/ProScreen.kt:120-131](code/ui/pro/ProScreen.kt#L120-L131)
- **Problema**: En `SettingsScreen.kt`, tres opciones Pro (`Sonidos de laboratorio`, `No molestar`, `Preguntar qué lograste`) abren la pantalla Pro al tocarlas, mientras otras dos (`Modo ambiente` en línea 422 y `Colores del sistema` en línea 468) están deshabilitadas sin respuesta táctil. Además, el título de sección `Tus datos · Pro` (`SettingsScreen.kt:568`) marca todo el bloque como de pago aunque `Guardar en archivo` y `Restaurar de archivo` (`SettingsScreen.kt:235-238`) son gratuitos y sin cuenta. En [screens/14_pro.png](screens/14_pro.png), la lista de 10 beneficios mezcla elementos menores (`Pantalla limpia, sin título`) y omite ventajas que sí están bloqueadas en la app (más etiquetas, personalización de paletas/vidrio/fondos/llama, Lugares y widget claro).
- **Recomendación**:
  1. Quitar el sufijo `· Pro` del título de sección `Tus datos` (`SettingsScreen.kt:568`), dejándolo solo en el botón `Exportar historial · Pro`.
  2. Hacer que todos los interruptores Pro (`Modo ambiente`, `Colores del sistema`) respondan de la misma manera que el resto: tocables para usuarios gratis con redirección a `ProScreen` (y con etiqueta `· Pro` uniforme).
  3. Agrupar los beneficios en `ProScreen.kt:120-131` en 4–5 categorías claras (Concentración, Personalización, Social y reloj, Datos y sin anuncios) para facilitar la lectura y reflejar todo lo incluido.
- **Esfuerzo estimado**: bajo

### 12. Alcance ambiguo del filtro de periodo y desplazamiento oculto en «Tu año» dentro de Estadísticas

- **Severidad**: 🟢 Menor
- **Dónde**: [screens/es_7_stats.png](screens/es_7_stats.png), [screens/es_8_year.png](screens/es_8_year.png), [screens/30_tableta_vertical_estadisticas.png](screens/30_tableta_vertical_estadisticas.png), [code/ui/stats/StatsScreen.kt:168-200](code/ui/stats/StatsScreen.kt#L168-L200), [code/ui/stats/StatsViewModel.kt:80,96](code/ui/stats/StatsViewModel.kt#L80-L96)
- **Problema**: El selector `7 días | 30 días | Todo` desaparece al bajar en la pantalla ([screens/es_8_year.png](screens/es_8_year.png)), dejando juntos bloques con alcances temporales distintos sin aclararlo: `Tu año` (siempre 12 meses), `Por etiqueta` (filtrado por los 7 días seleccionados) y `Diario` (histórico reciente). Además, en `Tu año` solo se ven ~4.5 meses en teléfono sin pista visual de que el calendario se desplaza horizontalmente hacia la izquierda, y en `Por día` ([screens/es_7_stats.png](screens/es_7_stats.png)) no se señala qué barra corresponde a «Hoy» ni hay referencia numérica del eje vertical.
- **Recomendación**:
  1. Ordenar las secciones en `StatsScreen.kt:168-200` agrupando primero todo lo que depende del filtro (`Resumen`, `Por día`, `A qué hora rindes más`, `Por etiqueta`, `Lugares`) y al final lo global (`Tu año`, `Diario`), o indicar el rango activo en el subtítulo de `Por etiqueta` (p. ej., `"Últimos 7 días"`).
  2. Añadir en `YearHeatmapView` (`StatsScreen.kt:570-582`) el texto `"Desliza para ver meses anteriores · Toca un día para ver su enfoque"` y en `BarChart` (`StatsScreen.kt:299`) marcar el día actual (p. ej., `"Hoy"`).
- **Esfuerzo estimado**: bajo

### 13. Navegación «Atrás» arriba a la derecha, título duplicado y selector engañoso en «Apariencia»

- **Severidad**: 🟢 Menor
- **Dónde**: [screens/13b_apariencia.png](screens/13b_apariencia.png) (parte superior e inferior), [code/ui/settings/SettingsScreen.kt:301-313](code/ui/settings/SettingsScreen.kt#L301-L313), [code/ui/settings/SettingsScreen.kt:441](code/ui/settings/SettingsScreen.kt#L441), [code/ui/settings/SettingsScreen.kt:498-507](code/ui/settings/SettingsScreen.kt#L498-L507), [code/ui/settings/SettingsScreen.kt:854-862](code/ui/settings/SettingsScreen.kt#L854-L862)
- **Problema**: Al entrar en un subgrupo de Configuración ([screens/13b_apariencia.png](screens/13b_apariencia.png)), el botón `Atrás` aparece en la esquina superior **derecha** (en contra del estándar de Android) y el encabezado `Apariencia` se repite dos veces seguidas (`SettingsScreen.kt:303` y `441`). Además, en `Fondo de laboratorio`, los tres chips (`Ninguno`, `Azulejos`, `Papel milimétrico`) muestran un círculo vacío idéntico a un botón de radio sin marcar porque `swatch = { null }` (`SettingsScreen.kt:504, 856-861`) dibuja un aro transparente incluso en la opción seleccionada, y las filas horizontales de `Paleta de laboratorio` y `Tinte del cristal` cortan el último chip (`Atarde`) sin indicar desplazamiento.
- **Recomendación**:
  1. Colocar un `IconButton` estándar con flecha atrás a la izquierda del título cuando `group != null` (`SettingsScreen.kt:301-313`), y eliminar `SectionTitle(R.string.set_section_appearance)` (`SettingsScreen.kt:441`) ya que la pantalla ya se titula `Apariencia`.
  2. En `SwatchChooser` (`SettingsScreen.kt:854-862`), omitir `leadingIcon` cuando `swatch(option) == null` (o mostrar una marca `✓` en el chip seleccionado) para que `Fondo de laboratorio` no parezca un grupo de radios desmarcados.
- **Esfuerzo estimado**: bajo

### 14. Estados vacíos pasivos y fallo silencioso al iniciar sesión en Liga

- **Severidad**: 🟢 Menor
- **Dónde**: [screens/16_estudiar_con_amigos.png](screens/16_estudiar_con_amigos.png), [code/ui/stats/StatsScreen.kt:171-191](code/ui/stats/StatsScreen.kt#L171-L191), [code/ui/league/LeaguePanel.kt:149-151](code/ui/league/LeaguePanel.kt#L149-L151), [code/ui/league/LeaguePanel.kt:231](code/ui/league/LeaguePanel.kt#L231)
- **Problema**: Cuando un usuario nuevo abre `Tu progreso › Estadísticas` sin sesiones, la pantalla muestra tarjetas en cero, el mapa anual vacío y la sección de etiquetas vacía sin un botón directo para volver a iniciar un plan (`StatsScreen.kt:171-188`), y la sección `Diario` queda totalmente invisible (`StatsScreen.kt:188`), impidiendo descubrir que existe hasta encontrar el ajuste en `Configuración › Temporizador`. En `LeaguePanel.kt:149-151`, `LeagueViewModel.signIn` envuelve el inicio de sesión de Google en `runCatching` sin propagar errores a `_error`: si falla la red o no hay cuenta de Google en el teléfono, el botón no muestra ningún feedback al usuario.
- **Recomendación**:
  1. En `LeagueViewModel.signIn` (`LeaguePanel.kt:149-151`), capturar excepciones (sin contar cancelación del usuario) y asignar `_error.value` con un mensaje claro (como hace `MainViewModel.kt:70-76`).
  2. En `StatsScreen.kt:171-178`, cuando `current.stats.isEmpty` y no hay actividad histórica, mostrar un estado vacío con botón `Iniciar un pomodoro` (llamando a `onBack`), y mostrar una nota breve de cómo activar el `Diario` si aún no hay notas.
- **Esfuerzo estimado**: bajo

---

## Lo que conviene conservar

1. **Inicio de plan en un toque desde la pantalla en reposo**: En [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), el tiempo inicial, el resumen del plan, las etiquetas recientes y el botón `Iniciar` están visibles sin navegación previa ni formularios obligatorios, lo que reduce la fricción para el uso típico de abrir y empezar rápido.
2. **Retroalimentación visual directa del estado de trabajo vs. descanso**: La combinación de mechero encendido, vapor/evaporación en trabajo y llenado/burbujas en descanso ([screens/es_1_timer.png](screens/es_1_timer.png), [screens/17_modo_claro.png](screens/17_modo_claro.png), [code/ui/main/TimerViewModel.kt:235-239](code/ui/main/TimerViewModel.kt#L235-L239)) comunica el estado del temporizador de reojo sin necesidad de leer texto.
3. **Respaldo local a archivo y advertencia previa al restaurar**: Ofrecer respaldo/restauración a archivo sin cuenta ([code/ui/settings/SettingsScreen.kt:137-149,228-238](code/ui/settings/SettingsScreen.kt#L137-L149)) con diálogo de confirmación en color de error protege el progreso del usuario sin forzar inicio de sesión.
