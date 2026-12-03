# Guardián del Hogar

Aplicación Android (Kotlin) + ESP32 para **detectar fugas de gas en el hogar y avisar en tiempo real a toda la familia**.

**TI3042 Aplicaciones Móviles para IoT – INACAP** · Dupla: **Joaquín Valenzuela** y **Constanza Lagos**

| | |
|---|---|
| App | Android Studio · Kotlin · Jetpack Compose (Material 3) · MVVM |
| Microcontrolador | ESP32 (simulado en Wokwi): MQ2, DHT22, relé extractor, LED, buzzer, pulsador |
| Comunicación | WiFi · **MQTT sobre TLS (8883)** · tramas seriales firmadas **HMAC-SHA256** con anti-repetición |
| Nube | **Firebase Authentication** (correo y Google) · **Cloud Firestore** (con caché offline) |
| Compatibilidad | Android 7.0 (API 24) → Android 16 (API 36) · arm64 / armv7 / x86 / x86_64 |

Informe completo: [docs/INFORME.md](docs/INFORME.md) · Mockup: [docs/mockup.html](docs/mockup.html) · Guion del video: [docs/GUION-VIDEO.md](docs/GUION-VIDEO.md)

## Funcionalidades

- Login con correo/contraseña (verificación de correo obligatoria) o con Google.
- Acceso solo para **miembros autorizados** del hogar, con roles **Administrador** / **Observador**.
- Panel en tiempo real: gas, temperatura, humedad, extractor, alarma, estado del nodo.
- **Alarma de gas** con notificación en todos los teléfonos, y botón **Atender** que avisa a los demás.
- Control remoto del extractor, silencio de alarma, intervalo de reporte y ping con latencia.
- El nodo **rechaza apagar el extractor durante una emergencia** (la seguridad es local).
- Historial con gráfico (Firestore) y auditoría de quién hizo qué.
- Avisos entre teléfonos de la familia (interconexión app ↔ app).
- Monitor serial con las tramas enviadas y recibidas.
- Funciona sin conexión: caché local, cola de comandos, buffer en el ESP32 y reconexión automática.
- Modo ahorro de energía.

## Arquitectura

```
ESP32 (Wokwi) ──MQTT/TLS──► Broker HiveMQ ◄──MQTT/TLS── Android 1 ◄─┐
   UART (monitor serial)                    ◄──MQTT/TLS── Android 2 ◄─┤ Firebase Auth + Firestore
                                                                       (HTTPS)
```

Protocolo de tramas: `GH1|origen|seq|CMD|payload|hmac` → ver [docs/INFORME.md §2.2](docs/INFORME.md).

---

## Puesta en marcha

### 1. Firebase (una vez, ≈10 min)

1. Entra a <https://console.firebase.google.com> → **Agregar proyecto** → nombre `guardian-hogar` (Analytics opcional).
2. **Agregar app Android** → paquete `cl.inacap.guardianhogar`.
   - Huella **SHA-1** (necesaria para Google): en Android Studio abre la pestaña *Gradle* → `app > Tasks > android > signingReport`, o en terminal:
     ```
     keytool -list -v -alias androiddebugkey -keystore %USERPROFILE%\.android\debug.keystore -storepass android -keypass android
     ```
3. **Authentication → Comenzar →** habilita **Correo electrónico/contraseña** y **Google** (elige correo de soporte).
4. **Firestore Database → Crear base de datos →** modo producción, región `southamerica-east1` (São Paulo) o la más cercana.
5. **Firestore → Reglas →** pega el contenido de [`firestore.rules`](firestore.rules) → **Publicar**.
6. **Firestore → Datos →** crea la colección `miembros` con un documento por persona (ID = correo en minúsculas):
   | ID del documento | campo `nombre` (string) | campo `rol` (string) |
   |---|---|---|
   | `correo.de.joaquin@gmail.com` | `Joaquín Valenzuela` | `admin` |
   | `correo.de.constanza@gmail.com` | `Constanza Lagos` | `observador` (o `admin`) |
7. Descarga **`google-services.json`** (Configuración del proyecto → tu app) **después** de agregar la SHA-1 y habilitar Google, y cópialo en `app/google-services.json`.

> Firestore pedirá crear un índice solo si cambias las consultas; las actuales usan un único campo y no lo necesitan.

### 2. Secretos locales

- **App:** agrega al final de `local.properties` (raíz del proyecto) las líneas de [`local.properties.example`](local.properties.example) con tu `HOME_ID` y `HMAC_KEY`.
- **ESP32:** copia `firmware/nodo1-cocina/secrets.example.h` como `secrets.h` con **los mismos valores**.
- Estos archivos están en `.gitignore`: **no se suben a GitHub**.

### 3. ESP32 en Wokwi

1. Abre <https://wokwi.com/projects/new/esp32>.
2. Reemplaza `sketch.ino` y `diagram.json` por los de `firmware/nodo1-cocina/`.
3. Agrega los archivos `libraries.txt` y `secrets.h` (menú de flecha junto a las pestañas → *New file*).
4. Presiona *Start the simulation*. En el monitor serial verás `WiFi: conectando…`, `MQTT: conectado` y tramas `[TX] GH1|nodo1-…|TEL|…`.
5. Haz clic en el sensor de gas para subir el nivel (> 2000 = emergencia) y en el DHT22 para cambiar la temperatura (> 40 °C activa el extractor).
6. Comandos por el monitor serial: `HELP`, `STATUS`, `NETOFF` (simula pérdida de red), `NETON`.

### 4. App en Android Studio

1. *File → Open* → carpeta `GuardianHogar`. Acepta instalar el SDK de Android si lo pide.
2. Espera *Gradle Sync*. Si Studio ofrece actualizar AGP, puedes aceptar.
3. Conecta el teléfono (Opciones de desarrollador → Depuración USB) o crea un emulador (Device Manager).
4. *Run `app`*. Para un APK instalable: *Build → Generate App Bundles or APKs → Build APK(s)*.
5. Pruebas unitarias: clic derecho en `app/src/test/.../FrameCodecTest.kt` → *Run*.

### Solución de problemas

| Problema | Solución |
|---|---|
| `File google-services.json is missing` | Copia el archivo en `app/` (paso 1.7) |
| "Google no está habilitado" | Habilita Google en Authentication, agrega la SHA-1 y vuelve a descargar `google-services.json` |
| "Acceso restringido" | Crea el documento en `miembros` con el correo exacto en minúsculas |
| La app no recibe datos | `HOME_ID` y `HMAC_KEY` deben ser iguales en `local.properties` y `secrets.h`; revisa que Wokwi muestre `MQTT: conectado` |
| "HMAC inválido" en el monitor | Clave distinta entre app y ESP32 |
| Error de JDK al sincronizar | *Settings → Build Tools → Gradle → Gradle JDK* → usar el JDK incluido (JetBrains Runtime) o descargar JDK 21 |

## Estructura

```
app/                      Aplicación Android (Kotlin)
firmware/nodo1-cocina/    Firmware ESP32 + circuito Wokwi
docs/                     Informe, mockup y guion del video
firestore.rules           Reglas de seguridad de Firestore
```

## Seguridad (resumen ISO/IEC 27400)

TLS en todas las conexiones · HMAC-SHA256 por trama · anti-repetición · lista blanca de comandos · autenticación Firebase + verificación de correo · control de acceso por roles en el servidor · auditoría inmutable · secretos fuera del repositorio · sin tráfico HTTP plano · sin respaldo en la nube de datos de la app · protección contra gas autónoma en el nodo.
