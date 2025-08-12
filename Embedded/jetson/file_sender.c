#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <time.h>
#include <dirent.h>
#include <unistd.h>
#include <errno.h>
#include <openssl/bio.h>
#include <openssl/evp.h>
#include "MQTTClient.h"

// ===== MQTT 설정 =====
#define ADDRESS  "tcp://70.12.245.102:1883"
#define CLIENTID "jetson"
#define TOPIC    "response"
#define QOS      1
#define TIMEOUT  10000L

// ===== 디렉토리 설정 =====
#define FILE_DIR "/home/a103/Desktop/S13P11A103/AI/records"

// ===== 폴링/안정화 파라미터 =====
#define SCAN_INTERVAL_SEC 1
#define STABILIZE_WAIT_MS 300
#define STABILIZE_TRIES   2

// ===== (NEW) ADDRESS 파싱 유틸 =====
static void parse_broker(const char* address, char* host, size_t host_sz, int* port_out) {
    const char* p = strstr(address, "://");
    const char* start = p ? p + 3 : address; // scheme:// 이후
    const char* host_start = start;

    int port = 1883; // 기본
    size_t hlen = 0;

    if (*host_start == '[') { // IPv6 [addr]:port
        const char* rb = strchr(host_start, ']');
        if (rb) {
            hlen = (size_t)(rb - host_start - 1);
            if (hlen >= host_sz) hlen = host_sz - 1;
            memcpy(host, host_start + 1, hlen);
            host[hlen] = '\0';
            if (rb[1] == ':' && rb[2] != '\0') port = atoi(rb + 2);
        } else {
            // 잘못된 포맷일 때는 통째로 복사
            strncpy(host, host_start, host_sz - 1);
            host[host_sz - 1] = '\0';
        }
    } else {
        const char* colon = strchr(host_start, ':');
        if (colon) {
            hlen = (size_t)(colon - host_start);
            if (hlen >= host_sz) hlen = host_sz - 1;
            memcpy(host, host_start, hlen);
            host[hlen] = '\0';
            port = atoi(colon + 1);
        } else {
            strncpy(host, host_start, host_sz - 1);
            host[host_sz - 1] = '\0';
        }
    }
    if (port_out) *port_out = port;
}

// ===== Base64 인코딩 =====
static char* base64_encode(const unsigned char* buffer, size_t length) {
    BIO* bio = NULL;
    BIO* b64 = NULL;
    char* b64ptr = NULL;
    char* result = NULL;

    b64 = BIO_new(BIO_f_base64());
    bio = BIO_new(BIO_s_mem());
    if (!b64 || !bio) {
        if (b64) BIO_free(b64);
        if (bio) BIO_free(bio);
        return NULL;
    }
    bio = BIO_push(b64, bio);
    BIO_set_flags(bio, BIO_FLAGS_BASE64_NO_NL);

    if (BIO_write(bio, buffer, (int)length) <= 0 || BIO_flush(bio) <= 0) {
        BIO_free_all(bio);
        return NULL;
    }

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

static int is_regular_file(const char* path) {
    struct stat st;
    if (stat(path, &st) != 0) return 0;
    return S_ISREG(st.st_mode);
}

static int file_size(const char* path, off_t* out) {
    struct stat st;
    if (stat(path, &st) != 0) return -1;
    *out = st.st_size;
    return 0;
}

static int wait_file_stable(const char* path) {
    off_t prev = -1, cur = -1;
    for (int i = 0; i < STABILIZE_TRIES; ++i) {
        if (file_size(path, &cur) != 0) return -1;
        if (i > 0 && cur != prev) {
            i = -1; // 크기 변하면 다시 시작
        }
        prev = cur;
        struct timespec ts = {.tv_sec = 0, .tv_nsec = STABILIZE_WAIT_MS * 1000000L};
        nanosleep(&ts, NULL);
    }
    return 0;
}

static unsigned char* read_file(const char* filename, size_t* size) {
    FILE* fp = fopen(filename, "rb");
    if (!fp) return NULL;
    if (fseek(fp, 0, SEEK_END) != 0) { fclose(fp); return NULL; }
    long filesize = ftell(fp);
    if (filesize <= 0) { fclose(fp); return NULL; }
    rewind(fp);

    unsigned char* buffer = (unsigned char*)malloc(filesize);
    if (!buffer) { fclose(fp); return NULL; }

    size_t read_size = fread(buffer, 1, (size_t)filesize, fp);
    fclose(fp);
    if (read_size != (size_t)filesize) { free(buffer); return NULL; }

    *size = (size_t)filesize;
    return buffer;
}

static int ensure_mqtt_connected(MQTTClient* client, MQTTClient_connectOptions* opts) {
    if (MQTTClient_isConnected(*client)) return 1;
    int rc = MQTTClient_connect(*client, opts);
    if (rc != MQTTCLIENT_SUCCESS) {
        fprintf(stderr, "[MQTT][PUB] connect failed rc=%d\n", rc);
        return 0;
    }
    // (NEW) 연결 정보 출력
    char host[128]; int port = 0;
    parse_broker(ADDRESS, host, sizeof(host), &port);
    printf("[MQTT][PUB] Connected to %s:%d (topic='%s')\n", host, port, TOPIC);
    return 1;
}

static int publish_file(MQTTClient client, const char* dir, const char* fname) {
    char path[1024];
    snprintf(path, sizeof(path), "%s/%s", dir, fname);

    if (!is_regular_file(path)) return 0;

    if (wait_file_stable(path) != 0) {
        fprintf(stderr, "Skip (unstable or inaccessible): %s\n", path);
        return -1;
    }

    size_t file_size_bytes = 0;
    unsigned char* data = read_file(path, &file_size_bytes);
    if (!data) {
        fprintf(stderr, "Failed to read: %s\n", path);
        return -1;
    }

    char* b64 = base64_encode(data, file_size_bytes);
    free(data);
    if (!b64) {
        fprintf(stderr, "Base64 encode failed: %s\n", path);
        return -1;
    }

    // payload: "filename|<base64>"
    size_t payload_len = strlen(fname) + 1 + strlen(b64) + 1;
    char* payload = (char*)malloc(payload_len);
    if (!payload) {
        free(b64);
        fprintf(stderr, "malloc failed for payload\n");
        return -1;
    }
    snprintf(payload, payload_len, "%s|%s", fname, b64);

    MQTTClient_message msg = MQTTClient_message_initializer;
    MQTTClient_deliveryToken token;
    msg.payload = payload;
    msg.payloadlen = (int)strlen(payload);
    msg.qos = QOS;
    msg.retained = 0;

    // (NEW) 발행 대상 로그
    char host[128]; int port = 0;
    parse_broker(ADDRESS, host, sizeof(host), &port);
    printf("[MQTT][PUB] >>> %s:%d topic='%s' file='%s' (payload b64=%zu)\n",
           host, port, TOPIC, fname, strlen(b64));

    int rc = MQTTClient_publishMessage(client, TOPIC, &msg, &token);
    if (rc == MQTTCLIENT_SUCCESS) {
        printf("Queued '%s' (%zu bytes b64), waiting completion...\n", fname, strlen(b64));
        MQTTClient_waitForCompletion(client, token, TIMEOUT);
        printf("[MQTT][PUB] Sent to %s:%d (topic='%s'): %s\n", host, port, TOPIC, fname);

        // rename -> .sent
        char new_path[1024];
        snprintf(new_path, sizeof(new_path), "%s/%s.sent", dir, fname);
        if (rename(path, new_path) != 0) {
            fprintf(stderr, "rename failed: %s -> %s (errno=%d)\n", path, new_path, errno);
        } else {
            printf("Marked as sent: %s\n", new_path);
        }
    } else {
        fprintf(stderr, "Publish failed for %s rc=%d\n", fname, rc);
        free(payload);
        free(b64);
        return -1;
    }

    free(payload);
    free(b64);
    return 0;
}

int main(void) {
    MQTTClient client;
    MQTTClient_create(&client, ADDRESS, CLIENTID, MQTTCLIENT_PERSISTENCE_NONE, NULL);

    MQTTClient_connectOptions conn_opts = MQTTClient_connectOptions_initializer;
    conn_opts.keepAliveInterval = 20;
    conn_opts.cleansession = 1;

    // (NEW) 시작 시 브로커/토픽 개요 출력
    char host[128]; int port = 0;
    parse_broker(ADDRESS, host, sizeof(host), &port);
    printf("[MQTT][PUB] Broker=%s:%d Topic='%s' ClientID='%s'\n", host, port, TOPIC, CLIENTID);

    (void)ensure_mqtt_connected(&client, &conn_opts);

    char current_date[9] = {0};
    char watch_dir[512] = {0};

    while (1) {
        time_t now = time(NULL);
        struct tm *t = localtime(&now);
        char date_str[9];
        strftime(date_str, sizeof(date_str), "%Y%m%d", t);

        if (strcmp(current_date, date_str) != 0) {
            strncpy(current_date, date_str, sizeof(current_date)-1);
            snprintf(watch_dir, sizeof(watch_dir), "%s/%s", FILE_DIR, current_date);
            printf("Watching: %s\n", watch_dir);
        }

        DIR *dir = opendir(watch_dir);
        if (!dir) {
            sleep(SCAN_INTERVAL_SEC);
            if (!ensure_mqtt_connected(&client, &conn_opts)) {
                sleep(SCAN_INTERVAL_SEC);
            }
            continue;
        }

        struct dirent *entry;
        while ((entry = readdir(dir)) != NULL) {
            const char* name = entry->d_name;

            if (name[0] == '.') continue;
            if (strstr(name, ".sent") != NULL) continue;
#ifdef DT_DIR
            if (entry->d_type == DT_DIR) continue;
#endif
            if (!ensure_mqtt_connected(&client, &conn_opts)) {
                fprintf(stderr, "[MQTT][PUB] Not connected, skip this cycle\n");
                break;
            }
            (void)publish_file(client, watch_dir, name);
        }
        closedir(dir);
        sleep(SCAN_INTERVAL_SEC);
    }

    if (MQTTClient_isConnected(client)) {
        MQTTClient_disconnect(client, TIMEOUT);
    }
    MQTTClient_destroy(&client);
    return 0;
}

