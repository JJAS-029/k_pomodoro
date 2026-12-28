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
| 3 | Tienda, ajustes, respaldo y temporizador (incluye el hallazgo #8 del paso 1: leer tiempo y premios de forma coordinada) | Pendiente |
| 4 | Textos, accesibilidad, guía, Pro, rendimiento y capturas | Pendiente |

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
