## Estado de cada hallazgo anterior

| # | ¿Resuelto? | Evidencia |
|---|---|---|
| 1 | Sí | `codigo/MatterClockDial.kt` › `MatterClockDial` (líneas 88 y 95) y `codigo/MatterClockShop.kt` › `MatterClockSettings` (línea 132) usan `Locale.ROOT` y eliminan `LocalConfiguration.current.locales[0]`. Los 9 usos previos de `codigo/cambios.diff` (`ElementTile.kt` › `ElementTile`, `LabScreen.kt` › `ElementDetail`/`DiscoveryCard`/`RecipesSheetContent`/`FusionFlash`, `MedalViews.kt` › `MedalDialog`, `SettingsScreen.kt` › `SettingsContent`) también pasan a `Locale.ROOT` (ver problema nuevo 1 sobre las variables `locale` residuales). |
| 2 | No | No aplicado por decisión de alcance (`brief.md`: la app solo soporta EN/ES). `codigo/MatterClockDial.kt` › `MatterClockDial` (líneas 88 y 95) y `codigo/MatterClockShop.kt` › `MatterClockSettings` (línea 132) siguen aplicando `.lowercase(Locale.ROOT)` incondicionalmente. |
| 3 | No | No aplicado por decisión de alcance (`brief.md`: verificado en el paso 3). `codigo/MatterClockDial.kt` › `MatterClockDial` (líneas 102–106) mantienen `if (reveal != null) liveRegion = LiveRegionMode.Polite` en el `Column`. |
| 4 | Sí | `codigo/ic_atom.xml` (línea 10): el núcleo usa dos semiarcos exactos (`M12,10a2,2 0,1 0,0 4a2,2 0,1 0,0 -4z`). |
| 5 | Sí | `codigo/cambios.diff` › `values-es/strings_progress.xml` (línea 194) y `values/strings_progress.xml` (línea 187): `prog_guide_matter_clock` indica que se desbloquea `(con repetidos o Pro)` / `(with duplicates or Pro)` y se alinea con `próximo elemento básico` / `next basic element`. |
| 6 | Sí | `codigo/MatterClockShop.kt` › `MatterClockSettings` (línea 130), `codigo/strings_es_atomo.txt` (línea 245) y `codigo/strings_en_atomo.txt` (línea 238): con `state.atomStyle == AtomStyle.CLOUD` se muestra `atom_source_next_desc_cloud`. Que el ViewModel asigne `CLOUD` a `state.atomStyle` cuando `!bohrOwned && isPro` queda sin verificar (asumido según `brief.md`). |
| 7 | Sí | `codigo/strings_en_atomo.txt` (línea 213) y `codigo/cambios.diff` › `values/strings_elements.xml` (línea 213): `el_atom_bohr_hint` cambia la coma por punto y coma (`shells; the innermost`). |
| 8 | Sí | `codigo/strings_en_atomo.txt` (línea 220) y `codigo/cambios.diff` › `values/strings_elements.xml` (línea 220): `atom_cesium` usa `Cesium`. |
| 9 | Parcial | `codigo/ic_atom.xml` (líneas 11–14): se eliminó el `<group rotation="0">` redundante; el margen de `1,2 dp` (`rx=10`) se conservó intencionadamente según `brief.md`. |
| 10 | Sí | `codigo/MatterClockDial.kt` › `MatterClockDial` (línea 86): simplificado a `val percent = (atom.formed * 100).roundToInt()`. |
| 11 | Sí | `codigo/MatterClockDial.kt` › `MatterClockDial` (línea 88), `codigo/strings_es_atomo.txt` (líneas 224 y 226) y `codigo/strings_en_atomo.txt` (líneas 217 y 219): `atom_clock_description` pasa a `"Reloj de materia. %1$s, al %2$d %%."` y `atom_revealed` a `"¡Ganaste %1$s!"`, sin discordancia de género con *plata*. |

## Problemas nuevos

### 1. Lecturas muertas de `LocalConfiguration.current.locales[0]` tras migrar a `Locale.ROOT`
- **Severidad**: 🟢 Menor
- **Dónde**: `codigo/cambios.diff` › `LabScreen.kt` › `FusionFlash` (línea 1295), `SettingsScreen.kt` › `SettingsContent` (línea 547) y `LabScreen.kt` › `RecipesSheetContent` (línea 1227); resto de puntos modificados (`ElementTile.kt` › `ElementTile`, `LabScreen.kt` › `ElementDetail`/`DiscoveryCard`, `MedalViews.kt` › `MedalDialog`) sin verificar.
- **Problema**: Al sustituir `.lowercase(locale)` por `.lowercase(Locale.ROOT)` en los 9 usos previos de la app, las líneas `val locale = LocalConfiguration.current.locales[0]` no se eliminaron. En `FusionFlash` (línea 1295) y en la rama `else` de `SettingsContent` (línea 547), el bloque cierra inmediatamente en la línea siguiente, por lo que `locale` queda sin uso comprobado: genera advertencias del compilador, mantiene una suscripción innecesaria a `LocalConfiguration.current` en recomposición y conserva llamadas innecesarias a `Configuration.locales` (API 24+, `minSdk` sin verificar). En `RecipesSheetContent` (línea 1227) y en los demás archivos del diff no se elimina ninguna declaración de `locale` ni import de `LocalConfiguration` (si `locale` se sigue usando más abajo en esas funciones queda sin verificar).
- **Recomendación**: Eliminar `val locale = LocalConfiguration.current.locales[0]` en `FusionFlash` y `SettingsContent`, y revisar `RecipesSheetContent`, `ElementDetail`, `DiscoveryCard`, `ElementTile` y `MedalDialog` para retirar cualquier declaración de `locale` e import de `LocalConfiguration` que haya quedado sin uso.
