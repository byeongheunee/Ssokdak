// mqtt_response.c — decode base64, parse WAV, enqueue PCM (no file save)
#include "mqtt_response.h"
#include "audio_utils.h"
#include <openssl/bio.h>
#include <openssl/evp.h>
#include <stdio.h>
#include <string.h>
#include <stdlib.h>
#include <unistd.h>
#include <sys/stat.h>
#include <errno.h>
#include <limits.h>
#include <stdint.h>
#include <MQTTClient.h>

// recv_play.c에서 제공: 큐에 "소유권 이전"으로 PCM 투입
extern void enqueue_pcm_steal(short* samples, size_t frames, int channels, int rate);

// ===== 기본/환경 =====
#ifndef MQTT_HOST_DEF
#define MQTT_HOST_DEF "70.12.245.102"
#endif
#ifndef MQTT_PORT_DEF
#define MQTT_PORT_DEF 1883
#endif
#ifndef MQTT_SUB_TOPIC_DEF
#define MQTT_SUB_TOPIC_DEF "response"
#endif

static const char* env_str(const char* k, const char* d){ const char* v=getenv(k); return (v&&*v)?v:d; }
static int         env_int(const char* k, int d){ const char* v=getenv(k); return (v&&*v)?atoi(v):d; }

static const char* MQTT_HOST(){ return env_str("MQTT_HOST", MQTT_HOST_DEF); }
static int         MQTT_PORT(){ return env_int("MQTT_PORT", MQTT_PORT_DEF); }
static const char* MQTT_SUB_TOPIC(){ return env_str("MQTT_SUB_TOPIC", MQTT_SUB_TOPIC_DEF); }

// ===== base64 decode (whitespace 제거 + URL-safe 허용) =====
static unsigned char* base64_decode(const char* b64, size_t len, size_t* outlen){
    if (!b64 || !outlen) return NULL;

    // 1) 공백/개행 제거 + URL-safe(-,_) -> 표준(+,/)
    char* clean = (char*)malloc(len + 1);
    if (!clean) return NULL;

    size_t w = 0;
    for (size_t i = 0; i < len; ++i) {
        unsigned char c = (unsigned char)b64[i];
        if (c == '-') { clean[w++] = '+'; continue; }
        if (c == '_') { clean[w++] = '/'; continue; }
        if (c == ' ' || c == '\r' || c == '\n' || c == '\t') continue;
        clean[w++] = (char)c;
    }
    clean[w] = '\0';

    // 2) 출력 추정 길이(여유 +4)
    size_t est = (w * 3) / 4 + 4;
    if (est > INT_MAX) { free(clean); return NULL; }

    unsigned char* buf = (unsigned char*)malloc(est);
    if (!buf) { free(clean); return NULL; }

    BIO* b64f = BIO_new(BIO_f_base64());
    if (!b64f) { free(clean); free(buf); return NULL; }
    // clean 단계에서 개행을 제거했으므로 NO_NL 사용 가능
    BIO_set_flags(b64f, BIO_FLAGS_BASE64_NO_NL);

    BIO* bmem = BIO_new_mem_buf((void*)clean, (int)w);
    if (!bmem) { BIO_free(b64f); free(clean); free(buf); return NULL; }

    bmem = BIO_push(b64f, bmem);
    int n = BIO_read(bmem, buf, (int)est);
    BIO_free_all(bmem);
    free(clean);

    if (n < 0) { free(buf); return NULL; }
    *outlen = (size_t)n; // n==0(빈 결과)도 허용
    return buf;
}

// ===== payload 파싱: "filename|base64" 또는 JSON {"filename","data"} 또는 raw base64
//   heap_buf_out: 내부에서 만든 NUL-terminated 복사본. 사용 후 free(*heap_buf_out).
static int parse_payload(const char* s, int slen,
                         const char** out_b64, int* out_b64_len,
                         char** heap_buf_out)
{
    if (!s || slen <= 0 || !out_b64 || !out_b64_len || !heap_buf_out) return 0;

    char* tmp = (char*)malloc((size_t)slen+1);
    if(!tmp) return 0;
    memcpy(tmp, s, (size_t)slen); tmp[slen]='\0';

    const char* b64 = NULL; int b64len = 0;

    if (tmp[0]=='{'){ // JSON (아주 단순한 heuristic)
        char* dkey = strstr(tmp, "\"data\"");
        if (dkey){
            dkey = strchr(dkey, ':');
            if(dkey){
                dkey++;
                while(*dkey==' '||*dkey=='\t') dkey++;
                if(*dkey=='\"'){
                    dkey++;
                    char* dend=strchr(dkey,'\"');
                    if (dend){ b64 = dkey; b64len = (int)(dend-dkey); }
                }
            }
        }
        if (!b64){ b64 = tmp; b64len = slen; } // 실패시 통째로 base64로 간주
    } else {
        char* bar = strchr(tmp, '|');
        b64 = bar ? bar+1 : tmp;
        b64len = (int)strlen(b64);
    }

    *out_b64 = b64;
    *out_b64_len = b64len;
    *heap_buf_out = tmp;
    return 1;
}

// ===== 간단 WAV 파서 (PCM 16bit little-endian만)
static int parse_wav_pcm16le(const unsigned char* data, size_t len,
                             const unsigned char** pcm_out, size_t* pcm_bytes_out,
                             int* ch_out, int* rate_out)
{
    if (len < 44) return 0;
    if (memcmp(data, "RIFF", 4)!=0 || memcmp(data+8, "WAVE", 4)!=0) return 0;

    const unsigned char* p = data + 12;
    const unsigned char* end = data + len;

    int fmt_found = 0, data_found = 0;
    int channels = 0, rate = 0, bps = 0;
    const unsigned char* pcm = NULL; size_t pcm_bytes = 0;

    while (p + 8 <= end) {
        char id[5]={0};
        memcpy(id, p, 4);
        uint32_t sz = (uint32_t)(p[4] | (p[5]<<8) | (p[6]<<16) | (p[7]<<24));
        p += 8;
        if (p + sz > end) break;

        if (memcmp(id, "fmt ", 4)==0) {
            if (sz < 16) return 0;
            uint16_t audio_fmt  = (uint16_t)(p[0] | (p[1]<<8));
            uint16_t num_ch     = (uint16_t)(p[2] | (p[3]<<8));
            uint32_t srate      = (uint32_t)(p[4] | (p[5]<<8) | (p[6]<<16) | (p[7]<<24));
            uint16_t bits       = (uint16_t)(p[14] | (p[15]<<8));
            if (audio_fmt != 1) return 0; // PCM only
            fmt_found = 1; channels = (int)num_ch; rate = (int)srate; bps = (int)bits;
        } else if (memcmp(id, "data", 4)==0) {
            data_found = 1; pcm = p; pcm_bytes = sz;
        }
        size_t adv = sz + (sz & 1); // even align
        p += adv;
    }

    if (!fmt_found || !data_found) return 0;
    if (bps != 16) return 0;

    *pcm_out = pcm;
    *pcm_bytes_out = pcm_bytes;
    *ch_out = channels;
    *rate_out = rate;
    return 1;
}

/* ===== 워밍업: 첫 재생 전에 20ms 무음 한번만 투입 ===== */
static int g_warmup_done = 0;

static void enqueue_warmup_silence_if_needed(int ch, int rate) {
    if (g_warmup_done) return;
    const int ms = 20; // 20ms
    size_t frames = (size_t)((long long)rate * ms / 1000);
    size_t samples = frames * (size_t)ch;

    short* zero = (short*)calloc(samples, sizeof(short));
    if (!zero) { g_warmup_done = 1; return; } // 메모리 부족시 스킵

    enqueue_pcm_steal(zero, frames, ch, rate); // zero는 소유권 이전
    g_warmup_done = 1;
}

/* ===== MQTT 콜백 ===== */
static void connlost(void *context, char *cause){
    (void)context;
    fprintf(stderr, "[MQTT] connection lost: %s\n", cause?cause:"(null)");
}

static int msgarrived(void *context, char *topicName, int topicLen, MQTTClient_message *message){
    (void)context; (void)topicLen;
    printf("[MQTT][CB] topic='%s' len=%d qos=%d retained=%d\n",
           topicName, message->payloadlen, message->qos, message->retained);

    const char* b64=NULL; int b64len=0; char* tmp_buf=NULL;
    if (!parse_payload((const char*)message->payload, message->payloadlen,
                       &b64, &b64len, &tmp_buf)){
        fprintf(stderr, "[MQTT][CB] parse failed\n");
        MQTTClient_freeMessage(&message);
        MQTTClient_free(topicName);
        return 1;
    }

    size_t dec_sz=0;
    unsigned char* dec = base64_decode(b64, (size_t)b64len, &dec_sz);
    if (!dec){
        fprintf(stderr, "[MQTT][CB] base64 decode failed\n");
        if (tmp_buf) free(tmp_buf);
        MQTTClient_freeMessage(&message);
        MQTTClient_free(topicName);
        return 1;
    }
    if (tmp_buf) free(tmp_buf);

    // WAV 파싱 시도
    const unsigned char* pcm_ptr = NULL;
    size_t pcm_bytes = 0;
    int ch = 0, rate = 0;
    int wav_ok = parse_wav_pcm16le(dec, dec_sz, &pcm_ptr, &pcm_bytes, &ch, &rate);

    if (!wav_ok) {
        // WAV 아니면 raw PCM16LE 라고 가정 (프로젝트 기본 RATE/CHANNELS)
        ch = CHANNELS;
        rate = RATE;
        pcm_ptr = dec;
        pcm_bytes = dec_sz;
    }

    if (pcm_bytes == 0 || (pcm_bytes % (size_t)(ch*2)) != 0) {
        fprintf(stderr, "[MQTT][CB] invalid pcm bytes=%zu ch=%d\n", pcm_bytes, ch);
        free(dec);
        MQTTClient_freeMessage(&message);
        MQTTClient_free(topicName);
        return 1;
    }

    size_t frames = pcm_bytes / (size_t)(ch * 2);

    // 🔹 첫 재생 워밍업 무음 (한 번만)
    enqueue_warmup_silence_if_needed(ch, rate);

    // playback 큐로 넘길 별도 버퍼 할당(소유권 이전)
    short* pcm = (short*)malloc(pcm_bytes);
    if (!pcm) { free(dec); MQTTClient_freeMessage(&message); MQTTClient_free(topicName); return 1; }
    memcpy(pcm, pcm_ptr, pcm_bytes);
    free(dec);

    printf("[MQTT][CB] enqueue PCM: frames=%zu ch=%d rate=%d\n", frames, ch, rate);
    enqueue_pcm_steal(pcm, frames, ch, rate);

    MQTTClient_freeMessage(&message);
    MQTTClient_free(topicName);
    return 1;
}

static void delivered(void *context, MQTTClient_deliveryToken dt){ (void)context; (void)dt; }

/* ===== 연결/종료 ===== */
mqtt_client_t mqtt_connect_response(void* user_ctx){
    (void)user_ctx;

    char address[256];
    snprintf(address, sizeof(address), "tcp://%s:%d", MQTT_HOST(), MQTT_PORT());

    MQTTClient client;
    if (MQTTClient_create(&client, address, "recv-play",
                          MQTTCLIENT_PERSISTENCE_NONE, NULL) != MQTTCLIENT_SUCCESS){
        fprintf(stderr, "[MQTT] create failed\n");
        return NULL;
    }
    if (MQTTClient_setCallbacks(client, NULL, connlost, msgarrived, delivered) != MQTTCLIENT_SUCCESS){
        MQTTClient_destroy(&client);
        fprintf(stderr, "[MQTT] setCallbacks failed\n");
        return NULL;
    }

    MQTTClient_connectOptions opts = MQTTClient_connectOptions_initializer;
    opts.keepAliveInterval = 20;
    opts.cleansession = 1;

    if (MQTTClient_connect(client, &opts) != MQTTCLIENT_SUCCESS){
        fprintf(stderr, "[MQTT] connect failed\n");
        MQTTClient_destroy(&client);
        return NULL;
    }
    printf("[MQTT] connected %s, subscribing '%s'\n", address, MQTT_SUB_TOPIC());

    int rc = MQTTClient_subscribe(client, MQTT_SUB_TOPIC(), 1);
    printf("[MQTT] subscribe rc=%d\n", rc);

    return client;
}

void mqtt_disconnect_response(mqtt_client_t client){
    if (!client) return;
    MQTTClient_disconnect(client, 1000);
    MQTTClient_destroy(&client);
}

