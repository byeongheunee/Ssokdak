#pragma once
#include "MQTTClient.h"

#ifdef __cplusplus
extern "C" {
#endif

typedef MQTTClient mqtt_client_t;

mqtt_client_t mqtt_connect_with_response(const char* host, int port, const char* sub_topic);
void mqtt_disconnect(mqtt_client_t* client);

#ifdef __cplusplus
}
#endif

