# Auditorías pendientes (después de la 1.12)

Lista en orden. Se hacen de una en una; al terminar cada una se anota aquí la fecha, la versión y
el enlace a su informe, y se sigue con la siguiente. iOS queda aparte, para después.

Método, igual que en [la revisión de UX](../revision-ux-2026-12/README.md) (modelo elefante–pez
dorado): Claude, con todo el contexto, prepara el material (capturas, mediciones o código) y un
`brief.md`; Gemini revisa como **pez dorado** (`agy`, sesión nueva, solo lectura, sin historial) y
escribe el informe; Claude verifica cada hallazgo, corrige lo que proceda y anota lo aplicado.

| # | Auditoría | Qué cubre | Estado |
|---|---|---|---|
| 1 | Pantallas con letra grande, pantalla chica y tableta | Recorrer cada pantalla con letra al 200 %, un teléfono chico (360 × 640 dp) y una tableta; anotar cortes, textos encimados y huecos | Hecha el 21/12/2026 sobre la 1.12: [01-pantallas/](01-pantallas/) |
| 2 | Rendimiento | Arranque en frío, recomposiciones de la pantalla principal con el temporizador corriendo, batería del servicio en primer plano; Baseline Profile | Hecha el 21/12/2026 sobre la 1.12: [02-rendimiento/](02-rendimiento/) |
| 3 | Confiabilidad del temporizador | Proceso cerrado por Android, Doze, cambio de hora o zona, reinicio a mitad del plan, sincronización con el reloj | Hecha el 22/12/2026 sobre la 1.12: [03-temporizador/](03-temporizador/) |
| 4 | Privacidad y seguridad | Permisos frente a la ficha de seguridad de datos de Play, reglas de Firestore (liga y salas), qué datos salen del teléfono, qué entra en las copias de Android | Hecha el 22/12/2026 sobre la 1.12: [04-privacidad/](04-privacidad/) |
| 5 | Textos y traducción | Inglés frente a español de punta a punta, plurales, textos que no caben | Hecha el 22/12/2026 sobre la 1.12: [05-textos/](05-textos/) |
| 6 | Ficha de Play | Capturas de la 1.12, descripción y palabras clave | Hecha el 22/12/2026 sobre la 1.12: [06-ficha/](06-ficha/) |
