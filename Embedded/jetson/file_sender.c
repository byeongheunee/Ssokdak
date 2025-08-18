// file_sender.c — send then delete, iterate all files (no retained, no .sent)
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

// ===== MQTT =====
#define ADDRESS   "tcp://70.12.245.102:1883"
#define CLIENTID  "jetson"
#define TOPIC     "response"
#define QOS       1
#define TIMEOUT   10000L

// ===== DIR =====
#define FILE_DIR  "/home/a103/Desktop/S13P11A103/AI/records"

// ===== Scan/Stable =====
#define SCAN_INTERVAL_SEC 1
#define STABILIZE_WAIT_MS 300
#define STABILIZE_TRIES   2

// ===== Utils =====
static void parse_broker(const char* address, char* host, size_t host_sz, int* port_out) {
    const char* p = strstr(address, "://");
    const char* start = p ? p + 3 : address;
    const char* host_start = start;
    int port = 1883;
    size_t hlen = 0;

    if (*host_start == '[') {
        const char* rb = strchr(host_start, ']');
        if (rb) {
            hlen = (size_t)(rb - host_start - 1);
            if (hlen >= host_sz) hlen = host_sz - 1;
            memcpy(host, host_start + 1, hlen);
            host[hlen] = '\0';
            if (rb[1] == ':' && rb[2] != '\0') port = atoi(rb + 2);
        } else {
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

static char* base64_encode(const unsigned char* buffer, size_t length) {
    BIO* bio = NULL; BIO* b64 = NULL;
    char* b64ptr = NULL; char* result = NULL;

    b64 = BIO_new(BIO_f_base64());
    bio = BIO_new(BIO_s_mem());
    if (!b64 || !bio) { if (b64) BIO_free(b64); if (bio) BIO_free(bio); return NULL; }
    bio = BIO_push(b64, bio);
    BIO_set_flags(bio, BIO_FLAGS_BASE64_NO_NL);

    if (BIO_write(bio, buffer, (int)length) <= 0 || BIO_flush(bio) <= 0) { BIO_free_all(bio); return NULL; }

    long mem_len = BIO_get_mem_data(bio, &b64ptr);
    if (mem_len > 0 && b64ptr) {
        result = (char*)malloc(mem_len + 1);
        if (result) { memcpy(result, b64ptr, mem_len); result[mem_len] = '\0'; }
    }
    BIO_free_all(bio);
    return result;
}

static int is_regular_file(const char* path) {
    struct stat st; if (stat(path, &st) != 0) return 0; return S_ISREG(st.st_mode);
}
static int file_size(const char* path, off_t* out) {
    struct stat st; if (stat(path, &st) != 0) return -1; *out = st.st_size; return 0;
}
static int wait_file_stable(const char* path) {
    off_t prev=-1, cur=-1;
    for (int i=0;i<STABILIZE_TRIES;++i){
        if (file_size(path,&cur)!=0) return -1;
        if (i>0 && cur!=prev) i=-1;
        prev=cur;
        struct timespec ts={.tv_sec=0,.tv_nsec=STABILIZE_WAIT_MS*1000000L};
        nanosleep(&ts,NULL);
    }
    return 0;
}
static unsigned char* read_file(const char* filename, size_t* size) {
    FILE* fp=fopen(filename,"rb"); if(!fp) return NULL;
    if (fseek(fp,0,SEEK_END)!=0){ fclose(fp); return NULL; }
    long filesize=ftell(fp); if(filesize<=0){ fclose(fp); return NULL; }
    rewind(fp);
    unsigned char* buffer=(unsigned char*)malloc(filesize);
    if(!buffer){ fclose(fp); return NULL; }
    size_t read_size=fread(buffer,1,(size_t)filesize,fp);
    fclose(fp);
    if(read_size!=(size_t)filesize){ free(buffer); return NULL; }
    *size=(size_t)filesize; return buffer;
}

// 파일명 정렬용
static int cmp_strptr(const void* a, const void* b){
    const char* const *pa = (const char* const*)a;
    const char* const *pb = (const char* const*)b;
    return strcmp(*pa, *pb);
}
static char** list_files_sorted(const char* dir, int* out_count){
    DIR* d = opendir(dir);
    if(!d){ *out_count=0; return NULL; }
    size_t cap=64, n=0;
    char** v = (char**)malloc(cap*sizeof(char*));
    if(!v){ closedir(d); *out_count=0; return NULL; }

    struct dirent* e;
    while((e=readdir(d))!=NULL){
        if (e->d_name[0]=='.') continue;
#ifdef DT_DIR
        if (e->d_type==DT_DIR) continue;
#endif
        // .sent 무시, 이미 삭제 전략이라 필요 없지만 혹시 남아있을 수 있으니
        if (strstr(e->d_name, ".sent")) continue;
        // 확장자 필터(선택): WAV만
        // if (!strstr(e->d_name, ".wav")) continue;

        if (n==cap){ cap*=2; char** nv=(char**)realloc(v, cap*sizeof(char*)); if(!nv){break;} v=nv; }
        v[n]=strdup(e->d_name);
        if(!v[n]) break;
        n++;
    }
    closedir(d);
    qsort(v, n, sizeof(char*), cmp_strptr);
    *out_count=(int)n;
    return v;
}

// 연결 보장
static int first_connected = 0;
static int ensure_mqtt_connected(MQTTClient* client, MQTTClient_connectOptions* opts){
    if (MQTTClient_isConnected(*client)) return 1;
    int rc = MQTTClient_connect(*client, opts);
    if (rc != MQTTCLIENT_SUCCESS) {
        fprintf(stderr,"[MQTT][PUB] connect failed rc=%d\n", rc);
        return 0;
    }
    char host[128]; int port=0; parse_broker(ADDRESS, host, sizeof(host), &port);
    printf("[MQTT][PUB] Connected to %s:%d (topic='%s')\n", host, port, TOPIC);
    if (!first_connected){ usleep(200*1000); first_connected=1; } // 200ms 안정화
    return 1;
}

// 보내고 성공하면 삭제
static int publish_then_delete(MQTTClient client, const char* dir, const char* fname){
    char path[1024]; snprintf(path,sizeof(path), "%s/%s", dir, fname);
    if (!is_regular_file(path)) return 0;
    if (wait_file_stable(path)!=0){ fprintf(stderr,"Skip (unstable): %s\n", path); return -1; }

    size_t sz=0; unsigned char* data=read_file(path, &sz);
    if(!data){ fprintf(stderr,"Read fail: %s\n", path); return -1; }
    char* b64 = base64_encode(data, sz); free(data);
    if(!b64){ fprintf(stderr,"B64 fail: %s\n", path); return -1; }

    // payload: "filename|<base64>"
    size_t payload_len = strlen(fname)+1+strlen(b64)+1;
    char* payload = (char*)malloc(payload_len);
    if(!payload){ free(b64); fprintf(stderr,"malloc fail\n"); return -1; }
    snprintf(payload, payload_len, "%s|%s", fname, b64);

    MQTTClient_message msg = MQTTClient_message_initializer;
    MQTTClient_deliveryToken tok;
    msg.payload    = payload;
    msg.payloadlen = (int)strlen(payload);
    msg.qos        = QOS;
    msg.retained   = 0;

    int rc = MQTTClient_publishMessage(client, TOPIC, &msg, &tok);
    if (rc != MQTTCLIENT_SUCCESS){
        fprintf(stderr,"Publish rc=%d: %s\n", rc, fname);
        free(payload); free(b64);
        return -1;
    }
    MQTTClient_waitForCompletion(client, tok, TIMEOUT);
    printf("[MQTT][PUB] Sent: %s (b64=%zu)\n", fname, strlen(b64));

    // 성공 시 삭제
    if (unlink(path) != 0){
        fprintf(stderr,"unlink fail: %s (errno=%d)\n", path, errno);
    } else {
        printf("Deleted: %s\n", path);
    }

    free(payload); free(b64);
    return 0;
}

int main(void){
    MQTTClient client;
    MQTTClient_create(&client, ADDRESS, CLIENTID, MQTTCLIENT_PERSISTENCE_NONE, NULL);

    MQTTClient_connectOptions opts = MQTTClient_connectOptions_initializer;
    opts.keepAliveInterval = 20;
    opts.cleansession      = 0; // 안정성 위해 유지(원하면 1로 바꿔도 무방)

    // 시작 로그
    char host[128]; int port=0; parse_broker(ADDRESS, host, sizeof(host), &port);
    printf("[MQTT][PUB] Broker=%s:%d Topic='%s' ClientID='%s'\n", host, port, TOPIC, CLIENTID);

    if (!ensure_mqtt_connected(&client, &opts)) return 1;

    char current_date[9]={0};
    char watch_dir[512]={0};

    while (1){
        time_t now=time(NULL); struct tm* t=localtime(&now);
        char date_str[9]; strftime(date_str,sizeof(date_str),"%Y%m%d",t);

        if (strcmp(current_date, date_str)!=0){
            strncpy(current_date, date_str, sizeof(current_date)-1);
            snprintf(watch_dir, sizeof(watch_dir), "%s/%s", FILE_DIR, current_date);
            printf("Watching: %s\n", watch_dir);
        }

        // 연결 확인
        if (!ensure_mqtt_connected(&client, &opts)){
            sleep(SCAN_INTERVAL_SEC);
            continue;
        }

        int n=0; char** files = list_files_sorted(watch_dir, &n);
        if (!files){ sleep(SCAN_INTERVAL_SEC); continue; }

        for (int i=0;i<n;i++){
            if (!MQTTClient_isConnected(client)) {
                // 끊기면 다음 루프에서 재연결 후 다시 스캔
                fprintf(stderr,"[MQTT][PUB] disconnected; break loop\n");
                break;
            }
            (void)publish_then_delete(client, watch_dir, files[i]);
            free(files[i]);
        }
        free(files);
        sleep(SCAN_INTERVAL_SEC);
    }

    if (MQTTClient_isConnected(client)) MQTTClient_disconnect(client, TIMEOUT);
    MQTTClient_destroy(&client);
    return 0;
}

