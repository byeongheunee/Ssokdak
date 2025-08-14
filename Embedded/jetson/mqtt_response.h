#ifndef MQTT_RESPONSE_H
#define MQTT_RESPONSE_H

#include "MQTTClient.h"

#ifdef __cplusplus
extern "C" {
#endif

// Paho C의 핸들을 그대로 사용
typedef MQTTClient mqtt_client_t;

// 브로커 연결 + 구독 (자동 재연결/재구독 포함)
mqtt_client_t mqtt_connect_with_response(const char* host, int port, const char* sub_topic);

// 연결 종료
void mqtt_disconnect(mqtt_client_t* client);

#ifdef __cplusplus
}
#endif

#endif // MQTT_RESPONSE_H

