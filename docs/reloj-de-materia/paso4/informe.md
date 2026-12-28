## Hallazgos

### 1. `lowercase(locale)` con `LocalConfiguration.current.locales[0]` corrompe nombres con `I` en dispositivos en turco/azerí y puede lanzar `NullPointerException`
- **Severidad**: 🔴 Error
- **Dónde**: `codigo/MatterClockDial.kt` › `MatterClockDial` (líneas 94–96) y `codigo/MatterClockShop.kt` › `MatterClockSettings` (líneas 126 y 132)
- **Problema**: `LocalConfiguration.current.locales[0]` devuelve el primer locale del sistema, no el idioma de los recursos cargados. En un dispositivo con locale principal turco (`tr`) o azerí (`az`), la app usa inglés por defecto (`values/`) —o español si está como segundo idioma—, pero `lowercase(locale)` aplica la regla turca y convierte la `I` ASCII en `ı` sin punto (`U+0131`): `"Iron"` → `"ıron"`, `"Iodine"` → `"ıodine"`, `"Indium"` → `"ındium"`, `"Iridium"` → `"ıridium"` (y en español `"Indio"` → `"ındio"`, `"Iridio"` → `"ıridio"`, `"Iterbio"` → `"ıterbio"`, `"Itrio"` → `"ıtrio"`). En Cristalería aparece `"Always ıron."` / `"Siempre ıridio."` y TalkBack recibe `"Matter clock: you earned ıron!"`. Además, `LocaleList.get(0)` es `@Nullable` (si `locales` viene vacío en tests o configuraciones sintéticas, `lowercase(locale)` lanza `NullPointerException`) y `Configuration.locales` exige API 24+ (`minSdk` sin verificar).
- **Recomendación**: Reemplazar `LocalConfiguration.current.locales[0]` por `java.util.Locale.ROOT` en ambos archivos (y eliminar el import de `LocalConfiguration`):
  ```kotlin
  // MatterClockDial.kt
  stringResource(R.string.atom_clock_revealed_description, name.lowercase(Locale.ROOT))

  // MatterClockShop.kt
  AtomSource.FIXED -> fixed?.let {
      stringResource(R.string.atom_source_fixed_desc, PeriodicTable[it].localizedName().lowercase(Locale.ROOT))
  } ?: stringResource(R.string.atom_source_fixed_none)
  ```
  `Locale.ROOT` convierte correctamente `I → i` y las letras acentuadas del español (`Á → á`, `Ñ → ñ`) sin producir `ı` y sin depender de `locales[0]`.

### 2. Pasar el nombre a minúsculas de forma incondicional en código rompe idiomas donde los elementos llevan mayúscula
- **Severidad**: 🟡 Riesgo
- **Dónde**: `codigo/MatterClockDial.kt` › `MatterClockDial` (línea 96) y `codigo/MatterClockShop.kt` › `MatterClockSettings` (línea 132)
- **Problema**: Aplicar `.lowercase(...)` en Kotlin asume que todos los idiomas escriben los nombres de elementos en minúscula a media frase. En idiomas como el alemán (`de`), los nombres de elementos son sustantivos y siempre llevan mayúscula inicial (*"Immer Eisen."*, *"Du hast Eisen gewonnen!"*); forzar minúsculas en código produciría texto incorrecto (*"Immer eisen."*).
- **Recomendación**: Si se prevé traducir a otros idiomas, controlar el paso a minúsculas con un recurso booleano por idioma (p. ej. `<bool name="lowercase_element_in_sentence">true</bool>` en `values/` y `values-es/`, `false` en `values-de/`) y aplicar `.lowercase(Locale.ROOT)` solo cuando ese recurso sea `true`.

### 3. `liveRegion` se añade en el mismo frame en que cambia `contentDescription`
- **Severidad**: 🟡 Riesgo
- **Dónde**: `codigo/MatterClockDial.kt` › `MatterClockDial` (líneas 104–108)
- **Problema**: `if (reveal != null) liveRegion = LiveRegionMode.Polite` activa la región en vivo en el mismo nodo y en el mismo frame en que `contentDescription` cambia a `atom_clock_revealed_description`. En Android/TalkBack, activar dinámicamente `liveRegion` justo al modificar el texto puede hacer que ciertas versiones de TalkBack omitan el anuncio (la recomendación de accesibilidad es usar una región en vivo ya montada de forma estable). Además, al girar la pantalla durante los 5,6 s de revelación, el nodo entra en composición con `reveal != null` y `liveRegion = Polite`, lo que vuelve a anunciar el premio.
- **Recomendación**: Quitar `liveRegion` del `Column` principal y añadir dentro un nodo auxiliar estable dedicado al anuncio, p. ej.:
  ```kotlin
  Box(
      Modifier.semantics {
          liveRegion = LiveRegionMode.Polite
          contentDescription = if (reveal != null) revealedDescription else ""
      }
  )
  ```
  (y en el `Column` mantener `clearAndSetSemantics` solo con `contentDescription = description`, o mover el nodo auxiliar como hermano fuera del `clearAndSetSemantics`).

### 4. `ic_atom.xml` dibuja el núcleo con un arco casi cerrado de 359,97° (`0.001`)
- **Severidad**: 🟡 Riesgo
- **Dónde**: `codigo/ic_atom.xml` (línea 10)
- **Problema**: `M12,10a2,2 0,1 0,0.001 0z` usa un único arco con delta `0.001` para cerrar un círculo. Eso desplaza el centro real a `(12.0005, 12)` y es propenso a imprecisiones numéricas o artefactos en distintos parsers/versiones de `VectorDrawable` (las tres órbitas del mismo archivo ya usan dos semiarcos para evitarlo).
- **Recomendación**: Reemplazar el `pathData` del núcleo por dos semicírculos exactos centrados en `(12, 12)`:
  ```xml
  android:pathData="M12,10a2,2 0,1 0,0 4a2,2 0,1 0,0 -4z"
  ```

### 5. `prog_guide_matter_clock` (EN/ES) omite que hay que desbloquear el reloj y discrepa de `atom_source_next_desc` sobre "elemento básico"
- **Severidad**: 🟡 Riesgo
- **Dónde**: `codigo/cambios.diff` › `values-es/strings_progress.xml` (línea 194) y `values/strings_progress.xml` (línea 187)
- **Problema**:
  1. El texto dice *"en Laboratorio › Cristalería cambia el matraz por un átomo..."* / *"in Lab › Glassware, swap the flask for an atom..."*, pero en `MatterClockShop.kt` (línea 79) el selector Matraz/Átomo (`MatterClockSettings`) ni siquiera se muestra hasta comprar Bohr con repetidos o tener Pro. A diferencia de la línea siguiente (`prog_guide_sound`, que aclara `(Pro)`), un usuario nuevo puede entrar a Cristalería y no encontrar dónde cambiar el matraz.
  2. Justo después de que `prog_guide_elements_body1` distinga entre elementos **básicos** (25 min) y **raros** (60 min), `prog_guide_matter_clock` dice *"tu próximo elemento"* / *"your next element"*, mientras `atom_source_next_desc` dice *"tu próximo elemento básico"* / *"your next basic element"* (qué elemento elige realmente el ViewModel queda sin verificar).
- **Recomendación**: Indicar que se desbloquea en Cristalería y alinear "próximo elemento (básico)" con el comportamiento real:
  - ES: `Reloj de materia: en Laboratorio › Cristalería desbloquea un átomo (con repetidos o Pro) para cambiar el matraz mientras te concentras. Por defecto muestra en secreto tu próximo elemento básico hasta que lo ganas.`
  - EN: `Matter clock: in Lab › Glassware, unlock an atom (with duplicates or Pro) to swap the flask while you focus. By default it shows your next basic element, kept secret until you earn it.`

### 6. `atom_source_next_desc` (EN/ES) invita a "contar electrones" incluso con la nube cuántica (Pro)
- **Severidad**: 🟡 Riesgo
- **Dónde**: `codigo/strings_es_atomo.txt` (línea 244), `codigo/strings_en_atomo.txt` (línea 237) y `codigo/MatterClockShop.kt` › `MatterClockSettings` (línea 130)
- **Problema**: `atom_source_next_desc` dice *"¿Lo adivinas contando electrones?"* / *"Can you guess it by counting electrons?"*. Si el usuario tiene Pro sin haber comprado Bohr (`!state.bohrOwned && state.isPro`) o seleccionó `AtomStyle.CLOUD`, el reloj muestra una nube de probabilidad del orbital de valencia (`shop_atom_cloud_desc`) donde no hay electrones individuales para contar.
- **Recomendación**: Mostrar la frase de contar electrones solo cuando el modelo efectivo sea Bohr (o usar una cadena alternativa sin esa pregunta cuando el modelo sea `AtomStyle.CLOUD` o `!state.bohrOwned`).

### 7. *Comma splice* en inglés en `el_atom_bohr_hint`
- **Severidad**: 🟢 Menor
- **Dónde**: `codigo/strings_en_atomo.txt` (línea 213)
- **Problema**: `"Electrons orbit in shells, the innermost fill first."` une dos oraciones independientes con una coma (tanto la versión en español como `shop_atom_bohr_desc` en inglés usan punto y coma).
- **Recomendación**: Cambiar a `"Electrons orbit in shells; the innermost fill first."`.

### 8. Posible inconsistencia de ortografía `Caesium` frente al inglés estadounidense del resto de la app
- **Severidad**: 🟢 Menor
- **Dónde**: `codigo/strings_en_atomo.txt` (línea 220) y `codigo/cambios.diff` › `values/strings_elements.xml` (línea 219)
- **Problema**: `atom_cesium` usa la grafía británica/IUPAC `"Caesium: just like a real atomic clock"`, mientras el resto de los textos en inglés usan inglés estadounidense (`colors` en `values/strings_settings.xml`, `Synthesizer` en `values/strings_progress.xml`; el nombre del elemento 55 en `values/strings_elements.xml` queda sin verificar). Si el elemento 55 figura como `"Cesium"`, el pie de pantalla del reloj contradice el nombre usado en la tabla y en TalkBack.
- **Recomendación**: Comprobar la grafía del elemento 55 en `values/strings_elements.xml` y alinear `atom_cesium` con esa misma forma (`Cesium` si la app usa EN-US).

### 9. `<group rotation="0">` redundante y margen reducido (`1,2 dp`) en `ic_atom.xml`
- **Severidad**: 🟢 Menor
- **Dónde**: `codigo/ic_atom.xml` (líneas 11–28)
- **Problema**: El primer `<group android:pivotX="12" android:pivotY="12" android:rotation="0">` no aplica ninguna rotación. Además, las órbitas llegan de `x=2` a `x=22` con `strokeWidth="1.6"`, por lo que el trazo ocupa `21,6` de los `24` de `viewport` (`1,2 dp` de margen frente a los `2 dp` habituales en íconos Material de `24 dp`; el tamaño visual de los íconos vecinos como `ic_headphones` e `ic_search` queda sin verificar).
- **Recomendación**: Eliminar el `<group>` con `rotation="0"` dejando su `<path>` directamente bajo `<vector>`. Si visualmente sobresale junto a los demás íconos, reducir `rx` a `9.2` (`M2.8,12a9.2,3.7 0,1 0,18.4 0a9.2,3.7 0,1 0,-18.4 0z`) para mantener un margen de `2 dp`.

### 10. Rama muerta en el cálculo de `percent` en `MatterClockDial`
- **Severidad**: 🟢 Menor
- **Dónde**: `codigo/MatterClockDial.kt` › `MatterClockDial` (línea 85)
- **Problema**: `val percent = ((if (reveal != null) 1f else atom.formed) * 100).roundToInt()` conserva la condición `if (reveal != null) 1f`, pero tras el cambio de las líneas 95–99 `percent` solo se lee en la rama `else` (cuando `reveal == null`).
- **Recomendación**: Calcular `percent` únicamente dentro del `else`, o simplificar la línea 85 a `val percent = (atom.formed * 100).roundToInt()`.

### 11. Concordancia de género en español con "Plata" (`formado` / `ganado`)
- **Severidad**: 🟢 Menor
- **Dónde**: `codigo/cambios.diff` › `values-es/strings_elements.xml` (línea 224) y `codigo/strings_es_atomo.txt` (líneas 224 y 226)
- **Problema**: En español, *plata* (Ag) es femenino. Con plata como átomo visible, TalkBack lee `"Reloj de materia. Plata, formado al 18 %."` y en la revelación en pantalla aparece `"Plata · ¡ganado!"`.
- **Recomendación**: Si se desea evitar la discordancia en ese elemento sin lógica de género, usar una redacción neutra en `atom_clock_description` (p. ej. `"Reloj de materia. %1$s, al %2$d %%."`) o mantenerlo asumiendo concordancia implícita con "el átomo".

## Pruebas que faltan
1. **Formateo de nombres con `I` bajo locale turco (`tr_TR`)**: prueba en `MatterClockDial` y `MatterClockSettings` con locale del dispositivo `tr_TR` y recursos en inglés/español para elementos que empiezan por `I` (`Iron`, `Iodine`, `Iridio`), comprobando que se obtiene `"iron"`/`"iridio"` y no `"ıron"`/`"ıridio"`.
2. **Semántica y anuncio de TalkBack en `MatterClockDial`**: prueba de Compose UI (y verificación con TalkBack activado) que compruebe que: (a) al cambiar `reveal` de `null` a un elemento se emite el anuncio de `atom_clock_revealed_description`, (b) al variar `formed` con `reveal == null` no hay `liveRegion`, y (c) con cesio visible (`atomicNumber == 55`) `contentDescription` usa el nombre del elemento sin el chiste.
3. **Validación de formato en recursos XML (EN/ES)**: prueba instrumentada o Robolectric que cargue y formatee `atom_clock_description`, `atom_clock_revealed_description`, `atom_source_fixed_desc` y `atom_revealed` en `values` y `values-es` para garantizar ausencia de `IllegalFormatException` o `%` sin escapar.
4. **Estados de `MatterClockShop` (`FIXED` y visibilidad de ajustes)**: prueba de UI verificando que `MatterClockSettings` no se renderiza cuando `!bohrOwned && !isPro`, y que en `AtomSource.FIXED` muestra `atom_source_fixed_desc` en minúscula cuando `atomElement` está descubierto y `atom_source_fixed_none` cuando no lo está o es `0`.
5. **Inflado y renderizado de `ic_atom.xml` en `GuideScreen` y `ProScreen`**: prueba de UI/captura en tema claro y oscuro verificando que el vector se infla sin errores, aplica correctamente el tinte en ambas pantallas y no sufre recortes en el núcleo ni en las órbitas.

## Lo que está bien
- Todos los marcadores de formato (`%1$s`, `%2$d`, `%%`) y apóstrofos escapados (`\'`) en los archivos XML modificados y añadidos (`values/` y `values-es/`) son válidos y coinciden en tipo y orden con los argumentos en Kotlin.
- La terminología de navegación (`Laboratorio › Cristalería` / `Lab › Glassware`) y de funciones (`Reloj de materia` / `Matter clock`, `Nube cuántica` / `Quantum cloud`) es consistente entre guía, ajustes Pro y Cristalería.
- `MatterClockDial` agrupa la descripción del reloj en una sola frase mediante `clearAndSetSemantics` dejando el chiste del cesio solo en pantalla, y `MatterClockShop` oculta `AtomPreview` de TalkBack con `clearAndSetSemantics { }`.
