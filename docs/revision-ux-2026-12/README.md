# Revisión de UI, UX, usabilidad y accesibilidad (diciembre 2026, versión 1.6)

Hecha con el [Elephant–Goldfish Model](https://github.com/google/elephant-goldfish-model): un "elefante" con
todo el contexto escribe `brief.md`; tres "peces dorados" (Gemini, cada uno en una sesión nueva, solo
lectura y sin historial) revisan la app solo con el brief, 26 capturas y una copia del código de `ui/` y los
textos; un cuarto pez dorado junta los informes.

| Archivo | Qué es |
|---|---|
| `brief.md` | Lo que leyeron los revisores |
| `prompts/` | Rol y reglas de cada revisor (`_comun.md` + uno por rol) |
| `informe_ui.md` | UI visual |
| `informe_ux.md` | UX y usabilidad (incluye la prueba de comprensión) |
| `informe_a11y.md` | Accesibilidad (WCAG 2.2 AA y Android) |
| `informe_sintesis.md` | Hallazgos unidos, contradicciones resueltas y plan priorizado |

Las capturas y la copia del código no se guardan aquí; las rutas `screens/` y `code/` de los informes se
refieren a ellas (`code/ui/...` = `android/app/src/main/java/com/jjas/labpomodoro/ui/...`).

Para repetirla: `agy -p "Lee indice.md, prompts/_comun.md y prompts/<rol>.md ..." --model gemini-4-neon-high --mode plan --sandbox`
desde una carpeta con `brief.md`, `screens/`, `code/` e `indice.md`.
