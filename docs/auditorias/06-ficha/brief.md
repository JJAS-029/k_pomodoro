# Lab Pomodoro 1.12 — brief para la auditoría de la ficha de Google Play

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).
Todo lo que necesitas está aquí, en `ficha/`, `capturas/` y `textos-app/`.

## 1. La app
Temporizador Pomodoro para Android y Wear OS con tema de química. Aún no está publicada: la ficha se
va a subir con la versión 1.12, en **Español (Latinoamérica, es-419)** como idioma principal e
**Inglés (EE. UU., en-US)** como traducción. Categoría: Productividad. Gratis con anuncios; Pro por
suscripción mensual o anual o pago único. Desarrollador individual de México.

Qué hace hoy (la lista completa de textos de la app está en `textos-app/`, inglés y español):
- Plan de varias horas con pomodoros y descansos; plantillas; etiquetas ("¿En qué vas a trabajar?");
  metas diarias y semanales; cuenta regresiva a una fecha (examen).
- Cada 25 min de enfoque da un elemento básico y cada 60 min uno raro; tabla periódica con
  maestría (bronce, plata, oro); ficha de cada elemento con datos reales (PubChem); sintetizador
  que suma números atómicos para crear los sintéticos.
- Cristalería: recipientes y mecheros que se desbloquean con los elementos.
- Medallas (17), retos semanales con premio, racha, ligas semanales (hasta 30 personas, de Hidrógeno
  a Platino), **salas para estudiar con amigos** (el mismo plan al mismo tiempo; crear sala es Pro,
  unirse es gratis).
- Estadísticas por día, mes, hora y etiqueta; "tu año" (mapa de calor); diario de una línea por
  pomodoro (Pro).
- Notificación con controles, ventana flotante (PiP), widget, mosaico de ajustes rápidos, accesos
  directos; **app de Wear OS** (con Pro el plan corre en el reloj sin el teléfono; mosaico y
  complicación).
- Pro: sin anuncios, modo ambiente, sonidos de enfoque, No molestar durante el enfoque, sonidos de
  laboratorio, Material You, vidrio realista, paletas, lugares (ubicación aproximada, solo en el
  teléfono), exportar CSV, crear salas, plan en el reloj.
- Respaldo en la nube con Google (opcional), respaldo a archivo, funciona sin internet y sin cuenta.

## 2. Material
- `ficha/<idioma>/title.txt`, `short_description.txt`, `full_description.txt`: textos actuales de la
  ficha, escritos para la versión 1.9 (antes de salas, reloj, cristalería, diario y retos).
- `ficha/<idioma>/feature-graphic.png`: imagen destacada actual (1024 × 500), de una versión vieja.
- `ficha/<idioma>/wear-screenshots/`: capturas del reloj.
- `capturas/<idioma>/`: las 8 capturas de teléfono **nuevas** de la 1.12, ya compuestas con título y
  subtítulo (`play/componer_capturas.py`), en el orden en que irían en la ficha.
  `capturas/<idioma>/feature-graphic-nueva.png` es una propuesta de imagen destacada nueva con el
  mismo estilo (`play/componer_destacada.py`); compárala con la actual.
- `ficha/README-play.md`: guía de publicación (clasificación de contenido, permisos, etc.).
- `ficha/seguridad-de-los-datos.md`: declaración de seguridad de los datos.

## 3. Qué se audita
1. **Exactitud**: todo lo que promete la ficha existe en la app 1.12 (según `textos-app/`), y lo
   importante de la 1.12 está en la ficha. Pro y gratis bien separados.
2. **Políticas de metadatos de Google Play**: límites (título 30, descripción corta 80, completa
   4000 caracteres), sin emojis ni mayúsculas de adorno en el título, sin palabras como "mejor" o
   "gratis" sin respaldo, sin repetir palabras clave, sin testimonios, coherente con la declaración
   de datos y la clasificación.
3. **ASO**: palabras que la gente busca (pomodoro, temporizador/timer, enfoque, estudiar,
   concentración, tabla periódica, study timer, focus timer…) en título, descripción corta y primeras
   líneas, sin forzarlas. Qué conviene en el título de cada idioma.
4. **Capturas**: que en las primeras 2–3 se entienda la app; títulos claros y cortos; que cada una
   muestre algo distinto; que el texto de la captura coincida con la pantalla; que no haya datos
   personales ni barra de estado sucia. Si faltara una pantalla clave (salas, reloj, cristalería),
   dilo y cuál quitarías.
5. **Imagen destacada**: si conviene rehacerla y qué debería decir (Play recomienda poco texto y nada
   importante en los bordes).
6. **Idioma**: español neutro de Latinoamérica y inglés natural de EE. UU., coherentes con la app
   (en la app la sesión es "enfoque"/"focus"; "timer" en español solo si ayuda a búsquedas).
7. **Notas de la versión** ("Novedades") para la 1.12, en los dos idiomas (máx. 500 caracteres).

## 4. Qué NO reportar
- Diseño de la app en sí, rendimiento, privacidad del código (ya se auditaron).
- La guía de firma, Firebase o el formulario de seguridad de los datos, salvo que contradigan la ficha.
