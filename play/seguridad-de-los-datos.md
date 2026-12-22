# Seguridad de los datos: cómo llenar cada pantalla

Play Console › Política › Contenido de la app › **Seguridad de los datos**. Las opciones están escritas tal como aparecen en la consola.

De dónde sale cada dato:
- **Firebase** (Analytics, Auth, Firestore) trabaja para nosotros como proveedor de servicio: lo que recibe cuenta como *recopilado*, no como *compartido*.
- **AdMob** usa los datos para sus propios anuncios: eso sí es *compartido*. Según su [declaración oficial](https://developers.google.com/admob/android/privacy/play-data-disclosure), los recopila y comparte "para publicidad, estadísticas y prevención de fraudes" (los tres fines en cada dato), y su diagnóstico incluye registros de fallos.
- **Analytics** no usa el ID de publicidad (`google_analytics_adid_collection_enabled=false`) y solo guarda identificadores con consentimiento donde la ley lo pide (Consent Mode; ver `AnalyticsConsent.kt`).
- **Lugares (Pro)**: las coordenadas se guardan solo en el teléfono y nunca llegan a nuestros servidores (tampoco al respaldo de Android, que está apagado). Para sugerir un nombre (colonia o ciudad, nunca la calle) la app consulta el servicio de direcciones de Android; ese nombre sí viaja en el respaldo en la nube.

---

## Preguntas generales

| Pregunta | Respuesta |
|---|---|
| ¿Tu app recopila o comparte alguno de los tipos de datos que se requieren de los usuarios? | **Sí** |
| ¿Todos los datos de los usuarios que recopila tu app se encriptan en tránsito? | **Sí** |
| ¿Cuál de los siguientes métodos de creación de cuentas admite la app? | Solo **OAuth** |
| URL para borrar la cuenta | `https://jjas-029.github.io/k_pomodoro/privacy/delete-account.html` |
| ¿Los usuarios pueden pedir que se borren sus datos sin borrar la cuenta? | **No** |
| Insignias adicionales | No marcar nada |

## Tipos de datos (pantalla de selección)

Marca solo estos y deja todo lo demás vacío:

- **Ubicación**: Ubicación aproximada
- **Información personal**: Nombre · Dirección de correo electrónico · IDs de usuario
- **Actividad en la app**: Interacciones con la app · Otro contenido generado por el usuario
- **Información y rendimiento de la app**: Registros de fallos · Diagnóstico
- **IDs de dispositivo u otros IDs**: IDs de dispositivo u otros IDs

---

## Detalle de cada dato

En cada uno, Play hace hasta cinco preguntas:
1. ¿Recopilados, compartidos o ambos?
2. ¿Efímero?
3. ¿Necesario u opcional?
4. ¿Por qué se recopilan?
5. ¿Para qué se comparten? Solo aparece si marcaste *Compartidos*.

### 1. Ubicación aproximada
*AdMob y Analytics la deducen de la dirección IP. Además, con Lugares (Pro) la app le pasa las coordenadas al servicio de direcciones de Android para sugerir el nombre del lugar (en teléfonos con Google lo resuelve Google como proveedor de servicio; no es "compartir"). El nombre resultante (colonia o ciudad) va en el respaldo en la nube.*

| Pregunta | Respuesta |
|---|---|
| ¿Se recopilan, se comparten o ambas? | ✅ Recopilados · ✅ Compartidos |
| ¿Se procesan de forma efímera? | **No**, los datos recopilados no se procesan de forma efímera |
| ¿Necesarios u opcionales? | **La recopilación de datos es necesaria** |
| ¿Por qué se recopilan? | ✅ Funciones de la app · ✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes |
| ¿Para qué se usan y comparten? | ✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes (solo AdMob comparte) |

### 2. Nombre
*Del perfil de Google al iniciar sesión (opcional). Lo guarda Firebase Authentication; desde la 1.12 ya no se copia a Firestore. En las salas, el apodo sugerido es el primer nombre.*

| Pregunta | Respuesta |
|---|---|
| ¿Se recopilan, se comparten o ambas? | ✅ Recopilados · ❌ Compartidos |
| ¿Se procesan de forma efímera? | **No** |
| ¿Necesarios u opcionales? | **Los usuarios pueden decidir si los datos se recopilan o no** |
| ¿Por qué se recopilan? | ✅ Funciones de la app · ✅ Administración de la cuenta |

### 3. Dirección de correo electrónico
*De la cuenta de Google al iniciar sesión (opcional). Solo en Firebase Authentication.*

| Pregunta | Respuesta |
|---|---|
| ¿Se recopilan, se comparten o ambas? | ✅ Recopilados · ❌ Compartidos |
| ¿Se procesan de forma efímera? | **No** |
| ¿Necesarios u opcionales? | **Los usuarios pueden decidir si los datos se recopilan o no** |
| ¿Por qué se recopilan? | ✅ Funciones de la app · ✅ Administración de la cuenta |

### 4. IDs de usuario
*El identificador de Firebase de quien inicia sesión.*

| Pregunta | Respuesta |
|---|---|
| ¿Se recopilan, se comparten o ambas? | ✅ Recopilados · ❌ Compartidos |
| ¿Se procesan de forma efímera? | **No** |
| ¿Necesarios u opcionales? | **Los usuarios pueden decidir si los datos se recopilan o no** |
| ¿Por qué se recopilan? | ✅ Funciones de la app · ✅ Administración de la cuenta |

### 5. Interacciones con la app
*Eventos de Analytics (pomodoro completado, inicio de sesión) y uso que mide AdMob.*

| Pregunta | Respuesta |
|---|---|
| ¿Se recopilan, se comparten o ambas? | ✅ Recopilados · ✅ Compartidos |
| ¿Se procesan de forma efímera? | **No** |
| ¿Necesarios u opcionales? | **La recopilación de datos es necesaria** |
| ¿Por qué se recopilan? | ✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes |
| ¿Para qué se usan y comparten? | ✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes |

### 6. Otro contenido generado por el usuario
*El respaldo en la nube (historial con notas y etiquetas, elementos, ajustes con cuentas regresivas y plantillas, nombres de lugares y modelo del teléfono; se sube solo al terminar cada plan salvo que se apague en Config), el apodo de la liga y el apodo y estado en las salas de estudio.*

| Pregunta | Respuesta |
|---|---|
| ¿Se recopilan, se comparten o ambas? | ✅ Recopilados · ❌ Compartidos |
| ¿Se procesan de forma efímera? | **No** |
| ¿Necesarios u opcionales? | **Los usuarios pueden decidir si los datos se recopilan o no** |
| ¿Por qué se recopilan? | ✅ Funciones de la app |

### 7. Registros de fallos
*El SDK de AdMob incluye registros de fallos en su información de diagnóstico.*

| Pregunta | Respuesta |
|---|---|
| ¿Se recopilan, se comparten o ambas? | ✅ Recopilados · ✅ Compartidos |
| ¿Se procesan de forma efímera? | **No** |
| ¿Necesarios u opcionales? | **La recopilación de datos es necesaria** |
| ¿Por qué se recopilan? | ✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes |
| ¿Para qué se usan y comparten? | ✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes |

### 8. Diagnóstico
*Datos de rendimiento que recopila el SDK de AdMob.*

| Pregunta | Respuesta |
|---|---|
| ¿Se recopilan, se comparten o ambas? | ✅ Recopilados · ✅ Compartidos |
| ¿Se procesan de forma efímera? | **No** |
| ¿Necesarios u opcionales? | **La recopilación de datos es necesaria** |
| ¿Por qué se recopilan? | ✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes |
| ¿Para qué se usan y comparten? | ✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes |

### 9. IDs de dispositivo u otros IDs
*ID de publicidad y app set ID (AdMob) e ID de la instalación (Analytics, que ya no lee el ID de publicidad).*

| Pregunta | Respuesta |
|---|---|
| ¿Se recopilan, se comparten o ambas? | ✅ Recopilados · ✅ Compartidos |
| ¿Se procesan de forma efímera? | **No** |
| ¿Necesarios u opcionales? | **La recopilación de datos es necesaria** |
| ¿Por qué se recopilan? | ✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes |
| ¿Para qué se usan y comparten? | ✅ Estadísticas · ✅ Publicidad o marketing · ✅ Seguridad, cumplimiento y prevención de fraudes |

---

## Cuándo revisarlo de nuevo

Pendiente de revisar en Firebase Console: si Google Play está vinculado al proyecto de Firebase, Analytics registra compras (`in_app_purchase`) y habría que declarar **Información financiera › Historial de compras** (Recopilados, no compartidos, Estadísticas). La app no envía esos eventos por su cuenta.

Si se agrega o quita un SDK (por ejemplo, Crashlytics), o si un dato nuevo sale del teléfono, actualiza este archivo y el formulario. Las declaraciones oficiales de los SDK están en:
- AdMob: https://developers.google.com/admob/android/privacy/play-data-disclosure
- Firebase: https://firebase.google.com/docs/android/play-data-disclosure
