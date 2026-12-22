# Lab Pomodoro 1.12 — brief para la auditoría de rendimiento y batería

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).
Todo lo que necesitas está aquí, en `mediciones.md`, `reportes/` y `code/`.

## 1. Qué es la app
Temporizador Pomodoro para Android (Jetpack Compose, Material 3 Expressive, Hilt, Room, DataStore,
Firebase, AdMob, Play Billing). Mientras corre una sesión de trabajo, el líquido de un recipiente
dibujado en Canvas (`code/ui/components/VesselView.kt`) se evapora sobre un mechero
(`BunsenBurner.kt`); en diciembre cae nieve (`SeasonalBackdrop`). El temporizador vive en un
servicio en primer plano (`code/service/TimerService.kt`, motor en `code/timer/TimerEngine.kt`) con
notificación, widget (`code/widget/`), reloj Wear OS y una ventana flotante (Picture-in-Picture,
`code/MainActivity.kt`) que aparece al salir de la app con el temporizador activo.

## 2. Uso real
Sesiones de 1 a 4 horas con el teléfono sobre la mesa, la pantalla a veces encendida (la app ofrece
"mantener la pantalla encendida" y un modo ambiente atenuado en `code/ui/main/AmbientScreen.kt`) o
con la app en segundo plano (ventana flotante, notificación). Por eso el consumo continuo importa más
que el arranque.

## 3. Qué se audita
1. **Batería y trabajo continuo**: cuadros por segundo y CPU mientras la pantalla principal está
   abierta, con el temporizador corriendo, en la ventana flotante, en modo ambiente y con
   "reducir movimiento"; despertares (alarmas, wakelocks, actualizaciones de notificación, widget,
   envíos al reloj). Busca animaciones infinitas que no hacen falta, trabajo por cuadro que podría
   hacerse una vez, `Flow` que emiten cada segundo y recomponen media pantalla, cálculos en
   `Canvas` que se repiten cada cuadro, lecturas de estado demasiado arriba en el árbol.
2. **Arranque en frío**: qué hace `LabPomodoroApp`, Hilt y `MainActivity` antes del primer cuadro
   (Firebase, AdMob, Billing, Room, DataStore); qué se podría diferir.
3. **Recomposición**: dónde un estado que cambia cada segundo (reloj) o cada cuadro (animación)
   provoca recomposiciones amplias; uso de lambdas de lectura diferida (`graphicsLayer { }`,
   `drawBehind { }`, `Modifier.offset { }`), `derivedStateOf`, claves en listas.
4. **Baseline Profile**: la app no tiene uno. Qué recorridos críticos conviene cubrir.
5. **Tamaño y memoria**: solo si ves algo evidente.

## 4. Lo que no se debe reportar
- Tiempos de cuadro del emulador (`mediciones.md` lo explica: dibuja por software); sí cuentan los
  **números de cuadros** y el **% de CPU relativo** entre escenarios.
- Estilo de código, nombres, arquitectura general, pruebas: no es esta auditoría.
- Que las clases de Room o Hilt sean inestables para Compose.
- Que la app use animaciones: son parte del diseño. Sí cuenta si animan cuando nadie las ve, si
  podrían animar a menos cuadros por segundo o si su costo por cuadro es evitable.
