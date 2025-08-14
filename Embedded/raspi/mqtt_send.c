#include "mqtt_send.h"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <openssl/bio.h>
#include <openssl/evp.h>
#include "MQTTClient.h"

// Base64 인코딩 함수
static char* base64_encode(const unsigned char* buffer, size_t length) {
    BIO* bio, * b64;
    char* b64ptr = NULL;
    char* result = NULL;

    b64 = BIO_new(BIO_f_base64());
    bio = BIO_new(BIO_s_mem());
    bio = BIO_push(b64, bio);

    BIO_set_flags(bio, BIO_FLAGS_BASE64_NO_NL);
    BIO_write(bio, buffer, (int)length);
    BIO_flush(bio);

    long mem_len = BIO_get_mem_data(bio, &b64ptr);
    if (mem_len > 0 && b64ptr) {
        result = (char*)malloc(mem_len + 1);
        if (result) {
            memcpy(result, b64ptr, mem_len);
            result[mem_len] = '\0';
        }
    }

    BIO_free_all(bio);
    return result;
}

// 파일 존재 여부 확인
static int file_exists(const char* filename) {
    struct stat buffer;
    return (stat(filename, &buffer) == 0);
}

// 파일 읽기
static unsigned char* read_file(const char* filename, size_t* size) {
    FILE* fp = fopen(filename, "rb");
    if (!fp) return NULL;
    fseek(fp, 0, SEEK_END);
    long filesize = ftell(fp);
    rewind(fp);
    if (filesize <= 0) {
        fclose(fp);
        return NULL;
    }
    unsigned char* buffer = (unsigned char*)malloc(filesize);
    if (!buffer) {
        fclose(fp);
        return NULL;
    }
    size_t read_size = fread(buffer, 1, filesize, fp);
    fclose(fp);
    if (read_size != (size_t)filesize) {
        free(buffer);
        return NULL;
    }
    *size = (size_t)filesize;
    return buffer;
}

// MQTT 연결 함수
mqtt_client_t mqtt_connect() {
    MQTTClient client;
    MQTTClient_connectOptions conn_opts = MQTTClient_connectOptions_initializer;

    MQTTClient_create(&client, MQTT_ADDRESS, MQTT_CLIENTID, MQTTCLIENT_PERSISTENCE_NONE, NULL);
    conn_opts.keepAliveInterval = 20;
    conn_opts.cleansession = 1;

    int rc = MQTTClient_connect(client, &conn_opts);
    if (rc != MQTTCLIENT_SUCCESS) {
        printf("MQTT connection failed: code %d\n", rc);
        MQTTClient_destroy((void**)&client);  // 캐스팅 추가
        return NULL;
    }
    printf("Connected to MQTT broker\n");
    return client;
}

// MQTT 연결 해제 함수
void mqtt_disconnect(mqtt_client_t* client) {
    if (client == NULL || *client == NULL) return;

    MQTTClient_disconnect(*client, 10000);
    MQTTClient_destroy((void**)client);  // 캐스팅 추가
    *client = NULL;
}

// MQTT 파일 전송 함수
int mqtt_send_file(mqtt_client_t client, const char* filepath) {
    if (!file_exists(filepath)) {
        printf("File not found: %s\n", filepath);
        return -1;
    }

    size_t file_size = 0;
    unsigned char* file_data = read_file(filepath, &file_size);
    if (!file_data) {
        printf("Failed to read file\n");
        return -1;
    }

    char* b64_encoded = base64_encode(file_data, file_size);
    free(file_data);
    if (!b64_encoded) {
        printf("Base64 encoding failed\n");
        return -1;
    }

    // 파일명 추출
    const char* filename = strrchr(filepath, '/');
    filename = filename ? filename + 1 : filepath;

    // "파일명|Base64" 형식 payload 생성
    size_t payload_len = strlen(filename) + 1 + strlen(b64_encoded) + 1;
    char* payload = (char*)malloc(payload_len);
    if (!payload) {
        free(b64_encoded);
        printf("Memory allocation failed\n");
        return -1;
    }

    sprintf(payload, "%s|%s", filename, b64_encoded);

    MQTTClient_message pubmsg = MQTTClient_message_initializer;
    MQTTClient_deliveryToken token;
    pubmsg.payload = payload;
    pubmsg.payloadlen = (int)strlen(payload);
    pubmsg.qos = MQTT_QOS;
    pubmsg.retained = 0;

    int rc = MQTTClient_publishMessage(client, MQTT_TOPIC, &pubmsg, &token);
    if (rc == MQTTCLIENT_SUCCESS) {
        MQTTClient_waitForCompletion(client, token, MQTT_TIMEOUT);
        printf("MQTT message sent: %s\n", filename);
    }
    else {
        printf("MQTT message send failed: code %d\n", rc);
    }

    free(payload);
    free(b64_encoded);
    return rc;
}