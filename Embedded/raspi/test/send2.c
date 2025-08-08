// send.c - 파일명|Base64 형식으로 MQTT 발행 (OpenSSL 3.x 호환)
// gcc -o send send.c -lpaho-mqtt3c -lssl -lcrypto

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <sys/stat.h>

#include <openssl/bio.h>
#include <openssl/evp.h>
#include "MQTTClient.h"

#define ADDRESS     "tcp://70.12.246.34:1883"
#define CLIENTID    "ExampleClientPub"
#define TOPIC       "audio_sample"
#define QOS         1
#define TIMEOUT     10000L

// 전송할 파일명 (확장자 포함)
const char* wav_filename = "20250807_222222.wav";

// Base64 인코딩 함수 (OpenSSL 3.x 호환)
char* base64_encode(const unsigned char* buffer, size_t length) {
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

// 파일 존재 여부 체크
int file_exists(const char* filename) {
    struct stat buffer;
    return (stat(filename, &buffer) == 0);
}

// 파일 읽기 (바이너리)
unsigned char* read_file(const char* filename, size_t* size) {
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

int main() {
    MQTTClient client;
    MQTTClient_connectOptions conn_opts = MQTTClient_connectOptions_initializer;
    int rc;

    MQTTClient_create(&client, ADDRESS, CLIENTID, MQTTCLIENT_PERSISTENCE_NONE, NULL);
    conn_opts.keepAliveInterval = 20;
    conn_opts.cleansession = 1;

    if ((rc = MQTTClient_connect(client, &conn_opts)) != MQTTCLIENT_SUCCESS) {
        printf("Failed to connect, return code %d\n", rc);
        return -1;
    }
    printf("Connected to MQTT broker\n");

    if (file_exists(wav_filename)) {
        size_t file_size = 0;
        unsigned char* file_data = read_file(wav_filename, &file_size);
        if (!file_data) {
            printf("파일을 읽는 중 에러 발생\n");
        }
        else {
            char* b64_encoded = base64_encode(file_data, file_size);
            free(file_data);

            if (!b64_encoded) {
                printf("Base64 인코딩 실패\n");
            }
            else {
                // "파일명|Base64" 형식으로 payload 구성
                size_t payload_len = strlen(wav_filename) + 1 + strlen(b64_encoded) + 1;
                char* payload = (char*)malloc(payload_len);
                if (!payload) {
                    printf("메모리 할당 실패\n");
                    free(b64_encoded);
                    MQTTClient_disconnect(client, 10000);
                    MQTTClient_destroy(&client);
                    return -1;
                }
                sprintf(payload, "%s|%s", wav_filename, b64_encoded);

                MQTTClient_message pubmsg = MQTTClient_message_initializer;
                MQTTClient_deliveryToken token;
                pubmsg.payload = payload;
                pubmsg.payloadlen = (int)strlen(payload);
                pubmsg.qos = QOS;
                pubmsg.retained = 0;

                rc = MQTTClient_publishMessage(client, TOPIC, &pubmsg, &token);
                if (rc != MQTTCLIENT_SUCCESS) {
                    printf("메시지 발행 실패, 코드: %d\n", rc);
                }
                else {
                    printf("파일 전송 완료: %s\n", wav_filename);
                }
                rc = MQTTClient_waitForCompletion(client, token, TIMEOUT);

                free(payload);
                free(b64_encoded);
            }
        }
    }
    else {
        printf("파일이 없습니다: %s\n", wav_filename);
    }

    MQTTClient_disconnect(client, 10000);
    MQTTClient_destroy(&client);
    return 0;
}
