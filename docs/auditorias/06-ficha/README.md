# Auditoría 6: ficha de Google Play (22 de diciembre de 2026, versión 1.12)

Modelo elefante–pez dorado. Claude tomó de nuevo las 8 capturas del teléfono en el emulador
(Lab_Phone_35, respaldo de demostración en cada idioma, barra de estado en modo demo) y las compuso
con `play/componer_capturas.py`. También escribió `play/componer_destacada.py` para una imagen
destacada con el mismo estilo y armó [`brief.md`](brief.md) con los textos actuales de la ficha
(escritos para la 1.9), las capturas, la guía de publicación, la declaración de seguridad de los
datos y todos los textos de la app en inglés y en español. Gemini (`agy`, sesión nueva, solo lectura)
revisó como pez dorado con [`prompts/`](prompts/). Informe: [`informe.md`](informe.md), con 15
hallazgos, textos propuestos y un orden de capturas. Claude verificó cada punto contra la app antes
de aplicarlo.

## Encontrado antes de la revisión

| Problema | Qué se hizo |
|---|---|
| La ficha y la imagen destacada eran de la 1.9: no mencionaban salas, reloj, cristalería, diario ni retos | Textos reescritos; imagen destacada nueva |
| El script de capturas no encontraba "Restaurar de archivo" (la auditoría 5 lo cambió a "Restaurar desde archivo") y las capturas en español salían con los datos en inglés | Script corregido; los respaldos de demostración se indexan antes de restaurar |
| La tabla se abría en la vista ampliada; Au y Tc no son texto accesible | Se elige la vista "Tabla" y se tocan por posición |

## Hallazgos de Gemini aplicados

| # | Hallazgo | Qué se hizo |
|---|---|---|
| 1 | "La ubicación se queda en tu teléfono" no cuadraba con la declaración de datos (el nombre del lugar sube al respaldo) | "las coordenadas se quedan en tu teléfono; al respaldo solo sube el nombre del lugar" |
| 2 | "Cada pomodoro te da un elemento": en realidad es cada 25 min de enfoque | Captura 1 e imagen destacada: "Cada 25 min de enfoque ganas un elemento" |
| 3 | Material You y vidrio realista sin la versión de Android | "(Android 12+)" y "(Android 13+)" |
| 4 | Las capturas del reloj en español decían "Trabajo" | "Enfoque", como en la 1.12 (se cambió la palabra en la imagen con la misma letra y color) |
| 5 | Faltaban las funciones de la 1.10–1.12 y lo que es Pro | Descripción completa nueva en los dos idiomas, con una sección Pro que incluye crear salas y el reloj sin teléfono |
| 6 | La captura de la ficha del elemento prometía "quién lo descubrió" y el oro no lo muestra | "Datos reales y cómo se ve en tu recipiente" |
| 7 | El plan prometía "metas", que no se ven; las plantillas sí | "Plantillas, horas, descansos y etiquetas" |
| 8 | Dos capturas de estadísticas y ninguna de la cristalería; la tabla iba tercera | Fuera la de estadísticas, entra la cristalería; la tabla pasa al segundo lugar |
| 9 | En "Tu año" asomaba medio botón y el diario repetía la misma nota | Encuadre corregido; el respaldo de demostración alterna las notas |
| 10 | La descripción corta repetía el título; "Respaldo gratis" | "Temporizador Pomodoro para estudiar: tu enfoque gana elementos químicos." (72) / "Pomodoro study timer: every focus session earns periodic table elements." (72); "Respaldo opcional" |
| 11 | "Funciona sin internet y sin cuenta" chocaba con ligas, salas y respaldo | Se precisa qué funciona sin cuenta y qué usa la cuenta de Google |
| 12 | Imagen destacada: título en dos líneas, mechero cortado, líquido gris en inglés | Título en una línea, recipiente y mechero completos, el mismo matraz morado en los dos idiomas |
| 13 | "Sonidos de concentración" y "ruido café"; "Gana medallas y retos" | "Sonidos de enfoque", "ruido marrón"; "Retos semanales y medallas" |
| 14 | Icono 3G en la barra de estado y hora que no cuadraba con el fin del plan | Sin datos móviles; la barra usa la hora real del emulador |
| 15 | Encabezados con emojis y mayúsculas sostenidas | Encabezados en formato de oración, sin emojis |

Novedades de la versión (≤ 500 caracteres) en `play/listing/*/release_notes.txt`.

## No aplicado

| Hallazgo | Motivo |
|---|---|
| Duda sobre "si reinicias el teléfono, tu plan sigue donde iba" | Es cierto: `TimerRestoreReceiver` escucha `BOOT_COMPLETED` (comprobado en la auditoría 3) |
| Agregar una captura de las salas | Hace falta una sala real con varias cuentas; no se usó ninguna cuenta personal. Queda para cuando haya cuentas de prueba |
| Título en español | Se conserva "Lab Pomodoro: timer de enfoque" (30): "timer" se busca en español y Gemini también lo dejó |
| Complicación repetida cuatro veces en la carátula del reloj | Menor; se rehará cuando se vuelvan a tomar las capturas del reloj |
| Mencionar "fondos de laboratorio" (propuesto por Gemini) | No existe en la app; no se incluyó |
