# Auditoría 1: letra grande, teléfono chico y tableta (21 de diciembre de 2026, versión 1.12)

Modelo elefante–pez dorado: Claude tomó 180 capturas en el emulador (60 por configuración: letra al
200 %, 360 × 640 dp y tableta horizontal de 1280 × 800 dp), escribió [`brief.md`](brief.md) y
Gemini (`agy`, sesión nueva, solo lectura) revisó como pez dorado con [`prompts/`](prompts/).
Informe: [`informe.md`](informe.md) (23 hallazgos). Las capturas no se guardan en el repo.

## Aplicado

| # | Hallazgo | Qué se hizo |
|---|---|---|
| 1 | "Restaurar de archivo" letra por letra | Botones de respaldo, nube y "Restablecer / Guardar como plan de siempre" en `FlowRow` |
| 2 | El dock tapaba las etiquetas con letra grande | Con letra grande el dock lleva fondo propio a todo lo ancho |
| 3 | Fila de maestría encimada | `FlowRow`; cada contador no se parte |
| 4 | Eje de horas cortado ("12 h" → "1") | Las etiquetas miden lo que necesitan y se centran bajo su barra (`Layout` propio) |
| 5 | Pestañas partidas ("Estadí / sticas") | `AdaptiveTabRow`: fijas si los títulos caben, desplazables si no (mide el texto) |
| 6 | Botones unidos partidos ("Ampliad / a") | `ConnectedChoice` mide las etiquetas: si no caben, una opción por fila; si caben, todas del mismo alto |
| 7 | Etiqueta de los ± partida | Con letra grande (> 130 %) la etiqueta va arriba y los controles debajo |
| 8 | Botones pegados en Atajos y Acerca de | Separación de 8 dp |
| 9 | Nombres de medallas cortados | 4 columnas; 3 en pantallas angostas o letra > 115 %; 2 con letra ≥ 150 % |
| 10 | Puntos de la guía recortados | Con letra grande, los puntos van arriba de los botones |
| 11 | Títulos cortados en la barra superior | Dos líneas con letra grande |
| 12 | Tarjetas de cifras partidas y desiguales | Mismo alto en fila; con letra muy grande, una por fila (laboratorio ≥ 150 %, estadísticas ≥ 170 %) |
| 13 | Textos pegados al interruptor, a "Escuchar" y al contador | 12 dp de separación; con letra grande "Escuchar" y "Obtenido N veces" van debajo |
| 14 | "Hidrógen / o" en la ficha | Con letra grande la tarjeta va arriba y el nombre debajo, centrados |
| 15 | El "40 %" tapaba al koala | Tamaño en proporción a la medalla, no a la letra |
| 16 | Medio ancho vacío en sintetizador y cristalería (tableta) | Tantas columnas de 96 dp como quepan; la cristalería con ancho de lectura |
| 17 | "Iniciar" de 600 dp y mechero diminuto (tableta) | Dock de máximo 480 dp centrado; mechero 1.5× en horizontal |
| 18 | Menú cortado sobre "App" | Línea divisoria |
| 19 | Resumen del plan alineado a la izquierda | Centrado |
| 20 | Fichas del sintetizador chicas con letra grande | 3 por fila y hasta 128 dp con letra ≥ 150 % |
| 21 | Íconos flotando en los beneficios de Pro | Alineados a la primera línea; más separación con letra grande |
| 22 | Plantillas y recipientes de la guía | Plantillas con esquinas de 16 dp; recipientes de la guía de 150 dp en pantallas bajas |

Además, al revisar las capturas: "Escuchar" de los podcasts debajo del texto con letra grande.

## No aplicado

- **20 (parte)**: subir `CARD_SIZE` de la tabla completa a 64 dp. Cambiaría el ancho de toda la
  tabla en teléfonos; en tableta ya se ve completa.
- **22 (parte)**: relleno extra en los chips de Apariencia (1–2 px bajo las letras con cola; el
  chip es de Material y respeta su alto mínimo).
- **23**: texto centrado en botones de dos líneas y ancho de las etiquetas de propiedades en
  tableta. Menor.

## Verificación

Se repitió el recorrido completo con letra al 200 % y en el teléfono chico: sin palabras partidas ni
elementos encimados. En tableta se verificaron la pantalla principal, el sintetizador y la
cristalería; el resto del recorrido no terminó porque el emulador se saturó con la resolución de
tableta ("System UI isn't responding"). Pruebas unitarias y lint sin avisos nuevos.
