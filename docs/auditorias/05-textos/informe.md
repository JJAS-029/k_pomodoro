## Hallazgos

### 1. Contrasentido al bajar de liga en inglés
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `textos/app_strings_settings.md` › `set_league_demoted_text`
- **Problema**: En inglés, `"Everyone has a slow week; this one's yours."` hace que `"this one"` se refiera a `"a slow week"`, cambiando el mensaje de ánimo por uno irónico («todos tienen una semana floja; esta semana floja es la tuya»). En español (`"esta es tuya"`) también resulta algo ambiguo.
- **Recomendación**: Aclarar que se refiere a la semana entrante: `"Everyone has a slow week—the next one's yours."` en inglés y `"Una semana floja le pasa a cualquiera; la que empieza es tuya."` en español.

### 2. Error químico en compuesto de telurio y falso amigo en `el_behavior_glow`
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `textos/app_element_data.md` › `element_fact_uses[51]`; `textos/app_strings_elements.md` › `el_behavior_glow`
- **Problema**: En `element_fact_uses[51]` (ES), *cadmium telluride* está traducido como `teluro de cadmio` en lugar de **`telururo de cadmio`** (CdTe). En `el_behavior_glow` (ES), `"un fósforo"` se lee en la mayor parte de Latinoamérica como «un cerillo», mientras el inglés dice `phosphorus` (el elemento químico).
- **Recomendación**: Corregir a `telururo de cadmio` y cambiar `"un fósforo"` por `"el fósforo blanco"` (o `"el fósforo"`).

### 3. Plurales faltantes y discordancia de número en frases dinámicas y TalkBack
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `textos/app_strings_main.md` › `goal_reached`, `a11y_time_left_single`; `textos/app_strings_progress.md` › `heat_month_a11y`; `code/ui/components/SpokenTime.kt` (línea 26); `code/ui/stats/StatsScreen.kt` (línea 555)
- **Problema**:
  - `goal_reached` solo pluraliza la racha (`%2$d`) y deja fijo `%1$d pomodoros`; con meta diaria de 1 muestra `"1 pomodoros"` en ambos idiomas.
  - `heat_month_a11y` es una cadena fija; con 1 día activo en el mes, TalkBack lee `"on 1 days"` y `"en 1 días"`.
  - `a11y_time_left_single` (`Quedan %1$s`) produce en TalkBack `"Quedan 1 minuto"` y `"Quedan 1 segundo"` al recibir el texto de `spokenDuration`.
- **Recomendación**: Convertir `heat_month_a11y` a recurso plural (`one`/`other`); armar `goal_reached` componiendo el plural de pomodoros con el de racha; y usar en español una forma invariable en `a11y_time_left_single` (`Tiempo restante: %1$s`) o distinguir singular/plural en `SpokenTime.kt`.

### 4. Composición rota de `el_detail_color_origin` con `element_look_origins`
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `textos/app_strings_elements.md` › `el_detail_color_origin`; `textos/app_element_data.md` › `element_look_origins[0, 1, 3, 11, 14, 30, 88, 93, 95, 98, 99..117]`; `capturas/en_04.png` › `10_ficha_0.png`, `capturas/en150_04.png` › `10_ficha_0.png`
- **Problema**: `el_detail_color_origin` (`Its color: %1$s.` / `Su color: %1$s.`) inserta textos de `element_look_origins` que ya llevan dos puntos, verbos conjugados o repiten `"its color"` / `"su color"`. En `10_ficha_0.png` aparece `"Its color: hydrogen discharge: violet pink."`; en los elementos 100–118 genera redundancias como `"Its color: no one has seen it in a visible amount: its color is imaginary."` y en el magnesio/fósforo/actinio/curio frases agramaticales como `"Its color: burns with a blinding white light."`.
- **Recomendación**: Reformular los `element_look_origins` con dos puntos u oraciones verbales como sintagmas nominales sin dos puntos internos (por ejemplo, `"violet pink (hydrogen discharge)"`, `"imaginary (never seen in visible amounts)"`) o eliminar el prefijo `"Its color: "` cuando el origen sea una oración completa.

### 5. Pestañas recortadas al 150 % y referencias de navegación erróneas o ambiguas
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `capturas/en150_04.png` › `09_lab_0.png`..`09_lab_3.png`; `capturas/en150_05.png` › `11_sintetizador_0.png`, `12_cristaleria_0.png`; `textos/app_strings_progress.md` › `prog_guide_medals_body` (`capturas/en_07.png` › `15_guia_7.png`); `textos/app_strings_settings.md` › `countdown_desc` (`capturas/en_02.png` › `05_settings_Timer_1.png`)
- **Problema**:
  - Al 150 % en inglés, las pestañas de `Lab` se recortan a media palabra: `"Glas"` (`09_lab_0.png`) y `"odic table"` / `"ic table"` (`11_sintetizador_0.png`, `12_cristaleria_0.png`).
  - `prog_guide_medals_body` (EN) remite a `"in Progress"`, pantalla inexistente, mientras el español dice `"En Tu progreso › Medallas"` y el párrafo siguiente en la misma captura (`15_guia_7.png`) dice `"In Your progress › League"`.
  - `countdown_desc` dice `home screen` / `pantalla de inicio`, término que en `set_shortcuts_desc`, `set_add_home_screen` y `widget_description` refiere a la pantalla de inicio de Android (widgets), en lugar de `main screen` / `pantalla principal` (como en `goal_hint`).
- **Recomendación**: Acortar la pestaña `Periodic table` (p. ej. a `Table` o `Elements`) para que quepan las tres etiquetas al 150 %; corregir `prog_guide_medals_body` a `Your progress › Medals`; y usar `main screen` / `pantalla principal` en `countdown_desc`.

### 6. Inconsistencia terminológica: `enfoque / focus` frente a `trabajo / work` y `concentración`
- **Severidad**: 🟡 Mayor
- **Dónde**: `textos/app_strings_main.md` › `main_session_work`, `main_plan_summary`, `room_plan_summary`, `main_focus_sound_title`; `textos/wear_strings.md` › `work`; `textos/app_strings_progress.md` › `prog_guide_work`, `prog_guide_legend_work`, `prog_guide_elements_body3`; `textos/app_strings_settings.md` › `set_total_hours`, `set_vessels_varied`, `set_section_focus_sound`, `set_pro_benefit_sounds`, `pro_group_focus`, `set_focus_dnd`, `set_lab_sounds_desc`; `capturas/en_06.png` › `15_guia_2.png`, `15_guia_3.png`
- **Problema**: El término acordado es `sesión de enfoque / focus session`, pero en español la etiqueta de sesión activa y el reloj muestran `Trabajo` mientras el inglés muestra `Focus`, los resúmenes usan `de trabajo` frente a `of focus`, y los sonidos/grupo Pro usan `concentración` frente a `Focus`. En inglés ocurre el salto inverso: el temporizador dice `Focus`, pero la guía (`15_guia_2.png`, `15_guia_3.png`) y Ajustes (`05_settings_Timer_0.png`, `05_settings_Appearance_1.png`) dicen `Work` / `work session` / `Total work hours`.
- **Recomendación**: Unificar las etiquetas de sesión, resúmenes, ajustes y guía en `Enfoque` / `sesión de enfoque` (ES) y `Focus` / `focus session` (EN).

### 7. Eje horario en inglés como duración (`0 h`, `6 h`, `12 h`, `18 h`) y mezcla de 12 h / 24 h
- **Severidad**: 🟡 Mayor
- **Dónde**: `textos/app_strings_progress.md` › `prog_hour_axis`, `prog_best_hour`, `prog_hour_range`; `code/ui/stats/StatsScreen.kt` (líneas 325, 370, 374); `capturas/en_03.png` › `06_stats_1.png`, `06_stats_3.png`, `07_medallas_0.png`
- **Problema**: En `06_stats_1.png`, el eje X de horas del día muestra `0 h`, `6 h`, `12 h`, `18 h`. En inglés de EE. UU. eso se lee como duración (igual que `7 h` justo debajo en `By tag`), no como hora del día. Además, en la misma pantalla `When you're most productive` usa formato 24 h (`9:00 to 10:00: 2 h 30 min`, con doble dos puntos) mientras `Journal` (`11:33 AM`) y `Challenges` (`9 a.m.`) usan formato 12 h.
- **Recomendación**: Cambiar `prog_hour_axis` (EN) a `%1$d:00` (o respetar el reloj de 12 h/24 h del sistema en `StatsScreen.kt`) y sustituir `to` por guion corto en `prog_best_hour` y `prog_hour_range` (`%1$d:00–%2$d:00`).

### 8. Mexicanismos marcados y anglicismos innecesarios en español
- **Severidad**: 🟡 Mayor
- **Dónde**: `textos/app_element_data.md` › `element_fact_uses[5, 8, 14, 15, 16, 17, 19, 34, 59, 62, 64, 73, 79, 81, 106]`, `element_fact_descriptions[44]`, `element_look_origins[25]`; `textos/app_strings_main.md` › `main_share_invite`, `main_exact_alarm_text`, `main_plan_summary`; `textos/app_strings_progress.md` › `prog_guide_floating`, `prog_guide_sound`; `textos/app_strings_settings.md` › `set_ambient_desc`, `set_shortcuts_desc`, `set_sound_brown`, `set_pro_benefit_sounds`
- **Problema**: En español aparecen modismos locales de México (`puntilla`, `cerillos`, `hule`, `albercas`, `gis`, `bocinas`, `mandiles`, `reflejante`, `los sartenes`, `focos`, `a lo mucho`, `como a las`) y `ruido café` en vez de `ruido marrón` (nombre estándar derivado del movimiento browniano). Además, 5 claves usan el anglicismo `timer` en lugar de `temporizador`.
- **Recomendación**: Reemplazar los regionalismos por términos neutros para Latinoamérica (`mina`, `fósforos`, `caucho`, `piscinas`, `tiza`, `altavoces`, `delantales`, `reflectante`, `las sartenes`, `bombillas`, `ruido marrón`) y cambiar las 5 apariciones de `timer` por `temporizador`.

### 9. Calcos del español, redundancia y giros británicos en inglés de EE. UU.
- **Severidad**: 🟡 Mayor
- **Dónde**: `textos/app_strings_main.md` › `main_plan_summary`, `main_greetings_morning[0, 2]`, `main_greetings_late[0]`, `main_menu_league_desc`, `main_finished_elements`, `room_intro`, `room_close_confirm`, `goal_hint`, `main_share_finished`, `main_share_medal`; `textos/app_strings_elements.md` › `shop_owned`, `el_lab_fusion_failed`, `el_recipes_none`, `shop_section_vessels_desc`; `textos/app_strings_settings.md` › `set_pro_benefit_focus`, `set_league_leave`, `set_league_leave_title`, `set_league_join_denied`, `league_rank_up_a11y`, `league_rank_down_a11y`, `league_rank_a11y`, `set_export_desc`, `set_focus_dnd_desc`; `textos/app_strings_progress.md` › `prog_places_explain`; `textos/app_element_data.md` › `element_fact_descriptions[87]`
- **Problema**: Varias frases suenan traducidas palabra por palabra o mezclan inglés británico:
  - `main_plan_summary` (`%1$s left`) combinado con `main_plan_pomodoros_left` (`%1$d more pomodoros`) produce la redundancia `"3 more pomodoros left"`.
  - TalkBack lee `"Place %1$d, promotion zone"` en vez de `"Rank %1$d, promotion zone"`.
  - Calcos poco naturales: `"Compete every week with your minutes"`, `"Achievement notes"` (la sección se llama `Journal`), `"Yours"` en la tienda en vez de `"Owned"`, `"Leave the leagues"`, `"The leagues aren't available"`, `"it made ill the workers"`, `"uploaded to the internet"`, `"all your sessions ... whether it was completed"` (discordancia singular/plural).
  - Giros británicos: `"Shall we..."` y `"in the small hours"`.
- **Recomendación**: Ajustar cada clave a inglés natural de EE. UU. (véase la tabla de cambios concretos).

### 10. Espacio antes de `%` fijo en código en inglés e inconsistente en español
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/ui/medals/MedalViews.kt` (línea 445); `textos/app_strings_progress.md` › `tag_stats_row`; `capturas/en_03.png` › `07_medallas_1.png`; `capturas/en_04.png` › `07_medallas_2.png`; `capturas/en150_03.png` › `07_medallas_1.png`
- **Problema**: `MedalViews.kt` (línea 445) escribe `"${...} %"` fijo en código, por lo que en inglés las medallas muestran `70 %`, `21 %`, `75 %`, `40 %`, `12 %`, `76 %` con espacio (incorrecto en inglés de EE. UU. e inconsistente con `100%` en `06_stats_0.png` y `40%` en `15_guia_7.png`). En español, `tag_stats_row` omite el espacio (`%2$d%%`) a diferencia de `prog_percent`, `prog_place_stats`, `prog_medal_cell_progress` y `set_pro_savings`.
- **Recomendación**: Usar `stringResource(R.string.prog_percent, ...)` en `MedalViews.kt` (línea 445) y añadir el espacio en `tag_stats_row` (ES): `%2$d %%`.

### 11. Concatenación sin separador en la oferta vitalicia y unidades partidas al 150 %
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/ui/pro/ProScreen.kt` (línea 318); `textos/app_strings_settings.md` › `set_pro_one_time`; `textos/app_strings_progress.md` › `prog_focus_minutes`, `prog_focus_hours`, `prog_focus_hours_minutes`; `capturas/en150_02.png` › `06_stats_0.png`; `capturas/en150_04.png` › `09_lab_0.png`
- **Problema**:
  - `ProScreen.kt` arma `"$price $period"`, lo que para el plan vitalicio produce `"$29.99 un solo pago"` y `"$29.99 one-time payment"` sin separador visual.
  - Con letra al 150 %, las duraciones se cortan entre el número y la unidad: `"Mon, Dec 21: 2 h 30"` / `"min"` (`06_stats_0.png`) y `"165 h 45"` / `"min"` (`09_lab_0.png`).
- **Recomendación**: Incluir separador para el pago único (`" · "` o recurso con formato en `ProScreen.kt`) y usar espacio de no separación (`\u00A0`) entre número y unidad en `prog_focus_minutes`, `prog_focus_hours` y `prog_focus_hours_minutes`.

### 12. Inconsistencias en verbos de acción (`sintetizar`/`fabricar`, `recuperar`/`restaurar`) y género de la app
- **Severidad**: 🟡 Mayor
- **Dónde**: `textos/app_strings_elements.md` › `el_detail_synthesize`, `el_recipes_title`, `el_detail_source_synthetic`; `textos/app_strings_settings.md` › `set_restore`, `set_restore_confirm_title`, `set_restore_done`, `set_restore_failed`, `file_backup_open`, `set_pro_not_published`, `set_about_credits`; `textos/app_strings_main.md` › `main_restore_confirm`, `main_share_invite`
- **Problema**:
  - En el sintetizador se alterna `sintetizar / synthesize` con `fabricar / make` (`Fabricar %1$s`, `Make it in the synthesizer`).
  - En respaldo en la nube (ES), los botones dicen `Recuperar` pero el resultado dice `Progreso restaurado` y `No se pudo restaurar el respaldo`, mientras el respaldo local dice `Restaurar de archivo` (además falta `desde`).
  - En español, `Lab Pomodoro` se trata en masculino en `set_about_credits` (`hecho por JJAS`) y en femenino en `set_pro_not_published` (`esté publicada`) y `main_share_invite` (`un timer ... Pruébala`).
- **Recomendación**: Usar `Sintetizar` / `Synthesize` en `el_recipes_title` y `el_detail_synthesize`; unificar en `Restaurar` en toda la sección de respaldos (y `Restaurar desde archivo`); y resolver el género en `set_pro_not_published` (`se publique`) y `main_share_invite` (`Pruébalo` o `una app ... Pruébala`).

### 13. Detalles menores de mayúsculas, comillas, puntuación y coherencia descriptiva
- **Severidad**: 🟢 Menor
- **Dónde**: `textos/app_strings_elements.md` › `el_mastery_table_bronze_body2`, `el_mastery_table_gold_body3`, `el_table_complete_body2`, `el_stat_streak_label`, `el_synth_keep_note`; `textos/app_strings_main.md` › `template_delete_title`, `tag_delete_confirm_title`, `tag_change_hint`, `plan_long_press_hint`, `room_error_not_found`; `textos/app_strings_settings.md` › `set_vessels_hint`, `set_league_sign_in_failed`, `set_ambient_desc`; `textos/app_strings_progress.md` › `tag_stats_empty`, `challenge_early`, `challenge_done_prize`
- **Problema**:
  - `Pomodoro` lleva mayúscula solo en 3 textos de celebración en inglés y minúscula en toda la app.
  - Se mezclan comillas rectas (`\"...\"`), inglesas (`“...”`) y angulares (`«...»`) en diálogos idénticos (`template_delete_title` frente a `tag_delete_confirm_title`).
  - `el_stat_streak_label` (ES) escribe `máx` sin punto, mientras `chart_max` escribe `Máx.`.
  - En inglés se alterna `Long-press` con `Touch and hold`, y `Could not` con `Couldn't`.
  - `set_ambient_desc` afirma que «queda solo el tiempo», mientras las demás descripciones del modo ambiente indican «el recipiente y el reloj».
  - `challenge_early` (ES) dice `antes de las 9` sin precisar `a. m.` (en inglés sí dice `9 a.m.`).
- **Recomendación**: Unificar `pomodoro` en minúscula, estandarizar las comillas (`“...”` en EN, `«...»` en ES), escribir `máx.`, usar `Touch and hold` y `Couldn't`, aclarar `9 a. m.` en `challenge_early` y alinear `set_ambient_desc`.

---

## Cambios concretos

| clave | idioma | actual | propuesto | por qué (breve) |
|---|---|---|---|---|
| `set_league_demoted_text` | en | You finished #%1$d of %2$d. Everyone has a slow week; this one\'s yours. | You finished #%1$d of %2$d. Everyone has a slow week—the next one\'s yours. | Contrasentido: «this one» remite a la semana floja. |
| `set_league_demoted_text` | es | Quedaste en el lugar %1$d de %2$d. Una semana floja le pasa a cualquiera; esta es tuya. | Quedaste en el lugar %1$d de %2$d. Una semana floja le pasa a cualquiera; la que empieza es tuya. | Evita ambigüedad de «esta» con «semana floja». |
| `element_fact_uses[51]` | es | Se usa en paneles solares de película delgada (teluro de cadmio) y en dispositivos termoeléctricos. | Se usa en paneles solares de película delgada (telururo de cadmio) y en dispositivos termoeléctricos. | Error químico: el compuesto CdTe es telururo, no teluro. |
| `el_behavior_glow` | es | Brilla con luz propia, como un letrero de neón, un fósforo o un filamento encendido. | Brilla con luz propia, como un letrero de neón, el fósforo blanco o un filamento encendido. | «Un fósforo» se entiende como cerillo, no el elemento `phosphorus`. |
| `heat_month_a11y` | en | %1$s: %2$s on %3$d days | `[one]` %1$s: %2$s on %3$d day / `[other]` %1$s: %2$s on %3$d days | Debe ser plural; con 1 día TalkBack lee «on 1 days». |
| `heat_month_a11y` | es | %1$s: %2$s en %3$d días | `[one]` %1$s: %2$s en %3$d día / `[other]` %1$s: %2$s en %3$d días | Debe ser plural; con 1 día TalkBack lee «en 1 días». |
| `goal_reached [one]` | en | Daily goal reached! %1$d pomodoros · %2$d-day streak | Daily goal reached! %1$s · %2$d-day streak (con `%1$s` pluralizado: `[one]` %1$d pomodoro / `[other]` %1$d pomodoros) | `%1$d pomodoros` es fijo; con meta de 1 muestra «1 pomodoros». |
| `goal_reached [other]` | en | Daily goal reached! %1$d pomodoros · %2$d-day streak | Daily goal reached! %1$s · %2$d-day streak (con `%1$s` pluralizado: `[one]` %1$d pomodoro / `[other]` %1$d pomodoros) | Igual que `[one]`, evita «1 pomodoros». |
| `goal_reached [one]` | es | ¡Meta del día cumplida! %1$d pomodoros · racha de %2$d día | ¡Meta del día cumplida! %1$s · racha de %2$d día (con `%1$s` pluralizado: `[one]` %1$d pomodoro / `[other]` %1$d pomodoros) | `%1$d pomodoros` es fijo; con meta de 1 muestra «1 pomodoros». |
| `goal_reached [other]` | es | ¡Meta del día cumplida! %1$d pomodoros · racha de %2$d días | ¡Meta del día cumplida! %1$s · racha de %2$d días (con `%1$s` pluralizado: `[one]` %1$d pomodoro / `[other]` %1$d pomodoros) | Igual que `[one]`, evita «1 pomodoros». |
| `a11y_time_left_single` | es | Quedan %1$s | Tiempo restante: %1$s | Evita «Quedan 1 minuto» / «Quedan 1 segundo» en TalkBack. |
| `element_look_origins[0]` | en | Hydrogen discharge: violet pink | Violet pink (hydrogen discharge) | Elimina doble dos puntos en `el_detail_color_origin` (`10_ficha_0.png`). |
| `element_look_origins[0]` | es | Descarga de hidrógeno: rosa violáceo | Rosa violáceo (descarga de hidrógeno) | Elimina doble dos puntos en `el_detail_color_origin`. |
| `element_look_origins[1]` | en | Helium discharge: peach pink | Peach pink (helium discharge) | Elimina doble dos puntos en `el_detail_color_origin`. |
| `element_look_origins[1]` | es | Descarga de helio: rosa durazno | Rosa durazno (descarga de helio) | Elimina doble dos puntos en `el_detail_color_origin`. |
| `element_look_origins[11]` | en | Burns with a blinding white light | Blinding white light when burning | Evita oración verbal tras «Its color:». |
| `element_look_origins[11]` | es | Arde con luz blanca cegadora | Luz blanca cegadora al arder | Evita oración verbal tras «Su color:». |
| `element_look_origins[99]` *(y `[100..109, 112..115]`)* | en | No one has seen it in a visible amount: its color is imaginary | Imaginary (never seen in visible amounts) | Evita doble dos puntos y repetir «its color» en `el_detail_color_origin`. |
| `element_look_origins[99]` *(y `[100..109, 112..115]`)* | es | Nadie lo ha visto en cantidad visible: su color es imaginario | Imaginario (nunca se ha visto en cantidad visible) | Evita doble dos puntos y repetir «su color» en `el_detail_color_origin`. |
| `prog_guide_medals_body` | en | Your medals live in Progress: streaks, focus hours, early mornings, fusions and more. The ones you\'re missing look faded, with a ring that shows how far along you are. | Your medals live in Your progress › Medals: streaks, focus hours, early mornings, fusions and more. The ones you\'re missing look faded, with a ring that shows how far along you are. | Corrige el nombre de la ruta (coincide con ES y el párrafo siguiente). |
| `countdown_desc` | en | An exam, a deadline… It shows on the home screen until the day comes. | An exam, a deadline… It shows on the main screen until the day comes. | `home screen` se usa para Android; la pantalla de la app es `main screen`. |
| `countdown_desc` | es | Un examen, una entrega… Se ve en la pantalla de inicio hasta que llegue el día. | Un examen, una entrega… Se ve en la pantalla principal hasta que llegue el día. | `pantalla de inicio` se usa para Android; la de la app es `pantalla principal`. |
| `main_plan_summary` *(string)* | en | %1$s left · %2$s to go · ends around %3$s | %1$s · %2$s to go · ends around %3$s | Con `main_plan_pomodoros_left` («3 more pomodoros») duplicaba «more ... left». |
| `main_plan_summary` *(string)* | es | %1$s · faltan %2$s · termina como a las %3$s | %1$s · faltan %2$s · fin aprox.: %3$s | Evita coloquialismo «como a las» y error «a las 1:00». |
| `el_lab_tab_table` | en | Periodic table | Table | Al 150 % las pestañas se cortan (`odic table` / `Glas`). |
| `main_session_work` | es | Trabajo | Enfoque | Consistencia con el glosario y con `Focus` en inglés. |
| `work` *(wear_strings.md)* | es | Trabajo | Enfoque | Consistencia con el glosario y con `Focus` en inglés. |
| `main_plan_summary [one]` | es | %1$d pomodoro · %2$s de trabajo | %1$d pomodoro · %2$s de enfoque | Consistencia con `of focus` y el glosario. |
| `main_plan_summary [other]` | es | %1$d pomodoros · %2$s de trabajo | %1$d pomodoros · %2$s de enfoque | Consistencia con `of focus` y el glosario. |
| `room_plan_summary [one]` | es | %1$d pomodoro · %2$d h %3$d min de trabajo | %1$d pomodoro · %2$d h %3$d min de enfoque | Consistencia con `of focus` y el glosario. |
| `room_plan_summary [other]` | es | %1$d pomodoros · %2$d h %3$d min de trabajo | %1$d pomodoros · %2$d h %3$d min de enfoque | Consistencia con `of focus` y el glosario. |
| `set_total_hours` | en | Total work hours | Total focus hours | Consistencia con `focus` y apto para estudiantes. |
| `set_total_hours` | es | Horas totales de trabajo | Horas totales de enfoque | Consistencia con `enfoque` y apto para estudiantes. |
| `set_vessels_varied` | en | Mixed: each work session uses a different element from your collection. | Mixed: each focus session uses a different element from your collection. | Terminología del brief (`focus session`). |
| `set_vessels_varied` | es | Variados: cada sesión de trabajo usa un elemento distinto de tu colección. | Variados: cada sesión de enfoque usa un elemento distinto de tu colección. | Terminología del brief (`sesión de enfoque`). |
| `prog_guide_work` | en | Work | Focus | Coincide con la etiqueta del temporizador (`15_guia_2.png`). |
| `prog_guide_work` | es | Trabajo | Enfoque | Consistencia terminológica en la guía. |
| `prog_guide_legend_work` | en | Work (pomodoro) | Focus (pomodoro) | Consistencia con el temporizador (`15_guia_3.png`). |
| `prog_guide_legend_work` | es | Trabajo (pomodoro) | Enfoque (pomodoro) | Consistencia terminológica en la guía. |
| `main_focus_sound_title` | es | Sonido de concentración | Sonido de enfoque | Consistencia con `enfoque` y `Focus sound`. |
| `set_section_focus_sound` | es | Sonido de concentración | Sonido de enfoque | Consistencia con `enfoque` y `Focus sound`. |
| `pro_group_focus` | es | Concentración | Enfoque | Consistencia con `Focus` y el resto de la app. |
| `prog_hour_axis` | en | %1$d h | %1$d:00 | En inglés de EE. UU., `6 h` indica duración, no hora del día (`06_stats_1.png`). |
| `prog_best_hour` | en | Your best hour: %1$d:00 to %2$d:00 | Your best hour: %1$d:00–%2$d:00 | Más compacto y natural en gráficas. |
| `prog_hour_range` | en | %1$d:00 to %2$d:00 | %1$d:00–%2$d:00 | Evita formato pesado `9:00 to 10:00: 2 h 30 min`. |
| `tag_stats_row [one]` | es | %1$d pomodoro · %2$d%% de tu enfoque | %1$d pomodoro · %2$d %% de tu enfoque | Consistencia con el espacio antes de `%` en ES. |
| `tag_stats_row [other]` | es | %1$d pomodoros · %2$d%% de tu enfoque | %1$d pomodoros · %2$d %% de tu enfoque | Consistencia con el espacio antes de `%` en ES. |
| `prog_focus_minutes` | en | %1$d min | %1$d\u00A0min | Evita partir número y unidad al 150 % (`06_stats_0.png`, `09_lab_0.png`). |
| `prog_focus_hours_minutes` | en | %1$d h %2$d min | %1$d\u00A0h %2$d\u00A0min | Evita dejar «min» huérfano en nueva línea al 150 %. |
| `set_sound_brown` | es | Ruido café | Ruido marrón | Nombre técnico estándar en español (por R. Brown); «café» es mexicanismo. |
| `set_pro_benefit_sounds` | es | Sonidos de concentración: ruido blanco, rosa, café, lluvia y olas | Sonidos de enfoque: ruido blanco, rosa, marrón, lluvia y olas | Unifica `enfoque` y corrige `ruido café` → `ruido marrón`. |
| `prog_guide_sound` | es | Sonido (Pro): ruido blanco, rosa o café, lluvia u olas mientras trabajas. | Sonido (Pro): ruido blanco, rosa o marrón, lluvia u olas mientras te concentras. | Corrige `ruido café` → `ruido marrón`. |
| `main_share_invite` | es | Estoy usando Lab Pomodoro 🧪: un timer de pomodoros que convierte tu tiempo de enfoque en elementos de la tabla periódica. Pruébala: %1$s | Estoy usando Lab Pomodoro 🧪: un temporizador de pomodoros que convierte tu tiempo de enfoque en elementos de la tabla periódica. Pruébalo: %1$s | Quita anglicismo `timer` y corrige concordancia («un temporizador… Pruébalo»). |
| `main_exact_alarm_text` | es | Para terminar cada pomodoro y descanso en el segundo exacto, aun con la pantalla apagada, permite que Lab Pomodoro programe alarmas. Sin esto el timer funciona igual, pero el fin de una sesión puede llegar un poco tarde. | Para terminar cada pomodoro y descanso en el segundo exacto, aun con la pantalla apagada, permite que Lab Pomodoro programe alarmas. Sin esto el temporizador funciona igual, pero el fin de una sesión puede llegar un poco tarde. | Quita anglicismo `timer`. |
| `prog_guide_floating` | es | Si sales de la app, el timer sigue en una ventana flotante y en la notificación. | Si sales de la app, el temporizador sigue en una ventana flotante y en la notificación. | Quita anglicismo `timer`. |
| `set_ambient_desc` | es | Mientras corre el timer, la pantalla se atenúa y queda solo el tiempo. Tócala para volver. | Mientras corre el temporizador, la pantalla se atenúa y quedan solo el recipiente y el tiempo. Tócala para volver. | Quita `timer` y alinea con la descripción real del modo ambiente. |
| `set_shortcuts_desc` | es | Controla el timer sin abrir la app: un widget en la pantalla de inicio o un botón en los ajustes rápidos. | Controla el temporizador sin abrir la app: un widget en la pantalla de inicio o un botón en los ajustes rápidos. | Quita anglicismo `timer`. |
| `element_fact_uses[5]` | es | Está en la puntilla de los lápices, los diamantes, el acero, los combustibles y la fibra de carbono. | Está en la mina de los lápices, los diamantes, el acero, los combustibles y la fibra de carbono. | Mexicanismo (`puntilla` → `mina`). |
| `element_fact_uses[8]` | es | El fluoruro de la pasta dental protege tus dientes; también forma el teflón de los sartenes antiadherentes. | El fluoruro de la pasta dental protege tus dientes; también forma el teflón de las sartenes antiadherentes. | Género panhispánico estándar (`las sartenes`). |
| `element_fact_uses[14]` | es | Se usa en fertilizantes, en la tira para encender cerillos y en algunos detergentes y refrescos de cola. | Se usa en fertilizantes, en la tira para encender fósforos y en algunos detergentes y refrescos de cola. | Mexicanismo (`cerillos` → `fósforos`). |
| `element_fact_uses[15]` | es | Se usa para fabricar ácido sulfúrico, vulcanizar el hule de las llantas, en la pólvora y en fungicidas. | Se usa para fabricar ácido sulfúrico, vulcanizar el caucho de los neumáticos, en la pólvora y en fungicidas. | Mexicanismo (`hule de las llantas` → `caucho de los neumáticos`). |
| `element_fact_uses[16]` | es | Desinfecta el agua potable y las albercas, está en los blanqueadores y se usa para fabricar PVC. | Desinfecta el agua potable y las piscinas, está en los blanqueadores y se usa para fabricar PVC. | Mexicanismo (`albercas` → `piscinas`). |
| `element_fact_uses[19]` | es | Está en el cemento, la cal, el yeso y el gis; también en la leche y en suplementos para los huesos. | Está en el cemento, la cal, el yeso y la tiza; también en la leche y en suplementos para los huesos. | Mexicanismo (`gis` → `tiza`). |
| `element_fact_uses[34]` | es | Se usa en retardantes de fuego, en desinfectantes para albercas y en algunos medicamentos. | Se usa en retardantes de fuego, en desinfectantes para piscinas y en algunos medicamentos. | Mexicanismo (`albercas` → `piscinas`). |
| `element_fact_uses[59]` | es | Sus imanes están en audífonos, bocinas, discos duros, motores de autos eléctricos y aerogeneradores. | Sus imanes están en audífonos, altavoces, discos duros, motores de autos eléctricos y aerogeneradores. | Mexicanismo (`bocinas` en gran parte de LatAm es claxon). |
| `element_fact_uses[81]` | es | Está en las baterías de los autos y en los mandiles que protegen de los rayos X; ya no se usa en gasolina. | Está en las baterías de los autos y en los delantales que protegen de los rayos X; ya no se usa en gasolina. | Mexicanismo (`mandiles` → `delantales`). |
| `element_fact_descriptions[44]` | es | Uno de los metales más raros y caros del mundo; es muy brillante y reflejante. | Uno de los metales más raros y caros del mundo; es muy brillante y reflectante. | Mexicanismo (`reflejante` → `reflectante`). |
| `element_fact_descriptions[87]` | en | It glows faintly in the dark; the Curies discovered it, and it made ill the workers known as the \'Radium Girls\'. | It glows faintly in the dark; the Curies discovered it, and it sickened the workers known as the \'Radium Girls\'. | Orden sintáctico antinatural en inglés («made ill the workers»). |
| `league_rank_up_a11y` | en | Place %1$d, promotion zone | Rank %1$d, promotion zone | Calque de «Puesto»; en inglés de EE. UU. se usa `Rank`. |
| `league_rank_down_a11y` | en | Place %1$d, relegation zone | Rank %1$d, relegation zone | Calque de «Puesto»; en inglés de EE. UU. se usa `Rank`. |
| `league_rank_a11y` | en | Place %1$d | Rank %1$d | Calque de «Puesto»; en inglés de EE. UU. se usa `Rank`. |
| `main_menu_league_desc` | en | Compete every week with your minutes | Compete weekly with your focus minutes | Calque literal («with your minutes» suena raro en inglés). |
| `set_pro_benefit_focus` | en | Achievement notes, do not disturb while you focus and lab sounds | Focus journal, Do Not Disturb while you focus and lab sounds | «Achievement notes» es calque; la sección se llama `Journal`. |
| `shop_owned` | en | Yours | Owned | Calque de «Tuyo»; `Owned` es el término idiomático en tiendas. |
| `el_recipes_title` | en | Make %1$s | Synthesize %1$s | Consistencia con el glosario (`synthesize`). |
| `el_recipes_title` | es | Fabricar %1$s | Sintetizar %1$s | Consistencia con el glosario (`sintetizar`). |
| `set_export_desc` | en | Download all your sessions (date, type, minutes and whether it was completed) to view them in a spreadsheet. | Download all your sessions (date, type, minutes and whether each was completed) to view them in a spreadsheet. | Discordancia de número (`all your sessions` / `it`). |
| `main_greetings_morning[0]` | en | Good morning. Shall we start the experiment? | Good morning. Ready to start the experiment? | «Shall we» suena británico, no de EE. UU. |
| `main_greetings_late[0]` | en | Working in the small hours. Don\'t forget to sleep. | Up late working? Don\'t forget to sleep. | «In the small hours» es giro británico. |
| `set_pro_not_published` | es | La compra estará disponible cuando Lab Pomodoro esté publicada en Google Play. | La compra estará disponible cuando Lab Pomodoro se publique en Google Play. | Evita el choque de género con `set_about_credits` (`hecho por JJAS`). |

---

## Glosario observado

- **plan / plan**: Consistente como `plan` / `plan`. En pantallas de inicio y celebración se alterna con `experimento` / `experiment` (`main_new_experiment`, `main_experiment_complete`), que en `prog_guide_welcome_body1` alude a una sesión individual y en el cierre al plan completo.
- **sesión de enfoque / focus session; descanso corto / short break; descanso largo / long break**: `descanso corto / short break` y `descanso largo / long break` son totalmente consistentes. En cambio, `sesión de enfoque / focus session` se aparta con frecuencia hacia `Trabajo` / `de trabajo` / `concentración` en español (`main_session_work`, `wear_strings.md` › `work`, `main_plan_summary`, `room_plan_summary`, `main_focus_sound_title`, `pro_group_focus`) y hacia `Work` / `work session` en inglés (`prog_guide_work`, `prog_guide_legend_work`, `set_total_hours`, `set_vessels_varied`).
- **pomodoro**: Consistente en ambos idiomas, salvo 3 apariciones con mayúscula inicial en inglés (`el_mastery_table_bronze_body2`, `el_mastery_table_gold_body3`, `el_table_complete_body2`).
- **elemento / element**: Consistente en toda la app.
- **sintetizar / synthesize**: Se usa en el nombre de la pestaña y al completar (`el_fused`), pero se sustituye por `fabricar / make` en `el_detail_source_synthetic`, `el_detail_synthesize` y `el_recipes_title`, y por `fusionar / fuse` para la acción de combinar núcleos (`el_fuse`).
- **recipiente, cristalería / vessel, glassware**: Consistente en toda la app (`vessel` / `recipiente`, `glassware` / `cristalería`). En español el material oscila entre `cristal` (`set_glass_tint`) y `vidrio` (`set_pro_benefit_glass`, `set_pro_benefit_palettes`).
- **liga / league**: Consistente (`Liga` / `League`), con pequeñas variaciones de artículo y número en inglés (`Leave the leagues`, `The leagues aren't available`).
- **sala / room**: Consistente en todas las claves `room_*` y en Pro.
- **racha / streak**: Consistente en toda la app.
- **meta / goal**: Consistente en toda la app.
- **medalla / medal**: Consistente en toda la app.

---

## Lo que conviene conservar

1. **Nomenclatura y rigor general de los 118 elementos**: Los 118 nombres en `textos/app_element_data.md` respetan la ortografía de EE. UU. (`Aluminum`, `Cesium`, `Sulfur`) y las formas oficiales en español (`Wolframio`, `Hasio`, `Darmstatio`, `Teneso`, `Oganesón`), con adaptaciones útiles como aclarar *wolfram* en inglés y *tungsteno* en español en `element_fact_descriptions[73]` y localizar `Büchner flask` / `Matraz Kitasato`.
2. **Tono y personalidad de los mensajes**: Las frases de saludo, cierre (`main_finished_done[0..19]`, `main_finished_none[0..2]`), consejos de descanso y celebraciones de maestría mantienen un tono cercano, científico y motivador sin resultar infantil en ninguno de los dos idiomas.
3. **Atención a accesibilidad y contexto cultural**: Existen recursos específicos de TalkBack para tiempo hablado (`SpokenTime.kt`), resumen por mes del mapa de calor y acciones de navegación; además, en `set_about_credits` se advierte honestamente en inglés que los podcasts están `(in Spanish)`.
