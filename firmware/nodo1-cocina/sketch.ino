/*
 * Guardián del Hogar – Nodo 1 Cocina (ESP32)
 * TI3042 Aplicaciones Móviles para IoT – INACAP
 * Joaquín Valenzuela · Constanza Lagos
 *
 * Sensores : MQ2 / sensor de gas (GPIO34, ADC1), DHT22 (GPIO15), pulsador silenciar (GPIO4)
 * Actuadores: relé extractor (GPIO26), LED rojo (GPIO27), buzzer (GPIO25)
 *
 * Comunicación:
 *  - Protocolo de tramas serial firmadas:  GH1|origen|seq|CMD|payload|hmac
 *    (HMAC-SHA256 truncado a 16 hex, contador anti-repetición por origen)
 *  - Transporte 1: UART (monitor serial de Wokwi) – todas las tramas se imprimen y se aceptan por UART.
 *  - Transporte 2: MQTT sobre TLS (puerto 8883) hacia las apps Android.
 *  - Transporte 3 (hardware físico): Bluetooth SPP (BluetoothSerial) activando USE_BT_SERIAL.
 *
 * Seguridad funcional: la protección contra gas es LOCAL y autónoma. Funciona sin red.
 * ER03: prealarma (LED parpadeante desde GAS_WARN) y detección de falla del DHT22 (campo "dht").
 * Nunca se acepta apagar el extractor durante una emergencia de gas.
 */

#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <PubSubClient.h>
#include <DHTesp.h>
#include <time.h>
#include "mbedtls/md.h"
#include "secrets.h"

// ------------------------------------------------------------------ Configuración
#define USE_BT_SERIAL 0          // 1 = habilitar Bluetooth SPP en un ESP32 físico (Wokwi no lo emula)
#if USE_BT_SERIAL
#include "BluetoothSerial.h"
BluetoothSerial SerialBT;
#endif

const int PIN_GAS    = 34;   // ADC1 (ADC2 no funciona con WiFi activo)
const int PIN_DHT    = 15;
const int PIN_RELAY  = 26;
const int PIN_LED    = 27;
const int PIN_BUZZER = 25;
const int PIN_BUTTON = 4;

const int   GAS_ALARM_ON   = 2000;   // umbral ADC (0-4095) para entrar en emergencia
const int   GAS_ALARM_OFF  = 1700;   // histéresis para salir
const int   GAS_WARN       = 1500;   // prealarma: LED parpadea antes de la emergencia (ER03)
const int   DHT_MAX_FAILS  = 3;      // lecturas fallidas seguidas para declarar falla del DHT22
const float TEMP_EXT_ON    = 40.0;   // extractor automático por temperatura
const unsigned long MQTT_RETRY_MS = 5000;

const char* PROTO = "GH1";

// ------------------------------------------------------------------ Estado
WiFiClientSecure tlsClient;
PubSubClient mqtt(tlsClient);
DHTesp dht;

char nodeId[20];               // "nodo1-xxxxxx" (cambia en cada arranque => anti-replay en la app)
uint32_t txSeq = 0;
unsigned long intervalMs = 5000;
unsigned long lastReport = 0, lastMqttTry = 0, lastWifiTry = 0;

bool netEnabled = true;        // NETOFF/NETON por UART simula pérdida de red (pruebas)
bool gasAlarm = false;
bool gasWarn = false;          // prealarma (gas sobre GAS_WARN y bajo el umbral de emergencia)
bool dhtOk = true;             // false tras DHT_MAX_FAILS lecturas fallidas seguidas
int  dhtFails = 0;
bool dhtSimFail = false;       // DHTOFF/DHTON por UART simula una falla del sensor (pruebas)
bool extractorOn = false;
bool extractorManual = false;  // forzado por la app
bool buzzerMuted = false;
bool lastButton = HIGH;
int  gasRaw = 0;
float tempC = NAN, hum = NAN;

// Anti-replay: último seq aceptado por cada origen
struct SeenSrc { char src[24]; uint64_t seq; };
SeenSrc seen[8];

// Buffer circular de lecturas cuando no hay conexión (almacenamiento temporal)
struct Reading { uint32_t seq; uint32_t ts; int gas; float t; float h; bool ext; bool alarm; };
const int BUF_SIZE = 60;       // 60 lecturas ≈ 5 min a 5 s
Reading buf[BUF_SIZE];
int bufHead = 0, bufCount = 0;

String topicTel, topicCmd, topicAck, topicState;

// ------------------------------------------------------------------ Utilidades
uint32_t nowEpoch() {
  time_t t = time(nullptr);
  return (t > 1700000000) ? (uint32_t)t : 0;   // 0 = hora aún no sincronizada
}

String hmacHex(const String& msg) {
  byte out[32];
  mbedtls_md_context_t ctx;
  mbedtls_md_init(&ctx);
  mbedtls_md_setup(&ctx, mbedtls_md_info_from_type(MBEDTLS_MD_SHA256), 1);
  mbedtls_md_hmac_starts(&ctx, (const unsigned char*)HMAC_KEY, strlen(HMAC_KEY));
  mbedtls_md_hmac_update(&ctx, (const unsigned char*)msg.c_str(), msg.length());
  mbedtls_md_hmac_finish(&ctx, out);
  mbedtls_md_free(&ctx);
  char hex[17];
  for (int i = 0; i < 8; i++) sprintf(hex + i * 2, "%02x", out[i]);
  hex[16] = 0;
  return String(hex);
}

String buildFrame(const char* cmd, const String& payload, uint32_t seq) {
  String body = String(PROTO) + "|" + nodeId + "|" + String(seq) + "|" + cmd + "|" + payload;
  return body + "|" + hmacHex(body);
}

// Comparación en tiempo constante (evita ataques de temporización)
bool safeEquals(const String& a, const String& b) {
  if (a.length() != b.length()) return false;
  uint8_t r = 0;
  for (unsigned int i = 0; i < a.length(); i++) r |= a[i] ^ b[i];
  return r == 0;
}

void sendFrame(const String& topic, const String& frame) {
  Serial.print("[TX] ");
  Serial.println(frame);
#if USE_BT_SERIAL
  SerialBT.println(frame);
#endif
  if (mqtt.connected()) mqtt.publish(topic.c_str(), frame.c_str());
}

String telemetryJson(const Reading& r) {
  char json[200];
  snprintf(json, sizeof(json),
           "{\"gas\":%d,\"t\":%.1f,\"h\":%.1f,\"ext\":%d,\"alarm\":%d,\"warn\":%d,\"dht\":%d,\"buz\":%d,\"int\":%lu,\"ts\":%lu,\"rssi\":%d}",
           r.gas, isnan(r.t) ? -99.0 : r.t, isnan(r.h) ? -1.0 : r.h, r.ext ? 1 : 0, r.alarm ? 1 : 0,
           (!r.alarm && r.gas >= GAS_WARN) ? 1 : 0, dhtOk ? 1 : 0, buzzerMuted ? 0 : 1, intervalMs / 1000, (unsigned long)r.ts, WiFi.isConnected() ? WiFi.RSSI() : 0);
  return String(json);
}

void sendAck(uint64_t ref, bool ok, const char* msg) {
  char json[120];
  snprintf(json, sizeof(json), "{\"ref\":%llu,\"ok\":%d,\"msg\":\"%s\"}", ref, ok ? 1 : 0, msg);
  sendFrame(topicAck, buildFrame("ACK", json, ++txSeq));
}

// ------------------------------------------------------------------ Lógica de actuadores
void applyOutputs() {
  bool tempHigh = !isnan(tempC) && tempC >= TEMP_EXT_ON;
  bool wantExt = gasAlarm || tempHigh || extractorManual;
  extractorOn = wantExt;
  digitalWrite(PIN_RELAY, extractorOn ? HIGH : LOW);
  if (gasAlarm) digitalWrite(PIN_LED, HIGH);
  else if (!gasWarn) digitalWrite(PIN_LED, LOW);   // en prealarma el parpadeo lo maneja loop()
  if (gasAlarm && !buzzerMuted) tone(PIN_BUZZER, 2000);
  else noTone(PIN_BUZZER);
}

void readSensors() {
  gasRaw = analogRead(PIN_GAS);
  TempAndHumidity th = dht.getTempAndHumidity();
  if (!dhtSimFail && dht.getStatus() == 0) {
    tempC = th.temperature; hum = th.humidity;
    dhtFails = 0;
    if (!dhtOk) { dhtOk = true; Serial.println("[DHT] sensor recuperado"); lastReport = 0; }
  } else if (++dhtFails >= DHT_MAX_FAILS && dhtOk) {
    dhtOk = false;
    tempC = NAN; hum = NAN;              // no usar valores viejos para decidir el extractor
    Serial.println("[DHT] falla del sensor de temperatura/humedad: revisar conexión");
    lastReport = 0;
  }

  bool prev = gasAlarm;
  if (!gasAlarm && gasRaw >= GAS_ALARM_ON) gasAlarm = true;
  if (gasAlarm && gasRaw <= GAS_ALARM_OFF) gasAlarm = false;
  if (gasAlarm && !prev) { buzzerMuted = false; Serial.println("!! EMERGENCIA DE GAS: extractor ON, alarma ON"); }
  if (!gasAlarm && prev) Serial.println("Gas normalizado");
  bool prevWarn = gasWarn;
  gasWarn = !gasAlarm && gasRaw >= GAS_WARN;
  if (gasWarn && !prevWarn) { Serial.println("[PRE] gas elevado: prealarma (LED parpadeando)"); lastReport = 0; }
  if (!gasWarn && prevWarn && !gasAlarm) Serial.println("[PRE] prealarma terminada");
  applyOutputs();
  if (gasAlarm != prev) lastReport = 0;    // reportar de inmediato ante cambio
}

// ------------------------------------------------------------------ Procesamiento de comandos
bool checkReplay(const String& src, uint64_t seq) {
  int freeSlot = -1;
  for (int i = 0; i < 8; i++) {
    if (seen[i].src[0] == 0) { if (freeSlot < 0) freeSlot = i; continue; }
    if (src == seen[i].src) {
      if (seq <= seen[i].seq) return false;
      seen[i].seq = seq;
      return true;
    }
  }
  if (freeSlot < 0) freeSlot = (int)(seq % 8);   // tabla llena: reemplaza
  strncpy(seen[freeSlot].src, src.c_str(), sizeof(seen[freeSlot].src) - 1);
  seen[freeSlot].src[sizeof(seen[freeSlot].src) - 1] = 0;
  seen[freeSlot].seq = seq;
  return true;
}

void handleFrame(String frame, const char* via) {
  frame.trim();
  if (frame.length() == 0 || frame.length() > 300) { Serial.println("[RX] rechazada: longitud inválida"); return; }
  Serial.printf("[RX %s] %s\n", via, frame.c_str());

  // Comandos de servicio local (solo lectura) por UART
  if (strcmp(via, "UART") == 0) {
    if (frame == "STATUS") { Serial.println(telemetryJson({txSeq, nowEpoch(), gasRaw, tempC, hum, extractorOn, gasAlarm})); return; }
    if (frame == "HELP") { Serial.println("STATUS | NETOFF | NETON | DHTOFF | DHTON | HELP | tramas firmadas GH1|src|seq|CMD|payload|hmac"); return; }
    if (frame == "NETOFF") { netEnabled = false; mqtt.publish(topicState.c_str(), "OFFLINE", true); mqtt.disconnect(); Serial.println("Red deshabilitada (prueba de buffer offline)"); return; }
    if (frame == "DHTOFF") { dhtSimFail = true; Serial.println("Simulando falla del DHT22"); return; }
    if (frame == "DHTON") { dhtSimFail = false; Serial.println("DHT22 vuelve a leer normalmente"); return; }
    if (frame == "NETON") { netEnabled = true; lastMqttTry = 0; Serial.println("Red habilitada, reconectando..."); return; }
  }

  // Separar en 6 campos
  String f[6];
  int start = 0;
  for (int i = 0; i < 6; i++) {
    int sep = (i < 5) ? frame.indexOf('|', start) : frame.length();
    if (sep < 0) { Serial.println("[RX] rechazada: formato"); return; }
    f[i] = frame.substring(start, sep);
    start = sep + 1;
  }
  if (f[0] != PROTO) { Serial.println("[RX] rechazada: versión"); return; }
  if (f[1].startsWith("nodo")) return;                       // eco propio
  String body = f[0] + "|" + f[1] + "|" + f[2] + "|" + f[3] + "|" + f[4];
  if (!safeEquals(hmacHex(body), f[5])) { Serial.println("[RX] rechazada: HMAC inválido"); return; }

  uint64_t seq = strtoull(f[2].c_str(), nullptr, 10);
  // Frescura: el seq de las apps es epoch en ms; rechaza tramas con más de 120 s de diferencia
  uint32_t now = nowEpoch();
  if (now > 0 && seq > 1000000000000ULL) {
    long long diff = (long long)(seq / 1000ULL) - (long long)now;
    if (diff > 120 || diff < -120) { Serial.println("[RX] rechazada: trama vencida"); sendAck(seq, false, "trama vencida"); return; }
  }
  if (!checkReplay(f[1], seq)) { Serial.println("[RX] rechazada: repetición (replay)"); return; }

  const String& cmd = f[3];
  if (cmd == "EXT_ON") {
    extractorManual = true; applyOutputs(); sendAck(seq, true, "extractor encendido");
  } else if (cmd == "EXT_OFF") {
    if (gasAlarm) { sendAck(seq, false, "rechazado: emergencia de gas activa"); }
    else { extractorManual = false; applyOutputs(); sendAck(seq, true, extractorOn ? "manual off (auto por temperatura)" : "extractor apagado"); }
  } else if (cmd == "BUZ_MUTE") {
    buzzerMuted = true; applyOutputs(); sendAck(seq, true, "alarma sonora silenciada");
  } else if (cmd == "INTERVAL") {
    long s = f[4].toInt();
    if (s < 2 || s > 300) { sendAck(seq, false, "intervalo fuera de rango (2-300)"); }
    else { intervalMs = s * 1000UL; sendAck(seq, true, "intervalo actualizado"); lastReport = 0; }
  } else if (cmd == "PING") {
    sendAck(seq, true, "pong");
  } else {
    sendAck(seq, false, "comando no permitido");          // lista blanca
  }
}

void mqttCallback(char* topic, byte* payload, unsigned int len) {
  if (len > 300) return;
  String s;
  s.reserve(len);
  for (unsigned int i = 0; i < len; i++) s += (char)payload[i];
  handleFrame(s, "MQTT");
}

// ------------------------------------------------------------------ Conectividad con reconexión
void ensureWifi() {
  if (WiFi.status() == WL_CONNECTED) return;
  if (millis() - lastWifiTry < 10000 && lastWifiTry != 0) return;
  lastWifiTry = millis();
  Serial.println("WiFi: conectando...");
  WiFi.begin(WIFI_SSID, WIFI_PASS, 6);
}

void ensureMqtt() {
  if (!netEnabled || WiFi.status() != WL_CONNECTED || mqtt.connected()) return;
  if (millis() - lastMqttTry < MQTT_RETRY_MS && lastMqttTry != 0) return;
  lastMqttTry = millis();
  Serial.printf("MQTT: conectando a %s:%d (TLS)...\n", MQTT_HOST, MQTT_PORT);
  String clientId = String(nodeId);
  bool ok = (strlen(MQTT_USER) > 0)
    ? mqtt.connect(clientId.c_str(), MQTT_USER, MQTT_PASS, topicState.c_str(), 1, true, "OFFLINE")
    : mqtt.connect(clientId.c_str(), topicState.c_str(), 1, true, "OFFLINE");
  if (ok) {
    Serial.println("MQTT: conectado");
    mqtt.subscribe(topicCmd.c_str(), 1);
    mqtt.publish(topicState.c_str(), "ONLINE", true);
    // Vaciar buffer de lecturas guardadas sin conexión
    int sent = 0;
    while (bufCount > 0 && mqtt.connected()) {
      int idx = (bufHead - bufCount + BUF_SIZE) % BUF_SIZE;
      sendFrame(topicTel, buildFrame("TELB", telemetryJson(buf[idx]), buf[idx].seq));
      bufCount--; sent++;
      mqtt.loop();
      delay(20);
    }
    if (sent) Serial.printf("Buffer sincronizado: %d lecturas enviadas\n", sent);
  } else {
    Serial.printf("MQTT: fallo rc=%d, reintento en %lus\n", mqtt.state(), MQTT_RETRY_MS / 1000);
  }
}

void report() {
  Reading r = { ++txSeq, nowEpoch(), gasRaw, tempC, hum, extractorOn, gasAlarm };
  if (mqtt.connected()) {
    sendFrame(topicTel, buildFrame("TEL", telemetryJson(r), r.seq));
  } else {
    buf[bufHead] = r;
    bufHead = (bufHead + 1) % BUF_SIZE;
    if (bufCount < BUF_SIZE) bufCount++;
    Serial.printf("[BUF] sin conexión, lectura guardada (%d/%d)\n", bufCount, BUF_SIZE);
  }
}

// ------------------------------------------------------------------ setup / loop
void setup() {
  Serial.begin(115200);
  pinMode(PIN_RELAY, OUTPUT);
  pinMode(PIN_LED, OUTPUT);
  pinMode(PIN_BUZZER, OUTPUT);
  pinMode(PIN_BUTTON, INPUT_PULLUP);
  analogReadResolution(12);
  dht.setup(PIN_DHT, DHTesp::DHT22);

  snprintf(nodeId, sizeof(nodeId), "nodo1-%06lx", (unsigned long)(esp_random() & 0xFFFFFF));
  String base = String("gh/") + HOME_ID + "/";
  topicTel = base + "telemetria";
  topicCmd = base + "cmd";
  topicAck = base + "ack";
  topicState = base + "estado";

  Serial.printf("\nGuardián del Hogar – %s\n", nodeId);
  WiFi.mode(WIFI_STA);
  WiFi.setSleep(true);                       // modem-sleep: ahorro de energía entre transmisiones
  ensureWifi();
  configTime(-3 * 3600, 0, "pool.ntp.org", "time.google.com");

#if VERIFY_CA
  tlsClient.setCACert(ROOT_CA);
#else
  tlsClient.setInsecure();                   // Cifra el canal; ver informe (limitación en simulación)
#endif
  mqtt.setServer(MQTT_HOST, MQTT_PORT);
  mqtt.setCallback(mqttCallback);
  mqtt.setBufferSize(512);
  mqtt.setKeepAlive(30);

#if USE_BT_SERIAL
  SerialBT.begin("GuardianHogar-Nodo1");
#endif
  readSensors();
}

void loop() {
  ensureWifi();
  ensureMqtt();
  mqtt.loop();

  // Pulsador local: silenciar alarma sonora
  bool b = digitalRead(PIN_BUTTON);
  if (lastButton == HIGH && b == LOW) { buzzerMuted = true; applyOutputs(); Serial.println("Pulsador: alarma silenciada"); }
  lastButton = b;

  // Entrada UART (monitor serial)
  if (Serial.available()) handleFrame(Serial.readStringUntil('\n'), "UART");
#if USE_BT_SERIAL
  if (SerialBT.available()) handleFrame(SerialBT.readStringUntil('\n'), "BT");
#endif

  // Prealarma: LED parpadea (400 ms) sin bloquear el loop
  if (gasWarn && !gasAlarm) digitalWrite(PIN_LED, (millis() / 400) % 2 ? HIGH : LOW);

  static unsigned long lastRead = 0;
  if (millis() - lastRead >= 1000) { lastRead = millis(); readSensors(); }

  if (lastReport == 0 || millis() - lastReport >= intervalMs) {
    lastReport = millis();
    report();
  }
  delay(10);
}
