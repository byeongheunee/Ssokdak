#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <time.h>
#include <dirent.h> // 파일 목록을 읽기 위해 추가
#include <openssl/bio.h>
#include <openssl/evp.h>
#include "MQTTClient.h"

// MQTT 브로커 및 토픽 정보
#define ADDRESS "tcp://70.12.246.34:1883"
#define CLIENTID "sender"
#define TOPIC "response"
#define QOS 1
#define TIMEOUT 10000L

// 보낼 파일이 있는 디렉토리 경로
#define FILE_DIR "/home/a103/Desktop/S13P11A103/AI/records"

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

int main(int argc, char* argv[]) {
    MQTTClient client;
    MQTTClient_connectOptions conn_opts = MQTTClient_connectOptions_initializer;
    
    // 현재 날짜를 YYYYMMDD 형식으로 얻기
    time_t now = time(NULL);
    struct tm *t = localtime(&now);
    char date_str[9];
    strftime(date_str, sizeof(date_str), "%Y%m%d", t);

    // 전송할 파일이 있는 디렉토리 경로 생성
    char full_dir_path[256];
    sprintf(full_dir_path, "%s/%s", FILE_DIR, date_str);

    DIR *dir = opendir(full_dir_path);
    if (!dir) {
        printf("Error: Directory not found or could not be opened at %s\n", full_dir_path);
        return -1;
    }

    struct dirent *entry;
    while ((entry = readdir(dir)) != NULL) {
        // .sent 파일, 디렉토리, . 또는 .. 파일은 무시
        if (strstr(entry->d_name, ".sent") != NULL || entry->d_type == DT_DIR || strcmp(entry->d_name, ".") == 0 || strcmp(entry->d_name, "..") == 0) {
            continue;
        }

        char file_path[512];
        sprintf(file_path, "%s/%s", full_dir_path, entry->d_name);
        
        printf("Processing file: %s\n", file_path);

        // MQTT 클라이언트 설정 및 연결
        MQTTClient_create(&client, ADDRESS, CLIENTID, MQTTCLIENT_PERSISTENCE_NONE, NULL);
        conn_opts.keepAliveInterval = 20;
        conn_opts.cleansession = 1;

        if (MQTTClient_connect(client, &conn_opts) != MQTTCLIENT_SUCCESS) {
            printf("Failed to connect to MQTT broker, exiting.\n");
            closedir(dir);
            return -1;
        }
        printf("Connected to MQTT broker\n");

        size_t file_size = 0;
        unsigned char* file_data = read_file(file_path, &file_size);
        if (!file_data) {
            printf("Failed to read file: %s\n", file_path);
            MQTTClient_disconnect(client, TIMEOUT);
            MQTTClient_destroy(&client);
            continue;
        }

        char* b64_encoded = base64_encode(file_data, file_size);
        free(file_data);
        if (!b64_encoded) {
            printf("Base64 encoding failed\n");
            MQTTClient_disconnect(client, TIMEOUT);
            MQTTClient_destroy(&client);
            continue;
        }

        // 파일 이름과 Base64 인코딩된 데이터를 조합하여 페이로드 생성
        size_t payload_len = strlen(entry->d_name) + 1 + strlen(b64_encoded) + 1;
        char* payload = (char*)malloc(payload_len);
        if (!payload) {
            free(b64_encoded);
            printf("Memory allocation failed\n");
            MQTTClient_disconnect(client, TIMEOUT);
            MQTTClient_destroy(&client);
            continue;
        }

        sprintf(payload, "%s|%s", entry->d_name, b64_encoded);

        // MQTT 메시지 발행
        MQTTClient_message pubmsg = MQTTClient_message_initializer;
        MQTTClient_deliveryToken token;
        pubmsg.payload = payload;
        pubmsg.payloadlen = (int)strlen(payload);
        pubmsg.qos = QOS;
        pubmsg.retained = 0;

        int rc = MQTTClient_publishMessage(client, TOPIC, &pubmsg, &token);
        if (rc == MQTTCLIENT_SUCCESS) {
            printf("MQTT message queued for sending to topic '%s'\n", TOPIC);
            MQTTClient_waitForCompletion(client, token, TIMEOUT);
            printf("Message for %s sent successfully.\n", entry->d_name);
            
            // 전송 완료 후 파일 이름 변경
            char new_file_path[512];
            sprintf(new_file_path, "%s/%s.sent", full_dir_path, entry->d_name);
            if (rename(file_path, new_file_path) == 0) {
                printf("File renamed to %s\n", new_file_path);
            } else {
                perror("Failed to rename file");
            }
        } else {
            printf("Failed to publish message for %s, return code: %d\n", entry->d_name, rc);
        }

        free(payload);
        free(b64_encoded);
        MQTTClient_disconnect(client, TIMEOUT);
        MQTTClient_destroy(&client);
    }
    
    closedir(dir);
    return 0;
}
