#pragma once
#ifndef MQTT_UTILS_H
#define MQTT_UTILS_H

#include <stddef.h>

// 클라이언트 ID를 "pi"로 변경
#define MQTT_ADDRESS   "tcp://70.12.245.102:1883"
#define MQTT_CLIENTID  "pi"
#define MQTT_TOPIC     "send" 
#define MQTT_QOS       1
#define MQTT_TIMEOUT   10000L

typedef struct MQTTClient_* mqtt_client_t;

mqtt_client_t mqtt_connect();
void mqtt_disconnect(mqtt_client_t* client);
int mqtt_send_file(mqtt_client_t client, const char* filepath);

#endif
