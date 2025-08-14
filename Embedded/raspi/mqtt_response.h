// mqtt_response.h
#pragma once
#include <MQTTClient.h>

#ifdef __cplusplus
extern "C" {
#endif

#ifndef MQTT_HOST_DEF
#define MQTT_HOST_DEF "70.12.245.102"
#endif
#ifndef MQTT_PORT_DEF
#define MQTT_PORT_DEF 1883
#endif
#ifndef MQTT_SUB_TOPIC_DEF
#define MQTT_SUB_TOPIC_DEF "response"   // ★ 고정
#endif

typedef MQTTClient mqtt_client_t;

// 연결 + 콜백 세팅 + 기본 토픽(response) 구독
mqtt_client_t mqtt_connect_response(void* user_ctx);

// 종료/정리
void mqtt_disconnect_response(mqtt_client_t client);

#ifdef __cplusplus
}
#endif

