#include <stdio.h>
#include <stdlib.h>
#include <signal.h>
#include <unistd.h>
#include "mqtt_send.h"
#include "mqtt_response.h"

// ===== MQTT 기본값 (환경변수로 덮어쓰기 가능) =====
#ifndef MQTT_HOST_DEF
#define MQTT_HOST_DEF "70.12.245.102"
#endif
#ifndef MQTT_PORT_DEF
#define MQTT_PORT_DEF 1883
#endif
#ifndef MQTT_SUB_TOPIC_DEF
#define MQTT_SUB_TOPIC_DEF "send"   // ← 브로커에서 Jetson으로 들어오는 채널
#endif

static const char* get_env_str(const char* key, const char* defv) {
    const char* v = getenv(key);
    return (v && *v) ? v : defv;
}
static int get_env_int(const char* key, int defv) {
    const char* v = getenv(key);
    return (v && *v) ? atoi(v) : defv;
}
static const char* MQTT_HOST()      { return get_env_str("MQTT_HOST",      MQTT_HOST_DEF); }
static int         MQTT_PORT()      { return get_env_int("MQTT_PORT",      MQTT_PORT_DEF); }
static const char* MQTT_SUB_TOPIC() { return get_env_str("MQTT_SUB_TOPIC", MQTT_SUB_TOPIC_DEF); }

volatile sig_atomic_t stop_flag = 0;
static void sig_handler(int signum) { (void)signum; stop_flag = 1; }

int main(void) {
    signal(SIGINT, sig_handler);

    const char* host = MQTT_HOST();
    int         port = MQTT_PORT();
    const char* topic= MQTT_SUB_TOPIC();

    mqtt_client_t client = mqtt_connect_with_response(host, port, topic);
    if (!client) {
        fprintf(stderr, "Failed to connect/subscribe to MQTT broker\n");
        return 1;
    }

    printf("[MQTT][SUB] Listening on %s:%d topic='%s'\n", host, port, topic);
    printf("Running... Press Ctrl+C to exit.\n");

    while (!stop_flag) {
        // Paho C 동기 클라이언트는 내부 스레드가 콜백을 호출하므로 여기선 가볍게 sleep만 해도 됩니다.
        // (원한다면 주기 로그/헬스체크 추가 가능)
        sleep(1);
    }

    mqtt_disconnect(&client);
    printf("Program terminated\n");
    return 0;
}

