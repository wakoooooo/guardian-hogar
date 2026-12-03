# Informe técnico – Guardián del Hogar

**Asignatura:** TI3042 Aplicaciones Móviles para IoT · INACAP
**Evaluación:** Sumativa Unidad 2 (y criterios de Unidad 3) – Aplicación Móvil + Microcontroladores
**Integrantes (dupla):** Joaquín Valenzuela · Constanza Lagos
**Fecha:** 03-12-2026

> Este informe sigue el orden de la escala de apreciación (criterios 2.1.1.1 a 3.1.4.29). Las cifras de consumo y latencia marcadas como *estimación* deben confirmarse en hardware real.

---

## 1. Definición del proyecto (2.1.1)

### 1.1 Problemática y dispositivos (2.1.1.1)

En Chile la mayoría de los hogares cocina y se calefacciona con **gas licuado**. Una fuga no detectada puede causar intoxicación, incendio o explosión, y el riesgo es mayor para **personas que viven solas** (adultos mayores), que pueden no notar el olor o no reaccionar a tiempo. Además, los familiares que viven en otro lugar no tienen forma de enterarse.

**Solución:** un sistema IoT que detecta el gas en la cocina, actúa solo (extractor + alarma) y **avisa en tiempo real a varios teléfonos de la familia**, que pueden monitorear, controlar y coordinarse entre sí.

| Dispositivo / sistema | Rol | Tecnología |
|---|---|---|
| **Nodo 1 Cocina – ESP32** (simulado en Wokwi) | Mide gas (MQ2) y temperatura/humedad (DHT22); controla relé del extractor, LED y buzzer; botón local de silencio | C++ Arduino, WiFi, MQTT/TLS, UART |
| **Teléfono Android 1** (Administrador – Joaquín) | Monitorea, controla actuadores, administra miembros | App Kotlin |
| **Teléfono Android 2** (Observador / Admin – Constanza) | Monitorea, recibe alarmas, atiende y avisa a la familia | Misma app Kotlin |
| **Broker MQTT** (HiveMQ, puerto 8883 TLS) | Comunicación en tiempo real nodo ↔ apps y app ↔ app | MQTT 3.1.1 sobre TLS |
| **Firebase** (Authentication + Cloud Firestore) | Login, control de acceso, historial y auditoría en la nube con caché offline | Google Cloud |

### 1.2 Funcionalidades clave (2.1.1.2)

| # | Funcionalidad | Cómo responde a la problemática |
|---|---|---|
| F1 | **Login** con correo/contraseña (verificación de correo) o **cuenta Google** | Solo la familia accede a datos del hogar |
| F2 | **Control de acceso por roles** (Administrador / Observador) desde Firestore | Mínimo privilegio: no cualquiera apaga el extractor |
| F3 | **Panel en tiempo real**: gas, temperatura, humedad, extractor, alarma, señal WiFi, estado del nodo | Ver el estado del hogar desde cualquier lugar |
| F4 | **Alarma de gas**: banner rojo + **notificación push local** en todos los teléfonos | Aviso inmediato a la familia |
| F5 | **Atender alarma**: silencia el buzzer y **avisa a los otros teléfonos** quién la está atendiendo | Coordinación entre teléfonos (interconexión app↔app) |
| F6 | **Control remoto**: extractor ON/OFF, silenciar, intervalo de reporte, ping con latencia | Actuar a distancia |
| F7 | **Regla de seguridad**: el nodo **rechaza apagar el extractor** durante una emergencia | La app nunca puede empeorar una emergencia |
| F8 | **Historial** con gráfico y lista (Firestore) | Revisar qué pasó y cuándo |
| F9 | **Avisos entre familiares** ("Voy camino a la casa") y **auditoría** de quién hizo qué | Trazabilidad y comunicación |
| F10 | **Monitor serial** de tramas firmadas enviadas/recibidas | Evidencia de la comunicación serial y su integridad |
| F11 | **Modo ahorro de energía** (cambia el intervalo del nodo a 30 s) | Menor consumo del sensor y del teléfono |
| F12 | **Funcionamiento sin conexión**: caché local, cola de comandos, buffer en el ESP32, reconexión automática | Continuidad operativa |

### 1.3 Herramientas de desarrollo y justificación (2.1.1.3)

| Herramienta / biblioteca | Uso | Justificación según estándares Android |
|---|---|---|
| **Android Studio + Kotlin** | IDE y lenguaje | Lenguaje oficial recomendado por Google ("Kotlin-first") |
| **Jetpack Compose + Material 3** | Interfaz | Toolkit de UI moderno oficial; guías de diseño Material Design 3 |
| **Arquitectura MVVM** (ViewModel + StateFlow + Repositorios) | Organización del código | Guía oficial de arquitectura de apps Android (capas UI / datos) |
| **Kotlin Coroutines / Flow** | Asincronía | Recomendado por Google para trabajo en segundo plano sin bloquear la UI |
| **Firebase Authentication** | Login correo/contraseña y Google | Hash seguro de contraseñas en la nube, tokens que se renuevan, verificación de correo, protección contra fuerza bruta |
| **Credential Manager + Google ID** | Inicio con Google | API actual de Android para credenciales (reemplaza a Google Sign-In antiguo) |
| **Cloud Firestore** | Base de datos en la nube | Tiempo real (listeners), **persistencia offline integrada**, reglas de seguridad del lado del servidor, JSON interoperable |
| **HiveMQ MQTT Client** | Cliente MQTT | Soporta TLS, MQTT 3.1.1/5 y **reconexión automática**; mantenido activamente (Paho Android está abandonado) |
| **org.json** (incluido en Android) | Parseo del payload JSON | Formato estándar e interoperable con el ESP32 |
| **javax.crypto (HmacSHA256)** | Firma de tramas | API criptográfica estándar de la plataforma |
| **Wokwi + Arduino/ESP32** | Simulación del microcontrolador | Permite probar el firmware sin hardware |
| **GitHub** | Control de versiones y entrega | Requerido por la evaluación |

**¿Por qué Firebase y no SQLite o MySQL?** La guía pide elegir según seguridad, escalabilidad y facilidad:

| Criterio | SQLite local | API + MySQL | **Firebase (elegido)** |
|---|---|---|---|
| Seguridad | Credenciales en el teléfono | Depende de nuestro backend | Hash y tokens gestionados por Google, reglas en servidor |
| Varios teléfonos comparten datos | No | Sí | **Sí, en tiempo real** |
| Funciona sin internet | Sí | No | **Sí (caché offline + sincronización automática)** |
| Escalabilidad | Un dispositivo | Hay que administrar servidor | Automática |
| Esfuerzo para la dupla | Bajo | Alto (servidor, hosting) | **Bajo** |

**Interoperabilidad de los datos:** el ESP32 envía JSON (`{"gas":..,"t":..,"h":..}`), la app lo guarda en Firestore con los mismos campos y Firestore puede exportarse/consultarse en JSON desde cualquier plataforma.

### 1.4 Presentación al docente (2.1.1.4)

Se presenta este informe, el mockup ([mockup.html](mockup.html)) y la arquitectura de la sección 2. Registro de retroalimentación:

| Fecha | Observación del docente | Ajuste realizado |
|---|---|---|
| ____ | ____ | ____ |

---

## 2. Diseño de la solución (2.1.2)

### 2.1 Arquitectura

```
        Wokwi (simulación)                                     Nube
 ┌─────────────────────────────┐   MQTT + TLS :8883    ┌──────────────────────┐
 │ ESP32 Nodo 1 Cocina         │◄─────────────────────►│ Broker MQTT (HiveMQ) │
 │ MQ2 · DHT22 · relé · buzzer │  tramas GH1 firmadas  └─────────┬────────────┘
 │ UART (monitor serial)       │                                 │ MQTT + TLS
 └─────────────────────────────┘                  ┌──────────────┴──────────────┐
                                                  ▼                             ▼
                                   ┌──────────────────────┐      ┌──────────────────────┐
                                   │ Android 1 (Admin)    │◄────►│ Android 2 (Familiar) │
                                   │ Guardián del Hogar   │ MQTT │ Guardián del Hogar   │
                                   └─────────┬────────────┘ EVT  └──────────┬───────────┘
                                             │  HTTPS/TLS (Firebase SDK)    │
                                             └──────────────┬───────────────┘
                                                            ▼
                                     Firebase Authentication + Cloud Firestore
                                     (miembros · lecturas · eventos)
```

**Tópicos MQTT** (prefijo con identificador aleatorio del hogar `gh/<HOME_ID>/`):

| Tópico | Dirección | Contenido |
|---|---|---|
| `telemetria` | ESP32 → apps | `TEL` (en vivo) y `TELB` (lecturas del buffer offline) |
| `cmd` | apps → ESP32 | `EXT_ON`, `EXT_OFF`, `BUZ_MUTE`, `INTERVAL`, `PING` |
| `ack` | ESP32 → apps | Confirmación con `ref` (seq del comando) → latencia |
| `estado` | ESP32 → apps (retenido) | `ONLINE` / `OFFLINE` (Last Will) |
| `app` | app ↔ app | `EVT` (alarma atendida, avisos) |

### 2.2 Protocolo de comunicación serial seguro

Todas las instrucciones viajan como **tramas de texto de una línea** (formato serial), iguales por UART, MQTT o Bluetooth SPP:

```
GH1 | origen | seq | CMD | payload | hmac
GH1|app-3f9a12bc|1764790000123|EXT_ON||a1b2c3d4e5f60718
GH1|nodo1-7c21aa|42|TEL|{"gas":2310,"t":24.5,"h":41.0,"ext":1,"alarm":1,"buz":1,"int":5,"ts":1764790001,"rssi":-58}|9f0e...
```

| Campo | Propósito de seguridad |
|---|---|
| `GH1` | Versión del protocolo (se rechazan otras) |
| `origen` | Identifica al emisor (`app-xxxx`, `nodo1-xxxx`) |
| `seq` | Contador creciente por origen → **anti-repetición**; en las apps es la hora en ms → el ESP32 rechaza tramas con más de **120 s** |
| `CMD` | **Lista blanca**; otro comando se responde "comando no permitido" |
| `payload` | Validación de longitud (≤300) y rango (p. ej. intervalo 2–300 s) |
| `hmac` | HMAC-SHA256 (16 hex) con clave compartida → **integridad y autenticidad**; comparación en tiempo constante |

### 2.3 Método de comunicación inalámbrica (2.1.2.5)

| Criterio | Bluetooth Classic / BLE | WiFi directo (HTTP local) | **WiFi + MQTT/TLS (elegido)** |
|---|---|---|---|
| Distancia | 10–30 m, mismo lugar | Misma red local | **Ilimitada (internet)**: el familiar puede estar en otra ciudad |
| Consumo (ESP32) | Bajo (BLE) | Alto (servidor siempre activo) | **Medio-bajo**: mensajes pequeños, modem-sleep entre envíos, intervalo configurable |
| Consumo (teléfono) | Bajo | Polling = alto | **Bajo**: una conexión persistente, *push* de mensajes (sin polling) |
| Estabilidad | Se corta al alejarse | Depende de IP local | **QoS 1, Last Will, reconexión automática, broker como intermediario** |
| Varios teléfonos a la vez | Difícil (1 conexión SPP) | Posible | **Nativo (publicar/suscribir)** |
| Wokwi | No se puede emular con un teléfono real | No alcanza la red local | **Sí** (Wokwi tiene salida a internet) |

**Conclusión:** MQTT sobre WiFi con TLS es lo más pertinente para avisar a familiares a distancia. El firmware deja preparado **Bluetooth SPP** (`USE_BT_SERIAL`) con el mismo protocolo para un ESP32 físico (configuración local sin internet).

### 2.4 Autenticación (2.1.2.7)

- **Firebase Authentication** con dos métodos: **correo + contraseña** y **Google**.
- Contraseñas: mínimo 8 caracteres con letras y números (validación en la app); Firebase guarda solo el hash y bloquea intentos masivos.
- **Verificación de correo obligatoria** para cuentas con contraseña (evita que alguien se registre con el correo de otro).
- **Autorización**: además de autenticarse, el correo debe existir en `miembros/{email}` con rol `admin` u `observador`. Esto lo exigen las **reglas de Firestore** en el servidor ([firestore.rules](../firestore.rules)), no solo la app.
- La sesión se mantiene con tokens renovables; "Cerrar sesión" borra la sesión y el estado de credenciales.

Flujo: `Login → ¿correo verificado? → ¿está en miembros? → Panel (según rol)`; si no, pantallas "Verifica tu correo" o "Acceso restringido".

### 2.5 Mockup de la interfaz (2.1.2.6)

Ver **[docs/mockup.html](mockup.html)** (abrir en el navegador). Pantallas: Login, Panel, Control + monitor serial, Historial con gráfico, Familia (avisos, miembros, auditoría), Ajustes (energía, seguridad, compatibilidad) y estado de alarma. Navegación con barra inferior de 5 pestañas (Material 3).

---

## 3. Construcción (2.1.3)

### 3.1 Estructura del código (2.1.3.8)

```
app/src/main/java/cl/inacap/guardianhogar/
├── MainActivity.kt            Activity única (Compose) + permiso de notificaciones
├── GuardianApp.kt             Application: canal de notificaciones, caché Firestore
├── security/FrameCodec.kt     Protocolo GH1: firma HMAC, validación, anti-replay
├── data/
│   ├── Models.kt              Modelos (Telemetry, Member, Evento, ...)
│   ├── AuthRepository.kt      Firebase Auth (correo y Google)
│   ├── FirestoreRepository.kt Miembros, lecturas, eventos (tiempo real + offline)
│   └── MqttRepository.kt      MQTT/TLS, reconexión, cola offline
├── notify/AlertNotifier.kt    Notificaciones de alarma
└── ui/
    ├── MainViewModel.kt       Lógica de presentación (MVVM)
    ├── AppRoot.kt             Navegación según estado de sesión
    ├── theme/Theme.kt         Material 3
    └── screens/               LoginScreen, HomeScreen, Tabs (Panel, Control, Historial, Familia, Ajustes)
firmware/nodo1-cocina/          sketch.ino, diagram.json, libraries.txt, secrets.example.h
firestore.rules                 Reglas de seguridad del servidor
```

### 3.2 Permisos (2.1.3.9)

| Permiso | Tipo | Para qué |
|---|---|---|
| `INTERNET` | Normal | MQTT/TLS y Firebase |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Normal | Saber si hay red (reconexión) |
| `POST_NOTIFICATIONS` | **En tiempo de ejecución** (Android 13+) | Alarmas de gas; se solicita al abrir la app y se verifica antes de notificar |
| `VIBRATE` | Normal | Alarma |
| *(Bluetooth)* | No requerido | La conexión con el nodo es WiFi/MQTT. Con un ESP32 físico por SPP se agregarían `BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN` (Android 12+) |

Principio de **mínimo privilegio**: no se piden ubicación, cámara, contactos ni almacenamiento.

### 3.3 Medidas de seguridad – ISO/IEC 27400:2022 (2.1.3.10, 2.1.4.14, 3.1.4.26)

ISO/IEC 27400 entrega guías de seguridad y privacidad para soluciones IoT, organizadas por el ciclo de vida y por los actores (proveedor, desarrollador, usuario). La tabla relaciona sus controles con lo implementado:

| Ámbito ISO/IEC 27400 (y control ISO 27001 relacionado) | Implementación en Guardián del Hogar | Evidencia |
|---|---|---|
| Identificación y **autenticación** de usuarios | Firebase Auth, correo verificado, Google | Pantalla de login, consola Firebase |
| **Control de acceso** / mínimo privilegio (A.5.15, A.8.3) | Lista de miembros + roles; reglas Firestore en servidor; botones de control deshabilitados para Observador | `firestore.rules`, pestaña Control |
| **Comunicaciones seguras** (A.8.20, A.8.24) | MQTT sobre **TLS 1.2+** (8883); Firebase por HTTPS; `cleartextTrafficPermitted=false` | `network_security_config.xml` |
| **Integridad de datos** | HMAC-SHA256 por trama, lecturas inmutables en Firestore | Monitor serial muestra "HMAC inválido" al alterar |
| **Protección contra repetición** | Secuencia por origen + ventana de 120 s | Prueba P7 |
| **Validación de entradas** | Lista blanca de comandos, longitud ≤300, rangos | Firmware `handleFrame()` |
| **Gestión de secretos** (A.8.24) | Claves en `local.properties` / `secrets.h`, excluidos de Git; contraseñas solo como hash en Firebase | `.gitignore` |
| **Privacidad / datos personales** (A.5.34) | Solo se guarda nombre y correo; sin ubicación; respaldo en la nube deshabilitado; notificaciones privadas en pantalla bloqueada; tópicos con ID aleatorio | Manifest, `data_extraction_rules.xml` |
| **Registro y monitoreo** (A.8.15) | Colección `eventos` (quién, qué, cuándo) inmodificable | Pestaña Familia |
| **Resiliencia / disponibilidad** (A.5.30) | Protección local autónoma, buffer, reconexión, Last Will | Sección 5 |
| **Seguridad funcional (OT)** | El extractor no puede apagarse en emergencia; la decisión de seguridad es local y determinista | Prueba P6 |
| Actualizaciones y ciclo de vida | Versionado en GitHub; firmware con OTA/Secure Boot como mejora | Sección 6 |

**Limitaciones reconocidas** (transparencia):
1. En Wokwi el ESP32 usa `setInsecure()` (cifra pero no verifica el certificado del broker); la app **sí** verifica el certificado. En hardware real se activa `VERIFY_CA` con la CA raíz.
2. El broker público de HiveMQ no tiene usuario/contraseña: se mitiga con HMAC (nadie sin la clave puede dar órdenes) y tópicos aleatorios. Mejora: HiveMQ Cloud con usuario por dispositivo y ACL por tópico (ya soportado: `MQTT_USER`/`MQTT_PASS`).
3. La clave HMAC es compartida y queda dentro del APK; mejora: clave por dispositivo provisionada al iniciar sesión.
4. Un relé con ventilador eléctrico puede generar chispa en atmósfera con gas: un producto real usaría electroválvula de corte y extractor certificado.

### 3.4 Pruebas de funcionamiento (2.1.3.11)

Pruebas automatizadas: `app/src/test/.../FrameCodecTest.kt` (7 pruebas: vector HMAC compartido con el ESP32, trama válida, alterada, clave distinta, repetición, formato, política de contraseñas). Ejecutar con *Run 'FrameCodecTest'* en Android Studio.

Pruebas manuales (completar columna "Resultado" durante la demo):

| ID | Prueba | Pasos | Resultado esperado | Resultado |
|---|---|---|---|---|
| P1 | Login correo | Crear cuenta, verificar correo, ingresar | Entra al panel | |
| P2 | Login Google | "Continuar con Google" | Entra al panel | |
| P3 | Usuario no autorizado | Ingresar con cuenta no registrada en `miembros` | "Acceso restringido" | |
| P4 | Telemetría | Iniciar Wokwi | Panel se actualiza cada 5 s | |
| P5 | Alarma | Subir el gas en Wokwi > 2000 | Extractor ON, buzzer, banner y notificación en la app | |
| P6 | Regla de seguridad | Durante alarma, "Extractor OFF" | ACK "rechazado: emergencia de gas activa" | |
| P7 | Anti-replay | Copiar la trama de la línea `[RX MQTT]` del monitor serial de Wokwi y pegarla de nuevo en él | "rechazada: repetición" | |
| P8 | Integridad | Pegar trama con un dígito cambiado | "rechazada: HMAC inválido" | |
| P9 | Interconexión app↔app | Presionar "Atender" (opcional: segundo dispositivo/emulador con otra cuenta) | Evento en Familia → Actividad y en `eventos`; el otro dispositivo recibe la notificación con el nombre | |
| P10 | Rol observador | Observador intenta controlar | Botones deshabilitados | |
| P11 | Reconexión | Modo avión 20 s y volver | "Reconectando" → "En línea" sin reiniciar la app | |
| P12 | Buffer ESP32 | Escribir `NETOFF` en el monitor serial de Wokwi, esperar 30 s y escribir `NETON` | Monitor serial: "[BUF] guardada" y luego "Buffer sincronizado" | |
| P13 | Offline app | Modo avión, recibir/guardar datos | "Pendientes" y luego "Sincronizados" | |
| P14 | Comando en cola | Sin red, enviar "Silenciar" y reconectar | Se envía al reconectar (si < 60 s) | |
| P15 | Latencia | Botón Ping | ACK con latencia en ms | |
| P16 | Compatibilidad | Instalar en teléfono y emulador con distinta versión | Funciona en ambos (Ajustes muestra API y arquitectura) | |

**Resultado de la compilación (03-12-2026):** `assembleDebug`, `assembleRelease` (con R8) y `lint` exitosos; `FrameCodecTest`: **7/7 pruebas aprobadas**.

Errores corregidos durante el desarrollo:
- Ruta del SDK mal escapada en `local.properties` (lint `PropertyEscape`).
- Lint: faltaba manejar `NoCredentialException` (teléfono sin cuenta Google) y el ícono monocromo de Android 13+.
- El token de Firebase no reflejaba la verificación de correo hasta renovarlo: se fuerza `getIdToken(true)`.

---

## 4. Integración y comunicación serial (3.1.1 – 3.1.3)

### 4.1 Envío seguro e integridad (3.1.1.16, 3.1.1.17)
Ver sección 2.2. El mismo vector de prueba se usa en el ESP32 (mbedTLS) y en Kotlin (`javax.crypto`), lo que garantiza que ambos codifican y verifican igual. Cualquier cambio en un byte produce un HMAC distinto y la trama se descarta.

### 4.2 Reconexión automática (3.1.1.18)
- **App:** HiveMQ `automaticReconnect` con espera exponencial 1 s → 30 s; al reconectar se re-suscribe y vacía la cola. Firestore reconecta solo.
- **ESP32:** `ensureWifi()` (cada 10 s) y `ensureMqtt()` (cada 5 s) en el `loop()`; publica `ONLINE` retenido al volver. Last Will `OFFLINE` informa a las apps si el nodo se cae.

### 4.3 Almacenamiento temporal (3.1.1.19, 3.1.2.22)

| Dónde | Mecanismo | Capacidad | Al reconectar |
|---|---|---|---|
| ESP32 | Buffer circular en RAM de 60 lecturas (~20 bytes c/u ≈ 1,2 KB de 320 KB) | ≈ 5 min a 5 s / 30 min a 30 s | Publica `TELB` con hora original |
| App – datos | Caché persistente de Firestore (50 MB, en disco) | Miles de lecturas | Sincroniza sola; la app muestra "Pendientes / Sincronizados" |
| App – comandos | Cola en memoria (máx. 20) | 20 comandos | Envía los de menos de 60 s (los antiguos se descartan por seguridad) |

Mejora posible: guardar el buffer del ESP32 en flash (LittleFS) para sobrevivir reinicios.

### 4.4 Comunicación serial (3.1.2.20, 3.1.2.21, 3.1.3.23, 3.1.3.24)

| Criterio | Implementación |
|---|---|
| App **envía** instrucciones | Botones de Control → trama `GH1…EXT_ON…` → MQTT `cmd` (visible como TX en el monitor serial de la app) |
| App **recibe** | Tramas `TEL`, `ACK`, `EVT` → verificadas y mostradas como RX |
| Microcontrolador **envía** | `sendFrame()` publica por MQTT **e imprime por UART** (`[TX] ...`) |
| Microcontrolador **recibe** | `handleFrame()` acepta tramas por **MQTT y por UART** (`[RX MQTT]`, `[RX UART]`); con `USE_BT_SERIAL=1` también por Bluetooth SPP |

### 4.5 Consumo de energía (3.1.3.25) – *estimaciones*

| Componente | Consumo típico | Optimización aplicada |
|---|---|---|
| ESP32 WiFi transmitiendo | 160–260 mA (picos) | Mensajes cortos (≈200 B) |
| ESP32 WiFi conectado en *modem-sleep* | 20–30 mA | `WiFi.setSleep(true)` |
| MQ2 (calefactor) | ≈150 mA a 5 V | Debe estar siempre encendido (seguridad); por eso el nodo va enchufado a la red eléctrica |
| DHT22 | 1–1,5 mA midiendo | Lectura cada 1 s (podría ser cada 5 s) |
| Teléfono | Conexión MQTT persistente: ≈1–2 %/h *estimación* | *Push* en vez de polling; keep-alive 30 s; Firestore con listeners; modo ahorro reduce mensajes ×6 |

Con modo ahorro (30 s) el ESP32 envía 120 mensajes/h en vez de 720 (−83 % de transmisiones), y el teléfono procesa y guarda 6 veces menos datos. Las alarmas se envían **siempre de inmediato** aunque esté en modo ahorro. Para un nodo a batería habría que reemplazar el MQ2 por un sensor de bajo consumo y usar *deep sleep*.

---

## 5. Seguridad de la conexión y continuidad (3.1.4)

### 5.1 Protección de datos personales (3.1.4.27)
- Datos personales tratados: **nombre y correo** de los miembros. No se recolecta ubicación, contactos ni imágenes.
- El PIR/presencia del proyecto original no se incluye en esta app (podía revelar si la casa está vacía).
- Transporte cifrado (TLS); en reposo cifrado por Google Cloud; acceso solo a miembros (reglas).
- Notificaciones con visibilidad privada en pantalla bloqueada; `allowBackup=false`.
- Contraseña nunca se guarda en el teléfono ni en estado persistente de la UI.
- Alineado con la Ley 19.628 (Chile) sobre protección de la vida privada.

### 5.2 Plan de contingencia y continuidad operativa (3.1.4.28)

| Falla | Detección | Respuesta automática | Acción del usuario |
|---|---|---|---|
| Teléfono sin internet | Insignia "Sin conexión" | Caché local, cola de comandos, reconexión | Ninguna |
| Broker caído | MQTT desconectado en app y nodo | Reintentos; **el nodo sigue protegiendo solo** (extractor + buzzer locales) | Botón físico de silencio |
| Nodo sin WiFi | Last Will `OFFLINE` / "sin señal" a los 15 s | Buffer de 60 lecturas en el ESP32 | Revisar el nodo |
| Firebase no disponible | Escrituras "Pendientes" | Caché offline de Firestore | Ninguna |
| Clave HMAC comprometida | Tramas rechazadas / auditoría | — | Cambiar `HMAC_KEY` en firmware y app |
| Corte de luz | Nodo `OFFLINE` | — | Detector de gas autónomo a batería recomendado |

**Prioridad:** la seguridad de las personas **no depende** de la app ni de internet.

### 5.3 Compatibilidad (3.1.4.29)
- `minSdk 24` (Android 7.0) → `targetSdk 36` (Android 16): cubre ~98 % de los dispositivos activos.
- Código 100 % Kotlin; las pocas librerías nativas de AndroidX vienen compiladas para las 4 arquitecturas (verificado en el APK: arm64-v8a, armeabi-v7a, x86 y x86_64) → funciona en teléfonos y emuladores.
- `coreLibraryDesugaring` para APIs de Java 8+ en Android antiguos.
- Permisos condicionados por versión (notificaciones solo se piden en 13+); ícono adaptativo (8+) con alternativa para 7.x.
- Probado en: Android 16 – Xiaomi POCO X6 Pro (HyperOS). Opcional: emulador de Android Studio (API __).

## 6. Mejoras futuras
Provisionamiento de credenciales por BLE, broker con ACL por usuario, Firebase Cloud Messaging para alarmas con la app cerrada, OTA y Secure Boot en el ESP32, integración con Raspberry Pi (Unidad 4).
