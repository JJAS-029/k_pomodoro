# Auditoría 5: textos y traducción (22 de diciembre de 2026, versión 1.12)

Modelo elefante–pez dorado. Claude primero comparó los recursos con un script: 861 claves por
idioma, sin claves faltantes, sin valores (`%1$s`, `%2$d`) desparejos y sin texto de interfaz
escrito en el código. Después tomó 120 capturas de la app **en inglés**, a letra normal y al 150 %
(la auditoría 1 se hizo en español). Por último armó una tabla con cada texto en inglés y en
español lado a lado (incluidos los datos de los 118 elementos) y escribió [`brief.md`](brief.md).
Gemini (`agy`, sesión nueva, solo lectura) revisó como pez dorado con [`prompts/`](prompts/).
Informe: [`informe.md`](informe.md), con 13 hallazgos, 80 cambios concretos y el glosario observado.
Claude verificó cada uno contra la app antes de aplicarlo. Las capturas y la tabla no se guardan en
el repositorio.

## Encontrado antes de la revisión

| Problema | Qué se hizo |
|---|---|
| La política y la página de borrado en español decían "Configuración", pero la pantalla se llama "Ajustes", y la ruta no incluía "Cuenta y datos". Una frase de la política había quedado fuera de lugar | "Ajustes › Cuenta y datos › Respaldo en la nube" en ES y EN; la conservación de Analytics va en su propio punto |
| `heat_month_a11y`: TalkBack decía "on 1 days" / "en 1 días" | Plural |
| El mes en el resumen del mapa del año salía como "diciembre 2026" | Patrón del idioma: "diciembre de 2026" |

## Hallazgos de Gemini aplicados

| # | Hallazgo | Qué se hizo |
|---|---|---|
| 1 | Al bajar de liga, en inglés "this one's yours" se refería a la semana floja | "Next week is yours." / "la próxima es tuya" |
| 2 | "teluro de cadmio" (es telururo); "un fósforo" se leía como cerillo | "telururo de cadmio"; "el fósforo blanco" |
| 3 | "1 pomodoros" en la meta del día cumplida; TalkBack decía "Quedan 1 minuto" | La meta usa un plural propio para los pomodoros; "Tiempo restante: %1$s" |
| 4 | La ficha decía "Its color: hydrogen discharge: violet pink." y frases sin sentido en los elementos 100–118 | 26 orígenes de color reescritos para leerse tras "Its color:" / "Su color:" |
| 5 | La pestaña "Periodic table" se cortaba al 150 %; la guía mandaba a "Progress" (no existe); la cuenta regresiva decía "home screen" (la de Android) | "Table" / "Tabla"; "Your progress › Medals"; "main screen" / "pantalla principal" |
| 6 | La sesión de enfoque era "Trabajo" en español (en inglés, "Focus"), "Total work hours" en inglés y "concentración" en los sonidos | "Enfoque" / "Focus" en etiquetas, resúmenes, guía, ajustes, Pro y reloj. El verbo ("mientras trabajas") se queda |
| 7 | El eje "0 h, 6 h, 12 h, 18 h" se leía como duración en inglés; la mejor hora iba en 24 h y el diario en 12 h | Eje y horas como en el reloj del teléfono: "12 AM, 6 AM…" y "9 AM–10 AM" con 12 h; "9:00" con 24 h |
| 8 | Regionalismos de México y "timer" en español | "piscinas", "tiza", "altavoces", "delantales", "caucho", "reflectante", "mina", "ruido marrón", "temporizador"; "cerillos o fósforos" |
| 9 | Calcos y giros británicos en inglés | "Rank", "Owned", "Synthesize", "Focus journal", "Ready to…", "Up late working?", "sickened", "Leave leagues" y otros |
| 10 | "70 %" con espacio en las medallas en inglés | Usa `prog_percent` ("70%" en EN, "70 %" en ES); espacio en `tag_stats_row` (ES) |
| 11 | "165 h 45" en una línea y "min" en la siguiente con letra grande | Espacio de no separación entre número y unidad |
| 12 | "Fabricar"/"Make" junto a "sintetizar"; "Recuperar" junto a "restaurar"; "un timer… Pruébala" | "Sintetizar", "Restaurar", "Restaurar desde archivo", "una app… Pruébala" |
| 13 | "Pomodoro" con mayúscula, comillas rectas, "máx" sin punto, "Long-press", "Could not", "antes de las 9" | Corregidos |

Además, al revisar: "recipientes de trabajo" → "de enfoque", el sonido al empezar ("when a focus
session starts") y "sonido de enfoque" en la descripción del grupo Temporizador.

## No aplicado

- **11 (parte)**: separador en "$29.99 one-time payment". Se lee bien igual que "$2.99 per month".
- **9 (parte)**: "Achievement notes" en otras claves, "Shall we" en los saludos que no se citaron,
  y frases que Gemini marcó sin proponer texto.
- **13 (parte)**: `set_ambient_desc` ("queda solo el tiempo"): describe bien el modo ambiente
  de la versión actual.
- `set_pro_not_published` ("esté publicada"): "la app" en femenino es natural.

## Verificación

- Inventario: 862 claves por idioma en la app y 17 en el reloj, sin faltantes ni valores desparejos.
- Pruebas unitarias, lint (sin avisos nuevos) y compilación.
- Emulador en inglés: pestañas "Table / Synthesizer / Glassware" completas, la ficha del hidrógeno y
  el gráfico de horas. En español: el gráfico de horas ("de 9 a.m. a 10 a.m.").
