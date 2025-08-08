// receive.c - 수신 후 YYYYMMDD 폴더 생성 및 원본 파일명으로 저장
// 컴파일 예시:
// gcc -o receive receive.c -lpaho-mqtt3c -lssl -lcrypto

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <errno.h>
#include <time.h>
#include <limits.h>
#include <ctype.h>

#include <openssl/bio.h>
#include <openssl/evp.h>
#include <openssl/buffer.h>

#include "MQTTClient.h"

#define ADDRESS     "tcp://70.12.246.34:1883"
#define CLIENTID    "ExampleClientSub"
#define TOPIC       "audio_sample"
#define QOS         1
#define TIMEOUT     10000L

// Base directory (요구하신 경로)
static const char BASE_DIR[] = "/home/a103/Desktop/S13P11A103/AI/data";

// 더 안전한 base64 디코더: 출력 버퍼 크기를 (len*3/4)+3로 잡음
unsigned char* base64_decode(const char* base64data, size_t* out_len) {
    BIO* b64 = NULL, * bio = NULL;
    size_t length = strlen(base64data);
    int max_decoded_len = (int)((length * 3) / 4) + 3;
    unsigned char* buffer = (unsigned char*)malloc(max_decoded_len);
    if (!buffer) return NULL;

    b64 = BIO_new(BIO_f_base64());
    bio = BIO_new_mem_buf((void*)base64data, (int)length);
    if (!b64 || !bio) {
        free(buffer);
        if (b64) BIO_free(b64);
        if (bio) BIO_free(bio);
        return NULL;
    }

    bio = BIO_push(b64, bio);
    BIO_set_flags(bio, BIO_FLAGS_BASE64_NO_NL); // 송신측이 NL을 제거해서 보낸다고 가정

    int decoded_len = BIO_read(bio, buffer, max_decoded_len);
    if (decoded_len <= 0) {
        free(buffer);
        buffer = NULL;
        *out_len = 0;
    }
    else {
        *out_len = (size_t)decoded_len;
    }

    BIO_free_all(bio);
    return buffer;
}

// 디렉토리 존재 확인/생성 (재귀적으로 중간 디렉토리도 생성)
int ensure_dir_exists(const char* path) {
    struct stat st;
    char tmp[PATH_MAX];
    size_t len;

    if (!path || strlen(path) == 0) return -1;
    if (stat(path, &st) == 0) {
        if (S_ISDIR(st.st_mode)) return 0;
        errno = ENOTDIR;
        return -1;
    }

    // 복사하여 슬래시 단위로 생성
    strncpy(tmp, path, sizeof(tmp));
    tmp[sizeof(tmp) - 1] = '\0';
    len = strlen(tmp);
    if (tmp[len - 1] == '/') tmp[len - 1] = '\0';

    for (char* p = tmp + 1; *p; p++) {
        if (*p == '/') {
            *p = '\0';
            if (stat(tmp, &st) != 0) {
                if (mkdir(tmp, 0755) != 0 && errno != EEXIST) return -1;
            }
            else if (!S_ISDIR(st.st_mode)) {
                return -1;
            }
            *p = '/';
        }
    }
    // 마지막 부분 생성
    if (stat(tmp, &st) != 0) {
        if (mkdir(tmp, 0755) != 0 && errno != EEXIST) return -1;
    }
    else if (!S_ISDIR(st.st_mode)) {
        return -1;
    }
    return 0;
}

int message_arrived_callback(void* context, char* topicName, int topicLen, MQTTClient_message* message) {
    (void)context;
    (void)topicLen;

    printf("=== 메시지 도착: %s ===\n", topicName);

    // payload를 문자열로 복사 (널종료)
    char* payload_str = (char*)malloc(message->payloadlen + 1);
    if (!payload_str) {
        fprintf(stderr, "메모리 할당 실패\n");
        MQTTClient_freeMessage(&message);
        MQTTClient_free(topicName);
        return 1;
    }
    memcpy(payload_str, message->payload, message->payloadlen);
    payload_str[message->payloadlen] = '\0';

    // payload 포맷 예상: "YYYYMMDD_HHMMSS.wav|<base64-data>"
    char* sep = strchr(payload_str, '|');
    char* filename = NULL;     // 실제 저장할 파일명 (포인터)
    char* b64data = NULL;      // base64 데이터 (포인터)
    char* allocated_fname = NULL; // 만약 내부에서 새로 할당했다면 이 포인터를 해제해야 함

    if (sep) {
        *sep = '\0';
        filename = payload_str;       // filename은 payload_str의 앞부분
        b64data = sep + 1;
    }
    else {
        // 구분자가 없으면(구형 발신 포맷 등) : 전체 payload를 base64로 간주
        // 파일명을 현재 시간 기반으로 생성
        time_t now = time(NULL);
        struct tm tm_now;
        localtime_r(&now, &tm_now);
        char gen_fname[64];
        if (strftime(gen_fname, sizeof(gen_fname), "unknown_%Y%m%d_%H%M%S.wav", &tm_now) == 0) {
            strcpy(gen_fname, "unknown.wav");
        }
        allocated_fname = strdup(gen_fname);
        if (!allocated_fname) {
            fprintf(stderr, "파일명 메모리 할당 실패\n");
            free(payload_str);
            MQTTClient_freeMessage(&message);
            MQTTClient_free(topicName);
            return 1;
        }
        filename = allocated_fname;
        b64data = payload_str;
        printf("구분자 없음: 생성된 파일명 사용 -> %s\n", filename);
    }

    // 날짜(폴더) 추출: filename 맨앞 8자(YYYYMMDD)가 있으면 사용, 없으면 오늘 날짜 사용
    char date_folder[16] = { 0 };
    if (strlen(filename) >= 8 && isdigit((unsigned char)filename[0]) && isdigit((unsigned char)filename[7])) {
        // 단순 체크: 첫 8자가 숫자인 경우 사용
        strncpy(date_folder, filename, 8);
        date_folder[8] = '\0';
    }
    else {
        time_t now2 = time(NULL);
        struct tm tm2;
        localtime_r(&now2, &tm2);
        if (strftime(date_folder, sizeof(date_folder), "%Y%m%d", &tm2) == 0) {
            strcpy(date_folder, "unknown_date");
        }
    }

    // 폴더 경로 생성
    char folder_path[PATH_MAX];
    if (snprintf(folder_path, sizeof(folder_path), "%s/%s", BASE_DIR, date_folder) >= (int)sizeof(folder_path)) {
        fprintf(stderr, "폴더 경로가 너무 김\n");
        goto cleanup;
    }

    // 폴더 생성 (이미 있으면 무시)
    if (ensure_dir_exists(folder_path) != 0) {
        fprintf(stderr, "폴더 생성/확인 실패 (%s): %s\n", folder_path, strerror(errno));
        // 계속 진행 시 파일 저장 시 에러 발생 가능 — 여기서는 종료하지 않고 시도는 함
    }

    // 저장할 전체 경로
    char file_path[PATH_MAX];
    if (snprintf(file_path, sizeof(file_path), "%s/%s", folder_path, filename) >= (int)sizeof(file_path)) {
        fprintf(stderr, "파일 경로가 너무 김\n");
        goto cleanup;
    }

    // Base64 디코딩
    size_t decoded_len = 0;
    unsigned char* decoded_data = base64_decode(b64data, &decoded_len);
    if (!decoded_data || decoded_len == 0) {
        fprintf(stderr, "Base64 디코딩 실패\n");
        if (decoded_data) free(decoded_data);
        goto cleanup;
    }

    // 파일로 저장
    FILE* fp = fopen(file_path, "wb");
    if (!fp) {
        fprintf(stderr, "파일 열기 실패 (%s): %s\n", file_path, strerror(errno));
        free(decoded_data);
        goto cleanup;
    }

    size_t written = fwrite(decoded_data, 1, decoded_len, fp);
    fclose(fp);
    free(decoded_data);

    if (written != decoded_len) {
        fprintf(stderr, "파일 쓰기 실패: 기록된 바이트 %zu / 기대 %zu\n", written, decoded_len);
        // 실패시 파일 삭제 시도
        remove(file_path);
    }
    else {
        printf("저장 성공: %s (크기: %zu bytes)\n", file_path, written);
    }

cleanup:
    if (allocated_fname) free(allocated_fname);
    free(payload_str);
    MQTTClient_freeMessage(&message);
    MQTTClient_free(topicName);
    return 1; // 1을 반환하면 Paho가 메시지를 해제했다고 간주
}

int main() {
    MQTTClient client;
    MQTTClient_connectOptions conn_opts = MQTTClient_connectOptions_initializer;
    int rc;

    MQTTClient_create(&client, ADDRESS, CLIENTID, MQTTCLIENT_PERSISTENCE_NONE, NULL);

    MQTTClient_setCallbacks(client, NULL, NULL, message_arrived_callback, NULL);

    conn_opts.keepAliveInterval = 20;
    conn_opts.cleansession = 1;

    if ((rc = MQTTClient_connect(client, &conn_opts)) != MQTTCLIENT_SUCCESS) {
        printf("연결 실패, 코드=%d\n", rc);
        return -1;
    }
    printf("Connected to MQTT broker\n");

    rc = MQTTClient_subscribe(client, TOPIC, QOS);
    if (rc != MQTTCLIENT_SUCCESS) {
        printf("구독 실패, 코드=%d\n", rc);
        MQTTClient_disconnect(client, 10000);
        MQTTClient_destroy(&client);
        return -1;
    }
    printf("구독 성공: %s\n", TOPIC);

    // 메시지 수신 대기 루프
    while (1) {
        sleep(1);
    }

    MQTTClient_disconnect(client, 10000);
    MQTTClient_destroy(&client);
    return 0;
}
