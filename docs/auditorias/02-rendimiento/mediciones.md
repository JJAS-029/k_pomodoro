# Mediciones (emulador, 21/12/2026)

Emulador Android 15 (API 35, x86_64), 1080 × 2400 a 420 dpi, **render por software**: los tiempos
por cuadro (~20 ms) no representan un teléfono real; el número de cuadros y la CPU relativa sí.
Build `benchmark` = release (R8, no depurable) firmada con la clave de depuración. Sin Baseline
Profile. Diciembre: nieve de temporada activa.

## Arranque en frío (`am start-activity -W -S`, TotalTime en ms, 10 corridas)
875, 997, 744, 621, 727, 769, 678, 683, 608, 847 → mediana ≈ 736 ms.

## Cuadros dibujados en 10 s (`dumpsys gfxinfo`) y CPU del proceso (`top`)
| Escenario | Cuadros / 10 s | CPU del proceso |
|---|---|---|
| Pantalla principal en reposo (sin temporizador) | 607 (≈ 60 fps) | — |
| Temporizador corriendo, app en primer plano | 607 (≈ 60 fps) | 36–40 % |
| App en segundo plano → **ventana flotante (PiP) visible** | 605 (≈ 60 fps) | 32–44 % |
| Pantalla apagada (temporizador corriendo) | 0 | 0 % |
| Animaciones del sistema en 0 ("reducir movimiento"), primer plano | 100 (≈ 10 fps) | 4–20 % |

Con el temporizador corriendo, el reloj cambia una vez por segundo; ningún escenario necesita más
de 1 cuadro por segundo para el texto. El líquido, las burbujas, la nieve y la llama son
animaciones continuas.

## Despertares con la app en segundo plano
- Notificación del servicio en primer plano: se vuelve a publicar cada ~30 s (wakelocks parciales
  `NotificationManagerService:post` de ~200 ms en `dumpsys power`).
- Alarma exacta `ELAPSED_WAKEUP` para el fin de la sesión (`TimerAlarmReceiver`): una por sesión.
- En el proceso también corre `SandboxedProcessService` de WebView (anuncios de AdMob; esta build no
  es Pro).

## Memoria (`dumpsys meminfo`, temporizador corriendo)
TOTAL PSS ≈ 150 MB; Java heap ≈ 18 MB; native heap ≈ 29 MB.

## Compose
`reportes/compose-metricas.json` (módulo app, build benchmark): Strong Skipping activo,
526 de 730 funciones reiniciables son saltables; `reportes/compose-clases-inestables.txt`: clases de
UI y dominio que el compilador considera inestables o de estabilidad en tiempo de ejecución.

## Después de los cambios (21/12/2026, misma build `benchmarkRelease`, con Baseline Profile)

- Arranque en frío (perfil compilado con `cmd package compile -m speed-profile`):
  576, 652, 671, 630, 632, 637, 668, 606, 582, 574 → mediana ≈ 631 ms.
- Temporizador corriendo, primer plano: 448–459 cuadros / 10 s, CPU 12–40 % (con picos de 56 % al
  abrir). Todos los relojes de animación a 30 fps (contadores temporales); el exceso sobre 300 viene
  de cuadros de 17–19 ms del render por software.
- PiP: 22 cuadros / 10 s, CPU 0 %.
- Reducir movimiento: 22 cuadros / 10 s, CPU 0–8 %.
