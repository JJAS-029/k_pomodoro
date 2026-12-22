# Lab Pomodoro 1.12 — brief para la auditoría de textos y traducción

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).
Todo lo que necesitas está aquí, en `textos/`, `capturas/` y `code/`.

## 1. Qué es la app
Temporizador Pomodoro para Android y Wear OS con tema de química. Cada plan de enfoque terminado
"sintetiza" elementos de la tabla periódica. El "laboratorio" tiene la tabla, el sintetizador (crea
elementos con lo ganado) y la cristalería (recipientes de vidrio que se llenan con líquido mientras
corre el temporizador). Hay medallas, estadísticas, ligas semanales con nombres de elementos
(Hidrógeno → Platino), salas para estudiar con amigos, un koala como mascota y una versión Pro.

- Idiomas: **inglés** es el idioma por defecto (`values/`) y **español** (`values-es/`). El
  desarrollador es mexicano y escribió primero en español. El español apunta a toda Latinoamérica
  (tuteo, sin modismos fuertes); el inglés, a Estados Unidos.
- Público: estudiantes y personas que trabajan concentradas. Tono cercano, breve y amable, sin
  infantilizar.
- Términos propios de la app (deben ser consistentes en cada idioma):
  - plan / plan: varias sesiones seguidas (enfoque + descansos) que se inician con un botón.
  - sesión de enfoque / focus session; descanso corto / short break; descanso largo / long break.
  - pomodoro: una sesión de enfoque completa.
  - elemento / element; sintetizar / synthesize; recipiente, cristalería / vessel, glassware.
  - liga / league; sala / room; racha / streak; meta / goal; medalla / medal.

## 2. Material
- `textos/*.md`: cada recurso de texto en una tabla con la clave, el inglés y el español. Los plurales
  aparecen como `clave [one]`, `clave [other]`; los arreglos, como `clave[0]`, `clave[1]`. `⏎` es un
  salto de línea. `%1$s`, `%2$d`… son valores que la app inserta (nombres, números, fechas).
  `element_data` trae nombres y datos de los 118 elementos.
- `capturas/`: hojas de contacto de la app **en inglés**, con letra normal (`en_*`) y al 150 %
  (`en150_*`). Cada captura lleva su nombre arriba (pantalla y número de desplazamiento).
- `code/`: algunos archivos que arman textos con partes (tiempo hablado para TalkBack, notificación
  del temporizador, medallas, estadísticas, Pro, ligas).

## 3. Qué se audita
1. **Exactitud**: el inglés y el español dicen lo mismo. Nada falta, sobra ni cambia de sentido.
2. **Naturalidad del inglés**: se escribió traduciendo del español. Busca calcos, giros raros y
   palabras que un hablante nativo de EE. UU. no usaría en una app.
3. **Naturalidad del español**: que suene a español neutro de Latinoamérica, sin anglicismos
   innecesarios, y con concordancia de género y número.
4. **Terminología**: el mismo concepto con la misma palabra en toda la app (sección 1), en cada
   idioma por separado.
5. **Plurales y valores insertados**: frases con números que deberían ser plurales, orden de las
   palabras alrededor de `%s`, concordancia con lo que se inserta.
6. **Mayúsculas y puntuación**: inglés en *sentence case* (como pide Material Design), español con
   ¿¡ y sin mayúsculas de más. Consistencia de puntos finales en etiquetas y botones.
7. **Lo que se lee en voz alta** (claves con `a11y` o `content_description`): que TalkBack lo diga
   de forma natural.
8. **Capturas en inglés**: textos cortados, partidos a la mitad o encimados, y frases que se ven raras
   en su contexto.
9. **Datos de los elementos**: nombres y datos correctos en los dos idiomas (ortografía de EE. UU.
   en inglés: *aluminum*, *cesium*, *sulfur*).

## 4. Qué NO reportar
- Pantallas en español con letra al 200 %, teléfono chico o tableta (ya se auditaron).
- Textos legales y de privacidad (otra auditoría), la ficha de Play (la siguiente).
- Nombres propios: Lab Pomodoro, CiencIA, CiencIAficción, Doctor Koala.
- Estilo de código, rendimiento o diseño visual que no tenga que ver con textos.
- Los guiones de "regla 20-20-20" y "respiración 4-7-8" (son nombres, van con guion).
