# Lab Pomodoro 1.13 · Paso 1 del "reloj de materia": verificación de correcciones

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).

Una revisión anterior (`informe_anterior.md`) encontró 11 problemas en el código del paso 1 (lógica
para dibujar átomos: estructura electrónica, muestreo de orbitales y reserva del siguiente premio).
Se corrigieron así:
- #1, #5, #6: `OrbitalSampler.sample` ahora muestrea la distancia con la inversa de la acumulada de
  r²R² en una malla de 4000 pasos hasta 3n² + 12, y la dirección por rechazo sobre la esfera con el
  máximo de Y² en una malla.
- #2: `PrizeBook.take` ya no borra la reserva; `LabRepository.syncRewards` junta lo entregado y
  llama a `PrizeBook.release` después de que la transacción termina bien.
- #3: `reserveNextPrize(totalWorkSeconds)` cuenta los premios ganados aún no entregados.
- #4: `PrizeStore.clear()`; `BackupRepository.apply` lo llama al restaurar.
- #7: `ElectronStructure` arma los 118 en un `lazy`.
- #9: orientación fija por orbital (`depthAxis`) con permutaciones cíclicas.
- #10, #11: pruebas nuevas, `require(pointsPerOrbital > 0)`, `radius95` con FloatArray.
- #8 (carrera en `TimerViewModel`, código previo) queda para el paso 3, no se revisa ahora.
Todas las pruebas pasan (147) y la app compila.

## Qué buscar
1. Si cada corrección resuelve de verdad el problema, sin crear otro (por ejemplo: entregas
   duplicadas, reservas que nunca se borran, `release` que borra una reserva que no se entregó,
   la tabla de `depthAxis` mal alineada con los armónicos, la permutación cíclica mal escrita,
   bucles infinitos en el rechazo angular, sesgos en la inversa de la acumulada).
2. Errores nuevos en el código cambiado.

## Qué NO reportar
- Estilo, nombres, comentarios en español. Pantallas (aún no existen). El hallazgo #8.
