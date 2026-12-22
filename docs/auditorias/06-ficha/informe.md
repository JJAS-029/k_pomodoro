## Hallazgos

1. **Severidad**: 🔴 Bloqueador
   - **Dónde**: `ficha/es-419/full_description.txt` («Lugares: descubre dónde te concentras mejor (la ubicación se queda en tu teléfono).»), `ficha/en-US/full_description.txt` («Places: find out where you focus best (your location stays on your phone).») frente a `ficha/seguridad-de-los-datos.md` (secciones «De dónde sale cada dato» y «1. Ubicación aproximada»).
   - **Problema**: La ficha afirma de forma absoluta que la ubicación se queda en el teléfono, pero la declaración de seguridad de los datos marca **Ubicación aproximada** como recopilada y compartida (AdMob y Analytics por IP). Además, en Lugares (Pro) la app envía coordenadas al servicio de direcciones de Android para sugerir colonia o ciudad, y ese nombre resultante sí se sube al respaldo en la nube (`ficha/seguridad-de-los-datos.md`, líneas 9, 46 y 98). Esta contradicción con la sección de Seguridad de los datos puede provocar un rechazo en Play.
   - **Recomendación**: Cambiar el paréntesis por una redacción exacta que aclare que las coordenadas no se guardan en los servidores de la app y que, con respaldo en la nube, solo se guarda el nombre del lugar.

2. **Severidad**: 🔴 Bloqueador
   - **Dónde**: `capturas/es-419/1_timer.png` («Cada pomodoro te da un elemento»), `capturas/en-US/1_timer.png` («Every pomodoro earns you an element»), `capturas/es-419/feature-graphic-nueva.png`, `capturas/en-US/feature-graphic-nueva.png`, `ficha/es-419/feature-graphic.png` y `ficha/en-US/feature-graphic.png` («Cada pomodoro te da un elemento de la tabla periódica.» / «Every pomodoro earns you an element of the periodic table.»).
   - **Problema**: Promete un elemento por cada pomodoro, pero en la app los elementos se obtienen por tiempo acumulado: uno básico cada **25 min** de enfoque y uno raro cada **60 min** (`textos-app/app_strings_elements.md` › `el_detail_source_basic`, `textos-app/app_strings_progress.md` › `prog_guide_elements_body1`). Como el usuario puede ajustar la duración del pomodoro o recortar el último a 20 min (visible en `capturas/es-419/2_plan.png`), completar un pomodoro no siempre otorga un elemento.
   - **Recomendación**: Reemplazar la frase por «Cada 25 min de enfoque ganas un elemento» / «Every 25 min of focus earns an element».

3. **Severidad**: 🔴 Bloqueador
   - **Dónde**: `ficha/es-419/full_description.txt` («Colores de Material You y vidrio realista que deforma el líquido como una lente.») y `ficha/en-US/full_description.txt` («Material You colors and realistic glass that bends the liquid like a lens.»).
   - **Problema**: Se promocionan dos beneficios de pago (Pro) sin indicar sus requisitos de sistema: Material You exige **Android 12 o superior** (`textos-app/app_strings_settings.md` › `set_requires_android_12`) y el vidrio realista exige **Android 13+** (`textos-app/app_strings_settings.md` › `set_pro_benefit_glass`). Un comprador en una versión anterior de Android no recibirá lo anunciado.
   - **Recomendación**: Añadir explícitamente «(Android 12+)» a Material You y «(Android 13+)» al vidrio realista en ambos idiomas.

4. **Severidad**: 🔴 Bloqueador
   - **Dónde**: `ficha/es-419/wear-screenshots/1_app.png`, `ficha/es-419/wear-screenshots/2_tile.png`, `ficha/es-419/full_description.txt` y `ficha/en-US/full_description.txt`.
   - **Problema**: Las capturas del reloj en español muestran la etiqueta desactualizada **«Trabajo»**, mientras que en la 1.12 la sesión se llama **«Enfoque»** (`textos-app/wear_strings.md` › `work`; las capturas de `en-US` ya dicen «Focus»). Además, la ficha sube capturas de tarjeta y complicación de Wear OS, pero la descripción no menciona Wear OS ni advierte que el modo sin teléfono, la tarjeta y la complicación son Pro (`textos-app/app_strings_settings.md` › `set_pro_benefit_watch`, `textos-app/wear_strings.md` › `complication_pro`).
   - **Recomendación**: Volver a capturar `ficha/es-419/wear-screenshots/1_app.png` y `2_tile.png` con la versión 1.12 («Enfoque») y documentar en la descripción qué incluye Wear OS y qué requiere Pro.

5. **Severidad**: 🟡 Mayor
   - **Dónde**: `ficha/es-419/full_description.txt` y `ficha/en-US/full_description.txt`.
   - **Problema**: Las descripciones corresponden a la 1.9 y omiten novedades centrales de la 1.12 confirmadas en `textos-app/`: salas para estudiar con amigos (`app_strings_main.md` › `room_title`; unirse incluido, crear Pro en `app_strings_settings.md` › `set_pro_benefit_rooms`), cristalería y mecheros (`app_strings_elements.md` › `shop_intro`), retos semanales (`app_strings_progress.md` › `challenge_section`), plantillas, etiquetas, metas diarias/semanales y cuenta regresiva (`app_strings_main.md` › `template_title`, `tag_question`, `goal_title`, `countdown_section`), mapa de calor «Tu año» (`app_strings_progress.md` › `heat_section`), respaldo local a archivo (`app_strings_settings.md` › `file_backup_desc`), y beneficios Pro como diario de enfoque, No molestar, sonidos de laboratorio, paletas/tinte/llama y widget claro (`app_strings_settings.md` › `set_pro_benefit_focus`, `set_pro_benefit_palettes`; `app_strings.md` › `widget_light_description`). Adicionalmente, la promesa «Si Android cierra la app o reinicias el teléfono, tu plan sigue donde iba» es **sin verificar** en `brief.md` y `textos-app/`.
   - **Recomendación**: Actualizar ambas descripciones completas con las funciones de la 1.12, separar con claridad qué requiere Pro (indicando suscripción o pago único) y retirar o confirmar antes de publicar la frase sobre reinicio del teléfono.

6. **Severidad**: 🟡 Mayor
   - **Dónde**: `capturas/es-419/4_element.png` («Qué es, para qué sirve y quién lo descubrió») y `capturas/en-US/4_element.png` («What it is, what it's for, who found it»).
   - **Problema**: El subtítulo no coincide con la pantalla: la ficha abierta es la del Oro (`Au`), que muestra «Se conoce desde la prehistoria» / «Known since prehistory» (no muestra descubridor) y la sección «Para qué sirve» (`app_strings_elements.md` › `el_detail_uses_title`) no aparece en pantalla. En `es-419`, la última fila de `Propiedades` queda cortada por el borde inferior.
   - **Recomendación**: Sustituir esta captura por la pantalla de Cristalería (ver sección Capturas) o, si se mantiene, capturar un elemento con descubridor conocido donde sí se vea «Para qué sirve» y sin recorte inferior.

7. **Severidad**: 🟡 Mayor
   - **Dónde**: `capturas/es-419/2_plan.png` («Horas, descansos, etiquetas y metas») y `capturas/en-US/2_plan.png` («Hours, breaks, tags and goals»).
   - **Problema**: El subtítulo promete «metas» / «goals», pero en `es-419` no se ven en absoluto y en `en-US` apenas asoma el título cortado al borde inferior («Goals · kept for all your plans»). En cambio, las **plantillas** (`Rápido`, `Estudio`, `Profundo`) ocupan la parte superior y no se mencionan.
   - **Recomendación**: Cambiar el subtítulo a «Plantillas, horas, descansos y etiquetas» / «Templates, hours, breaks and tags».

8. **Severidad**: 🟡 Mayor
   - **Dónde**: `capturas/es-419/` y `capturas/en-US/` (`1_timer.png` a `8_medals.png`).
   - **Problema**: Dos capturas (`6_stats.png` y `7_year.png`) muestran la misma pestaña (`Tu progreso › Estadísticas`), mientras faltan por completo **Salas para estudiar con amigos** y **Cristalería**. Además, la tabla periódica (`3_table.png`) queda en tercer lugar detrás de un formulario denso (`2_plan.png`), restando fuerza al diferenciador principal en las primeras dos capturas del carrusel.
   - **Recomendación**: Subir la tabla periódica a la posición 2, eliminar la duplicidad de Estadísticas para mostrar Salas de estudio y reemplazar `4_element.png` por Cristalería.

9. **Severidad**: 🟡 Mayor
   - **Dónde**: `capturas/es-419/7_year.png` y `capturas/en-US/7_year.png`.
   - **Problema**: Encima de «Tu año» / «Your year» aparece medio botón cortado (`Activar lugares` / `Turn on places`). Debajo, el Diario repite tres veces seguidas la misma nota (`Vocabulario: 40 palabras nuevas` / `Read two papers on catalysis`) y dos veces `Borrador de la introducción listo` / `Intro draft done`, lo que delata datos de prueba. Además, el Diario ocupa media captura y es Pro (`app_strings_settings.md` › `set_pro_benefit_focus`), sin aclararlo.
   - **Recomendación**: Recapturar con el desplazamiento alineado al inicio de «Tu año» / «Your year» (sin el botón cortado), usar entradas de diario variadas y señalar en el subtítulo que el Diario es Pro.

10. **Severidad**: 🟡 Mayor
    - **Dónde**: `ficha/es-419/short_description.txt` («Timer Pomodoro: tu tiempo de enfoque...»), `ficha/en-US/short_description.txt` («Pomodoro timer where your focus time...»), `ficha/es-419/full_description.txt` («Respaldo gratis en la nube...») y `ficha/en-US/full_description.txt` («Free cloud backup...»).
    - **Problema**: Las descripciones cortas repiten las tres palabras clave del título (`Timer`, `Pomodoro`, `enfoque` / `Pomodoro`, `timer`, `focus`) y desperdician un campo clave de ASO donde faltan términos de alta búsqueda como «temporizador», «estudiar», «concentración» y «study». Además, el uso de «gratis» / «free» en `full_description.txt` es innecesario en una app con compras integradas y conviene evitarlo por políticas de metadatos de Play.
    - **Recomendación**: Reescribir ambas descripciones cortas con palabras clave complementarias al título y sustituir «Respaldo gratis» / «Free cloud backup» por «Respaldo opcional» / «Optional cloud backup».

11. **Severidad**: 🟡 Mayor
    - **Dónde**: `ficha/es-419/full_description.txt` («La app funciona sin internet y sin cuenta.») y `ficha/en-US/full_description.txt` («The app works offline and without an account.»).
    - **Problema**: La frase contradice parcialmente las funciones descritas justo arriba: las ligas (`app_strings_settings.md` › `set_league_sign_in_desc`), el respaldo en la nube (`set_backup_signed_out_desc`) y las salas de estudio (`app_strings_main.md` › `room_sign_in_needed`) requieren cuenta de Google y conexión.
    - **Recomendación**: Precisar que el temporizador, la tabla periódica, la cristalería y las estadísticas funcionan sin internet ni cuenta, y que solo respaldo en la nube, ligas y salas necesitan cuenta de Google.

12. **Severidad**: 🟢 Menor
    - **Dónde**: `ficha/*/feature-graphic.png` y `capturas/*/feature-graphic-nueva.png`.
    - **Problema**: `ficha/*/feature-graphic.png` está desactualizada (ícono anterior del koala, paleta vieja y matraz cortado). `capturas/*/feature-graphic-nueva.png` unifica bien el estilo, pero además de la promesa inexacta del hallazgo 2, corta la base del mechero contra el borde inferior de la tarjeta, no muestra reloj ni elementos de la tabla periódica, usa un líquido gris poco llamativo en `en-US` (Osmio) y divide el titular en dos líneas en `es-419`.
    - **Recomendación**: Rehacer la destacada sobre la base visual de `feature-graphic-nueva.png` con menos texto, el recipiente y mechero completos junto al reloj o fichas de elementos, un color vibrante en ambos idiomas y márgenes seguros.

13. **Severidad**: 🟢 Menor
    - **Dónde**: `ficha/es-419/full_description.txt` («Sonidos de concentración: ruido blanco, rosa y café...»), `capturas/es-419/8_medals.png` («Gana medallas y retos») y `capturas/en-US/8_medals.png` («Earn medals and challenges»).
    - **Problema**: En la app se usa **«sonidos de enfoque»** y **«ruido marrón»** (`app_strings_settings.md` › `set_pro_benefit_sounds`, `set_sound_brown`), no «concentración» ni «ruido café». Por otro lado, «ganar retos» y «earn challenges» resultan poco naturales (los retos se cumplen o completan).
    - **Recomendación**: Alinear la descripción con «sonidos de enfoque» y «ruido marrón», y renombrar el título de `8_medals.png` a «Retos semanales y medallas» / «Weekly challenges & medals».

14. **Severidad**: 🟢 Menor
    - **Dónde**: Todas las imágenes de `capturas/*/` (`10:25` y `3G`), `capturas/*/1_timer.png` (`Termina 4:46 p.m.` / `Ends 4:30 PM`) y `ficha/*/wear-screenshots/3_complication.png`.
    - **Problema**: El icono `3G` en la barra de estado de las 16 capturas luce anticuado; en `1_timer.png`, la hora del sistema (`10:25`) no cuadra con la hora de fin de un plan de 9 sesiones (`4:46 p.m.` / `4:30 PM`). En `3_complication.png`, la carátula repite 4 veces la complicación de la app (`25M` tres veces más el ícono inferior), dando aspecto de prueba técnica.
    - **Recomendación**: Usar solo Wi-Fi o `5G` en la barra de estado, alinear la hora al capturar `1_timer.png` y mostrar una sola complicación en una carátula realista en `3_complication.png`.

15. **Severidad**: 🟢 Menor
    - **Dónde**: `ficha/es-419/full_description.txt` y `ficha/en-US/full_description.txt` (encabezados de sección en líneas 3, 9, 16, 21 y 25).
    - **Problema**: Los cinco encabezados combinan emojis con mayúsculas sostenidas; aunque el bloqueo estricto de Play recae en el título, evitar mayúsculas sostenidas y emojis decorativos en la descripción mejora la legibilidad y reduce el riesgo de alertas de metadatos.
    - **Recomendación**: Usar encabezados claros en formato oración y sin emojis.

---

## Textos propuestos

### Español (Latinoamérica, es-419)

**1. Título** (30 caracteres / máx. 30)
```text
Lab Pomodoro: timer de enfoque
```

**2. Descripción corta** (76 caracteres / máx. 80)
```text
Temporizador de estudio: concéntrate y gana elementos de la tabla periódica.
```

**3. Descripción completa** (≤ 4000 caracteres)
```text
Lab Pomodoro convierte tus sesiones de enfoque y estudio en experimentos de laboratorio. Mientras trabajas, el líquido de tu matraz se evapora; al descansar, se vuelve a llenar. Cada minuto que te concentras te acerca a un nuevo elemento de la tabla periódica.

Un temporizador Pomodoro pensado para tu rutina
• Indica cuántas horas quieres enfocarte y arma tu plan completo: pomodoros, descansos cortos y largos.
• Elige plantillas listas (Rápido, Estudio, Profundo) o guarda las tuyas, organiza sesiones con etiquetas («¿En qué vas a trabajar?») y ajusta el plan sobre la marcha.
• Fija metas diarias o semanales y agrega una cuenta regresiva para tu próximo examen o entrega.
• Sigue el tiempo desde la notificación con controles, una ventana flotante, el widget, el botón de ajustes rápidos o accesos directos.
• Incluye app complementaria para Wear OS para seguir y controlar tus sesiones desde el reloj.

Colecciona los 118 elementos y equipa tu laboratorio
• Cada 25 minutos de enfoque ganas un elemento básico y cada 60 minutos uno raro.
• Fusiona elementos en el sintetizador: sus números atómicos se suman (H + U → Np). Es la única forma de crear los sintéticos.
• Cambia elementos repetidos por cristalería nueva (matraces Kitasato y de destilación, crisol, cristalizador, embudo de decantación) y mecheros, sin gastar el último de cada elemento ni perder tu maestría.
• Tus elementos llenan los recipientes y se comportan como en la realidad: el sodio burbujea, el neón brilla, el mercurio refleja como metal.
• Toca cualquier elemento para consultar para qué sirve, su historia y propiedades reales (datos de PubChem), y sube su maestría a bronce, plata y oro.

Salas de estudio, retos, medallas y ligas
• Estudia con amigos en salas compartidas: el mismo plan y descansos al mismo tiempo, viendo quién sigue concentrado (sin chat). Unirse a una sala no requiere Pro.
• Retos semanales con un elemento raro de premio, 17 medallas de constancia y recordatorio opcional para no romper tu racha.
• Ligas semanales opcionales: compite en grupos de hasta 30 personas con tus minutos de enfoque y sube del Hidrógeno al Platino.

Conoce cómo te concentras
• Estadísticas por día, mes, día de la semana, hora y etiqueta, más el mapa de calor «Tu año» para ver tus últimos 12 meses de un vistazo.
• Respaldo opcional en la nube con tu cuenta de Google o en archivo local sin cuenta, para cambiar de teléfono sin perder tu progreso.

Lab Pomodoro Pro (suscripción mensual o anual, o pago único)
• Sin anuncios.
• Crea salas para estudiar con amigos (unirse está incluido sin Pro).
• Wear OS independiente: tu plan corre en el reloj sin el teléfono, más tarjeta y complicación en la carátula.
• Diario de enfoque (una línea por pomodoro), No molestar automático durante el enfoque y sonidos de laboratorio.
• Sonidos de enfoque (ruido blanco, rosa y marrón, lluvia y olas) y modo ambiente atenuado.
• Personalización: paletas de color, tinte del cristal, color de la llama, fondos de laboratorio, widget claro, pantalla limpia, colores de Material You (Android 12+) y vidrio realista (Android 13+).
• Lugares: descubre dónde te concentras mejor (las coordenadas se guardan solo en tu teléfono; si activas respaldo en la nube, únicamente se guarda el nombre del lugar).
• Exporta tu historial a CSV.

El temporizador, la tabla periódica, la cristalería y tus estadísticas funcionan sin internet ni cuenta. Solo necesitas una cuenta de Google si usas respaldo en la nube, ligas o salas de estudio. Disponible en español e inglés.

¿Ideas o sugerencias? Escribe a ciencia.koala@gmail.com.
```

**4. Novedades de la 1.12** (437 caracteres / máx. 500)
```text
Lanzamiento de Lab Pomodoro 1.12:
• Salas de estudio: el mismo plan con amigos (unirse sin Pro; crear es Pro).
• Wear OS: sigue tu sesión en el reloj (con Pro corre sin teléfono, con tarjeta y complicación).
• Cristalería: desbloquea recipientes y mecheros con elementos repetidos.
• Retos semanales, mapa «Tu año», plantillas, etiquetas, metas y cuenta regresiva.
• Nuevo en Pro: diario de enfoque, No molestar y sonidos de laboratorio.
```

---

### Inglés (EE. UU., en-US)

**1. Title** (25 caracteres / máx. 30)
```text
Lab Pomodoro: Focus Timer
```

**2. Short description** (76 caracteres / máx. 80)
```text
Study sessions turn into chemistry: collect all 118 periodic table elements.
```

**3. Full description** (≤ 4000 caracteres)
```text
Lab Pomodoro turns your focus and study sessions into lab experiments. While you work, the liquid in your flask evaporates; when you rest, it fills back up. Every minute you focus brings you closer to a new element of the periodic table.

A Pomodoro timer built for your routine
• Choose how many hours you want to focus and get the full plan: pomodoros, short breaks and long breaks.
• Pick ready-made templates (Quick, Study, Deep work) or save your own, tag sessions ("What are you working on?") and adjust your plan on the fly.
• Set daily or weekly goals and add a countdown to an upcoming exam or deadline.
• Follow your timer from the notification with controls, a floating window, the home screen widget, the Quick Settings tile or app shortcuts.
• Includes a Wear OS companion app to follow and control sessions from your wrist.

Collect all 118 elements and upgrade your lab
• Every 25 minutes of focus earns a basic element, and every 60 minutes earns a rare one.
• Fuse elements in the synthesizer: their atomic numbers add up (H + U → Np). It's the only way to create synthetic elements.
• Trade duplicate elements for new glassware (Büchner and distillation flasks, crucible, crystallizing dish, separatory funnel) and burners—without spending your last copy or losing mastery.
• Your elements fill your vessels and behave like the real thing: sodium fizzes, neon glows, mercury shines like molten metal.
• Tap any element for its uses, history and real chemical properties (PubChem data), and level up its mastery to bronze, silver and gold.

Study rooms, challenges, medals and leagues
• Study with friends in synced rooms: share the same plan and breaks and see who stays focused (no chat). Joining a room does not require Pro.
• Weekly challenges that award a rare element, 17 medals for consistency and an optional streak reminder.
• Optional weekly leagues: compete in groups of up to 30 people with your focus minutes and climb from Hydrogen to Platinum.

Understand how you focus
• Stats by day, month, weekday, hour and tag, plus the "Your year" heatmap covering the last 12 months.
• Optional cloud backup with your Google account or local file backup with no account needed, so you can switch phones without losing progress.

Lab Pomodoro Pro (monthly, yearly or one-time purchase)
• No ads.
• Create rooms to study with friends (joining is included without Pro).
• Standalone Wear OS: run your plan on the watch without your phone, plus a tile and watch face complication.
• Focus journal (one line per pomodoro), automatic Do Not Disturb during focus and lab sounds.
• Focus sounds (white, pink and brown noise, rain and waves) and dimmed Ambient mode.
• Customization: color palettes, glass tint, burner flame color, lab backgrounds, light widget, clean screen, Material You colors (Android 12+) and realistic glass (Android 13+).
• Places: see where you focus best (coordinates are stored only on your phone; if cloud backup is on, only the place name is backed up).
• Export your history to CSV.

The timer, periodic table, glassware and stats work offline and without an account. A Google account is only required for cloud backup, leagues and study rooms. Available in English and Spanish.

Ideas or suggestions? Write to ciencia.koala@gmail.com.
```

**4. What's New in 1.12** (427 caracteres / máx. 500)
```text
Lab Pomodoro 1.12 is here:
• Study with friends: share the same plan in sync (joining is included; creating rooms is Pro).
• Wear OS app: control sessions on your watch (Pro runs without your phone, plus tile & complication).
• Glassware: trade duplicate elements for new vessels and burners.
• Weekly challenges, Your year heatmap, templates, tags, goals & countdowns.
• New in Pro: focus journal, Do Not Disturb & lab sounds.
```

---

## Capturas

**Cambios de pantallas propuestos:**
- **Subir `3_table.png` a la posición 2**: en las primeras dos capturas el usuario ve de golpe el temporizador con matraz + la tabla periódica completa.
- **Quitar `6_stats.png` y agregar Salas para estudiar con amigos (posición 4)**: `6_stats.png` y `7_year.png` muestran la misma pestaña (`Tu progreso › Estadísticas`); conservar `7_year.png` (limpia, sin botón cortado ni notas repetidas) libera un espacio para la mayor novedad social de la 1.12.
- **Reemplazar `4_element.png` por Cristalería y mecheros (posición 6)**: `4_element.png` actualmente contradice su subtítulo y Cristalería muestra una novedad muy visual de la 1.12 (si se prefiere conservar la ficha de elemento, recapturarla con un elemento de descubridor conocido donde sí aparezca «Para qué sirve»).
- **Wear OS**: mantener sus 3 capturas en la sección específica de Wear OS, recapturando `es-419/1_app.png` y `es-419/2_tile.png` con «Enfoque» y limpiando `3_complication.png` a una sola complicación.

| Orden | Pantalla | es-419: Título (≤ 30) / Subtítulo (≤ 45) | en-US: Title (≤ 30) / Subtitle (≤ 45) |
|---|---|---|---|
| 1 | Temporizador (`1_timer.png`, hora alineada y líquido vibrante en ambos idiomas) | **Tu enfoque se vuelve química** (28)<br>Cada 25 min de enfoque ganas un elemento (40) | **Turn focus into chemistry** (25)<br>Every 25 min of focus earns an element (38) |
| 2 | Tabla periódica (`3_table.png`) | **Completa la tabla periódica** (27)<br>118 elementos por descubrir y dominar (37) | **Complete the periodic table** (27)<br>118 elements to discover and master (35) |
| 3 | Editor del plan (`2_plan.png`) | **Arma tu plan en segundos** (24)<br>Plantillas, horas, descansos y etiquetas (40) | **Build your plan in seconds** (26)<br>Templates, hours, breaks and tags (33) |
| 4 | **Nueva**: Salas de estudio (sala activa con 3–4 miembros y estados) | **Estudia con tus amigos** (22)<br>El mismo plan y descansos al mismo tiempo (41) | **Study with your friends** (23)<br>Same plan and breaks, together in sync (38) |
| 5 | Sintetizador (`5_synth.png`) | **Fusiona y crea sintéticos** (25)<br>Suma números atómicos en el sintetizador (40) | **Fuse and create synthetics** (26)<br>Add atomic numbers in the synthesizer (37) |
| 6 | **Nueva**: Cristalería (`Laboratorio › Cristalería`, recipientes y mecheros) | **Equipa tu laboratorio** (21)<br>Desbloquea recipientes y mecheros (33) | **Upgrade your glassware** (22)<br>Unlock new vessels and burners (30) |
| 7 | Tu año y diario (`7_year.png`, reencuadrada y con notas variadas) | **Tu año de enfoque y diario** (26)<br>Mapa de calor anual y notas (Diario Pro) (40) | **Your year of focus & journal** (28)<br>Annual heatmap and notes (Journal Pro) (38) |
| 8 | Retos y medallas (`8_medals.png`) | **Retos semanales y medallas** (26)<br>Cumple metas y gana elementos raros (35) | **Weekly challenges & medals** (26)<br>Beat challenges and earn rare elements (38) |

---

## Imagen destacada

**Veredicto**: Conviene rehacerla tomando como base la paleta, tipografía e ícono actual de `capturas/*/feature-graphic-nueva.png` (descartando `ficha/*/feature-graphic.png`, que tiene el ícono y estilo antiguos).

**Qué debe mostrar (1024 × 500 px)**:
- **Izquierda**: ícono actual del koala científico junto al nombre `Lab Pomodoro`, un titular breve de una sola línea y un subtítulo corto de una línea, con márgenes de seguridad amplios respecto a los bordes.
- **Derecha**: tarjeta o composición del recipiente con líquido vibrante (en ambos idiomas, evitar el tono gris de Osmio) y el **mechero completo** (sin cortarlo en el borde inferior), acompañado de un indicador visual del reloj (`25:00`) y 2–3 fichas de elementos de la tabla periódica para que la propuesta de valor se entienda sin leer.

**Texto exacto propuesto**:

- **es-419**
```text
Lab Pomodoro
Enfoque hecho química
25 min de enfoque = un elemento
```

- **en-US**
```text
Lab Pomodoro
Turn focus into chemistry
Every 25 min earns an element
```

---

## Lo que conviene conservar

1. **La apertura y los ejemplos concretos de `ficha/*/full_description.txt`**: el primer párrafo explica en tres frases el funcionamiento visual (evaporación y llenado) y los ejemplos químicos (`H + U → Np`, sodio, neón y mercurio) coinciden exactamente con `textos-app/app_strings_progress.md` › `prog_guide_elements_body2`–`body3`.
2. **El título en inglés (`ficha/en-US/title.txt`: «Lab Pomodoro: Focus Timer», 25 caracteres) y el sistema visual de `capturas/*/`**: el título en `en-US` concentra las palabras clave principales sin adornos prohibidos, y las capturas nuevas presentan fondo uniforme, buen contraste y ausencia de datos personales.
3. **Las capturas `capturas/*/3_table.png` y `capturas/*/5_synth.png`**: comunican con claridad el diferenciador de la app (90/118 elementos, barras de 25 y 60 min, tabla completa por familias y recetas de fusión `H + Mo → Tc`) con títulos fieles a la pantalla.
