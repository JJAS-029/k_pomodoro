# Lab Pomodoro 1.13 · Paso 4 del "reloj de materia": verificación

Documento del "elefante" para un revisor "goldfish" sin contexto previo.

Contexto igual que en `informe_anterior.md`. Cambios tras ese informe (`codigo/cambios.diff` es el
diff completo del paso):
- 1: `lowercase(Locale.ROOT)` en lugar del locale del sistema, también en los 9 usos anteriores de
  la app (ficha del elemento, sintetizador, medallas, ajustes, mosaico del elemento).
- 2: no se corrige (la app solo tiene inglés y español; se anotará para futuras traducciones).
- 3: no se corrige: la región en vivo solo durante la revelación ya se verificó en el paso 3
  (marcarla siempre haría que TalkBack leyera cada cambio del porcentaje).
- 4 y 9: núcleo con dos semiarcos; sin el grupo con rotación 0 (el tamaño se deja: se vio bien).
- 5: guía: "desbloquea (con repetidos o Pro)" y "próximo elemento básico".
- 6: con la nube, "¿Lo adivinas por la forma de su nube?" (`atom_source_next_desc_cloud`);
  `state.atomStyle` es el modelo efectivo.
- 7, 8: punto y coma; "Cesium" como en la tabla.
- 10: `percent` simplificado.
- 11: "Reloj de materia. Plata, al 18 %." y en pantalla "¡Ganaste plata!" (sin género).

## Qué buscar
1. Si cada hallazgo quedó resuelto (tabla).
2. Solo errores nuevos reales introducidos por estos cambios.

## Qué NO reportar
- Estilo, nombres, comentarios en español.
- Que la ventana flotante, el widget, el reloj de pulsera y el modo ambiente no muestren el átomo.
