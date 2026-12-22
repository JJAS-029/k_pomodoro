# Revisión de UI, UX, usabilidad y accesibilidad (diciembre 2026, versión 1.6)

Hecha con el [Elephant–Goldfish Model](https://github.com/google/elephant-goldfish-model): un "elefante" con
todo el contexto escribe `brief.md`; tres "peces dorados" (Gemini, cada uno en una sesión nueva, solo
lectura y sin historial) revisan la app solo con el brief, 26 capturas y una copia del código de `ui/` y los
textos; un cuarto pez dorado junta los informes.

| Archivo | Qué es |
|---|---|
| `brief.md` | Lo que leyeron los revisores |
| `prompts/` | Rol y reglas de cada revisor (`_comun.md` + uno por rol) |
| `informe_ui.md` | UI visual |
| `informe_ux.md` | UX y usabilidad (incluye la prueba de comprensión) |
| `informe_a11y.md` | Accesibilidad (WCAG 2.2 AA y Android) |
| `informe_sintesis.md` | Hallazgos unidos, contradicciones resueltas y plan priorizado |

Las capturas y la copia del código no se guardan aquí; las rutas `screens/` y `code/` de los informes se
refieren a ellas (`code/ui/...` = `android/app/src/main/java/com/jjas/labpomodoro/ui/...`).

Para repetirla: `agy -p "Lee indice.md, prompts/_comun.md y prompts/<rol>.md ..." --model gemini-4-neon-high --mode plan --sandbox`
desde una carpeta con `brief.md`, `screens/`, `code/` e `indice.md`.

## Aplicado en la versión 1.7 (grupo "Hacer ya")

| # | Recomendación | Qué se hizo |
|---|---|---|
| 1 | Confirmar acciones destructivas | Detener el plan siempre pide confirmación; saltar, solo en sesiones de trabajo (saltar un descanso no pierde nada) |
| 2 | Burbuja de elementos nuevos | Botón ✕ visible, acción "Descartar" para TalkBack, contador "99+"; más de 12 recompensas de golpe (p. ej. historial restaurado) se entregan ya vistas, sin burbuja |
| 3 | Nieve de temporada | 14 partículas (antes 26), solo en la parte de arriba y se desvanecen antes del reloj; opacidad máx. 0.18; gris verdoso en modo claro |
| 4 | Contrastes | `readableOn()` ajusta colores dinámicos a 4.5:1 (texto de la sesión, estados de salas, liga, maestría); elementos sin descubrir al 60 %; pista del anillo de meta en `outline`; barras del laboratorio con colores del tema |
| 5 | TalkBack y áreas táctiles | `+`/`−` dicen "Aumentar/Disminuir …"; "Fusionar" dice qué fusiona; filas de interruptor con `Role.Switch`; chips de etiqueta, colores y etiqueta en curso con área de 48 dp, rol y estado |
| 6 | Anuncios | El reloj se lee "Quedan 24 minutos y 41 segundos"; cambio de sesión, meta cumplida y fusión con `liveRegion`; avisos temporales con el tiempo recomendado por accesibilidad |
| 7 | Ajustar el plan | "Ajustar plan" como chip con ícono; en la hoja, la nota "solo para el próximo plan" va con las duraciones y las metas tienen su propio título ("se guardan para todos tus planes") |
| 8 | Permiso de alarmas exactas | Se pide al terminar el primer pomodoro, no al iniciarlo |
| 9 | Menú | "Cristalería" en el menú; ícono de grupo para "Estudiar con amigos" |
| 10 | Solo por color | Liga con ▲/▼ y "zona de ascenso/descenso" para TalkBack; puntos pendientes más chicos que los hechos; actínidos cuadro y lantánidos círculo |
| 11 | Alineación | Mosaicos de Estadísticas con la misma altura; separación y elipsis en la cuadrícula de medallas |
| 12 | Gráficas | Días en dos letras ("Lu, Ma, Mi"); sin la gráfica repetida en "7 días"; barras atenuadas más visibles; las letras del eje no se leen sueltas en TalkBack |

No se aplicó: el texto "Sesión X de Y" bajo el reloj (se decidió antes usar el indicador con íconos; TalkBack ya lo lee), chips de la leyenda de la tabla a 48 dp (miden ~32 dp y cumplen WCAG 2.2 AA; a 48 dp la leyenda ocuparía media pantalla) y los márgenes de borde a borde de las filas que se desplazan.

## Aplicado en la versión 1.8 (grupo "Siguiente versión")

| Recomendación | Qué se hizo |
|---|---|
| Tabla periódica en vertical | Selector Tabla / Ampliada / Lista: la ampliada tiene casillas de 48 dp y se desliza de lado; la lista tiene buscador (nombre, símbolo o número) y filas grandes |
| Reducir movimiento | Ajuste en Apariencia y activación automática si Android tiene las animaciones quitadas (`LocalReduceMotion`): quietos el líquido, las partículas, el ladeo con el sensor, las fichas que giran, el destello del vidrio, la llama y la burbuja; sin confeti, lluvia ni temporada |
| Gráficas accesibles | Calendario del año con resumen por mes para TalkBack, días sin enfoque más distintos y leyenda "Menos … Más"; gráficas de barras con acciones "Barra anterior / siguiente" y el valor anunciado |
| Letra grande | Con letra del sistema por encima de 115 % la pantalla principal se desplaza (recipiente de alto fijo); botones del dock que crecen; anillo de meta que escala; nombres del menú en dos líneas |
| Guía inicial | La primera vez, 3 pasos (bienvenida, recipiente, controles) y aviso de que la completa está en el menú; botón "Anterior", "Paso X de Y" para TalkBack, puntos centrados y el paso de controles con las entradas actuales del menú |

## Aplicado en la versión 1.9 (grupo "Pulido")

| Recomendación | Qué se hizo |
|---|---|
| Tarjetas y formas | Tarjetas de la ficha, el laboratorio y las estadísticas en `surfaceContainerHigh` con `shapes.medium` |
| Sintetizador y textos | Botones "Fusionar" tonales; nota de que llegar a 0 no borra el descubrimiento ni la maestría; "Siguiente elemento básico / raro" |
| Medallas | Contadores sin borde de píldora; filtro con botones unidos (como el resto de la app); barra de avance con `ProgressBarRangeInfo` |
| Pro y Estudiar con amigos | Íconos vectoriales en lugar de emojis; título en el color principal; lista de beneficios completa (salas, reloj, notas/no molestar); en salas sin sesión, tarjeta tonal que avisa que unirse es gratis y crear requiere Pro |
| Ficha del elemento | "En tus recipientes" y su botón justo después de la maestría; columnas de datos alineadas; rareza como insignia tonal |
| Foco de TalkBack | Medallas apagadas por el filtro y casillas atenuadas por la leyenda no se tocan ni se leen |
| Semántica | "Config" → "Ajustes"; la repisa es decorativa para TalkBack; modo ambiente anuncia "Volver al temporizador" |
| Detalles de la pantalla principal | El anillo de meta dice "Hoy" o "Semana"; el botón ☰ es tonal como los demás del dock |

No se aplicó: el arco índigo de las medallas en curso (se dibuja fuera de Compose, sin acceso al tema), el encabezado compartido tipo `TopAppBar`, mostrar qué elemento dio cada reto y la madera de la repisa (es parte del dibujo del laboratorio).

## Segunda revisión (versión 1.9.1)

Mismos revisores y prompts, en sesiones nuevas, con 33 capturas (incluye tabla ampliada/lista,
confirmación al detener y tableta). El sintetizador comparó con la primera revisión: ver
[`segunda-1.9.1/informe_sintesis.md`](segunda-1.9.1/informe_sintesis.md), sección 6.

Después de esta revisión, en la 1.10 ya se aplicó: arco de medallas con el color terciario del
tema, encabezado compartido (`ScreenHeader`, marcado como encabezado para TalkBack) en todas las
pantallas secundarias, qué elemento dio cada reto, "Ajustes" en la guía, y ancho de lectura en
tabletas.

## Aplicado en la versión 1.11 (pendientes de la segunda revisión)

| Recomendación | Qué se hizo |
|---|---|
| Pausar con TalkBack | El botón se anuncia como "Pausar" / "Reanudar" (botón), ya no como conmutador "activado" |
| Elemento nuevo y metas | La burbuja de elemento nuevo abre la tabla sin carrera con el cierre; la celebración de la meta espera a que terminen las de medallas; aviso "¡N elementos al laboratorio!" |
| Contraste | Íconos y puntos del indicador de sesión con 3:1 sobre el fondo; brillo del vidrio oscuro más suave; título de la tabla de maestría legible; pistas de todas las barras de progreso en `outline`; celdas vacías del calendario con borde; barra de maestría con el color metálico ajustado a 3:1 |
| Movimiento reducido | Barras onduladas planas; el líquido no ondula ni cae el chorrito; sin ondas al tocar el recipiente; la mutación hacia el siguiente elemento se queda quieta; `MotionScheme.standard()` sin rebotes; el ajuste de animaciones de Android se vuelve a leer al regresar a la app |
| Acciones destructivas | "Detener" y "Saltar" en rojo; confirmación al borrar una etiqueta (las sesiones conservan su tiempo) y al salir de las ligas |
| Hojas inferiores y menú | Hojas largas debajo de la barra de estado (conservan las esquinas); en el menú ☰ la fila App queda fija al pie y se quitó "Ajustar este plan" en reposo (ya está en el inicio) |
| Ajustes | La sección repetida "Apariencia" dentro de Apariencia ahora es "Color y movimiento"; las opciones sin color ya no muestran un círculo vacío; el valor de los selectores +/− se anuncia al cambiar |
| Semántica | Títulos de sección marcados como encabezados (ajustes, estadísticas, cristalería, menú); grupos de opciones con `selectableGroup`; tarjetas de cifras leídas como una sola; cada medalla se anuncia "Ganada, oro" o "En curso, 67 %" |

Quedan para después: carruseles de borde a borde, objetivos de 48 dp en la leyenda y avatares,
rediseño de la guía y la línea extra del panel activo.

## Aplicado en la versión 1.12 (resto de la segunda revisión)

Con esta versión queda aplicada toda la segunda revisión, salvo lo que se dejó a propósito (abajo).

| Recomendación | Qué se hizo |
|---|---|
| Carruseles de borde a borde | Etiquetas, plantillas y chips de ajustes llegan hasta el borde de la pantalla y respetan el margen al inicio y al final; la tabla ampliada igual |
| Objetivos de 48 dp | Leyenda de familias, avatares de la liga (ahora botones de opción), sonidos de concentración, idioma, plantillas del plan y la etiqueta actual (ahora chip con lápiz) |
| Guía | Controles con la misma forma que en la pantalla (pausa como píldora); grupos del menú iguales al menú real; versión compacta en la bienvenida; "Listo" al final |
| Panel activo | Título de la fase legible; chip del reactivo que abre su ficha; "Sesión X de Y · Termina HH:MM" |
| TalkBack | Etiqueta en todos los campos de texto; tiempos dichos en palabras; casillas leídas "nombre, familia, tienes N, maestría de plata"; regiones vivas en mensajes, búsqueda y banners; mapa de calor con acciones "día/mes anterior/siguiente"; el modo ambiente no se activa solo con TalkBack |
| Celebraciones | Una sola celebración a la vez (meta > medalla > premio > pomodoro); panel final con meta del día, racha y elementos ganados |
| Editor del plan | Pie fijo con "Listo" e "Iniciar este plan"; aviso cuando la última sesión se recorta; pista de pulsación larga |
| Pulido | Puntos de maestría en las casillas; búsqueda con ícono y botón de borrar; gráfica con línea de máximo y "Hoy"; puntos saltados tachados; nombres de color en las etiquetas; difuminado de la repisa; tarjetas de cifras con alto uniforme; tarjetas tonales (`surfaceContainerHigh/Highest`) en lugar de `surfaceVariant`; botones de salir de sala en rojo |
| Barra superior fija | `ScreenHeader` como barra con flecha atrás e ícono, fuera del desplazamiento, en ajustes, estadísticas, Pro, salas y laboratorio |
| Ajustes | Grupos como tarjetas con chevrón; metas diarias dentro de Temporizador; interruptores bloqueados abren Pro; "Ajustes" en todas partes |
| Estadísticas | Orden: resumen, gráficas, etiquetas, lugares, año, diario; estado vacío con botón para iniciar un pomodoro |
| Pro | Beneficios agrupados (enfoque, juntos, aspecto, datos) en una tarjeta; insignia "Activo" |
| Laboratorio | Pestañas fijas arriba; la vista de la tabla se recuerda y la primera vez se elige sola (lista con TalkBack o letra grande, ampliada en teléfonos, tabla en tabletas); el sintetizador sigue abierto tras fusionar; tamaños que crecen con la letra |
| Tienda de cristalería | Gasta primero los repetidos más abundantes y el diálogo dice cuáles se usarán |

Se dejó a propósito: títulos de sección en el color principal (se prefieren títulos fuertes),
"¡Experimento completado!" (voz de la marca), "Enfoque" y "Trabajo" como conceptos distintos, y
deshacer al saltar un descanso.
