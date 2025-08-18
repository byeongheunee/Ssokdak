// rec_pub.c — preroll/postroll + hysteresis (no edge clipping)
#include <stdio.h>
#include <stdlib.h>
#include <math.h>
#include <signal.h>
#include <unistd.h>
#include <alsa/asoundlib.h>
#include <time.h>
#include <sys/types.h>
#include <sys/stat.h>
#include <string.h>
#include <errno.h>
#include <stdint.h>

#include "audio_utils.h"
#include "mqtt_send.h"

// ===== MQTT defaults =====
#ifndef MQTT_HOST_DEF
#define MQTT_HOST_DEF "70.12.245.102"
#endif
#ifndef MQTT_PORT_DEF
#define MQTT_PORT_DEF 1883
#endif
#ifndef MQTT_PUB_TOPIC_DEF
#define MQTT_PUB_TOPIC_DEF "send"
#endif

// ===== Local copy path =====
#ifndef SAVE_DIR_DEF
#define SAVE_DIR_DEF "./records"
#endif

// ===== VOX / Gate parameters (ms / dB) =====
#ifndef THRESHOLD_DB
#define THRESHOLD_DB  -20.0    // start/keep threshold
#endif
#ifndef PRE_MS
#define PRE_MS        300      // include audio before start (ms)
#endif
#ifndef POST_MS
#define POST_MS       500      // keep writing after it goes below threshold (ms)
#endif
#ifndef RELEASE_MS
#define RELEASE_MS    1500     // finalize if quiet for this long (ms)
#endif

static const char* get_env_str(const char* k, const char* d){ const char* v=getenv(k); return (v&&*v)?v:d; }
static int         get_env_int(const char* k, int d){ const char* v=getenv(k); return (v&&*v)?atoi(v):d; }
static const char* MQTT_HOST()      { return get_env_str("MQTT_HOST",      MQTT_HOST_DEF); }
static int         MQTT_PORT()      { return get_env_int("MQTT_PORT",      MQTT_PORT_DEF); }
static const char* MQTT_PUB_TOPIC() { return get_env_str("MQTT_PUB_TOPIC", MQTT_PUB_TOPIC_DEF); }
static const char* SAVE_DIR()       { return get_env_str("SAVE_DIR",       SAVE_DIR_DEF); }

static volatile sig_atomic_t stop_flag = 0;
static void on_signal(int sig){ (void)sig; stop_flag = 1; }

// --- time helpers (monotonic, ms) ---
static int64_t now_ms(void){
    struct timespec ts; clock_gettime(CLOCK_MONOTONIC, &ts);
    return (int64_t)ts.tv_sec*1000 + ts.tv_nsec/1000000;
}

// --- dir utils ---
static int ensure_dir(const char* path){
    struct stat st;
    if (stat(path, &st)==0){ if (S_ISDIR(st.st_mode)) return 0; errno=ENOTDIR; return -1; }
    if (mkdir(path, 0777)==0) return 0;
    if (errno==EEXIST) return 0;
    return -1;
}

// --- file copy ---
static int copy_file(const char* src, const char* dst){
    FILE *in=fopen(src,"rb"); if(!in){ perror("[LocalCopy] fopen(src)"); return -1; }
    FILE *out=fopen(dst,"wb"); if(!out){ perror("[LocalCopy] fopen(dst)"); fclose(in); return -1; }
    char buf[8192]; size_t n; int ret=0;
    while((n=fread(buf,1,sizeof(buf),in))>0){ if(fwrite(buf,1,n,out)!=n){ perror("[LocalCopy] fwrite"); ret=-1; break; } }
    if(ferror(in)){ perror("[LocalCopy] fread"); ret=-1; }
    fclose(out); fclose(in); return ret;
}
static void save_local_copy(const char* src_fullpath){
    const char* base=strrchr(src_fullpath,'/'); base= base? base+1: src_fullpath;
    const char* dir= SAVE_DIR();
    if (ensure_dir(dir)!=0){ fprintf(stderr,"[LocalCopy] ensure_dir('%s') failed: %s\n", dir, strerror(errno)); return; }
    char dst[1024]; snprintf(dst,sizeof(dst),"%s/%s",dir,base);
    if (copy_file(src_fullpath,dst)==0) printf("[LocalCopy] saved: %s\n", dst);
    else fprintf(stderr,"[LocalCopy] copy failed: %s -> %s\n", src_fullpath, dst);
}

// --- simple circular prebuffer (short samples) ---
typedef struct {
    short* data;
    size_t cap;   // samples
    size_t head;  // next write idx
    size_t size;  // current used (<= cap)
} prebuf_t;

static void prebuf_init(prebuf_t* pb, size_t cap_samples){
    pb->data = (short*)malloc(sizeof(short)*cap_samples);
    pb->cap = cap_samples; pb->head=0; pb->size=0;
}
static void prebuf_free(prebuf_t* pb){ free(pb->data); pb->data=NULL; pb->cap=pb->head=pb->size=0; }
static void prebuf_push(prebuf_t* pb, const short* samples, size_t nsamp){
    if (!pb->data || pb->cap==0) return;
    for (size_t i=0;i<nsamp;i++){
        pb->data[pb->head] = samples[i];
        pb->head = (pb->head+1)%pb->cap;
        if (pb->size < pb->cap) pb->size++;
    }
}
static void prebuf_dump_to_file(prebuf_t* pb, FILE* out){
    if (!pb->data || pb->size==0) return;
    size_t start = (pb->head + pb->cap - pb->size) % pb->cap;
    size_t to_end = pb->cap - start;
    if (pb->size <= to_end){
        fwrite(pb->data + start, sizeof(short), pb->size, out);
    }else{
        fwrite(pb->data + start, sizeof(short), to_end, out);
        fwrite(pb->data, sizeof(short), pb->size - to_end, out);
    }
}

// ==================== MAIN ====================
int main(void){
    signal(SIGINT,  on_signal);
    signal(SIGTERM, on_signal);

    if (ensure_output_directory()!=0){ fprintf(stderr,"[Init] ensure_output_directory failed\n"); return 1; }

    snd_pcm_t* capture=NULL;
    if (init_mic(&capture)!=0){ fprintf(stderr,"[Init] Mic init failed\n"); return 1; }

    // Query actual hw params
    unsigned int cap_rate=0; int cap_ch=0;
    snd_pcm_hw_params_t* cur; snd_pcm_hw_params_alloca(&cur);
    if (snd_pcm_hw_params_current(capture, cur)==0){
        snd_pcm_hw_params_get_rate(cur, &cap_rate, 0);
        snd_pcm_hw_params_get_channels(cur, &cap_ch);
    }
    if (!cap_rate) cap_rate = RATE;
    if (!cap_ch)   cap_ch   = CHANNELS;
    printf("[Audio][Mic] actual rate=%u, ch=%d\n", cap_rate, cap_ch);

    // Buffers
    short* frame_buf = (short*)malloc(sizeof(short)*FRAME_SIZE*cap_ch);
    if (!frame_buf){ fprintf(stderr,"malloc failed\n"); return 1; }

    // Prebuffer for PRE_MS
    size_t pre_samp_cap = (size_t)((uint64_t)cap_rate * PRE_MS / 1000) * cap_ch;
    if (pre_samp_cap < (size_t)FRAME_SIZE*cap_ch) pre_samp_cap = (size_t)FRAME_SIZE*cap_ch;
    prebuf_t pre; prebuf_init(&pre, pre_samp_cap);

    printf("[Record] rec_pub started. Ctrl+C to stop.\n");

    int recording = 0;
    FILE*  wav = NULL;
    unsigned int wav_bytes = 0;
    char fullpath[512]={0};

    int64_t last_loud_ms = 0;    // last time above threshold
    int64_t rec_start_ms = 0;

    while(!stop_flag){
        int frames = snd_pcm_readi(capture, frame_buf, FRAME_SIZE);
        if (frames <= 0){ snd_pcm_prepare(capture); continue; }

        // push to preroll buffer (always)
        size_t nsamp = (size_t)frames * cap_ch;
        prebuf_push(&pre, frame_buf, nsamp);

        // level
        double rms = calculate_rms(frame_buf, (int)nsamp);
        double db  = 20.0*log10(rms/32768.0 + 1e-6);
        int64_t tnow = now_ms();

        if (db >= THRESHOLD_DB){
            last_loud_ms = tnow;
            if (!recording){
                // open file and dump preroll
                time_t now=time(NULL); struct tm* ti=localtime(&now);
                char date_dir[64]; char fname[256];
                strftime(date_dir,sizeof(date_dir), OUTPUT_DIR"/%Y%m%d", ti);
                if (access(date_dir,F_OK)==-1) mkdir(date_dir,0777);
                strftime(fname,sizeof(fname), "%Y%m%d_%H%M%S.wav", ti);
                snprintf(fullpath,sizeof(fullpath), "%s/%s", date_dir, fname);

                wav = fopen(fullpath,"wb");
                if (!wav){ perror("fopen"); continue; }
                char header[44]={0}; fwrite(header,sizeof(header),1,wav);
                wav_bytes = 0;
                recording = 1;
                rec_start_ms = tnow;
                // dump preroll first
                prebuf_dump_to_file(&pre, wav);
                wav_bytes += (unsigned int)(pre.size * sizeof(short));
                printf("[Record] START %s (db=%.1f) preroll=%zu samples\n", fullpath, db, pre.size);
            }
        }

        if (recording){
            // keep writing while above threshold OR within post window
            if ( (db >= THRESHOLD_DB) || (tnow - last_loud_ms <= POST_MS) ){
                fwrite(frame_buf, sizeof(short), nsamp, wav);
                wav_bytes += (unsigned int)(nsamp * sizeof(short));
            }

            // finalize if quiet long enough
            if (tnow - last_loud_ms >= RELEASE_MS){
                write_wav_header(wav, (int)cap_rate, cap_ch, 16, wav_bytes);
                fclose(wav); wav=NULL;
                recording=0;

                // local copy
                save_local_copy(fullpath);

                // MQTT send
                mqtt_client_t mqtt = mqtt_connect();
                if (mqtt){
                    printf("[MQTT][PUB] Connected %s:%d topic='%s'\n", MQTT_HOST(), MQTT_PORT(), MQTT_PUB_TOPIC());
                    printf("[MQTT][PUB] Sending: %s\n", fullpath);
                    mqtt_send_file(mqtt, fullpath);
                    printf("[MQTT][PUB] Sent.\n");
                    mqtt_disconnect(&mqtt);
                }else{
                    fprintf(stderr,"[MQTT][PUB] Connect failed (%s:%d topic=%s)\n",
                            MQTT_HOST(), MQTT_PORT(), MQTT_PUB_TOPIC());
                }
                // reset preroll buffer after finalize
                pre.size = 0; pre.head = 0;
            }
        }

        usleep(20000);
    }

    // graceful shutdown
    if (recording && wav){
        write_wav_header(wav, (int)cap_rate, cap_ch, 16, wav_bytes);
        fclose(wav);
        save_local_copy(fullpath);
        mqtt_client_t mqtt = mqtt_connect();
        if (mqtt){ mqtt_send_file(mqtt, fullpath); mqtt_disconnect(&mqtt); }
    }

    prebuf_free(&pre);
    free(frame_buf);
    snd_pcm_close(capture);
    printf("[Record] rec_pub stopped.\n");
    return 0;
}

