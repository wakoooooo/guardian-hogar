// Copia este archivo como "secrets.h" (en Wokwi: + New file -> secrets.h) y reemplaza los valores.
// secrets.h NO se sube a GitHub (.gitignore). Debe coincidir con local.properties de la app Android.
#pragma once

#define WIFI_SSID "Wokwi-GUEST"
#define WIFI_PASS ""

#define MQTT_HOST "broker.hivemq.com"   // o tu cluster HiveMQ Cloud: xxxx.s1.eu.hivemq.cloud
#define MQTT_PORT 8883                  // TLS
#define MQTT_USER ""                    // usuario del broker (vacío en broker público)
#define MQTT_PASS ""

#define HOME_ID  "CAMBIAR_ID_HOGAR"     // identificador aleatorio del hogar (prefijo de tópicos)
#define HMAC_KEY "CAMBIAR_CLAVE_HMAC"   // clave compartida para firmar tramas (32 hex)

#define VERIFY_CA 0                     // 1 = verificar certificado del broker con ROOT_CA
static const char ROOT_CA[] = "";
