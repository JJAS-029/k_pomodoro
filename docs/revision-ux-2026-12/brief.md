# Lab Pomodoro — brief para revisión de UI, UX, usabilidad y accesibilidad

Documento del "elefante" (quien conoce el proyecto) para revisores "goldfish" (sin contexto previo),
según el Elephant–Goldfish Model. Todo lo que necesitas saber está aquí, en las capturas de
`screens/` y en el código de la interfaz que se te indique. No supongas nada que no esté escrito.

## 1. Qué es la app
Lab Pomodoro es un temporizador Pomodoro para Android (teléfono y reloj Wear OS) con tema de
laboratorio de química. La persona elige cuántas horas quiere trabajar y la app arma un plan de
pomodoros (sesiones de enfoque, por defecto 25 min) y descansos cortos y largos.
- Mientras trabaja, el líquido de un recipiente de laboratorio (matraz, vaso, tubo de ensayo…) se
  "evapora" sobre un mechero; en el descanso se vuelve a llenar.
- Cada 25 min de enfoque gana un elemento de la tabla periódica y cada 60 min uno "raro". Los
  elementos se coleccionan en una tabla periódica, se pueden fusionar en un "sintetizador"
  (sus números atómicos se suman) y tienen una ficha con datos reales.
- Hay estadísticas (por día, por hora, por etiqueta, calendario del año), racha de días, metas
  diarias y semanales (un anillo en la pantalla principal), medallas y retos semanales, ligas
  semanales y "Estudiar con amigos" (salas donde todos siguen el mismo plan).
- Versión gratis con anuncios; "Pro" (suscripción o compra única) quita anuncios y agrega sonidos
  de concentración, modo ambiente, colores del sistema (Material You), exportar a CSV y más.

## 2. Para quién
Estudiantes y personas que estudian o trabajan con concentración, principalmente en México y
Latinoamérica (español), y en inglés. Mayores de 13 años. Uso típico: sesiones de 1 a 4 horas,
con el teléfono sobre la mesa, mirándolo de reojo; abrir la app, ajustar poco e iniciar rápido.

## 3. Diseño visual actual
- Material 3 Expressive (Jetpack Compose, material3 1.5): movimiento con resorte, botones que
  cambian de forma al tocarlos, barras e indicadores ondulados, botones unidos para elegir opciones.
- Paleta tonal propia generada desde un verde de laboratorio, con cian como color terciario.
  Modo oscuro por defecto con fondo verde muy oscuro; opción "Negro puro" (AMOLED) en Apariencia,
  apagada por defecto. Modo claro disponible (sigue al sistema).
- Tipografía Space Grotesk; el reloj en JetBrains Mono.
- El recipiente, el líquido, el mechero y la tabla periódica son dibujos propios (Canvas), no
  componentes de Material.
- En diciembre hay un tema de temporada (caen copos de nieve sobre la pantalla principal).

## 4. Flujos principales
1. **Primera vez**: guía de 7 pasos ("Cómo funciona"), con "Saltar".
2. **Iniciar un plan**: pantalla principal en reposo → (opcional) elegir etiqueta ("¿En qué vas a
   trabajar?") o tocar "Toca para ajustar este plan" (hoja inferior con horas, duraciones,
   plantillas, etiqueta y metas) → "Iniciar".
3. **Durante el plan**: tiempo restante grande, tipo de sesión y elemento que "tiñe" el líquido,
   puntos de avance del plan, repisa con los recipientes de cada sesión, y abajo: detener ·
   pausar/continuar · saltar · menú (☰). Notificación en curso y widget fuera de la app.
4. **Menú (☰)**: hoja inferior con secciones "Este plan", "Laboratorio", "Tu progreso" y "App"
   (Configuración, Guía, Pro, Entrar/Salir con Google).
5. **Colección**: Laboratorio → Tabla periódica / Sintetizador / Cristalería (tienda de recipientes
   y mecheros que se pagan con elementos repetidos). Tocar un elemento abre su ficha.
6. **Progreso**: Estadísticas / Medallas / Liga.

## 5. Capturas (carpeta `screens/`, teléfono 1080×2400, ~420 dpi)
Datos de demostración (historial ficticio de varios meses). Barra de estado en modo demostración.

| Archivo | Qué muestra |
|---|---|
| es_1_timer.png | Plan corriendo (español): anillo de meta 4/6 arriba a la izquierda, recipiente, "Trabajo · Praseodimio", reloj, repisa, controles |
| es_3_plan.png | Hoja "Este plan" para ajustar el plan antes de iniciar |
| es_4_table.png | Laboratorio: resumen, barras hacia el siguiente elemento, tabla periódica y leyenda de familias |
| es_5_element.png | Ficha de un elemento (Oro) |
| es_6_synth.png | Sintetizador con la hoja "Fabricar tecnecio" |
| es_7_stats.png | Tu progreso › Estadísticas (7 días) |
| es_8_year.png | Calendario del año, por etiqueta y diario |
| es_9_medals.png | Retos de la semana y medallas |
| en_*.png | Las mismas 8 pantallas en inglés |
| 10_inicio_reposo.png | Pantalla principal en reposo (con la burbuja "¡512 elementos nuevos!", ver §6) |
| 11_menu.png, 12_menu_abajo.png | Menú (☰) arriba y desplazado al final |
| 13_configuracion.png | Configuración (tres grupos) |
| 14_pro.png | Pantalla Pro (ver §6) |
| 15_guia.png | Primer paso de la guía inicial |
| 16_estudiar_con_amigos.png | Estudiar con amigos sin sesión iniciada |
| 17_modo_claro.png, 18_menu_claro.png | Modo claro |
| 19_letra_grande_130.png | Pantalla principal con el tamaño de letra del sistema al 130 % |

## 6. Lo que NO debes reportar (artefactos de la prueba)
- Los botones "(solo pruebas)" de la pantalla Pro solo existen en la versión de depuración.
- "La compra no está disponible por ahora" sale porque el emulador no tiene Google Play Billing.
- Las etiquetas en inglés ("Chemistry", "Thesis") en algunas capturas en español vienen del
  respaldo de demostración que se cargó.
- La burbuja "¡512 elementos nuevos!" sí la puedes evaluar: aparece cuando la app entrega de golpe
  los elementos que corresponden a un historial restaurado de un respaldo, y le podría pasar a un
  usuario real que restaura su respaldo.

## 7. Código de la interfaz (solo lectura)
Si tu rol lo pide, puedes leer el código de la interfaz en Kotlin/Compose y los textos:
- `ui/` (pantallas y componentes; p. ej. `ui/main/MainScreen.kt`, `ui/components/`,
  `ui/settings/SettingsScreen.kt`, `ui/stats/StatsScreen.kt`, `ui/lab/LabScreen.kt`,
  `ui/theme/Theme.kt`, `ui/theme/Type.kt`)
- `values/` y `values-es/` (textos en inglés y español, `strings*.xml`).
Cita archivo y número de línea cuando reportes algo del código.

## 8. Qué se espera de la revisión
Hallazgos concretos y accionables para mejorar la UI, la UX, la usabilidad y la accesibilidad,
priorizados para una app de un solo desarrollador. Cada hallazgo debe citar evidencia verificable
(nombre de la captura y zona, o archivo:línea). Si no puedes verificarlo, márcalo "sin verificar".
