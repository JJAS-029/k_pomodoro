# Auditoría de privacidad y seguridad — Lab Pomodoro 1.12

## Hallazgos

### 1. Android Auto Backup y transferencia entre dispositivos sin reglas respaldan coordenadas, tokens y consentimiento en Google Drive
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/AndroidManifest.xml:23-25`, `code/res/xml/backup_rules.xml:8-13`, `code/res/xml/data_extraction_rules.xml:6-19`, `code/wear-AndroidManifest.xml:15`, `code/data/repository/PlaceRepository.kt:53-54`, `code/data/repository/SettingsRepository.kt:267`, `docs/index.html:41` ("Las coordenadas nunca se suben a nuestros servidores"), `docs/index.html:70` ("Lo que está en tu teléfono se borra al desinstalar la app o al borrar sus datos en los ajustes de Android")
- **Problema**: `android:allowBackup="true"` apunta a `backup_rules.xml` y `data_extraction_rules.xml` que son plantillas vacías (todo comentado). En Android, eso respalda automáticamente **todo** el almacenamiento interno a Google Drive y en transferencias entre dispositivos: (1) la base Room con `PlaceEntity.latitude` y `PlaceEntity.longitude`, subiendo coordenadas exactas/aproximadas a la nube de Google en contra de la política; (2) archivos internos de Firebase Auth, Firebase Installations/Analytics y UMP (`IABTCF_*`), trasladando tokens de sesión, IDs de instalación y cadenas de consentimiento a otro dispositivo; (3) la caché local de Firestore (incluyendo datos en caché de terceros en ligas/salas); y (4) `settings.preferences_pb` con claves marcadas como locales en `SettingsRepository.NOT_BACKED_UP` (`pro_purchased`, `pro_review`, `places_enabled`, `study_room`). El módulo Wear también tiene `allowBackup="true"` sin reglas. Además, al reinstalar, Android restaura los datos supuestamente borrados al desinstalar.
- **Recomendación**: Cambiar a `android:allowBackup="false"` en `code/AndroidManifest.xml:23` y `code/wear-AndroidManifest.xml:15` (la app ya ofrece respaldo propio en la nube y exportación a archivo), o definir reglas explícitas en `<full-backup-content>`, `<cloud-backup>` y `<device-transfer>` que excluyan las bases de datos Room, la caché de Firestore, las preferencias de Firebase/AdMob/UMP, `place_tracker`, `wear_offline` y las claves locales.
- **Esfuerzo estimado**: bajo

### 2. Reglas de Firestore permiten listar todas las salas de estudio y todos los grupos de liga
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/firestore.rules:13`, `code/firestore.rules:24`, `code/firestore.rules:40`, `code/firestore.rules:54`, `docs/index.html:48` ("Las demás personas de tu grupo ven tu apodo, tu avatar y tus minutos"), `docs/index.html:49` ("Las personas de la sala ven tu apodo, tu avatar y tu estado")
- **Problema**: En Firestore, `allow read` equivale a `allow get, list`. Cualquier usuario con sesión iniciada puede listar toda la colección `studyRooms` sin conocer el código de 6 caracteres, leer el `hostName`, plan y horarios de cualquier sala privada, leer `studyRooms/{code}/members` para vigilar en tiempo real el estado (`FOCUS`, `AWAY`, `PAUSED`) y UID de desconocidos, y unirse a sus salas. Igualmente puede listar todos los `leagueGroups` (presentes y pasados) y descargar `members` de toda la base de usuarios, no solo de su grupo de hasta 30 personas.
- **Recomendación**: Sustituir `allow read` por `allow get` en `leagueGroups/{groupId}` y `studyRooms/{code}` (`LeagueRepository.claimSeat` y `StudyRoomRepository.join` solo consultan por ID). En `leagueGroups/{groupId}/members/{uid}`, cambiar `allow read` a `request.auth != null && exists(/databases/$(db)/documents/leagueGroups/$(groupId)/members/$(request.auth.uid))`. En `studyRooms/{code}/members/{uid}`, llevar un campo `memberCount` en `studyRooms/{code}` (validado en reglas `<= 8`) para no necesitar leer `members` antes de entrar y restringir `allow read` de `members` a miembros existentes o al anfitrión. Como refuerzo adicional, usar `java.security.SecureRandom` en `StudyRoomRepository.newCode()` (`code/data/room/StudyRoomRepository.kt:378`).
- **Esfuerzo estimado**: medio

### 3. Borrar la cuenta y cerrar una sala dejan datos personales huérfanos en Firestore
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/data/remote/AccountRepository.kt:26-38`, `code/data/league/LeagueRepository.kt:132-144`, `code/data/league/LeagueRepository.kt:189-193`, `code/data/room/StudyRoomRepository.kt:300-317`, `docs/index.html:49` ("Al salir de la sala se borran tus datos de ella, y al salir quien la creó se borra la sala completa"), `docs/index.html:69` ("Tu cuenta, tu respaldo y tu lugar en las ligas se guardan hasta que borras tu cuenta"), `docs/delete-account.html:43-45` ("Tu apodo, avatar y minutos en las ligas. No guardamos copias después de borrarla")
- **Problema**:
  1. `AccountRepository.deleteAccount()` nunca abandona ni borra la sala de estudio activa (`studyRooms/{code}` y/o `members/{uid}`).
  2. En `StudyRoomRepository.leaveLocked()` (líneas 303-304), borrar el documento padre `studyRooms/{code}` en Firestore **no elimina su subcolección `members`**, y los invitados tampoco borran su propio `memberDoc` en `closedByHost()` (líneas 309-317). Cada sala cerrada deja todos los documentos `members/{guestUid}` huérfanos de forma permanente.
  3. `LeagueRepository.leave()` (línea 191) solo elimina `members/{uid}` del `groupId` de la semana en curso. Todos los documentos `leagueGroups/{semanaAnterior}/members/{uid}` de semanas anteriores (con `uid`, `nickname`, `avatar`, `xp`) permanecen indefinidamente en Firestore. Esto incumple lo prometido en la política, en `delete-account.html` y en la política de borrado de cuentas de Google Play.
- **Recomendación**: (1) Llamar a `studyRooms.leave(stopTimer = false)` (esperando los borrados con `await()`) dentro de `AccountRepository.deleteAccount()`. (2) Al cerrar una sala, que el anfitrión borre en batch todos los documentos de `members` antes de borrar `studyRooms/{code}` (aprovechando `code/firestore.rules:64-65`), y que `closedByHost()` intente borrar `memberDoc(code, uid)` como respaldo. (3) Registrar los `groupId` anteriores en `users/{uid}` (o eliminar `members/{uid}` de la semana anterior al terminar `rollOverIfNeeded`) para borrarlos al eliminar la cuenta, y añadir un campo timestamp `expiresAt` con política TTL de Firestore tanto en `leagueGroups/*/members` como en `studyRooms` y `studyRooms/*/members` para limpiar huérfanos de usuarios que desinstalen sin salir.
- **Esfuerzo estimado**: medio

### 4. Firebase Analytics arranca sin consentimiento UMP y recopila el ID de publicidad incluso en usuarios Pro
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/AndroidManifest.xml:21-35`, `code/app.build.gradle.kts:126`, `code/app.build.gradle.kts:140`, `code/ads/AdsManager.kt:69-85`, `code/data/remote/AnalyticsTracker.kt:10-28`, `docs/index.html:55-59` ("Con Pro no se muestran anuncios ni se carga AdMob")
- **Problema**: `firebase-analytics` se inicializa automáticamente al abrir la app sin `firebase_analytics_collection_enabled=false` ni configuración de Consent Mode (`FirebaseAnalytics.setConsent`). Como `play-services-ads` añade el permiso `com.google.android.gms.permission.AD_ID` al manifiesto fusionado, Analytics recopila por defecto el **ID de publicidad**, ID de instalación, IP y eventos (`first_open`, `session_start`, `session_completed`, `login`) antes de que UMP pida consentimiento en el EEE/Reino Unido (incumpliendo RGPD/ePrivacy y Consent Mode v2 de Google), y sigue accediendo a `AD_ID` también en usuarios Pro.
- **Recomendación**: Añadir en `code/AndroidManifest.xml` `<meta-data android:name="google_analytics_adid_collection_enabled" android:value="false" />` (Analytics no requiere `AD_ID` para sus reportes) y configurar por defecto en `false` las banderas de Consent Mode (`google_analytics_default_allow_analytics_storage`, `ad_storage`, `ad_user_data`, `ad_personalization`), actualizándolas mediante `FirebaseAnalytics.setConsent(...)` según el resultado de UMP; o desactivar la recolección de Analytics en regiones con UMP hasta obtener consentimiento.
- **Esfuerzo estimado**: bajo

### 5. Falta validación de tipos y límites en `firestore.rules`: un cliente modificado puede crashear salas ajenas y bloquear las ligas
- **Severidad**: 🔴 Bloqueador
- **Dónde**: `code/firestore.rules:14-20`, `code/firestore.rules:25-33`, `code/firestore.rules:41-63`, `code/data/room/StudyRoomRepository.kt:247`, `code/data/room/StudyRoomRepository.kt:260`, `code/data/room/StudyRoomRepository.kt:338-358`, `code/data/league/LeagueRepository.kt:147-169`
- **Problema**:
  1. En `studyRooms/{code}` (`create` y `update`) y `studyRooms/{code}/members/{uid}` (`create` y `update`), las reglas no validan los tipos de `totalHours`, `workMinutes`, `shortBreakMinutes`, `longBreakMinutes`, `pomodorosUntilLong`, `createdAt`, `startedAt`, `pausedAt`, `pausedTotal` ni `members.updatedAt`. En `StudyRoomRepository.kt:338-358`, `getLong(...)` lanza `RuntimeException` ante un tipo distinto a número, y los `addSnapshotListener` (líneas 247 y 260) no tienen `runCatching`: cualquier participante puede escribir `updatedAt: "x"` (o el anfitrión `startedAt: "x"`) y **provocar un cierre forzoso inmediato en los dispositivos de toda la sala**. Tampoco se valida en reglas el límite de 8 miembros ni la caducidad de 24 horas.
  2. En `leagueGroups/{groupId}`, cualquier usuario autenticado puede crear grupos con cualquier `groupId` y cualquier tipo/tamaño en `week` y `tier`, y subir `count` hasta 30 sin añadirse a `members`, llenando grupos vacíos para forzar a `claimSeat()` a iterar indefinidamente (denegación de servicio y gasto de lectura/escritura). En `leagueGroups/*/members/{uid}`, no se valida `exists(leagueGroups/$(groupId))` ni que `updatedAt == request.time`, permitiendo inyectar payloads de hasta ~1 MB en `updatedAt` que todos los miembros descargan.
- **Recomendación**: En `code/firestore.rules`: (1) validar `is int` y rangos válidos en todos los campos numéricos de `studyRooms` (`totalHours`, `workMinutes`, `shortBreakMinutes`, `longBreakMinutes`, `pomodorosUntilLong`, `createdAt`, `startedAt`, `pausedAt`, `pausedTotal`) y `updatedAt is int` en `studyRooms/*/members`; (2) exigir `updatedAt == request.time` y `exists(/databases/$(db)/documents/leagueGroups/$(groupId))` en `leagueGroups/*/members`; (3) validar formato de `groupId` con `matches`, `keys().hasAll(['week', 'tier', 'count'])`, `week is string`, `tier is int`, y en `update` de `leagueGroups` comprobar que el usuario esté creando su propia fila (`!exists(.../members/$(request.auth.uid)) && existsAfter(.../members/$(request.auth.uid))`) haciendo la inserción de `members/{uid}` dentro de la transacción de `claimSeat()`; (4) proteger `toRoom()` y `toMember()` con `runCatching` en `StudyRoomRepository.kt`.
- **Esfuerzo estimado**: medio

### 6. Retirar el consentimiento en UMP no detiene AdMob ni descarta el intersticial precargado
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/ads/AdsManager.kt:69-88`, `code/ads/AdsManager.kt:99-147`, `code/ads/AdBanner.kt:58-71`, `docs/index.html:59` ("puedes cambiar tu decisión en Configuración")
- **Problema**: Si un usuario otorgó consentimiento (`initialized == true`, `_ready.value == true`, `interstitial` precargado) y luego cambia su decisión en Configuración mediante `showPrivacyOptions()` (línea 83), el callback solo ejecuta `startIfAllowed()`, que retorna sin hacer nada porque `initialized` ya es `true`. Si `consent.canRequestAds()` pasa a `false`, `_ready` permanece en `true`: `AdBanner` sigue solicitando banners a AdMob y `showInterstitial()` muestra el intersticial precargado antes de la revocación (lo mismo ocurre si la persona cambia de anuncios personalizados a no personalizados: se muestra el intersticial antiguo).
- **Recomendación**: En los callbacks de `loadAndShowConsentFormIfRequired` y `showPrivacyOptions` en `code/ads/AdsManager.kt`, evaluar `consent.canRequestAds()`: si es `false`, establecer `_ready.value = false` y `interstitial = null`; si sigue siendo `true` tras `showPrivacyOptions`, descartar `interstitial = null` y recargarlo para respetar la nueva preferencia. Comprobar también `consent.canRequestAds()` antes de `InterstitialAd.load` y de `adView.loadAd`.
- **Esfuerzo estimado**: bajo

### 7. El respaldo en la nube sube automáticamente nombres de calles/colonias, notas libres, etiquetas y modelo de dispositivo sin informarlo ni ofrecer opción para desactivarlo
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/service/AutoBackup.kt:25-36`, `code/data/backup/BackupCodec.kt:44-72`, `code/data/backup/BackupRepository.kt:101-111`, `code/service/PlaceTracker.kt:151`, `docs/index.html:41`, `docs/index.html:47` ("una copia de tu historial, elementos, ajustes y los nombres de tus lugares (sin coordenadas)"), `docs/seguridad-de-los-datos.md:8` ("el único envío es la consulta del nombre del lugar al servicio de direcciones de Android")
- **Problema**:
  1. `PlaceTracker.suggestName()` (línea 151) toma `subLocality ?: thoroughfare ?: locality`: puede asignar el **nombre de la calle** o **colonia** del usuario como nombre de lugar. `BackupCodec.encode()` (líneas 44 y 55) sube esos nombres junto con las marcas de tiempo exactas de cada sesión a Firestore, generando un historial temporal de ubicación aproximada en la nube que contradice la premisa de `docs/seguridad-de-los-datos.md:8`.
  2. `AutoBackup` sube el respaldo automáticamente al finalizar cada plan en cuanto el usuario tiene sesión iniciada, sin interruptor para desactivarlo —incluso si el usuario solo inició sesión para usar ligas o salas de estudio.
  3. El respaldo también incluye texto libre sensible que no se detalla en la política: notas de sesiones (`SessionEntity.note`), nombres de etiquetas (`TagEntity.name`), nombre/fecha de cuenta regresiva (`countdown_name`/`countdown_day`), `room_nickname` y `device` (`"${Build.MANUFACTURER} ${Build.MODEL}"` en `BackupRepository.kt:109`).
- **Recomendación**: (1) Eliminar `thoroughfare` (calle) de `PlaceTracker.suggestName()` para sugerir solo `subLocality ?: locality` (o un nombre genérico editable) y avisar en la política que el nombre del lugar puede reflejar la colonia/ciudad y sube en el respaldo. (2) Añadir un ajuste opcional para activar/desactivar el respaldo automático (o excluir respaldo al iniciar sesión solo para ligas/salas). (3) Mencionar explícitamente notas, etiquetas, cuentas regresivas, modelo del dispositivo y respaldo automático en `docs/index.html:47` y en `docs/seguridad-de-los-datos.md:8,45,97`.
- **Esfuerzo estimado**: bajo

### 8. Declaración de "Seguridad de los datos" de Google Play incompleta respecto a AdMob y Play Billing
- **Severidad**: 🟡 Mayor
- **Dónde**: `docs/seguridad-de-los-datos.md:27-32`, `docs/seguridad-de-los-datos.md:44-53`, `docs/seguridad-de-los-datos.md:85-95`, `docs/seguridad-de-los-datos.md:106-126`, `code/app.build.gradle.kts:125-126`, `code/app.build.gradle.kts:140`
- **Problema**: En contraste con la declaración oficial del SDK de Google Mobile Ads (`play-services-ads`), `docs/seguridad-de-los-datos.md` omite: (1) el tipo de dato **Registros de fallos** (AdMob recopila y comparte *Crash logs* además de *Diagnóstico*); (2) la finalidad **Seguridad, cumplimiento y prevención de fraudes** en `Ubicación aproximada` e `Interacciones con la app`; y (3) la finalidad **Estadísticas** en *Compartidos* para `Ubicación aproximada`, `Interacciones con la app`, `Diagnóstico`, `Registros de fallos` e `IDs de dispositivo u otros IDs`. Adicionalmente, al combinar `billing-ktx` con `firebase-analytics`, si Google Play está vinculado al proyecto de Firebase (configuración en consola: *sin verificar*; `BillingRepository.kt` tampoco está disponible: *sin verificar*), Analytics registra eventos `in_app_purchase`, lo que exige declarar **Información financiera › Historial de compras**.
- **Recomendación**: Completar el formulario de Play Console y `docs/seguridad-de-los-datos.md` con los campos exactos detallados en la sección "Cambios a la declaración de Play" al final de este informe, y verificar en Firebase Console si existe integración Play–Firebase para declarar *Historial de compras* si está activa.
- **Esfuerzo estimado**: bajo

### 9. Duplicación innecesaria de datos personales (`displayName`, `email`, `lastLoginAt`) en Firestore
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/data/repository/UserProfileRepository.kt:17-27`, `docs/index.html:46` ("Guardamos tu nombre, tu correo y un identificador de usuario")
- **Problema**: `UserProfileRepository.upsertProfile()` escribe `displayName`, `email` y `lastLoginAt` en `users/{uid}` en cada inicio de sesión. Ningún otro archivo en `code/` lee esos campos desde Firestore (`StudyRoomRepository.kt:114` toma `displayName` de `FirebaseAuth.currentUser`, y Firebase Authentication ya almacena nombre, correo y último acceso buscables por email en consola). Duplicar PII en Firestore incumple el principio de minimización (RGPD art. 5.1.c), amplía la superficie de datos a borrar y `lastLoginAt` no aparece declarado en la política.
- **Recomendación**: Dejar de escribir `displayName`, `email` y `lastLoginAt` en `users/{uid}` (usar solo los datos que ya mantiene Firebase Auth). Si se mantienen por alguna necesidad externa no presente en `code/` (*sin verificar*), declarar `lastLoginAt` (fecha del último inicio de sesión) en `docs/index.html:46`.
- **Esfuerzo estimado**: bajo

### 10. Orden de borrado en `AccountRepository.deleteAccount()` puede borrar los datos en la nube sin eliminar la cuenta
- **Severidad**: 🟡 Mayor
- **Dónde**: `code/data/remote/AccountRepository.kt:26-38`, `code/data/remote/AuthRepository.kt:57-66`
- **Problema**: `deleteAccount()` borra primero la liga, el respaldo en Firestore y `users/{uid}`, y solo al final invoca `auth.deleteUser(activityContext)`. Si la sesión no es reciente, Firebase lanza `FirebaseAuthRecentLoginRequiredException` y solicita reautenticación con Google; si el usuario cancela el diálogo o falla la red, pierde todo su respaldo y perfil en Firestore pero su cuenta de Firebase Auth (nombre, correo y UID) sigue existiendo.
- **Recomendación**: Reautenticar al usuario con Google al inicio de `deleteAccount()` (antes de borrar datos en Firestore) y ejecutar los borrados en Firestore y `user.delete()` solo tras confirmar la reautenticación.
- **Esfuerzo estimado**: bajo

### 11. `PlaceTracker` puede consultar la ubicación cuando el plan se inicia desde segundo plano
- **Severidad**: 🟢 Menor
- **Dónde**: `code/service/PlaceTracker.kt:78-94`, `code/service/PlaceTracker.kt:118-130`, `code/AndroidManifest.xml:15` ("solo ubicación aproximada y solo con la app abierta"), `code/widget/TimerWidget.kt:94`, `code/service/TimerTileService.kt:71`, `code/wear/WearCommandService.kt:42`
- **Problema**: Aunque el comentario y el manifiesto indican que la ubicación solo se obtiene con la app abierta, `TimerEvent.PlanStarted` también se dispara al iniciar un plan desde el widget (`WidgetActionReceiver`), el mosaico de ajustes rápidos (`TimerTileService`) o el reloj (`WearCommandService`) con la app cerrada. En ese caso `locate()` intenta `getCurrentLocation` y cae en `lastLocation` fuera de primer plano (con un FGS `specialUse`, no `location`), pudiendo etiquetar sesiones con una ubicación en caché antigua o consultar ubicación sin que el usuario abra la app.
- **Recomendación**: Comprobar que la app esté en primer plano (`ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)`) antes de invocar `locate()` en `PlaceTracker.kt:86`, o documentar que iniciar un plan desde widget/mosaico/reloj puede usar la última ubicación conocida.
- **Esfuerzo estimado**: bajo

### 12. Condición de carrera en el primer arranque puede cargar UMP/AdMob a usuarios Pro
- **Severidad**: 🟢 Menor
- **Dónde**: `code/MainActivity.kt:127-130`, `code/LabPomodoroApp.kt:79-80`, `docs/index.html:59` ("Con Pro no se muestran anuncios ni se carga AdMob")
- **Problema**: En una instalación nueva de un usuario Pro, `MainActivity.onCreate()` lee `settingsRepository.settings.first().isPro` (`false` por defecto) antes de que `billing.get().start()` (diferido con `runWhenIdle`) termine de consultar Google Play Billing (`BillingRepository.kt` no está incluido: *sin verificar* su tiempo de resolución). Como resultado, se llama a `ads.gatherConsent()` y puede mostrarse el diálogo UMP o inicializarse el SDK de AdMob a un usuario Pro.
- **Recomendación**: Esperar a que `BillingRepository` complete su primera verificación de suscripciones/compras (emitiendo un `StateFlow<Boolean>` de "estado Pro verificado") antes de ejecutar `ads.gatherConsent()` en `MainActivity.kt:129`.
- **Esfuerzo estimado**: bajo

### 13. Acción de acceso directo `ACTION_START` en `MainActivity` invocable por cualquier app instalada
- **Severidad**: 🟢 Menor
- **Dónde**: `code/AndroidManifest.xml:38-51`, `code/MainActivity.kt:97-109`, `code/service/ShortcutPublisher.kt:55-65`
- **Problema**: `MainActivity` es `exported="true"` y ejecuta `ShortcutPublisher.ACTION_START` sin validar el emisor. Cualquier app instalada puede enviar un `Intent` explícito con `com.jjas.labpomodoro.action.SHORTCUT_START` y un índice de plantilla para arrancar un plan, sobrescribir `selectedTag`, activar No Molestar (`FocusDnd`) y disparar `PlaceTracker.locate()`.
- **Recomendación**: Generar un secreto aleatorio por instalación guardado en `SharedPreferences` privadas, incluirlo como extra al construir los accesos directos en `ShortcutPublisher.shortcut()` y verificarlo en `MainActivity.handleShortcut()` antes de iniciar el temporizador.
- **Esfuerzo estimado**: bajo

### 14. Omisiones de requisitos legales y precisión en la política de privacidad y página de borrado
- **Severidad**: 🟢 Menor
- **Dónde**: `docs/index.html:49`, `docs/index.html:64-77`, `docs/delete-account.html:39-44`, `code/data/room/StudyRoomRepository.kt:114`
- **Problema**: (1) `docs/index.html:74` solo menciona *"menores de 13 años"*, omitiendo la edad mínima de consentimiento digital del RGPD en el EEE (hasta 16 años según país). (2) La política no menciona los derechos del interesado (acceso, rectificación, supresión, oposición/retirada de consentimiento) ni el responsable del tratamiento más allá de un correo, ni el plazo de retención de salas inactivas o datos de Analytics. (3) `docs/index.html:49` omite los estados de sala `BREAK` (en descanso) y `DONE` (terminado) y no informa que el apodo por defecto en salas toma el primer nombre de Google (`StudyRoomRepository.kt:114`). (4) `docs/delete-account.html:39-44` no incluye las salas de estudio en "Qué se borra".
- **Recomendación**: Aplicar las correcciones textuales propuestas en la lista final de cambios a la política (en español e inglés) y añadir las salas de estudio a la lista "Qué se borra" de `docs/delete-account.html`.
- **Esfuerzo estimado**: bajo

---

## Lo que conviene conservar

1. **Superficie de componentes internos y `PendingIntent` bien acotada**: `TimerService`, `TimerAlarmReceiver`, `TimerActionReceiver`, `WidgetActionReceiver`, `TimerRestoreReceiver`, `StreakReminderReceiver` (`code/AndroidManifest.xml:53-77, 113-126`) y `LocalPlanReceiver` (`code/wear-AndroidManifest.xml:55-63`) están declarados con `android:exported="false"`, y los `PendingIntent` revisados (`code/widget/TimerWidget.kt:302-318`, `code/service/TimerTileService.kt:112`) usan `Intent` explícito y `FLAG_IMMUTABLE`.
2. **Ubicación restringida a aproximada y sin coordenadas en el códec propio**: `code/AndroidManifest.xml:16` y `code/service/PlaceTracker.kt:115, 124` solicitan únicamente `ACCESS_COARSE_LOCATION` (sin `ACCESS_FINE_LOCATION` ni `ACCESS_BACKGROUND_LOCATION`), y `code/data/backup/BackupCodec.kt:55` sustituye latitud y longitud por `JSONObject.NULL` al codificar el respaldo propio.
3. **Exclusión de claves locales en el respaldo propio y limpieza de credenciales**: `code/data/repository/SettingsRepository.kt:267` excluye `pro_unlocked`, `pro_purchased`, `pro_review`, `places_enabled` y `study_room` del respaldo propio, y `code/data/remote/AuthRepository.kt:65, 90` limpia el estado de Credential Manager (`clearCredentialState`) al cerrar sesión y al borrar la cuenta.

---

## Cambios a la declaración de Play (`docs/seguridad-de-los-datos.md` y Play Console)

1. **Información y rendimiento de la app › Registros de fallos** *(añadir)*:
   - ¿Se recopilan, se comparten o ambas?: **✅ Recopilados · ✅ Compartidos** (recopilados por el SDK de AdMob).
   - ¿Efímero?: **No**.
   - ¿Necesario u opcional?: **La recopilación de datos es necesaria**.
   - ¿Por qué se recopilan?: **✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes**.
   - ¿Para qué se usan y comparten?: **✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes**.
2. **Ubicación › Ubicación aproximada** *(modificar)*:
   - ¿Por qué se recopilan?: añadir **✅ Seguridad, cumplimiento y prevención de fraudes** (AdMob).
   - ¿Para qué se usan y comparten?: añadir **✅ Estadísticas** y **✅ Seguridad, cumplimiento y prevención de fraudes** (AdMob).
   - Actualizar la nota descriptiva (`docs/seguridad-de-los-datos.md:8, 45`) para indicar que, si se mantiene el nombre sugerido de `Geocoder`, ese nombre (colonia/calle) también viaja en el respaldo en la nube (y que las coordenadas locales quedan excluidas de Android Auto Backup tras corregir el hallazgo 1).
3. **Actividad en la app › Interacciones con la app** *(modificar)*:
   - ¿Por qué se recopilan?: añadir **✅ Seguridad, cumplimiento y prevención de fraudes** (AdMob).
   - ¿Para qué se usan y comparten?: añadir **✅ Estadísticas** y **✅ Seguridad, cumplimiento y prevención de fraudes** (AdMob).
4. **Información y rendimiento de la app › Diagnóstico** *(modificar)*:
   - ¿Para qué se usan y comparten?: añadir **✅ Estadísticas** (AdMob).
5. **IDs de dispositivo u otros IDs › IDs de dispositivo u otros IDs** *(modificar)*:
   - ¿Para qué se usan y comparten?: añadir **✅ Estadísticas** (AdMob).
6. **Actividad en la app › Otro contenido generado por el usuario** *(actualizar nota en `docs/seguridad-de-los-datos.md:97`)*:
   - Mencionar también las notas de sesiones, etiquetas y cuentas regresivas incluidas en el respaldo en la nube.
7. **Información financiera › Historial de compras** *(condicional — verificar en Firebase Console)*:
   - Si Google Play está vinculado a Firebase Analytics y este registra eventos `in_app_purchase`, añadir **Historial de compras** como **Recopilados** (No compartidos, No efímero, Opcional, Estadísticas / Funciones de la app).

---

## Cambios a la política de privacidad (`docs/index.html`, replicar en `#es` y `#en`)

1. **Línea 41 (`Lo que se queda en tu teléfono` › Lugares)**:
   - *Actual*: `"Las coordenadas nunca se suben a nuestros servidores. Para sugerir un nombre al lugar, Android puede consultar su servicio de direcciones."`
   - *Cambio*: Aclarar si se mantiene `thoroughfare`/`subLocality`: `"Las coordenadas nunca se suben a nuestros servidores (ni a copias de seguridad automáticas de Android). Para sugerir un nombre al lugar (como tu colonia o ciudad), Android puede consultar su servicio de direcciones; ese nombre sí se incluye si usas el respaldo en la nube."`
2. **Línea 46 (`Si inicias sesión con Google` › Cuenta)**:
   - *Actual*: `"Guardamos tu nombre, tu correo y un identificador de usuario."`
   - *Cambio*: Si se conserva `lastLoginAt` en `UserProfileRepository`, añadir `"y la fecha de tu último inicio de sesión"`. Si se elimina `UserProfileRepository`, aclarar `"Firebase Authentication guarda tu nombre, tu correo y un identificador de usuario."`
3. **Línea 47 (`Si inicias sesión con Google` › Respaldo en la nube)**:
   - *Actual*: `"una copia de tu historial, elementos, ajustes y los nombres de tus lugares (sin coordenadas), en Cloud Firestore de Google. Solo tú puedes leerla."`
   - *Cambio*: `"una copia de tu historial (incluidas tus notas de sesión y etiquetas), elementos, ajustes (como cuentas regresivas y plantillas), los nombres de tus lugares (sin coordenadas) y el modelo de tu dispositivo, en Cloud Firestore de Google. Se actualiza automáticamente al terminar un plan mientras tengas sesión iniciada [o según el ajuste de respaldo automático si se agrega]. Solo tú puedes leerla."`
4. **Línea 49 (`Si inicias sesión con Google` › Salas de estudio)**:
   - *Actual*: `"tu apodo, tu avatar y tu estado (esperando, enfocado, en pausa o fuera de la app), y el plan y la hora de inicio de la sala."`
   - *Cambio*: Añadir los estados faltantes y el origen del apodo por defecto: `"tu apodo (por defecto, tu primer nombre de Google o uno genérico, que puedes cambiar), tu avatar y tu estado (esperando, enfocado, en descanso, en pausa, fuera de la app o terminado), además del plan y la hora de inicio de la sala."` (y tras corregir el hallazgo 3, añadir que las salas inactivas expiran automáticamente tras 24 horas).
5. **Línea 56 (`Estadísticas de uso`)**:
   - *Actual*: `"Recopila un identificador de la instalación y datos del dispositivo. No incluye tu nombre ni tu correo."`
   - *Cambio*: Indicar cómo interactúa con el consentimiento (tras corregir el hallazgo 4): `"Recopila un identificador de la instalación, datos del dispositivo e interacciones con la app (como sesiones completadas e inicios de sesión). No incluye tu nombre, tu correo ni el identificador de publicidad. Donde la ley lo exige, respetamos tu elección de consentimiento antes de activar estas estadísticas."`
6. **Línea 59 (`Anuncios`)**:
   - *Actual*: `"AdMob puede usar el identificador de publicidad de tu dispositivo, tu dirección IP (ubicación aproximada) e información de uso para mostrar y medir anuncios."`
   - *Cambio*: Incluir diagnóstico y fallos del SDK para alinear con Play Data Safety: `"AdMob puede usar el identificador de publicidad de tu dispositivo, tu dirección IP (ubicación aproximada), interacciones con la app y datos de diagnóstico y fallos para mostrar y medir anuncios y prevenir fraudes."`
7. **Línea 69 (`Cuánto tiempo se guardan y cómo borrarlos`)**:
   - *Actual*: `"Tu cuenta, tu respaldo y tu lugar en las ligas se guardan hasta que borras tu cuenta."`
   - *Cambio*: Incluir salas de estudio y plazo de Analytics: `"Tu cuenta, tu respaldo, tu participación en las ligas y tu presencia en salas activas se guardan hasta que borras tu cuenta (y las salas inactivas se eliminan automáticamente tras [plazo TTL]). Los datos de Google Analytics se conservan según el periodo de retención configurado en Firebase [indicar 2 o 14 meses]."` (y reflejar las salas de estudio en `docs/delete-account.html:39-44`).
8. **Línea 74 (`Niños`)**:
   - *Actual*: `"Lab Pomodoro no está dirigida a menores de 13 años."`
   - *Cambio*: `"Lab Pomodoro no está dirigida a menores de 13 años (o la edad mínima de consentimiento digital aplicable en tu país, hasta 16 años en el Espacio Económico Europeo)."`
9. **Línea 77 (`Contacto` / añadir subsección `Tus derechos`)**:
   - *Cambio*: Añadir una breve frase indicando el nombre del desarrollador responsable del tratamiento y que las personas usuarias pueden escribir a `ciencia.koala@gmail.com` para ejercer sus derechos de acceso, rectificación, supresión, oposición o retirada de consentimiento conforme a la normativa aplicable (como el RGPD).
