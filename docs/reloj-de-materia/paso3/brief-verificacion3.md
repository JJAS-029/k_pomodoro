# Lab Pomodoro 1.13 · Paso 3 del "reloj de materia": tercera verificación

Documento del "elefante" para un revisor "goldfish" sin contexto previo.

Contexto igual que en `informe_anterior.md` (revelación del átomo secreto guardada en
`LabRepository`). Cambios tras ese informe:
- Problema 1 (total obsoleto al restaurar): `nextPrize` vuelve a leer el enfoque de Room
  (`sessions.currentTotalWorkSeconds()`, consulta suspendida) justo antes de reservar; y
  `reserveNextPrize` corrige un secreto que quedó más adelante que el que se forma (`shown > index`).
  Restaurar ocurre bajo el `mutex` de `LabRepository` y sube `inventoryVersion` al final.
- Problema 2 (carrera `forgetSecret`/`reserveNextPrize`): se quitó el colector de `init`. Todo va
  en el mismo `mapLatest` de `nextPrize` (que cancela y espera al anterior): sin átomo →
  `forgetSecret()`; átomo sin fuente NEXT → `reserveNextPrize(showSecret = false)`, que ahora borra
  secreto y celebración bajo el mutex. `atom()` solo pasa `reveal` con fuente NEXT.
- Problema 4: `nextPrize` usa `WhileSubscribed(5_000)` (solo con la pantalla a la vista se marca un
  secreto).
- Problema 5: `atom()` usa la revelación como respaldo y `atomMode` sigue activo si hay revelación.
- Problema 6: `settings` es `dataStore.data.map { ... }` (no emite valores por defecto antes de leer).
- Problema 7: `MatterClockDial` guarda el número atómico revelado con `rememberSaveable`.
- Problema 3 (SharedPreferences en hilo principal): se acepta; `PrizeStore` ya se usaba así desde
  la 1.12 (archivo pequeño).
- Pruebas instrumentadas nuevas: `dejar_de_ver_el_secreto_olvida_la_celebracion_pendiente`,
  `un_secreto_mas_adelante_que_el_que_se_forma_se_corrige`.

## Qué buscar
1. Si cada problema 1–7 del informe anterior quedó resuelto (tabla).
2. Solo errores nuevos reales introducidos por estos cambios (con escenario concreto).

## Qué NO reportar
- Estilo, nombres, comentarios en español, ajustes estéticos, rendimiento menor.
- Que la ventana flotante, el widget, el reloj de pulsera y el modo ambiente no muestren el átomo.
