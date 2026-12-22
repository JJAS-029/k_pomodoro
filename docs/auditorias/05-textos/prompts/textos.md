# Revisión de textos y traducción

Lee `brief.md` y revisa **todas** las tablas de `textos/` (incluido `app_element_data.md` completo) y **todas** las hojas de `capturas/`.

# Formato de salida

## Hallazgos
Patrones o problemas que afectan a varios textos o a una pantalla. Para cada uno:
- **Severidad**: 🔴 Bloqueador (cambia el sentido, confunde o se ve roto) | 🟡 Mayor (suena mal o es inconsistente en algo visible) | 🟢 Menor
- **Dónde**: claves o capturas
- **Problema**
- **Recomendación**

Máximo 15 hallazgos, de mayor a menor severidad.

## Cambios concretos
Una tabla con **cada** texto que cambiarías, hasta 80 filas, de mayor a menor importancia:

| clave | idioma | actual | propuesto | por qué (breve) |

Copia el texto actual exacto y respeta los `%1$s`, `%2$d`, emojis y saltos de línea. Si una frase con número debería ser plural, indícalo en "por qué" y propón las formas `one` y `other`.

## Glosario observado
Lista breve de cómo se traduce cada término de la sección 1 del brief en la app y dónde se aparta.

## Lo que conviene conservar
Máximo 3 puntos, solo con hechos.
