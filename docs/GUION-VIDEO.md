# Guion del video demostrativo (≈ 7–8 min, presenta Joaquín Valenzuela)

**Preparación:** Wokwi corriendo en el PC con el monitor serial visible · teléfono conectado por USB y reflejado en el PC (Android Studio → *Running Devices*) · consola de Firebase abierta en otra pestaña · grabación de pantalla completa con micrófono.
*Opcional:* un emulador de Android Studio con una segunda cuenta (rol observador) para mostrar la interconexión entre dos apps.

| # | Tiempo | Qué mostrar | Qué decir (resumen) | Criterios |
|---|---|---|---|---|
| 1 | 0:00 | README en GitHub | Presentación (nombre, asignatura, dupla). Problema: fugas de gas licuado en hogares, sobre todo en personas que viven solas | 2.1.1.1 |
| 2 | 0:40 | Diagrama de arquitectura (INFORME §2.1) | Dispositivos: ESP32 con sensores y actuadores, app Android, broker MQTT y Firebase. Por qué MQTT sobre TLS: distancia ilimitada vía internet, bajo consumo y conexión estable | 2.1.1.2, 2.1.2.5 |
| 3 | 1:20 | Android Studio: carpetas `data/`, `ui/`, `security/` y `libs.versions.toml` | Herramientas: Kotlin, Compose, Firebase y HiveMQ. Arquitectura MVVM. Por qué Firestore y no SQLite/MySQL: sincroniza en tiempo real y funciona offline | 2.1.1.3, 2.1.3.8 |
| 4 | 2:00 | `docs/mockup.html` en el navegador | Pantallas y navegación por pestañas | 2.1.2.6 |
| 5 | 2:20 | Teléfono: login con Google. Consola: Authentication | Autenticación con Firebase y verificación de correo | 2.1.4.12 |
| 6 | 2:45 | Cerrar sesión → entrar con un correo que **no** está en `miembros` → "Acceso restringido" → volver a tu cuenta. Consola: colección `miembros` y `firestore.rules` | Control de acceso por miembros y roles (admin / observador), aplicado en las reglas del servidor | 2.1.3.10 |
| 7 | 3:20 | Iniciar Wokwi + pestaña Panel actualizándose | Telemetría en tiempo real por MQTT/TLS cada 5 s | 2.1.4.12, 3.1.2.21 |
| 8 | 3:50 | Control → **Ping** (latencia) y **Extractor ON** (el relé cambia en Wokwi) | Comunicación app → microcontrolador con confirmación (ACK) | 3.1.2.20 |
| 9 | 4:15 | Subir el gas en Wokwi → buzzer, LED y relé + notificación y banner rojo en el teléfono | Alarma automática local (funciona sin internet) y aviso remoto | 3.1.3.23 |
| 10 | 4:45 | Durante la alarma: **Extractor OFF** → "rechazado". Monitor serial de la app y de Wokwi (`[RX MQTT]`) | Regla de seguridad en el firmware; comunicación en ambos sentidos | 3.1.2.20, 3.1.3.24 |
| 11 | 5:10 | Banner → **Atender** → Familia → Actividad + colección `eventos` en Firebase. *(Opcional: el emulador recibe "Joaquín está atendiendo…")* | Interconexión entre apps y registro auditable de acciones | 2.1.4 |
| 12 | 5:35 | Copiar la trama `GH1|…` de la línea `[RX MQTT]` del monitor de Wokwi y pegarla en su caja de texto → "repetición"; cambiar un dígito → "HMAC inválido" | Integridad (HMAC-SHA256) y protección anti-repetición | 3.1.1.16, 3.1.1.17, 2.1.4.14 |
| 13 | 6:05 | Modo avión en el teléfono → "Reconectando" → quitarlo → "En línea". Wokwi: `NETOFF`, esperar 20 s, `NETON` → "Buffer sincronizado" | Reconexión automática y almacenamiento temporal en ambos extremos | 3.1.1.18, 3.1.1.19, 3.1.2.22 |
| 14 | 6:40 | Historial (gráfico) + colección `lecturas` en Firestore | Almacenamiento y consulta de datos | 2.1.4.12 |
| 15 | 7:00 | Ajustes: seguridad, modo ahorro y compatibilidad (API y arquitectura) | ISO/IEC 27400, eficiencia energética, compatibilidad desde Android 7 | 3.1.3.25, 3.1.4.29 |
| 16 | 7:25 | Tabla de contingencia (INFORME §5.2) | Plan de continuidad: el ESP32 protege aunque caiga internet o la app | 3.1.4.28 |
| 17 | 7:45 | Cierre | Limitaciones (broker público, Wokwi) y mejoras futuras | 2.1.4.13 |

**Consejos:** deja visible la insignia "En línea" · no muestres en pantalla `local.properties`, `secrets.h` ni `google-services.json` · si un paso falla, sigue grabando y explica la causa (también suma puntos).
