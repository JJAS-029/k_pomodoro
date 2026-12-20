## Lo que entiendo de la app solo con las capturas

Lab Pomodoro es un temporizador de estudio o trabajo basado en la técnica Pomodoro con estética de laboratorio químico. En la pantalla principal se ve un recipiente de vidrio con líquido sobre un mechero Bunsen; al pulsar "Iniciar", el mechero se enciende, el líquido se evapora durante la sesión de trabajo y, según la pantalla de bienvenida, el recipiente se vuelve a llenar en el descanso. Antes de comenzar, se puede elegir una etiqueta de actividad ("¿En qué vas a trabajar?") y tocar el resumen debajo del reloj para ajustar plantillas, horas totales, duraciones de pomodoros/descansos y metas diarias o semanales. Mientras corre el temporizador, aparecen los controles de detener, pausar y saltar, un indicador visual con íconos y puntos, una fila de recipientes abajo y un menú (`☰`) que agrupa el resto de funciones. Al acumular minutos de enfoque se desbloquean elementos de la tabla periódica con fichas científicas, niveles de maestría y un "Sintetizador" para fusionar repetidos sumando sus números atómicos, además de estadísticas por periodo, un diario de logros, retos semanales, medallas, una liga y salas para estudiar con amigos.

## Diferencias con el brief

Al contrastar la comprensión obtenida solo con las pantallas frente a [brief.md](brief.md), quedan fuera de lo comprensible desde la interfaz los siguientes puntos:

- **Qué papel cumple el elemento en la sesión activa**: en [screens/es_1_timer.png](screens/es_1_timer.png) el título "Trabajo · Praseodimio [Pr]" parece indicar que se está ganando ese elemento, cuando según el brief es un elemento ya coleccionado que "tiñe" el líquido.
- **Existencia y funcionamiento de la tienda de "Cristalería"**: en [screens/11_menu.png](screens/11_menu.png) no se menciona "Cristalería"; solo aparece como tercera pestaña en [screens/es_4_table.png](screens/es_4_table.png) y no se deduce que sea una tienda de recipientes y mecheros pagada con repetidos.
- **Significado de la repisa inferior y del anillo `4/6`**: en [screens/es_1_timer.png](screens/es_1_timer.png) y [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png) no se explica en la propia vista que la repisa muestra un recipiente por sesión ni que `4/6` es la meta diaria (contradiciendo a primera vista los "5 pomodoros" del plan).
- **Origen de los puntos blancos/grises cayendo en la pantalla principal**: en [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), [screens/19_letra_grande_130.png](screens/19_letra_grande_130.png) y [screens/es_1_timer.png](screens/es_1_timer.png) parecen círculos sueltos superpuestos a textos e íconos, no nieve de un tema estacional de diciembre.
- **Origen del "Diario" y alcance de la versión Pro**: en [screens/es_8_year.png](screens/es_8_year.png) no se ve cómo se crean las notas del Diario, y en [screens/14_pro.png](screens/14_pro.png) y [screens/16_estudiar_con_amigos.png](screens/16_estudiar_con_amigos.png) no se transparentan todas las funciones restringidas a Pro (como crear salas o activar el diario).
- **Funciones fuera de la pantalla principal**: Wear OS, widget de inicio, notificación en curso y anuncios en versión gratuita no son observables en las capturas (sin verificar visualmente).

---

## Hallazgos

### 1. Detener o saltar una sesión se ejecuta en un solo toque, sin confirmación ni deshacer
- **Severidad**: 🔴 Bloqueador
- **Dónde**: [screens/es_1_timer.png](screens/es_1_timer.png) (dock inferior: botones detener y saltar a ambos lados de pausar), [screens/en_1_timer.png](screens/en_1_timer.png), [code/ui/main/MainScreen.kt:822-851](code/ui/main/MainScreen.kt#L822-L851), [code/ui/main/TimerViewModel.kt:384-390](code/ui/main/TimerViewModel.kt#L384-L390).
- **Problema**: El botón detener (`ic_stop`) llama directamente a `engine.reset()` y el botón saltar (`ic_skip`) llama directamente a `engine.skip()`. Ambos miden `56.dp` y están a solo `8.dp` del botón de pausa. Un toque accidental al mirar el teléfono de reojo cancela el plan entero o salta un pomodoro casi terminado —perdiendo el progreso hacia elementos y racha— sin posibilidad de revertirlo. Tampoco piden confirmación acciones destructivas como "Salir de las ligas" ([code/ui/league/LeaguePanel.kt:307](code/ui/league/LeaguePanel.kt#L307)) o "Borrar etiqueta" ([code/ui/main/TagPicker.kt:174](code/ui/main/TagPicker.kt#L174)).
- **Recomendación**: En `LabDock` (`MainScreen.kt:822`), abrir un `AlertDialog` al tocar `ic_stop` ("¿Detener este plan?" / "Se perderá el avance de la sesión actual", acciones "Seguir" y "Detener"). Para `ic_skip` (`MainScreen.kt:850`), pedir confirmación cuando el usuario esté en sesión de trabajo con más de 1 minuto transcurrido ("¿Saltar este pomodoro? Este tiempo no sumará para elementos ni racha"). Añadir también diálogo de confirmación al salir de ligas y al borrar una etiqueta.
- **Esfuerzo estimado**: bajo

### 2. La burbuja "¡512 elementos nuevos!" confunde tras restaurar respaldo, solapa el recipiente y carece de botón visible para cerrarla
- **Severidad**: 🔴 Bloqueador
- **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), [screens/17_modo_claro.png](screens/17_modo_claro.png), [screens/19_letra_grande_130.png](screens/19_letra_grande_130.png) (zona superior derecha), [code/ui/main/ElementBubble.kt:118-171](code/ui/main/ElementBubble.kt#L118-L171), [code/ui/main/MainScreen.kt:648-664](code/ui/main/MainScreen.kt#L648-L664).
- **Problema**: Al restaurar un respaldo, la app dispara una burbuja flotante con `+511` y "¡512 elementos nuevos!" sobre la tabla de 118 elementos: (1) la cifra parece un error porque suma repetidos como "elementos nuevos"; (2) no tiene botón visible de cerrar —descartarla sin salir de la pantalla exige arrastrarla a una distancia `> bubblePx * 1.2f` (`ElementBubble.kt:121`), gesto invisible e inaccesible; (3) su cápsula de texto se superpone sobre el borde del recipiente y en versión gratis oculta el título de la app (`MainScreen.kt:545`); (4) al tocarla, marca todo como visto de golpe (`MainScreen.kt:659`) sin resumir qué llegó.
- **Recomendación**: Al completar una restauración de respaldo (nube o archivo), marcar automáticamente los descubrimientos previos como vistos (`markAllSeen()`) para no emitir burbujas ni confeti por historial restaurado. En `ElementBubble`, añadir un botón discreto de cerrar (`×`), cambiar el texto acumulado a "N recompensas nuevas" (o "[Elemento] y N más") cuando haya repetidos y ubicar la cápsula sin invadir el contorno del vaso.
- **Esfuerzo estimado**: bajo

### 3. El acceso para editar el plan, gestionar etiquetas y borrar plantillas carece de affordance clara
- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), [screens/17_modo_claro.png](screens/17_modo_claro.png), [screens/es_3_plan.png](screens/es_3_plan.png), [code/ui/main/MainScreen.kt:1029-1052](code/ui/main/MainScreen.kt#L1029-L1052), [code/ui/main/MainScreen.kt:1366-1386](code/ui/main/MainScreen.kt#L1366-L1386), [code/ui/main/TagPicker.kt:64-85](code/ui/main/TagPicker.kt#L64-L85).
- **Problema**: En la pantalla de reposo, el bloque del plan (`25:00`, "5 pomodoros · 2 h de trabajo") no tiene contorno ni ícono de edición; depende de la línea tenue `alpha = 0.7f` "Toca para ajustar este plan", que además desaparece al personalizar el plan y se reemplaza por "Ajustado para este plan" (`MainScreen.kt:1047`). En la fila de etiquetas, el botón `+ Etiqueta` queda fuera de pantalla al final del scroll horizontal (`TagPicker.kt:79-84`) sin indicador de desplazamiento, y editar/borrar una etiqueta depende de `onLongClick` (`TagPicker.kt:76`) sin ninguna pista en reposo. En `TemplateRow` (`MainScreen.kt:1375`), borrar una plantilla también depende exclusivamente de `onLongClick` sin pista escrita en toda la hoja.
- **Recomendación**: Presentar el resumen del plan en `IdlePanel` dentro de una píldora o tarjeta sutil con un ícono de lápiz/ajustes a la derecha y conservar el verbo de acción siempre ("Ajustar plan" / "Plan ajustado · Editar"). En `TagChips`, fijar el botón `+` visible o añadir un acceso de edición, y en `TemplateRow` indicar "Mantén presionada una plantilla para borrarla" o agregar un botón de borrado explícito.
- **Esfuerzo estimado**: bajo

### 4. Funciones frecuentes durante el plan y la tienda de Cristalería están ocultas o sin pista de interacción
- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/es_1_timer.png](screens/es_1_timer.png), [screens/11_menu.png](screens/11_menu.png), [code/ui/main/MainScreen.kt:888-918](code/ui/main/MainScreen.kt#L888-L918), [code/ui/main/TagPicker.kt:191-207](code/ui/main/TagPicker.kt#L191-L207), [code/ui/lab/LabScreen.kt:260-264](code/ui/lab/LabScreen.kt#L260-L264).
- **Problema**: Durante la sesión activa, `CurrentTag` (`● Química` en `es_1_timer.png`) es texto plano sin borde ni flecha, por lo que no se descubre que tocarlo permite cambiar de etiqueta a medio plan. Opciones de uso directo durante el enfoque como "Plan" (+5 min, +1 pomodoro), "Sonido" y "Ambiente" quedan escondidas detrás del menú `☰` junto con otras 10 entradas. Adicionalmente, en `LabMenu` (`MainScreen.kt:911-913`), la sección "Laboratorio" lista "Tabla periódica" y "Sintetizador" pero omite "Cristalería", dejando invisible la tienda de recipientes y mecheros hasta que el usuario entra a Laboratorio y revisa las pestañas.
- **Recomendación**: Dar a `CurrentTag` estilo de chip compacto (borde sutil e ícono de despliegue/edición). Evaluar un acceso rápido visible en sesión activa para Sonido (con estado encendido/apagado) o permitir tocar el reloj/indicador para abrir `AdjustPlanSheet`. Incluir "Cristalería" en la sección "Laboratorio" de `LabMenu` (o mencionarla en la descripción de las entradas de Laboratorio).
- **Esfuerzo estimado**: medio

### 5. La guía inicial de 7 pasos es larga, densa y contiene íconos y opciones desactualizados
- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/15_guia.png](screens/15_guia.png), [code/ui/guide/GuideScreen.kt:89-97](code/ui/guide/GuideScreen.kt#L89-L97), [code/ui/guide/GuideScreen.kt:265-280](code/ui/guide/GuideScreen.kt#L265-L280), [code/values-es/strings_progress.xml:153-203](code/values-es/strings_progress.xml#L153-L203).
- **Problema**: Al abrir la app por primera vez, se interpone un recorrido de 7 páginas con bloques extensos de texto (p. ej. 3 párrafos en el paso 1 y 9 filas de leyenda en el paso 3), lo que empuja a pulsar "Saltar" en una app orientada a iniciar rápido. Además, `ControlsPage` (`GuideScreen.kt:272-278`) ya no coincide con el menú actual (`11_menu.png`): asocia `ic_star` a Laboratorio (en el menú son `ic_grid` e `ic_flask`), presenta "Modo ambiente" como opción fija del menú (solo aparece en sesión activa) y omite Estudiar con amigos, Sonido, Cristalería, metas y etiquetas.
- **Recomendación**: Acortar el onboarding automático a 3 pantallas enfocadas en el flujo esencial (1. Recipiente de enfoque/descanso; 2. Ajustar plan, etiqueta e iniciar; 3. Ganar elementos al completar sesiones) y dejar la referencia detallada en `Menú › Guía`. Sincronizar los íconos y entradas de `ControlsPage()` con `LabMenu()`.
- **Esfuerzo estimado**: medio

### 6. Sobrecarga simbólica y señales contradictorias durante la sesión activa
- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/es_1_timer.png](screens/es_1_timer.png), [screens/en_1_timer.png](screens/en_1_timer.png), [code/ui/main/MainScreen.kt:1067-1087](code/ui/main/MainScreen.kt#L1067-L1087), [code/ui/main/TimerViewModel.kt:235](code/ui/main/TimerViewModel.kt#L235), [code/ui/main/TimerViewModel.kt:273-286](code/ui/main/TimerViewModel.kt#L273-L286).
- **Problema**: En la pantalla activa conviven tres indicadores sin etiqueta textual: `matraz → taza 5'`, 5 puntos de pomodoros y una repisa con 9 recipientes (trabajo + descansos). Quien mira el teléfono de reojo no lee en qué sesión va ("Sesión 1 de 9" solo existe en TalkBack, `MainScreen.kt:1166`). Además: (a) "Trabajo · Praseodimio [Pr]" sugiere que el premio de esa sesión es Praseodimio, cuando solo es el reactivo visual del vaso; (b) en la repisa el recipiente activo se *llena* (`fill = progress`, `TimerViewModel.kt:279`) mientras el recipiente grande se *evapora* (`fill = 1f - progress`, `TimerViewModel.kt:235`), invirtiendo la metáfora en la misma pantalla.
- **Recomendación**: Añadir una línea compacta de estado legible de reojo (p. ej., "Pomodoro 1 de 5 · Sigue: descanso 5 min") junto a los íconos. Separar visualmente el estado de sesión ("Trabajo") del elemento que tiñe el vaso (p. ej., una etiqueta secundaria discreta `[Pr] Praseodimio`). Alinear el llenado/vaciado o indicar en la repisa el progreso sin invertir el sentido del vaso principal.
- **Esfuerzo estimado**: medio

### 7. El efecto de nieve de temporada se superpone sobre textos e íconos y reduce la legibilidad
- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png) (sobre `4/6`, `Sin etiqueta`, `☰`), [screens/19_letra_grande_130.png](screens/19_letra_grande_130.png) (tapando letras de `Sin etiqueta` y `Toca para ajustar este plan`), [screens/es_1_timer.png](screens/es_1_timer.png) (sobre la `T` de `Trabajo`), [code/ui/components/SeasonalBackdrop.kt:37-55](code/ui/components/SeasonalBackdrop.kt#L37-L55).
- **Problema**: `SeasonalBackdrop` dibuja 26 círculos blancos con opacidad de hasta `0.70` (`0.5f * p.scale`, `SeasonalBackdrop.kt:47`) en toda la pantalla. Al caer sobre textos y botones oscuros generan manchas grises que tapan caracteres (p. ej., `Sin etiqueta` en `19_letra_grande_130.png`), no se reconocen como copos de nieve y añaden ruido visual en una pantalla diseñada para sostener la concentración.
- **Recomendación**: Reducir la opacidad máxima a `<= 0.18f` y la cantidad a `12–16` partículas, restringir su caída a la zona superior detrás del recipiente (o atenuarlas con un degradado vertical sobre la zona del reloj/controles) y darles una forma reconocible de copo sutil.
- **Esfuerzo estimado**: bajo

### 8. Fricción al primer inicio: dos solicitudes de permisos seguidas mientras el primer pomodoro ya corre
- **Severidad**: 🟡 Mayor
- **Dónde**: [code/ui/main/MainScreen.kt:231-263](code/ui/main/MainScreen.kt#L231-L263), [code/values-es/strings_main.xml:170-173](code/values-es/strings_main.xml#L170-L173).
- **Problema**: En Android 13/14+, pulsar "Iniciar" por primera vez dispara primero el diálogo de `POST_NOTIFICATIONS` y, acto seguido, inicia el temporizador (`timerViewModel.start()`) a la vez que abre un `AlertDialog` modal para alarmas exactas (`askExactAlarm = true`). Si el usuario toca "Permitir", sale a los ajustes de Android mientras su primer pomodoro ya está corriendo.
- **Recomendación**: No interrumpir el arranque del primer plan con un segundo diálogo modal que saca de la app. Mostrar el aviso de alarmas exactas como tarjeta no bloqueante al terminar el primer pomodoro (o en pantalla de reposo antes de iniciar), con un texto más breve (máximo 2 frases).
- **Esfuerzo estimado**: bajo

### 9. La hoja "Este plan" mezcla cambios temporales con metas persistentes y oculta cómo se redondea el último pomodoro
- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/es_3_plan.png](screens/es_3_plan.png), [screens/en_3_plan.png](screens/en_3_plan.png), [code/ui/main/MainScreen.kt:1299-1338](code/ui/main/MainScreen.kt#L1299-L1338).
- **Problema**: El pie de la hoja afirma *"Estos cambios son solo para el próximo plan. Tu plan de siempre sigue en Configuración"*, pero justo encima modifica `Meta diaria` y `Meta semanal` de manera permanente (`goalViewModel::setGoal`, `MainScreen.kt:347-349`). Además: (a) falta un botón explícito de cierre/confirmación ("Listo" o "Iniciar este plan"); (b) el encabezado dice "5 pomodoros · 2 h de trabajo" cuando el selector marca `25 min` (5 × 25 = 2 h 5 min), sin aclarar que el último pomodoro se recorta a 20 min porque la opción de redondeo solo existe en Configuración (`SettingsScreen.kt:341-356`).
- **Recomendación**: Sacar las metas diarias/semanales de `PlanEditorSheet` (ya son accesibles desde el anillo de meta o en una sección aparte con etiqueta "Metas permanentes"). Añadir un botón primario fijo al pie ("Aplicar" o "Iniciar este plan") y desglosar en el subtítulo cuando haya recorte (p. ej., "4×25 min + 1×20 min").
- **Esfuerzo estimado**: medio

### 10. Vocabulario inconsistente y reglas ambiguas entre Sintetizador y Cristalería
- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png), [screens/es_1_timer.png](screens/es_1_timer.png), [screens/es_4_table.png](screens/es_4_table.png), [screens/es_6_synth.png](screens/es_6_synth.png), [screens/en_3_plan.png](screens/en_3_plan.png), [code/values-es/strings_elements.xml:54-55,66,107,111-114,160](code/values-es/strings_elements.xml#L54-L160).
- **Problema**: La app alterna entre "Trabajo", "Enfoque", "Pomodoro" y "Experimento" sin distinción consistente (en inglés, `en_3_plan.png` dice "2 h of focus" arriba y "Total work hours" en la primera fila). En `es_4_table.png`, "Siguiente básico" y "Siguiente raro" omiten el sustantivo "elemento". En `es_6_synth.png`, la hoja usa tres verbos distintos ("Fabricar tecnecio", botón "Fusionar", aviso "¡Sintetizaste tecnecio!") y no aclara si fusionar el último ejemplar de un ingrediente afecta el descubrimiento o la maestría (a diferencia de Cristalería, que explícitamente protege el último ejemplar en `strings_elements.xml:160`, el Sintetizador sí puede dejar un elemento en `0`, según `strings_elements.xml:66`).
- **Recomendación**: Estandarizar un solo término por concepto: "Enfoque" (o "Trabajo") para la sesión, "Plan" para el conjunto y "Fusionar" en el Sintetizador. Cambiar en `LabScreen` a "Siguiente elemento básico" / "Siguiente elemento raro". Añadir en `RecipesSheetContent` (`LabScreen.kt:949`) una nota breve indicando qué ocurre si un ingrediente queda en `0` ("No pierdes el descubrimiento ni la maestría").
- **Esfuerzo estimado**: bajo

### 11. Etiquetado engañoso en Configuración ("Tus datos · Pro") e íconos repetidos en el menú
- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/11_menu.png](screens/11_menu.png), [screens/13_configuracion.png](screens/13_configuracion.png), [code/ui/main/MainScreen.kt:908,932-933](code/ui/main/MainScreen.kt#L908-L933), [code/ui/settings/SettingsScreen.kt:222-244,553](code/ui/settings/SettingsScreen.kt#L222-L244).
- **Problema**: En `Configuración › Cuenta y datos`, el encabezado de sección `Tus datos` muestra el sufijo `· Pro` (`SettingsScreen.kt:553`), pero su primera función —el respaldo local a archivo (`Guardar en archivo` / `Restaurar de archivo`, `SettingsScreen.kt:222-232`)— es gratuita; los usuarios gratuitos pueden evitarla pensando que es de pago. En `13_configuracion.png`, el subtítulo de `Temporizador` omite "diario de logros" y "cuenta regresiva", dejando ocultas ambas funciones. En `11_menu.png`, "Estudiar con amigos" y "Entrar" comparten el mismo ícono `ic_person`, sin diferenciar salas grupales de cuenta de usuario.
- **Recomendación**: Cambiar `SettingsScreen.kt:553` de `proTitle(R.string.set_section_data, settings.isPro)` a `stringResource(R.string.set_section_data)` y mantener `· Pro` solo en el botón de exportar CSV. Usar un ícono de grupo (`ic_group` o similar) para "Estudiar con amigos" en `LabMenu` y añadir "diario y cuenta regresiva" al subtítulo de `Temporizador` (`strings_settings.xml:246`).
- **Esfuerzo estimado**: bajo

### 12. Gráficas duplicadas en "7 días", celdas táctiles muy pequeñas en la tabla periódica y acciones enterradas en la ficha del elemento
- **Severidad**: 🟡 Mayor
- **Dónde**: [screens/es_7_stats.png](screens/es_7_stats.png), [screens/en_7_stats.png](screens/en_7_stats.png), [screens/es_4_table.png](screens/es_4_table.png), [screens/es_5_element.png](screens/es_5_element.png), [code/ui/stats/StatsScreen.kt:280-311](code/ui/stats/StatsScreen.kt#L280-L311), [code/ui/lab/LabScreen.kt:435-440](code/ui/lab/LabScreen.kt#L435-L440), [code/ui/lab/LabScreen.kt:630-690](code/ui/lab/LabScreen.kt#L630-L690).
- **Problema**: (a) Con el rango por defecto "7 días" (`es_7_stats.png`), "Por día" y "Qué días te concentras más" grafican exactamente las mismas 7 barras con la misma forma y pico, y usan iniciales ambiguas de una sola letra (`M`/`M` en español; `T`/`T` y `S`/`S` en inglés). (b) En `es_4_table.png`, las 18 columnas de la tabla periódica reducen cada celda a ~`18 dp` (`LabScreen.kt:439`), menos de la mitad del tamaño táctil mínimo (48 dp), dificultando tocar un elemento exacto. (c) En `es_5_element.png`, los datos fisicoquímicos ocupan la mayor parte del primer pantallazo y empujan las acciones de la app ("Usar en todos mis recipientes" y "Fabricar en el sintetizador") fuera de la vista inicial.
- **Recomendación**: Ocultar "Qué días te concentras más" en el rango de 7 días (mostrarla en 30 días y Todo) y cambiar el eje X a abreviaturas de 2 letras (`Lu Ma Mi Ju Vi Sá Do`). En `PeriodicTableGrid`, permitir desplazamiento horizontal con celdas de ~`34–40 dp` (o un interruptor "Vista completa / Zoom"). En `ElementDetail`, mover el bloque "En tus recipientes" y sus botones justo debajo de `MasteryProgress`.
- **Esfuerzo estimado**: medio

### 13. Puertas de acceso a Pro y "Estudiar con amigos" no anticipan requisitos ni listan todos los beneficios reales
- **Severidad**: 🟢 Menor
- **Dónde**: [screens/16_estudiar_con_amigos.png](screens/16_estudiar_con_amigos.png), [screens/14_pro.png](screens/14_pro.png), [code/ui/room/StudyRoomScreen.kt:99,117-121,146](code/ui/room/StudyRoomScreen.kt#L117-L121), [code/ui/pro/ProScreen.kt:115-123](code/ui/pro/ProScreen.kt#L115-L123).
- **Problema**: En `16_estudiar_con_amigos.png`, el estado sin sesión no informa que *crear* una sala requiere Pro (solo se descubre después de iniciar sesión con Google, `StudyRoomScreen.kt:146`). Por su parte, la lista `BENEFITS` en `ProScreen.kt:115-123` enumera 7 funciones, pero omite al menos 8 funciones marcadas como Pro en el resto de la app: crear salas de estudio, diario de logros, lugares, paletas/tinte/fondos/color de llama, sonidos de laboratorio, No molestar al trabajar, widget claro y etiquetas adicionales. Quien entra a Pro desde cualquiera de ellas no ve confirmado lo que va a desbloquear.
- **Recomendación**: Añadir una frase en `SignedOut` (`StudyRoomScreen.kt:119`): "Unirse con código es gratis; crear una sala es de Pro." Completar y agrupar la lista de beneficios en `ProScreen.kt:115-123` para que refleje todo lo que tiene etiqueta `· Pro` en la interfaz.
- **Esfuerzo estimado**: bajo

### 14. Títulos de medallas pegados entre columnas y texto repetitivo en retos completados
- **Severidad**: 🟢 Menor
- **Dónde**: [screens/es_9_medals.png](screens/es_9_medals.png) (primera fila: `Koala aprendiz` y `Koala constante`; sección superior de retos), [code/ui/medals/MedalViews.kt:363-390](code/ui/medals/MedalViews.kt#L363-L390), [code/ui/stats/StatsScreen.kt:589-593](code/ui/stats/StatsScreen.kt#L589-L593).
- **Problema**: En `MedalGrid` (`MedalViews.kt:363`), la `Row` de 4 columnas no tiene `horizontalArrangement` ni margen lateral en cada celda; los títulos `Koala aprendiz` y `Koala constante` quedan prácticamente unidos en una sola línea visual. En la misma pantalla, los 3 retos cumplidos repiten textualmente tres veces "¡Cumplido! Tu elemento raro ya está en la tabla." sin indicar qué elemento raro entregó cada reto.
- **Recomendación**: Añadir `horizontalArrangement = Arrangement.spacedBy(8.dp)` en la `Row` de `MedalGrid` (`MedalViews.kt:363`) y pasar a 3 columnas cuando el tamaño de fuente del sistema sea `>= 1.2f`. En retos completados (`StatsScreen.kt:590`), mostrar el elemento obtenido o compactar los retos ya terminados en una línea más breve.
- **Esfuerzo estimado**: bajo

### 15. El anillo `4/6` en inicio y la fila de Maestría en el Laboratorio carecen de contexto inmediato
- **Severidad**: 🟢 Menor
- **Dónde**: [screens/10_inicio_reposo.png](screens/10_inicio_reposo.png) y [screens/es_1_timer.png](screens/es_1_timer.png) (esquina superior izquierda), [screens/es_4_table.png](screens/es_4_table.png) (fila `Maestría`), [code/ui/main/MainScreen.kt:1439-1474](code/ui/main/MainScreen.kt#L1439-L1474), [code/ui/lab/LabScreen.kt:720-748](code/ui/lab/LabScreen.kt#L720-L748).
- **Problema**: El indicador `4/6` en la esquina superior izquierda no tiene etiqueta ("Hoy" o "Meta") ni pista visual de que es un botón tocable (`GoalRing`, `MainScreen.kt:1451`); junto a "5 pomodoros" en el centro genera ambigüedad entre meta diaria y progreso del plan. En `es_4_table.png`, la fila `Maestría □ 1 Bronce □ 30 Plata □ 0 Oro` no explica sus umbrales (5/10/15) y repite la misma escala metálica que las Medallas de `es_9_medals.png`.
- **Recomendación**: Mostrar una etiqueta mínima bajo el anillo (`Hoy` o `Sem.`) para diferenciar la meta del plan en curso. Hacer tocable la fila `MasterySummary` (`LabScreen.kt:727`) para desplegar una nota breve con los umbrales de maestría (5, 10 y 15 obtenciones; 2, 4 y 6 en sintéticos).
- **Esfuerzo estimado**: bajo

---

## Lo que conviene conservar

1. **Arranque directo del plan en un toque ([screens/10_inicio_reposo.png](screens/10_inicio_reposo.png))**: el botón "Iniciar", el reloj en tipografía monoespaciada y los chips de etiqueta están en la primera vista sin pasos previos obligatorios, lo que reduce el tiempo hasta iniciar una sesión.
2. **Agrupación de Configuración en tres categorías ([screens/13_configuracion.png](screens/13_configuracion.png)) y hojas inferiores para tareas secundarias ([screens/es_5_element.png](screens/es_5_element.png), [screens/es_6_synth.png](screens/es_6_synth.png))**: agrupar once secciones en tres bloques con subtítulos y abrir fichas o recetas en `ModalBottomSheet` mantiene el contexto y permite volver en un gesto.
3. **Filtros visuales en pantallas densas ([screens/es_4_table.png](screens/es_4_table.png), [screens/es_9_medals.png](screens/es_9_medals.png))**: resaltar familias químicas desde la leyenda de la tabla periódica y filtrar medallas por estado ("Todas / Ganadas / En curso") con arcos de porcentaje en las pendientes facilita ubicar objetivos concretos dentro de listas largas.
