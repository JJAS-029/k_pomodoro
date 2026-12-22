# Auditoría 4: privacidad y seguridad (22 de diciembre de 2026, versión 1.12)

Modelo elefante–pez dorado. Claude juntó el código que toca datos personales: manifiestos, reglas de
Firestore, liga, salas, respaldo, cuenta, anuncios, ubicación y puntos de entrada. Juntó también la
declaración de Play y la política publicada, con los ID reales de AdMob tachados. Luego escribió
[`brief.md`](brief.md). Gemini (`agy`, sesión nueva, solo lectura) revisó como pez dorado con
[`prompts/`](prompts/). Informe: [`informe.md`](informe.md), con 14 hallazgos más los cambios
propuestos a la declaración y la política. Claude verificó cada hallazgo contra el código y contra la
declaración oficial del SDK de AdMob antes de corregirlo.

Antes de la revisión, Claude ya había visto cinco problemas: las reglas de respaldo vacías, `allow
read` (que deja listar), la falta de validación de números en las salas, el nombre y el correo
copiados a `users/{uid}` sin usarse, y que borrar la cuenta no sacaba de la sala. Gemini los
encontró todos y añadió el resto.

## Aplicado

| # | Hallazgo | Qué se hizo |
|---|---|---|
| 1 | El respaldo de Android (Drive y pasar a otro teléfono) se llevaba todo: coordenadas de los lugares, sesión de Firebase, consentimiento de anuncios, claves locales | `allowBackup="false"` en teléfono y reloj. `data_extraction_rules` y `backup_rules` excluyen todo, porque en Android 12+ la transferencia entre teléfonos ignora `allowBackup`. El progreso se pasa con el respaldo propio o el archivo |
| 2 | Las reglas dejaban listar todas las salas y todos los grupos de liga, y ver los integrantes de cualquier grupo | `allow get` (no `list`) en `studyRooms` y `leagueGroups`. Los integrantes de un grupo solo los ve quien está en él. Los de una sala, solo quien tiene el código. El código de sala sale de `SecureRandom` |
| 3 | Borrar la cuenta no sacaba de la sala. Cerrar una sala dejaba las filas de los invitados. Las filas de liga de semanas anteriores se quedaban para siempre | Borrar la cuenta sale de la sala esperando al servidor (y la cierra si es tuya). El anfitrión borra en un lote todas las filas al cerrar, y cada invitado borra la suya al ver la sala cerrada. El perfil de liga guarda el grupo anterior: al cambiar de semana se borra la fila de hace dos semanas, y al salir, la actual y la anterior. Las salas, sus filas y las filas de liga llevan `expiresAt` para la política TTL de Firestore (2 días las salas, 28 días las filas de liga) |
| 4 | Analytics arrancaba sin consentimiento y leía el ID de publicidad (también en Pro) | `google_analytics_adid_collection_enabled=false`. Consent Mode queda denegado por defecto en el manifiesto. `AnalyticsConsent` concede `analytics_storage` si UMP dice que no aplica el RGPD, si se aceptó el propósito 1 del TCF o, sin respuesta de UMP (Pro), si el país (red, SIM o idioma) no está en el EEE, el Reino Unido o Suiza. Las tres señales de anuncios quedan siempre denegadas |
| 5 | Sin validación de tipos: un cliente modificado podía cerrar la app de toda la sala (`getLong` sobre un texto) o llenar grupos de liga | Las reglas validan tipos y rangos del plan, horas y `updatedAt`. En la liga exigen la hora del servidor y que el grupo exista, y validan el formato del id del grupo, `week` y `tier`. La app lee salas e integrantes con `runCatching` (una fila rara se ignora). `claimSeat` se rinde tras 1000 grupos |
| 6 | Retirar el consentimiento no detenía AdMob ni descartaba el anuncio ya cargado | Tras cada respuesta del formulario: sin permiso, `ready = false` y se tira el anuncio. Al cambiar la decisión desde Config, se tira el anuncio cargado con la decisión anterior. También se revisa antes de cargar y al terminar de cargar |
| 7 | El nombre del lugar podía ser la calle. El respaldo automático no se podía apagar. Notas, etiquetas y modelo del teléfono no estaban en la política | Solo colonia o ciudad (`subLocality ?: locality`). Interruptor "Respaldar al terminar cada plan" en Config. La política y la declaración lo detallan |
| 8 | A la declaración de Play le faltaban los registros de fallos y fines de AdMob | Comprobado en la declaración oficial de AdMob: recopila y comparte "para publicidad, estadísticas y prevención de fraudes", y su diagnóstico incluye registros de fallos. Se añadieron Registros de fallos y los tres fines en cada dato de AdMob |
| 9 | `users/{uid}` copiaba nombre, correo y último acceso, que nada leía | Ya no se escriben. `forgetLegacyProfile()` borra los que había, una vez por cuenta, al iniciar sesión o al abrir la app |
| 10 | Borrar la cuenta borraba los datos antes de pedir la reautenticación: si se cancelaba, quedaba la cuenta sin datos | Primero se elige otra vez la cuenta de Google. Si se cancela, no se borra nada y no sale mensaje de error |
| 11 | Iniciar desde el widget, el mosaico o el reloj podía pedir ubicación con la app cerrada | Solo se ubica si el proceso está en primer plano (`IMPORTANCE_FOREGROUND`; con solo el servicio del temporizador es 125 y no cuenta) |
| 12 | En una instalación nueva, alguien con Pro podía ver el formulario UMP o cargar AdMob | `BillingRepository.purchasesChecked`: la app espera la primera respuesta de Play (hasta 4 s) antes de pedir el consentimiento. Las compras se revisan antes que las ofertas |
| 14 | Faltaban en la política la edad del EEE, los derechos y el responsable, los estados de sala, el apodo por defecto y la conservación | Política (ES/EN) y página de borrado actualizadas |

## No aplicado

- **13**: otra app puede lanzar el acceso directo "empezar plantilla" de `MainActivity`. Un secreto
  por instalación rompería los accesos fijados en versiones anteriores. Lo peor que puede hacer es
  empezar un plan, lo mismo que tocar el acceso directo. Se acepta.
- **5 (resto)**: el contador de un grupo de liga aún puede subir sin que se agregue la fila. Ligarlos
  en la regla obliga a cambiar la transacción, y las versiones instaladas dejarían de entrar a las
  ligas. El daño posible es solo un grupo lleno de huecos; `claimSeat` pasa al siguiente.
- **8 (Historial de compras)**: queda pendiente revisar en Firebase Console si Play está vinculado a
  Analytics (anotado en la declaración).

## Pruebas

- Reglas: [`prueba-reglas/`](prueba-reglas/) tiene 42 casos en el emulador de Firestore (`npm i` y
  `npm test`). Cubren lo que escriben las versiones instaladas (sin `expiresAt`), los listados
  prohibidos, los tipos raros, el lote del anfitrión al cerrar, la sala ya borrada y la lectura de
  grupos ajenos. Todos pasan.
- App: pruebas unitarias, lint y `bundleRelease` de teléfono y reloj.

## Pasos manuales (fuera del repositorio)

1. **Publicar las reglas**: copiar `android/firebase/firestore.rules` en Firebase Console ›
   Firestore › Reglas. Las versiones anteriores de la app siguen funcionando con ellas.
2. **Activar TTL**: Firebase Console › Firestore › TTL. Crear una política con el campo
   `expiresAt` para los grupos de colección `studyRooms`, `members` (cubre las filas de salas y de
   liga). La política ya promete que se borran solas.
3. **Declaración de Play**: actualizar el formulario según `play/seguridad-de-los-datos.md`.
4. **Política**: publicar `privacy/` (fecha nueva: 22 de diciembre de 2026).
