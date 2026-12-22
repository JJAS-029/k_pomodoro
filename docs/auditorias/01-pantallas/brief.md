# Lab Pomodoro 1.12 — brief para la auditoría de pantallas (letra grande, teléfono chico y tableta)

Documento del "elefante" (quien conoce el proyecto) para un revisor "goldfish" sin contexto previo,
según el Elephant–Goldfish Model. Todo lo que necesitas está aquí, en `screens/` y en `code/`.

## 1. Qué es la app
Temporizador Pomodoro para Android con tema de laboratorio de química (Jetpack Compose, Material 3
Expressive). La persona elige cuántas horas trabajar y la app arma un plan de pomodoros y descansos.
Mientras trabaja, el líquido de un recipiente se evapora; con el tiempo de enfoque gana elementos de
la tabla periódica, que colecciona, fusiona en un "sintetizador" y consulta en una ficha. Hay
estadísticas, medallas, ligas, salas para estudiar con amigos y una versión Pro. Interfaz en español
(las capturas) e inglés.

## 2. Qué se audita
Solo **cómo se adapta la interfaz** a tres configuraciones, todas en modo oscuro y en español:

| Carpeta | Configuración | Tamaño en dp |
|---|---|---|
| `screens/letra200/` | Teléfono normal con el tamaño de letra del sistema al **200 %** (máximo de Android 14+) | 411 × 914 |
| `screens/chico/` | Teléfono chico, letra al 100 % | 360 × 640 |
| `screens/tableta/` | Tableta en horizontal, letra al 100 % | 1280 × 800 |

Busca: texto cortado, partido a media palabra o letra por letra; elementos encimados; botones o
controles que se salen de la pantalla o quedan inalcanzables; filas donde la etiqueta y el control
se pelean por el ancho; contenido importante que queda debajo del pie fijo o de la barra de
navegación; huecos enormes o contenido estirado sin sentido en la tableta; dibujos (recipientes,
tabla periódica) deformados o diminutos; jerarquía que se pierde (títulos más chicos que el texto,
etc.); objetivos táctiles que quedan demasiado juntos.

Cuando un problema se repite en las tres configuraciones o en varias pantallas, repórtalo **una vez**
como patrón y cita los ejemplos. Para cada hallazgo, si puedes, señala en `code/` el componente
(archivo y línea) que lo causa y qué cambio de Compose lo resolvería (p. ej. `weight`,
`FlowRow`, apilar en columna con letra grande, `widthIn`, `maxLines` + elipsis).

## 3. Cómo se tomaron las capturas
Un guion recorre la app y toma una captura, desliza y toma otra (`_0`, `_1`, …). Por eso a veces una
captura sale a media animación de desplazamiento o con la hoja inferior a medio abrir: eso **no** es
un defecto. `01_inicio` puede mostrar la pantalla de arranque (el koala) en lugar de la principal.

| Prefijo | Pantalla |
|---|---|
| `01_inicio` | Pantalla principal en reposo |
| `02_menu` | Menú (hoja inferior) |
| `03_plan` | Editor del plan (hoja inferior con pie fijo "Listo" / "Iniciar este plan") |
| `04_ajustes` | Ajustes: lista de grupos |
| `05_ajustes_*` | Cada grupo de ajustes (Temporizador, Apariencia, Cuenta y datos) |
| `06_stats` | Estadísticas |
| `07_medallas`, `08_liga` | Pestañas Medallas y Liga de "Tu progreso" |
| `09_lab` | Laboratorio, pestaña Tabla periódica (con letra grande la vista inicial es una lista) |
| `10_ficha` | Ficha de un elemento (Hidrógeno) |
| `11_sintetizador`, `12_cristaleria` | Las otras pestañas del laboratorio |
| `13_pro` | Pantalla Pro (cuenta de pruebas con Pro activo; los botones "(solo pruebas)" no salen en la versión publicada) |
| `14_salas` | Estudiar con amigos |
| `15_guia_1..7` | Guía "Cómo funciona" (7 páginas) |

## 4. Código
`code/ui/` es una copia de la interfaz (`ui/...` en el proyecto) y `code/res/` los textos en inglés
(`values/`) y español (`values-es/`). Componentes compartidos útiles: `code/ui/components/`
(`ScreenHeader`, `ReadableWidth` con el ancho máximo de lectura, `EdgeToEdge`).

## 5. Decisiones ya tomadas
- En tabletas el contenido de lectura tiene un ancho máximo y va centrado (`readableWidth`); el
  laboratorio usa un ancho mayor. No pidas "usar todo el ancho" en pantallas de lectura.
- Con letra grande o TalkBack la tabla periódica se abre en vista de lista a propósito.
- Las filas de chips (plantillas, etiquetas, paletas) se desplazan a lo ancho y llegan al borde a
  propósito; que el último chip se vea cortado en el borde es la pista de que hay más.

## 6. Lo que no se debe reportar
- Colores, contraste, textos o redacción, accesibilidad de TalkBack, animaciones: ya se revisaron
  en otra auditoría. Solo se reportan si la configuración los rompe (p. ej. texto ilegible porque
  se encimó).
- La pantalla de arranque, capturas a medio desplazamiento y los botones "(solo pruebas)".
- La barra de estado del emulador (hora, señal).
