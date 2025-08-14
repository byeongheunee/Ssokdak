// recv_play.c — play PCM directly from memory queue (no file save)
// 각 수신 청크의 rate/ch에 맞춰 ALSA 장치를 즉시 재설정하여 속도 문제 제거

#include <stdio.h>
#include <stdlib.h>
#include <signal.h>
#include <unistd.h>
#include <alsa/asoundlib.h>
#include <pthread.h>
#include <string.h>
#include <MQTTClient.h>

#include "audio_utils.h"
#include "mqtt_response.h"   // mqtt_connect_response / mqtt_disconnect_response

#ifndef MQTT_HOST_DEF
#define MQTT_HOST_DEF "70.12.245.102"
#endif
#ifndef MQTT_PORT_DEF
#define MQTT_PORT_DEF 1883
#endif
#ifndef MQTT_SUB_TOPIC_DEF
#define MQTT_SUB_TOPIC_DEF "response"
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

static volatile sig_atomic_t stop_flag = 0;
static void on_signal(int sig) { (void)sig; stop_flag = 1; }

/* ========= PCM 메모리 큐 ========= */
typedef struct PcmChunk {
    short* data;             // interleaved PCM16
    size_t frames;           // 총 프레임 수
    int    channels;         // 채널
    int    rate;             // 샘플레이트
    struct PcmChunk* next;
} PcmChunk;

static pthread_mutex_t q_mtx = PTHREAD_MUTEX_INITIALIZER;
static pthread_cond_t  q_cv  = PTHREAD_COND_INITIALIZER;
static PcmChunk* q_head = NULL;
static PcmChunk* q_tail = NULL;

// mqtt_response.c에서 호출 (소유권 "이전" — 내부에서 free 함)
void enqueue_pcm_steal(short* samples, size_t frames, int channels, int rate) {
    if (!samples || frames == 0) return;
    PcmChunk* n = (PcmChunk*)malloc(sizeof(PcmChunk));
    if (!n) { free(samples); return; }
    n->data = samples;
    n->frames = frames;
    n->channels = channels;
    n->rate = rate;
    n->next = NULL;

    pthread_mutex_lock(&q_mtx);
    if (q_tail) q_tail->next = n; else q_head = n;
    q_tail = n;
    pthread_cond_signal(&q_cv);
    pthread_mutex_unlock(&q_mtx);
}

static int dequeue_pcm(PcmChunk** out) {
    pthread_mutex_lock(&q_mtx);
    while (!q_head && !stop_flag) {
        pthread_cond_wait(&q_cv, &q_mtx);
    }
    if (stop_flag) { pthread_mutex_unlock(&q_mtx); return 0; }
    *out = q_head;
    q_head = q_head->next;
    if (!q_head) q_tail = NULL;
    pthread_mutex_unlock(&q_mtx);
    return 1;
}

/* MQTT 이벤트 펌프 */
static void* mqtt_pump_thread(void* arg) {
    (void)arg;
    while (!stop_flag) { MQTTClient_yield(); usleep(10000); } // 10ms
    return NULL;
}

/* 재생 장치 설정: 청크의 rate/ch에 맞춰 즉시 재설정 */
static int setup_playback(snd_pcm_t **ppcm, int rate, int ch) {
    int err;
    if (*ppcm) { snd_pcm_close(*ppcm); *ppcm = NULL; }
    if ((err = snd_pcm_open(ppcm, "default", SND_PCM_STREAM_PLAYBACK, 0)) < 0) {
        fprintf(stderr, "[Audio] snd_pcm_open: %s\n", snd_strerror(err));
        return -1;
    }
    err = snd_pcm_set_params(*ppcm,
                             SND_PCM_FORMAT_S16_LE,
                             SND_PCM_ACCESS_RW_INTERLEAVED,
                             ch, rate, 1, 100000); // 100ms 목표 latency
    if (err < 0) {
        fprintf(stderr, "[Audio] snd_pcm_set_params: %s\n", snd_strerror(err));
        snd_pcm_close(*ppcm); *ppcm = NULL;
        return -1;
    }
    printf("[Audio][Spk] configured: rate=%d ch=%d\n", rate, ch);
    return 0;
}

/* 재생 스레드: 큐에서 꺼낸 PCM을 즉시 write (청크마다 장치 재설정) */
static void* playback_thread(void* arg) {
    (void)arg;
    snd_pcm_t* ph = NULL;
    int cur_rate = -1, cur_ch = -1;

    while (!stop_flag) {
        PcmChunk* c = NULL;
        if (!dequeue_pcm(&c)) break;

        if (!ph || c->rate != cur_rate || c->channels != cur_ch) {
            if (setup_playback(&ph, c->rate, c->channels) != 0) {
                fprintf(stderr, "[Audio] setup_playback failed (rate=%d ch=%d)\n", c->rate, c->channels);
                if (c) { free(c->data); free(c); }
                continue;
            }
            cur_rate = c->rate; cur_ch = c->channels;
        }

        size_t frames_left = c->frames;
        short* p = c->data;
        while (!stop_flag && frames_left > 0) {
            size_t want = frames_left > FRAME_SIZE ? FRAME_SIZE : frames_left;
            snd_pcm_sframes_t wrote = snd_pcm_writei(ph, p, (snd_pcm_sframes_t)want);
            if (wrote < 0) {
                wrote = snd_pcm_recover(ph, (int)wrote, 1);
                if (wrote < 0) {
                    fprintf(stderr, "[Audio] write recover failed, reconfig...\n");
                    if (setup_playback(&ph, c->rate, c->channels) != 0) break;
                    continue;
                }
                continue;
            }
            p += wrote * c->channels;
            frames_left -= (size_t)wrote;
        }

        free(c->data);
        free(c);
    }

    if (ph) snd_pcm_close(ph);
    return NULL;
}

int main(void) {
    signal(SIGINT,  on_signal);
    signal(SIGTERM, on_signal);

    if (ensure_output_directory() != 0) {  // 프로젝트 공용 준비 함수
        fprintf(stderr, "[Init] ensure_output_directory failed\n");
        return 1;
    }

    // MQTT 연결(구독/콜백 포함; 콜백에서 enqueue_pcm_steal 호출)
    mqtt_client_t cli = mqtt_connect_response(NULL);
    if (!cli) {
        fprintf(stderr, "[MQTT][SUB] Connect failed (%s:%d topic=%s)\n",
                MQTT_HOST(), MQTT_PORT(), MQTT_SUB_TOPIC());
        return 1;
    }
    printf("[MQTT][SUB] Connected %s:%d, topic='%s'\n",
           MQTT_HOST(), MQTT_PORT(), MQTT_SUB_TOPIC());
    printf("[MQTT] recv_play (direct) started. Ctrl+C to stop.\n");

    pthread_t th_pump, th_play;
    if (pthread_create(&th_pump, NULL, mqtt_pump_thread, NULL) != 0) {
        fprintf(stderr, "Failed to create mqtt pump thread\n");
        mqtt_disconnect_response(cli);
        return 1;
    }
    if (pthread_create(&th_play, NULL, playback_thread, NULL) != 0) {
        fprintf(stderr, "Failed to create playback thread\n");
        stop_flag = 1;
        pthread_join(th_pump, NULL);
        mqtt_disconnect_response(cli);
        return 1;
    }

    while (!stop_flag) pause();

    pthread_cond_broadcast(&q_cv);
    pthread_join(th_play, NULL);
    pthread_join(th_pump, NULL);
    mqtt_disconnect_response(cli);
    return 0;
}

