# Reloj de materia (versión 1.13)

Modo opcional en que el matraz del temporizador se cambia por un átomo animado. Maqueta en
`prototipos/atomo/` (no está en el repositorio).

Decisiones (27/12/2026):
- Se desbloquea en la Cristalería: **modelo de Bohr** por 40 repetidos; **nube cuántica** con Pro.
- La ficha de cada elemento muestra su átomo como vista previa, aunque no se haya comprado.
- Solo reemplaza al matraz si se activa (selector Matraz / Átomo).
- Qué elemento muestra: **el que vas a ganar** (por defecto, símbolo oculto hasta ganarlo), al azar
  de tu tabla o uno fijo.
- El anillo marca el pomodoro; los electrones, el avance hacia el siguiente elemento (cada 25 min).
- En modo átomo no hay mechero. Ventana flotante, widget y reloj siguen con el matraz.

## Pasos

| # | Qué | Estado |
|---|---|---|
| 1 | Cálculos: capas y valencia desde la configuración real (`ElectronStructure`), nube de orbitales (`OrbitalSampler`), reserva del siguiente premio (`PrizeBook`, `reserveNextPrize`) | Hecho, revisado por Gemini dos veces: [paso1/](paso1/) |
| 2 | Componente `AtomView` (Bohr y nube) y vista previa "Su átomo" en la ficha del elemento | Hecho, revisado por Gemini dos veces: [paso2/](paso2/) |
| 3 | Tienda, ajustes, respaldo y temporizador (incluye el hallazgo #8 del paso 1: leer tiempo y premios de forma coordinada) | Hecho, revisado por Gemini cinco veces: [paso3/](paso3/) |
| 4 | Textos, accesibilidad, guía, Pro, rendimiento y capturas | Hecho, revisado por Gemini dos veces: [paso4/](paso4/) |

## Revisión del paso 1

Primera pasada ([informe.md](paso1/informe.md)), 11 hallazgos. Corregidos:
- El muestreo 3D por rechazo perdía el pico de los orbitales s grandes y se quedaba sin puntos en
  7s/7p: ahora la distancia sale de la inversa de la acumulada de r²R² y la dirección por rechazo
  sobre la esfera. Los 118 elementos se calculan en 0.2 s.
- La reserva de un premio se borraba antes de guardar la entrega: ahora después.
- `reserveNextPrize` no contaba premios ganados sin entregar.
- Reservas viejas al restaurar un respaldo; caché de capas sin seguridad entre hilos; orientación
  de orbitales al azar; una prueba que no probaba nada; validaciones.
- Pendiente para el paso 3: #8 (carrera previa en `TimerViewModel`).

Verificación ([informe-verificacion.md](paso1/informe-verificacion.md)): todo resuelto salvo dos
parciales, y 5 puntos nuevos, corregidos: la restauración ahora bloquea el inventario
(`LabRepository.replacingInventory`) y borra las reservas al instante; `reservePrizes` cuenta los
premios pendientes; se purgan reservas de premios ya entregados; la nube calcula la parte radial y
los máximos angulares una sola vez; prueba de la purga.

## Revisión del paso 2

Primera pasada ([informe.md](paso2/informe.md)), 12 hallazgos. Corregidos:
- Con tamaño 0 el degradado radial lanzaba una excepción: ahora no se dibuja nada.
- Con la vista quieta (reloj en 0) la nube mostraba su último orbital: el primero entra sin fundido
  (`cloudFade`).
- El brillo de la nube dependía de la densidad de pantalla: se calcula en dp².
- La nube se recorta a su caja y la suma de luz va en su propia capa (sirve sobre fondo claro).
- Sin listas, pares ni degradados nuevos por cuadro; avanzar `formed` ya no rehace el núcleo.
- Dos vistas que piden la misma nube esperan un solo cálculo (`CloudCache`).
- Al cambiar entre enfoque y descanso el giro se frena sin saltar (`Phase`).
- TalkBack: el dibujo es decorativo y el texto se lee sin superíndices.
- Aceptado: en Android 8 los puntos de la nube podrían salir cuadrados (solo estética).

Verificación ([informe-verificacion.md](paso2/informe-verificacion.md)): 10 resueltos y 2
parciales, más 5 puntos menores, corregidos: reloj en `Double` (preciso tras días), nube en caché
visible desde el primer cuadro aun al cambiar de elemento, una sola capa gráfica, `AtomView`
reinicia su reloj al cambiar de estilo y el grosor del punto se fija fuera del cuadro.

## Revisión del paso 3

Primera pasada ([informe.md](paso3/informe.md)), 12 hallazgos. Corregidos:
- `runCatching` se tragaba la cancelación de corrutinas: reintentos propios (`retrying`) que la
  dejan pasar.
- #8 del paso 1: los premios del pomodoro se recalculan también al restaurar un respaldo
  (`inventoryVersion`); si fallan, no se pinta el líquido de "sin premio".
- Fuente "fijo" sin el elemento en la tabla, índices fuera de rango, el matraz asomando mientras
  carga el átomo, el reactivo del líquido visible en modo átomo, TalkBack de la revelación.

Verificaciones ([1](paso3/informe-verificacion1.md), [2](paso3/informe-verificacion2.md),
[3](paso3/informe-verificacion3.md), [4](paso3/informe-verificacion4.md)): la revelación del
átomo secreto se rediseñó hasta quedar así:
- `LabRepository` guarda, bajo su candado y aunque se cierre la app, cuál premio secreto se vio
  (`SECRET`) y cuál falta celebrar (`REVEAL`). Solo se celebra el que se vio y se entregó (no al
  ponerse al día ni tras restaurar un respaldo); quitar el átomo o cambiar de fuente lo olvida,
  también desde la Cristalería.
- `TimerViewModel` lee el enfoque de la base de datos dentro de ese candado, y olvidar o marcar
  el secreto van en orden por un solo `mapLatest`, solo mientras se ve la pantalla.
- La celebración (fotón y símbolo, 5,6 s) la cuenta el ViewModel: sigue al girar la pantalla y
  no se repite al salir y volver.

Aceptado:
- `PrizeStore` usa SharedPreferences en el hilo principal (archivo pequeño, como en la 1.12).
- Dos casos en la ventana de 5 s tras salir de la pantalla principal (restaurar un respaldo o
  terminar un pomodoro justo entonces) pueden marcar un secreto de más. Lo peor que pasa es una
  celebración que no se ve o que llega en el pomodoro siguiente.

Probado en el emulador: comprar Bohr cambia al átomo; al terminar un pomodoro de 25 min sale el
fotón con el elemento ganado (el mismo de "¡Descubriste …!") y luego el siguiente secreto al 0 %.

## Paso 4

- TalkBack: "Reloj de materia. Átomo sorpresa, al 18 %." y, al revelar, "Reloj de materia:
  ¡ganaste hierro!". En pantalla, "¡Ganaste hierro!" (sin "formado/ganado", que no concuerda
  con "plata"). El chiste del cesio queda solo en pantalla.
- Los nombres a media frase van en minúscula con `Locale.ROOT`, en el reloj y en los 9 lugares
  de la app que ya lo hacían: con el teléfono en turco, `lowercase` del sistema dejaba "ıron".
- Cristalería: con la nube, "¿Lo adivinas por la forma de su nube?" en vez de contar electrones.
- Pantalla Pro: "Nube cuántica en el reloj de materia", con un ícono de átomo nuevo (`ic_atom`).
- Guía (página de elementos): una línea sobre el reloj de materia y cómo se desbloquea.
- Rendimiento (emulador, 15 s con el plan corriendo): el matraz, Bohr y la nube dan lo mismo,
  unos 40 cuadros/s, 0–0.3 % lentos, percentil 99 de 18–19 ms.
- Capturas en [paso4/capturas/](paso4/capturas/).

Revisión ([informe.md](paso4/informe.md)), 11 hallazgos; verificación
([informe-verificacion.md](paso4/informe-verificacion.md)): resueltos, y se quitaron las lecturas
del idioma que quedaron sin uso. No se aplican: poner en minúscula según el idioma (solo hay
inglés y español; si se traduce al alemán habrá que controlarlo por idioma) y la región en vivo
de TalkBack (ya verificada en el paso 3).

Pendiente al publicar la 1.13 (después de subir la 1.12): novedades de la versión, mención en la
descripción de Play y, si se quiere, una captura de Play con el átomo.
