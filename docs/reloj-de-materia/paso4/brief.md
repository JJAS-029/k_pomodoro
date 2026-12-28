# Lab Pomodoro 1.13 · Paso 4 del "reloj de materia": textos, accesibilidad, guía y Pro

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).

App Android (Kotlin, Compose). El "reloj de materia" (pasos 1–3 ya revisados) cambia el matraz del
temporizador por un átomo animado; se compra en Laboratorio › Cristalería (Bohr con repetidos, nube
cuántica con Pro). Por defecto muestra en secreto ("?", "Átomo sorpresa") el próximo elemento a
ganar y lo revela al ganarlo.

Cambios de este paso (`codigo/cambios.diff`):
- TalkBack del reloj: "Reloj de materia. Átomo sorpresa, formado al 18 %." y, al revelar, una frase
  propia ("Reloj de materia: ¡ganaste hierro!", nombre en minúscula como en "¡Descubriste hierro!").
  El chiste del cesio queda solo en pantalla.
- Cristalería, fuente fija: "Siempre hierro." (minúscula a media frase).
- Pantalla Pro: nuevo beneficio "Nube cuántica en el reloj de materia" con un ícono de átomo nuevo
  (`ic_atom.xml`, vector con trazos).
- Guía, página de elementos: una línea sobre el reloj de materia.
- Inglés y español (`values/`, `values-es/`).
Probado en emulador: rendimiento igual al matraz (unos 40 cuadros/s en el emulador, 0 % lentos,
también con la nube); ícono, guía y Pro se ven bien.

## Qué buscar
1. Errores en los textos (EN/ES): gramática, formato (`%1$s`, `%%`, apóstrofos escapados), que
   digan lo que la app hace, consistencia de nombres (Laboratorio › Cristalería / Lab › Glassware).
2. Errores de accesibilidad o de código en los cambios (p. ej. `lowercase` con el locale, nombres
   que no deberían ir en minúscula en algún idioma, el vector del ícono).

## Qué NO reportar
- Estilo, nombres de variables, comentarios en español.
- Que la ventana flotante, el widget, el reloj de pulsera y el modo ambiente no muestren el átomo.
