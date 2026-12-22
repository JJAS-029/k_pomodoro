# Auditoría 2: rendimiento (21 de diciembre de 2026, versión 1.12)

Modelo elefante–pez dorado. Claude midió la app en el emulador ([`mediciones.md`](mediciones.md)):
arranque en frío, cuadros, CPU, despertares, memoria y métricas del compilador de Compose. Luego
escribió [`brief.md`](brief.md). Gemini (`agy`, sesión nueva, solo lectura) revisó el código como
pez dorado con [`prompts/`](prompts/). Informe: [`informe.md`](informe.md), con 20 hallazgos, los
recorridos para el Baseline Profile y un plan de medición.

## Resultado (emulador API 35, render por software, build release firmada con la clave de depuración)

| Medición | Antes | Después |
|---|---|---|
| Arranque en frío, mediana de 10 (`am start -W -S`) | 736 ms | **631 ms** (−14 %) |
| Ventana flotante (PiP) con el temporizador corriendo | 605 cuadros / 10 s, CPU 32–44 % | **22 cuadros / 10 s, CPU 0 %** |
| "Reducir movimiento", primer plano | 100 cuadros / 10 s, CPU 4–20 % | **22 cuadros / 10 s, CPU 0–8 %** |
| Temporizador corriendo, primer plano | 607 cuadros / 10 s, CPU 36–40 % | **~450 cuadros / 10 s, CPU 12–40 %** |
| Pantalla apagada | 0 cuadros; notificación republicada cada 30 s | 0 cuadros; solo se publica al cambiar de estado |

En primer plano el objetivo es 300 cuadros / 10 s (30 fps). Con contadores temporales se comprobó
que todos los relojes de animación van a 30 fps y comparten cuadros. El resto lo pone el emulador:
dibuja por software y cada cuadro le toma 17–19 ms, más que un refresco de pantalla. Cuando un
cuadro se atrasa, Choreographer corrige su reloj y la rejilla se desalinea por rachas. **Pendiente:
medirlo en un teléfono real** (`dumpsys gfxinfo`).

## Aplicado

| # | Hallazgo | Qué se hizo |
|---|---|---|
| — | Baseline Profile | Módulo `:baselineprofile` con el recorrido: arranque, tabla periódica, sintetizador, estadísticas, medallas, ajustes. Perfil generado en `app/src/release/generated/baselineProfiles/` (34 mil reglas) más `profileinstaller`. Prueba `StartupBenchmark` (sin perfil frente a con perfil) |
| 1 | PiP con el recipiente completo a 60 fps | `Vessel(lowPower = true)` en PiP y en modo ambiente: sin animación de partículas ni ciclo de mutación |
| 2 | Tic de 200 ms recomponía la pantalla 5 veces por segundo | Un tic por segundo, justo al cruzar el segundo (`millisToNextSecond`, como la notificación) |
| 3, 4, 11 | Animaciones infinitas a 60 fps leídas al componer (nieve, lluvia, llama, repisa, mutación, burbuja, destello) | Reloj común `rememberLoopPhase` / `awaitAnimationGrid` (`ui/components/FrameRate.kt`): 30 fps alineados a los refrescos de la pantalla, así que todas comparten cuadros. La fase se escribe dentro del cuadro y se lee al dibujar. Con "reducir movimiento" no pide cuadros |
| 5 | El recipiente sin tope de fps | Mismo reloj común (30 fps) |
| — | (hallado al medir) Nivel y color del líquido animados cada segundo | El avance de cada segundo salta sin animarse; solo los cambios visibles (otra sesión) se animan |
| 6 | Notificación republicada cada 30 s con la pantalla apagada | El refresco periódico solo con la pantalla encendida (`PowerManager.isInteractive`) |
| 7 | Widget refrescado cada 30 s sin widgets | El bucle termina si no hay widgets colocados o la pantalla está apagada |
| 8 | 17 singletons y 15 servicios en `onCreate` | Billing, atajos, respaldo, recordatorio, liga, salas y reloj Wear con `dagger.Lazy`, arrancados con `runWhenIdle` (después del primer cuadro) |
| 9 | Consentimiento y AdMob al abrir | `gatherConsent` después del primer cuadro. Las banderas `OPTIMIZE_*` ya vienen activas por defecto en AdMob 25.5 |
| 13 | Sensor de inclinación a `SENSOR_DELAY_GAME`, también en segundo plano | Solo con la pantalla al frente (`RESUMED`) y a `SENSOR_DELAY_UI` |
| 16 | Billing consultado en cada `onResume` | Como mucho cada 10 minutos (`refreshIfStale`) |
| 19 (parte) | `LabThemeUi` recalculado en cada recomposición de la raíz | `remember` con sus cinco claves |
| 20 | Ubicación con `PRIORITY_HIGH_ACCURACY` (GPS) | `PRIORITY_BALANCED_POWER_ACCURACY`: basta saber en qué lugar se estudia |

## No aplicado (para una ronda futura)

- **5 (parte), 10, 12**: geometría del recipiente en caché (`VesselGeometry.fit` 3 veces por cuadro),
  `saveLayer`, caché del bitmap de `glassRefraction`. Con 30 fps el costo ya se redujo a la mitad;
  requiere medir con trazas en un teléfono real.
- **14**: tres observadores de `SELECT * FROM sessions`. Compartir el flujo implica tocar tres
  repositorios; el costo es por cambio de datos, no por cuadro.
- **15**: `WearSync` sin reloj conectado. Ya se difiere al primer cuadro; falta comprobar nodos.
- **17**: `key` en la repisa y `ElementList` perezosa. Listas cortas (≤ 12) y la lista de 118 solo se
  compone al abrirla.
- **18**: bloques de audio de 46 ms. No se observó consumo; cambiarlo arriesga cortes de sonido.
- **19 (resto)**: `@Immutable` en modelos. Strong Skipping ya compara por igualdad.

## Cómo repetir

- Perfil: `./gradlew :app:generateReleaseBaselineProfile` con un emulador o teléfono conectado (~18 min en el emulador).
- Arranque: `./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest`, o instalar
  `app-benchmarkRelease.apk`, `cmd package compile -m speed-profile -f com.jjas.labpomodoro`, y
  `am start-activity -W -S`.
- Cuadros: `dumpsys gfxinfo com.jjas.labpomodoro reset`, esperar 10 s y leer "Total frames rendered".
- Métricas de Compose: `./gradlew :app:assembleRelease -PcomposeReports=true`.
