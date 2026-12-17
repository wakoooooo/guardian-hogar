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


## Funcionalidades

**Novedades ER03 (rama `er03`):**

- Pantalla principal con un **canario en pixel art** que reacciona a los sensores: tranquilo, inquieto (prealarma), asustado (gas), calor, frío, humedad, extractor encendido, falla del sensor y dormido (nodo sin señal). Se puede acariciar.
- Interfaz simplificada en 4 pestañas (Inicio, Mi casa, Historial, Familia) con lenguaje cotidiano; lo técnico pasa a **Ajustes > Modo técnico**.
- Bienvenida de 3 pasos, vibración en alarmas, tipografía Atkinson Hyperlegible y respeto de la opción "quitar animaciones".
- Firmware: **prealarma** (LED parpadeando desde 1500) y **detección de falla del DHT22** (comandos de prueba `DHTOFF` / `DHTON`).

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

![Arquitectura del sistema](arquitectura/arquitectura.png)

Protocolo de tramas seriales firmadas: `GH1|origen|seq|CMD|payload|hmac`, donde `hmac` es HMAC-SHA256 (16 hex) sobre el resto de la trama y `seq` es creciente por origen (anti-repetición; las tramas de la app vencen a los 120 s).

---

## Estructura

```
app/                      Aplicación Android (Kotlin)
firmware/nodo1-cocina/    Firmware ESP32 + circuito Wokwi
arquitectura/             Diagrama de arquitectura (PNG y SVG)
firestore.rules           Reglas de seguridad de Firestore
```

## Seguridad (resumen ISO/IEC 27400)

TLS en todas las conexiones · HMAC-SHA256 por trama · anti-repetición · lista blanca de comandos · autenticación Firebase + verificación de correo · control de acceso por roles en el servidor · auditoría inmutable · secretos fuera del repositorio · sin tráfico HTTP plano · sin respaldo en la nube de datos de la app · protección contra gas autónoma en el nodo.
