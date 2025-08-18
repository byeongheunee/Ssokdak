// recv_play.c — self-contained MQTT receiver + WAV saver + player
#include <stdio.h>
#include <stdlib.h>
#include <signal.h>
#include <unistd.h>
#include <alsa/asoundlib.h>
#include <pthread.h>
#include <string.h>
#include <time.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <limits.h>
#include <openssl/bio.h>
#include <openssl/evp.h>
#include <MQTTClient.h>

#include "audio_utils.h"    // OUTPUT_DIR, ensure_output_directory, init_speaker, RATE/CHANNELS/FRAME_SIZE

// ===== 기본값 (환경변수로 덮어쓰기) =====
#ifndef MQTT_HOST_DEF
#define MQTT_HOST_DEF "70.12.245.102"
#endif
#ifndef MQTT_PORT_DEF
#define MQTT_PORT_DEF 1883
#endif
#ifndef MQTT_SUB_TOPIC_DEF
#define MQTT_SUB_TOPIC_DEF "response"   // ★ 발신과 맞춤
#endif

static const char* env_str(const char* k, const char* d){ const char* v=getenv(k); return (v&&*v)?v:d; }
static int         env_int(const char* k, int d){ const char* v=getenv(k); return (v&&*v)?atoi(v):d; }
static const char* MQTT_HOST()      { return env_str("MQTT_HOST",      MQTT_HOST_DEF); }
static int         MQTT_PORT()      { return env_int("MQTT_PORT",      MQTT_PORT_DEF); }
static const char* MQTT_SUB_TOPIC() { return env_str("MQTT_SUB_TOPIC", MQTT_SUB_TOPIC_DEF); }

#define MAX_QUEUE 100
static volatile sig_atomic_t stop_flag = 0;

static pthread_mutex_t queue_lock = PTHREAD_MUTEX_INITIALIZER;
static char play_queue[MAX_QUEUE][PATH_MAX];
static int queue_start = 0, queue_end = 0;

static MQTTClient g_client = NULL;

// ===== 재생 큐 =====
static void enqueue_file(const char* filepath) {
    pthread_mutex_lock(&queue_lock);
    snprintf(play_queue[queue_end], sizeof(play_queue[queue_end]), "%s", filepath);
    queue_end = (queue_end + 1) % MAX_QUEUE;
    pthread_mutex_unlock(&queue_lock);
}
static int dequeue_file(char* filepath) {
    pthread_mutex_lock(&queue_lock);
    if (queue_start == queue_end) { pthread_mutex_unlock(&queue_lock); return 0; }
    snprintf(filepath, PATH_MAX, "%s", play_queue[queue_start]);
    queue_start = (queue_start + 1) % MAX_QUEUE;
    pthread_mutex_unlock(&queue_lock);
    return 1;
}

static void on_signal(int sig) { (void)sig; stop_flag = 1; }

// ===== Base64 decode =====
static unsigned char* base64_decode(const char* b64, size_t len, size_t* outlen){
    BIO* bmem=NULL; BIO* b64f=NULL;
    unsigned char* buf = (unsigned char*)malloc((len*3)/4 + 4);
    if(!buf) return NULL;
    b64f = BIO_new(BIO_f_base64());
    BIO_set_flags(b64f, BIO_FLAGS_BASE64_NO_NL);
    bmem = BIO_new_mem_buf((void*)b64, (int)len);
    bmem = BIO_push(b64f, bmem);
    int n = BIO_read(bmem, buf, (int)((len*3)/4 + 4));
    BIO_free_all(bmem);
    if (n <= 0) { free(buf); return NULL; }
    *outlen = (size_t)n;
    return buf;
}

// ===== 날짜 폴더/파일 경로 =====
static void todays_dir(char* out, size_t cap){
    time_t t=time(NULL); struct tm* ti=localtime(&t);
    strftime(out, cap, OUTPUT_DIR"/%Y%m%d", ti);
    mkdir(out, 0777);
}
static void make_ts_filename(char* out, size_t cap, const char* ext){
    time_t t=time(NULL); struct tm* ti=localtime(&t);
    char ts[64]; strftime(ts, sizeof(ts), "%Y%m%d_%H%M%S", ti);
    snprintf(out, cap, "%s.%s", ts, ext?ext:"wav");
}

// ===== payload 파싱: JSON {"filename":"...","data":"..."} 또는 "filename|base64" 또는 raw base64 =====
static int parse_payload(const char* s, int slen, char* out_name, size_t ncap, const char** out_b64, int* out_b64_len){
    if (slen <= 0) return 0;
    // ensure NUL-terminated copy
    char* tmp = (char*)malloc((size_t)slen+1);
    if(!tmp) return 0;
    memcpy(tmp, s, (size_t)slen); tmp[slen]='\0';

    const char* b64 = NULL; int b64len = 0;
    out_name[0]='\0';

    if (tmp[0]=='{'){ // naive JSON
        char* fkey = strstr(tmp, "\"filename\"");
        if (fkey){
            fkey = strchr(fkey, ':'); if(fkey){ fkey++;
                while(*fkey==' '||*fkey=='\t') fkey++;
                if(*fkey=='\"'){ fkey++; char* fend=strchr(fkey,'\"');
                    if (fend && (size_t)(fend-fkey)<ncap){
                        memcpy(out_name, fkey, (size_t)(fend-fkey));
                        out_name[fend-fkey]='\0';
                    }
                }
            }
        }
        char* dkey = strstr(tmp, "\"data\"");
        if (dkey){
            dkey = strchr(dkey, ':'); if(dkey){ dkey++;
                while(*dkey==' '||*dkey=='\t') dkey++;
                if(*dkey=='\"'){ dkey++; char* dend=strchr(dkey,'\"');
                    if (dend){ b64 = dkey; b64len = (int)(dend-dkey); }
                }
            }
        }
        if (!b64){ // 실패 시 raw로 간주
            b64 = tmp; b64len = slen;
        }
    } else {
        // filename|base64 ?
        char* bar = strchr(tmp, '|');
        if (bar){
            *bar = '\0';
            if ((size_t)strlen(tmp) < ncap) strcpy(out_name, tmp);
            b64 = bar+1; b64len = (int)strlen(b64);
        } else {
            // raw base64
            b64 = tmp; b64len = slen;
        }
    }

    if (!out_name[0]) make_ts_filename(out_name, ncap, "wav");

    *out_b64 = b64;
    *out_b64_len = b64len;
    // tmp는 base64 포인터가 그 안을 가리키므로 해제하면 안 됨 → 호출부에서 해제
    return 1;
}

// ===== MQTT 콜백 =====
static void connlost(void *context, char *cause){
    (void)context;
    fprintf(stderr, "[MQTT] connection lost: %s\n", cause?cause:"(null)");
}
static int msgarrived(void *context, char *topicName, int topicLen, MQTTClient_message *message){
    (void)context; (void)topicLen;
    printf("[MQTT][CB] topic='%s' len=%d qos=%d retained=%d\n",
           topicName, message->payloadlen, message->qos, message->retained);

    const char* payload = (const char*)message->payload;
    char daydir[PATH_MAX]; todays_dir(daydir, sizeof(daydir));

    char filename[256]={0};
    const char* b64=NULL; int b64len=0;

    // parse
    if (!parse_payload(payload, message->payloadlen, filename, sizeof(filename), &b64, &b64len)){
        fprintf(stderr, "[MQTT][CB] parse failed\n");
        goto done;
    }

    // decode
    size_t outlen=0;
    unsigned char* decoded = base64_decode(b64, (size_t)b64len, &outlen);
    if (!decoded){
        fprintf(stderr, "[MQTT][CB] base64 decode failed\n");
        goto done;
    }

    // save
    char fullpath[PATH_MAX];
    snprintf(fullpath, sizeof(fullpath), "%s/%s", daydir, filename);
    FILE* fp = fopen(fullpath, "wb");
    if (!fp){ perror("[MQTT][CB] fopen"); free(decoded); goto done; }
    fwrite(decoded, 1, outlen, fp);
    fclose(fp);
    free(decoded);

    printf("[MQTT][CB] saved: %s (%zu bytes)\n", fullpath, outlen);
    enqueue_file(fullpath);

done:
    MQTTClient_freeMessage(&message);
    MQTTClient_free(topicName);
    return 1;
}
static void delivered(void *context, MQTTClient_deliveryToken dt){ (void)context; (void)dt; }

// ===== MQTT 이벤트 펌프 스레드 =====
static void* mqtt_pump_thread(void* arg) {
    (void)arg;
    while (!stop_flag) { MQTTClient_yield(); usleep(10000); }
    return NULL;
}

// ===== 재생 스레드 =====
static void* playback_thread(void* arg) {
    (void)arg;
    snd_pcm_t* playback_handle = NULL;
    if (init_speaker(&playback_handle) != 0) {
        fprintf(stderr, "[Audio] Speaker init failed\n");
        return NULL;
    }
    char filepath[PATH_MAX];
    short temp_buffer[FRAME_SIZE];

    while (!stop_flag) {
        if (!dequeue_file(filepath)) { usleep(200000); continue; }
        printf("[Play] %s\n", filepath);
        FILE* fp = fopen(filepath, "rb");
        if (!fp) { perror("[Play] fopen"); continue; }
        fseek(fp, 44, SEEK_SET);
        while (!stop_flag) {
            size_t n = fread(temp_buffer, sizeof(short), FRAME_SIZE, fp);
            if (n == 0) break;
            int ret = snd_pcm_writei(playback_handle, temp_buffer, (snd_pcm_sframes_t)n);
            if (ret < 0) snd_pcm_prepare(playback_handle);
        }
        fclose(fp);
    }
    snd_pcm_close(playback_handle);
    return NULL;
}

int main(void) {
    signal(SIGINT,  on_signal);
    signal(SIGTERM, on_signal);

    if (ensure_output_directory() != 0) {
        fprintf(stderr, "[Init] ensure_output_directory failed\n");
        return 1;
    }

    // MQTT 연결
    char address[256];
    snprintf(address, sizeof(address), "tcp://%s:%d", MQTT_HOST(), MQTT_PORT());

    // ClientID 충돌 방지
    char client_id[64];
    const char* cid_env = getenv("MQTT_CLIENTID");
    if (cid_env && *cid_env) snprintf(client_id, sizeof(client_id), "%s", cid_env);
    else snprintf(client_id, sizeof(client_id), "recv-play-%d", getpid());

    if (MQTTClient_create(&g_client, address, client_id, MQTTCLIENT_PERSISTENCE_NONE, NULL) != MQTTCLIENT_SUCCESS){
        fprintf(stderr, "[MQTT] create failed\n");
        return 1;
    }
    MQTTClient_setCallbacks(g_client, NULL, connlost, msgarrived, delivered);

    MQTTClient_connectOptions opts = MQTTClient_connectOptions_initializer;
    opts.keepAliveInterval = 20;
    opts.cleansession = 1;

    if (MQTTClient_connect(g_client, &opts) != MQTTCLIENT_SUCCESS){
        fprintf(stderr, "[MQTT] connect failed\n");
        MQTTClient_destroy(&g_client);
        return 1;
    }
    printf("[MQTT] connected %s, topic='%s'\n", address, MQTT_SUB_TOPIC());

    int rc = MQTTClient_subscribe(g_client, MQTT_SUB_TOPIC(), 1);
    printf("[MQTT] subscribe('%s') rc=%d\n", MQTT_SUB_TOPIC(), rc);

    pthread_t th_pump, th_play;
    if (pthread_create(&th_pump, NULL, mqtt_pump_thread, NULL) != 0) {
        fprintf(stderr, "Failed to create mqtt pump thread\n");
        MQTTClient_disconnect(g_client, 1000);
        MQTTClient_destroy(&g_client);
        return 1;
    }
    if (pthread_create(&th_play, NULL, playback_thread, NULL) != 0) {
        fprintf(stderr, "Failed to create playback thread\n");
        stop_flag = 1;
        pthread_join(th_pump, NULL);
        MQTTClient_disconnect(g_client, 1000);
        MQTTClient_destroy(&g_client);
        return 1;
    }

    while (!stop_flag) pause();

    pthread_join(th_play, NULL);
    pthread_join(th_pump, NULL);
    MQTTClient_disconnect(g_client, 1000);
    MQTTClient_destroy(&g_client);
    printf("[RUN] recv_play stopped.\n");
    return 0;
}

