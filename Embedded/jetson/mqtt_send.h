#ifndef MQTT_SEND_H
#define MQTT_SEND_H

#include "MQTTClient.h"

#define MQTT_ADDRESS    "tcp://70.12.245.102:1883"
#define MQTT_CLIENTID   "jetson"
#define MQTT_TOPIC_SEND "response"
#define MQTT_TOPIC_RESPONSE "send"
#define MQTT_QOS        1
#define MQTT_TIMEOUT    10000

typedef MQTTClient mqtt_client_t;

mqtt_client_t mqtt_connect_with_response();
void mqtt_disconnect(mqtt_client_t* client);
int mqtt_send_file(mqtt_client_t client, const char* filepath);

#endif
