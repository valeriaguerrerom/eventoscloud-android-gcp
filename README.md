# EventosCloud · Android + Google Cloud (Firebase)

![Android CI](https://github.com/valeriaguerrerom/eventoscloud-android-gcp/actions/workflows/android.yml/badge.svg)

Prototipo del proyecto de la semana 7 de **Plataformas de Desarrollo de Software (NRC 1383, UNIMINUTO)**.
Aplicación Android que permite registrar eventos, trabajar sin conexión y sincronizarlos con **Cloud Firestore**,
con autenticación de **Firebase Authentication** y reglas de seguridad en el servidor.

Autora: Valeria Sofía Guerrero Mejía · Docente: Mg. Rodolfo Muriel

## Qué hace

| Función | Cómo se implementa |
|---|---|
| Inicio de sesión y creación de cuenta | Firebase Authentication (correo y contraseña) |
| Registrar evento (tipo, título, descripción, sede, prioridad) | Cloud Firestore, ruta `organizaciones/{org}/eventos/{id}` |
| Trabajo sin conexión | Caché persistente del SDK de Firestore. El evento se guarda en el dispositivo y queda **Pendiente** |
| Sincronización automática | Al volver la red el SDK envía las escrituras y el evento pasa a **Sincronizado** |
| Sin duplicados | El id del evento es un UUID generado en el dispositivo (escritura idempotente) |
| Seguridad | `firestore.rules` valida autor, campos y roles en el servidor |
| Modo sin conexión de demostración | Interruptor que desactiva la red de Firestore para probar el flujo |

## Arquitectura

```
App Android (Kotlin + Jetpack Compose, MVVM)
 ├─ ui/        MainActivity (pantallas) y EventosViewModel (estado)
 ├─ data/      EventosRepository (único acceso a Firebase), Evento y ValidadorEvento
 └─ EventosApp Inicializa Firebase con los datos del proyecto de Google Cloud
        │  HTTPS / gRPC + token de Firebase Auth
        ▼
Proyecto de Google Cloud (Firebase): Authentication + Cloud Firestore (+ reglas de seguridad)
```

## Integración continua

El workflow `.github/workflows/android.yml`:

1. Compila el APK de depuración y corre las pruebas unitarias del validador.
2. Levanta **Firebase Emulator Suite** (Auth + Firestore con las reglas reales del repositorio).
3. Arranca un emulador de Android API 34 y ejecuta la prueba de extremo a extremo `FlujoEventosTest`:
   crea una cuenta, registra eventos en línea, registra uno **sin conexión** y comprueba que se sincroniza al volver la red.
4. Exporta los documentos guardados en Firestore y captura la consola del emulador.
5. Publica las capturas como artefacto `evidencias-eventoscloud`.

## Ejecutar en local

Requisitos: Android Studio, JDK 17, Node.js y `npm install -g firebase-tools`.

```bash
firebase emulators:start --project demo-eventoscloud   # Auth :9099, Firestore :8080, consola :4000
./gradlew installDebug                                  # en un emulador de Android Studio
```

## Conectar al proyecto real de Google Cloud

1. Crear el proyecto en la consola de Firebase y registrar la app Android con el paquete `com.valeria.eventoscloud`.
2. Habilitar Authentication (correo y contraseña) y crear la base de datos de Cloud Firestore en `southamerica-east1`.
3. Publicar las reglas: `firebase deploy --only firestore:rules`.
4. Compilar con los datos del archivo `google-services.json`, que **no** se sube al repositorio:

```bash
./gradlew assembleDebug -PusarEmulador=false \
  -PfirebaseProjectId=<project_id> -PfirebaseAppId=<mobilesdk_app_id> -PfirebaseApiKey=<current_key>
```
