# Lab Pomodoro 1.12 — brief para la auditoría de privacidad y seguridad

Documento del "elefante" para un revisor "goldfish" sin contexto previo (Elephant–Goldfish Model).
Todo lo que necesitas está aquí, en `docs/` y en `code/`.

## 1. Qué es la app
Temporizador Pomodoro para Android y Wear OS (Kotlin, Compose, Hilt, Room, DataStore). Versión
gratis con anuncios (AdMob, consentimiento con UMP) y Pro por suscripción (Play Billing). Funciona
sin cuenta; iniciar sesión con Google (Credential Manager + Firebase Auth) es opcional y habilita:
- **Respaldo en la nube** (`code/data/backup/`): historial, elementos, ajustes y nombres de lugares
  en `users/{uid}/backup` (Firestore), manual o automático (`code/service/AutoBackup.kt`).
- **Liga semanal** (`code/data/league/`, `code/service/LeagueSync.kt`): apodo, avatar y minutos de la
  semana visibles para un grupo de hasta 30 personas.
- **Salas de estudio** (`code/data/room/StudyRoomRepository.kt`): código de 6 caracteres; apodo,
  avatar y estado (enfocado, descanso, fuera de la app) visibles para quien esté en la sala.
- **Perfil** (`code/data/repository/UserProfileRepository.kt`).
- **Borrar cuenta** (`code/data/remote/AccountRepository.kt`) y página web `docs/delete-account.html`.

Otros flujos: Firebase Analytics (`code/data/remote/AnalyticsTracker.kt`), "Lugares" (Pro,
opcional: ubicación aproximada + `Geocoder`, `code/service/PlaceTracker.kt`), reloj Wear OS
(`code/wear/`), widget, mosaico, accesos directos.

## 2. Documentos que acompañan a la app
- `docs/seguridad-de-los-datos.md`: lo que se declaró en la sección "Seguridad de los datos" de Play.
- `docs/index.html`: política de privacidad publicada; `docs/terms.html`; `docs/delete-account.html`.
- `code/firestore.rules`: copia de las reglas publicadas de Firestore.
- `code/res/xml/backup_rules.xml` y `data_extraction_rules.xml`: copias de seguridad de Android.

## 3. Qué se audita
1. **Coherencia**: ¿lo que hace el código coincide con la política de privacidad y con la
   declaración de Play (cada dato que sale del teléfono, con qué fin, si es opcional, si se
   comparte)? ¿Falta o sobra algo?
2. **Reglas de Firestore**: quién puede leer, listar, crear, cambiar o borrar qué; validación de
   tipos y rangos; datos de otros usuarios expuestos; abuso (un cliente modificado que escribe
   valores que hacen fallar a los demás).
3. **Minimización**: datos que se guardan o envían sin necesidad.
4. **Borrar cuenta y datos**: ¿se borra todo lo que la política promete?
5. **Copias de seguridad de Android y transferencia entre dispositivos**: qué se respalda (tokens,
   identificadores, consentimiento, datos de Firebase) y qué no debería.
6. **Componentes exportados, intents y `PendingIntent`**: qué puede disparar otra app.
7. **Permisos**: cada uno justificado y pedido cuando hace falta.
8. **Anuncios y consentimiento**: UMP antes de pedir anuncios; menores (la app no es para niños).

## 4. Lo que no se debe reportar
- Los ID de AdMob y la configuración de Firebase del cliente (son públicos por diseño; los reales
  están tapados como `REAL-ID`).
- Rendimiento, diseño, textos, confiabilidad del temporizador: son otras auditorías.
- "Usar ofuscación" o "detectar root": la app no maneja dinero ni secretos propios (Play Billing
  verifica las compras).
- Recomendaciones genéricas sin un dato, regla o línea concreta.
