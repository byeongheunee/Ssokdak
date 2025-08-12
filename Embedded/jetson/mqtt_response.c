#include "mqtt_response.h"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <time.h>
#include <limits.h>
#include <errno.h>
#include <openssl/bio.h>
#include <openssl/evp.h>

// 저장 경로: 두 곳 모두에 저장
#define OUTPUT_DIR1 "/home/a103/Desktop/S13P11A103/AI/data"
#define OUTPUT_DIR2 "/home/a103/Desktop/S13P11A103/Embedded/records/received"

#define MQTT_QOS 1
#define CLIENT_ID "jetson"

// --- mkdir -p ---
static int ensure_dir_p(const char *path) {
    if (!path || !*path) return -1;
    char tmp[PATH_MAX];
    snprintf(tmp, sizeof(tmp), "%s", path);
    size_t len = strlen(tmp);
    if (len == 0) return -1;
    if (tmp[len - 1] == '/') tmp[len - 1] = '\0';

    for (char *p = tmp + 1; *p; ++p) {
        if (*p == '/') {
            *p = '\0';
            if (mkdir(tmp, 0777) != 0 && errno != EEXIST) return -1;
            *p = '/';
        }
    }
    if (mkdir(tmp, 0777) != 0 && errno != EEXIST) return -1;
    return 0;
}

static unsigned char* base64_decode(const char* b64_str, size_t* out_len) {
    BIO *bio = NULL, *b64 = NULL;
    int decodeLen = (int)strlen(b64_str);
    unsigned char* buffer = (unsigned char*)malloc(decodeLen);
    if (!buffer) return NULL;

    bio = BIO_new_mem_buf((void*)b64_str, -1);
    b64 = BIO_new(BIO_f_base64());
    if (!bio || !b64) { if (bio) BIO_free(bio); if (b64) BIO_free(b64); free(buffer); return NULL; }

    bio = BIO_push(b64, bio);
    BIO_set_flags(bio, BIO_FLAGS_BASE64_NO_NL);
    *out_len = BIO_read(bio, buffer, decodeLen);
    BIO_free_all(bio);
    if (*out_len <= 0) { free(buffer); return NULL; }
    return buffer;
}

static int save_to_base_dir(const char* base_dir,
                            const char* date_str,
                            const char* filename,
                            const unsigned char* data,
                            size_t len)
{
    char date_folder[PATH_MAX];
    char filepath[PATH_MAX];

    snprintf(date_folder, sizeof(date_folder), "%s/%s", base_dir, date_str);
    if (ensure_dir_p(date_folder) != 0) {
        fprintf(stderr, "[MQTT] mkdir -p failed: %s (errno=%d)\n", date_folder, errno);
        return -1;
    }

    snprintf(filepath, sizeof(filepath), "%s/%s", date_folder, filename);
    FILE* fp = fopen(filepath, "wb");
    if (!fp) {
        fprintf(stderr, "[MQTT] fopen failed: %s (errno=%d)\n", filepath, errno);
        return -1;
    }
    size_t w = fwrite(data, 1, len, fp);
    fclose(fp);
    if (w != len) {
        fprintf(stderr, "[MQTT] Partial write: %s (wrote=%zu of %zu)\n", filepath, w, len);
        return -1;
    }
    printf("[MQTT] ✅ Saved: %s\n", filepath);
    return 0;
}

static int message_arrived_callback(void* context, char* topicName, int topicLen, MQTTClient_message* message) {
    (void)context;
    // topicName이 널종료가 아닐 수 있음
    char topic_buf[256] = {0};
    if (topicName) {
        if (topicLen > 0) {
            size_t n = (size_t)((topicLen < 255) ? topicLen : 255);
            memcpy(topic_buf, topicName, n);
            topic_buf[n] = '\0';
        } else {
            snprintf(topic_buf, sizeof(topic_buf), "%s", topicName);
        }
    }

    if (!message || !message->payload) {
        fprintf(stderr, "[MQTT] (cb) empty message on topic '%s'\n", topic_buf);
        MQTTClient_freeMessage(&message);
        MQTTClient_free(topicName);
        return 1;
    }

    const size_t plen = (size_t)message->payloadlen;
    char* payload = (char*)malloc(plen + 1);
    if (!payload) {
        MQTTClient_freeMessage(&message);
        MQTTClient_free(topicName);
        return 1;
    }
    memcpy(payload, message->payload, plen);
    payload[plen] = '\0';

    // 디버그: 앞 120자만 출력
    fprintf(stdout, "[MQTT] ↩ recv topic='%s' bytes=%zu preview=\"%.120s\"\n", topic_buf, plen, payload);

    // payload: "filename|<base64>"
    char* sep = strchr(payload, '|');
    if (!sep) {
        fprintf(stderr, "[MQTT] Invalid payload format (no '|')\n");
        free(payload);
        MQTTClient_freeMessage(&message);
        MQTTClient_free(topicName);
        return 1;
    }

    *sep = '\0';
    char* filename = payload;
    char* b64_data = sep + 1;

    // 날짜 문자열 (YYYYMMDD)
    char date_str[9];
    time_t rawtime = time(NULL);
    struct tm* ti = localtime(&rawtime);
    strftime(date_str, sizeof(date_str), "%Y%m%d", ti);

    // Base64 decode
    size_t decoded_len = 0;
    unsigned char* decoded_data = base64_decode(b64_data, &decoded_len);
    if (decoded_data) {
        (void)save_to_base_dir(OUTPUT_DIR1, date_str, filename, decoded_data, decoded_len);
        (void)save_to_base_dir(OUTPUT_DIR2, date_str, filename, decoded_data, decoded_len);
        free(decoded_data);
    } else {
        fprintf(stderr, "[MQTT] Base64 decode failed for file: %s\n", filename);
    }

    free(payload);
    MQTTClient_freeMessage(&message);
    MQTTClient_free(topicName);
    return 1; // 메시지 사용 완료
}

mqtt_client_t mqtt_connect_with_response(const char* host, int port, const char* sub_topic) {
    MQTTClient client;
    MQTTClient_connectOptions conn_opts = MQTTClient_connectOptions_initializer;

    char address[256];
    snprintf(address, sizeof(address), "tcp://%s:%d", host, port);

    if (MQTTClient_create(&client, address, CLIENT_ID, MQTTCLIENT_PERSISTENCE_NONE, NULL) != MQTTCLIENT_SUCCESS) {
        fprintf(stderr, "[MQTT] create failed: %s\n", address);
        return NULL;
    }

    // context는 필요 없으니 NULL
    MQTTClient_setCallbacks(client, NULL, NULL, message_arrived_callback, NULL);

    conn_opts.keepAliveInterval = 20;
    conn_opts.cleansession = 1;

    int rc = MQTTClient_connect(client, &conn_opts);
    if (rc != MQTTCLIENT_SUCCESS) {
        fprintf(stderr, "[MQTT] connect failed rc=%d (%s)\n", rc, address);
        MQTTClient_destroy(&client);
        return NULL;
    }

    printf("[MQTT] ✅ Connected: %s\n", address);
    rc = MQTTClient_subscribe(client, sub_topic, MQTT_QOS);
    if (rc != MQTTCLIENT_SUCCESS) {
        fprintf(stderr, "[MQTT] subscribe failed rc=%d topic='%s'\n", rc, sub_topic);
        MQTTClient_disconnect(client, 10000);
        MQTTClient_destroy(&client);
        return NULL;
    }
    printf("[MQTT] 📡 Subscribed: topic='%s' qos=%d\n", sub_topic, MQTT_QOS);

    return client;
}

void mqtt_disconnect(mqtt_client_t* client) {
    if (client && *client) {
        MQTTClient_disconnect(*client, 10000);
        MQTTClient_destroy(client);
        *client = NULL;
        printf("[MQTT] Disconnected\n");
    }
}

