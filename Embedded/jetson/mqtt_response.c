#include "mqtt_response.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <time.h>
#include <limits.h>
#include <errno.h>
#include <pthread.h>
#include <sys/utsname.h>

#include <openssl/bio.h>
#include <openssl/evp.h>

// 저장 경로: 두 곳 모두에 저장
#define OUTPUT_DIR1 "/home/a103/Desktop/S13P11A103/AI/data"
#define OUTPUT_DIR2 "/home/a103/Desktop/S13P11A103/Embedded/records/received"

#define MQTT_QOS 1
#define CLIENT_ID_BASE "jetson-sub"

static const char *g_sub_topic = NULL;

// ---- mkdir -p
static int ensure_dir_p(const char *path){
    if(!path||!*path) return -1;
    char tmp[PATH_MAX]; snprintf(tmp, sizeof(tmp), "%s", path);
    size_t len=strlen(tmp); if(len==0) return -1;
    if(tmp[len-1]=='/') tmp[len-1]='\0';
    for(char *p=tmp+1; *p; ++p){
        if(*p=='/'){
            *p='\0';
            if(mkdir(tmp,0777)!=0 && errno!=EEXIST) return -1;
            *p='/';
        }
    }
    if(mkdir(tmp,0777)!=0 && errno!=EEXIST) return -1;
    return 0;
}

static unsigned char* base64_decode(const char* b64_str, size_t* out_len){
    BIO *bio=NULL,*b64=NULL;
    int decodeLen=(int)strlen(b64_str);
    unsigned char* buffer=(unsigned char*)malloc(decodeLen);
    if(!buffer) return NULL;
    bio=BIO_new_mem_buf((void*)b64_str,-1);
    b64=BIO_new(BIO_f_base64());
    if(!bio||!b64){ if(bio)BIO_free(bio); if(b64)BIO_free(b64); free(buffer); return NULL; }
    bio=BIO_push(b64,bio);
    BIO_set_flags(bio,BIO_FLAGS_BASE64_NO_NL);
    *out_len=(size_t)BIO_read(bio,buffer,decodeLen);
    BIO_free_all(bio);
    if((int)*out_len<=0){ free(buffer); return NULL; }
    return buffer;
}

static int save_to_base_dir(const char* base_dir,const char* date_str,const char* filename,
                            const unsigned char* data,size_t len){
    char date_folder[PATH_MAX], filepath[PATH_MAX];
    snprintf(date_folder,sizeof(date_folder),"%s/%s",base_dir,date_str);
    if(ensure_dir_p(date_folder)!=0){ fprintf(stderr,"[MQTT] mkdir -p failed: %s (errno=%d)\n",date_folder,errno); return -1; }
    snprintf(filepath,sizeof(filepath),"%s/%s",date_folder,filename);
    FILE* fp=fopen(filepath,"wb");
    if(!fp){ fprintf(stderr,"[MQTT] fopen failed: %s (errno=%d)\n",filepath,errno); return -1; }
    size_t w=fwrite(data,1,len,fp);
    fclose(fp);
    if(w!=len){ fprintf(stderr,"[MQTT] Partial write: %s (wrote=%zu of %zu)\n",filepath,w,len); return -1; }
    printf("[MQTT] ✅ Saved: %s\n", filepath);
    return 0;
}

// ---- 고유 ClientID
static void make_client_id(char *out,size_t n){
    struct utsname u; uname(&u);
    snprintf(out,n,"%s-%s-%ld",CLIENT_ID_BASE,u.nodename,(long)getpid());
}

// ---- 워커 스레드(무거운 처리)
typedef struct{
    char *topic;
    char *payload; // "filename|<base64...>"
    size_t plen;
} job_t;

static void* worker_proc(void* arg){
    job_t* job=(job_t*)arg;
    char* payload=job->payload;

    fprintf(stdout,"[MQTT] ↩ worker start bytes=%zu preview=\"%.120s\"\n",job->plen,payload);

    char* sep=strchr(payload,'|');
    if(!sep){ fprintf(stderr,"[MQTT] Invalid payload format (no '|')\n"); goto OUT; }

    *sep='\0';
    char* filename=payload;
    char* b64_data=sep+1;

    char date_str[9];
    time_t raw=time(NULL);
    struct tm* ti=localtime(&raw);
    strftime(date_str,sizeof(date_str),"%Y%m%d",ti);

    size_t decoded_len=0;
    unsigned char* decoded=base64_decode(b64_data,&decoded_len);
    if(decoded){
        (void)save_to_base_dir(OUTPUT_DIR1,date_str,filename,decoded,decoded_len);
// (void)save_to_base_dir(OUTPUT_DIR2,date_str,filename,decoded,decoded_len);
        free(decoded);
    }else{
        fprintf(stderr,"[MQTT] Base64 decode failed for file: %s\n",filename);
    }

OUT:
    free(job->topic);
    free(job->payload);
    free(job);
    return NULL;
}

// ---- Paho 콜백
static void on_connection_lost(void* context,char* cause){
    (void)context;
    fprintf(stderr,"[MQTT] 🔌 connection lost: %s\n", cause?cause:"(null)");
}

// messageArrived: 가볍게 → 워커에게 위임
static int message_arrived_callback(void* context,char* topicName,int topicLen,MQTTClient_message* message){
    (void)context;

    char *topic_copy=NULL;
    if(topicName){
        size_t n=(topicLen>0)?(size_t)topicLen:strlen(topicName);
        topic_copy=(char*)malloc(n+1);
        if(topic_copy){ memcpy(topic_copy,topicName,n); topic_copy[n]='\0'; }
    }

    if(!message||!message->payload){
        fprintf(stderr,"[MQTT] (cb) empty message\n");
        MQTTClient_freeMessage(&message);
        MQTTClient_free(topicName);
        return 1;
    }

    size_t plen=(size_t)message->payloadlen;
    char *payload_copy=(char*)malloc(plen+1);
    if(!payload_copy){
        MQTTClient_freeMessage(&message);
        MQTTClient_free(topicName);
        return 1;
    }
    memcpy(payload_copy,message->payload,plen);
    payload_copy[plen]='\0';

    job_t* job=(job_t*)calloc(1,sizeof(job_t));
    job->topic=topic_copy;
    job->payload=payload_copy;
    job->plen=plen;

    pthread_t th; pthread_attr_t attr;
    pthread_attr_init(&attr);
    pthread_attr_setdetachstate(&attr,PTHREAD_CREATE_DETACHED);
    if(pthread_create(&th,&attr,worker_proc,job)!=0){
        fprintf(stderr,"[MQTT] worker spawn failed\n");
        free(job->topic); free(job->payload); free(job);
    }
    pthread_attr_destroy(&attr);

    MQTTClient_freeMessage(&message);
    MQTTClient_free(topicName);
    return 1;
}

// ---- 수동 재연결 스레드 (구버전 Paho 호환)
typedef struct {
    MQTTClient client;
    char       sub_topic[128];
    MQTTClient_connectOptions conn_opts; // 구조체 복사
    volatile int stop;
    pthread_t  th;
} reconn_ctx_t;

static reconn_ctx_t g_reconn;

static void* reconn_thread(void* arg){
    reconn_ctx_t* ctx=(reconn_ctx_t*)arg;
    while(!ctx->stop){
        if(!MQTTClient_isConnected(ctx->client)){
            int rc = MQTTClient_connect(ctx->client, &ctx->conn_opts);
            if(rc==MQTTCLIENT_SUCCESS){
                int rc2 = MQTTClient_subscribe(ctx->client, ctx->sub_topic, MQTT_QOS);
                if(rc2==MQTTCLIENT_SUCCESS){
                    fprintf(stdout,"[MQTT] 🔁 Reconnected & resubscribed '%s'\n", ctx->sub_topic);
                }else{
                    fprintf(stderr,"[MQTT] resubscribe failed rc=%d\n", rc2);
                }
            }else{
                fprintf(stderr,"[MQTT] reconnect failed rc=%d\n", rc);
            }
        }
        sleep(2);
    }
    return NULL;
}

// ---- 공개 API
mqtt_client_t mqtt_connect_with_response(const char* host,int port,const char* sub_topic){
    MQTTClient client;
    MQTTClient_connectOptions conn_opts = MQTTClient_connectOptions_initializer;

    char address[256]; snprintf(address,sizeof(address),"tcp://%s:%d",host,port);

    char client_id[128]; make_client_id(client_id,sizeof(client_id));
    if(MQTTClient_create(&client,address,client_id,MQTTCLIENT_PERSISTENCE_NONE,NULL)!=MQTTCLIENT_SUCCESS){
        fprintf(stderr,"[MQTT] create failed: %s\n", address);
        return NULL;
    }

    g_sub_topic = sub_topic;

    MQTTClient_setCallbacks(client, client, on_connection_lost, message_arrived_callback, NULL);

    // 구버전 호환 옵션만 사용
    conn_opts.keepAliveInterval = 60;
    conn_opts.cleansession = 1;
    conn_opts.retryInterval = 1;   // (지원되는 필드)

    int rc = MQTTClient_connect(client, &conn_opts);
    if(rc!=MQTTCLIENT_SUCCESS){
        fprintf(stderr,"[MQTT] connect failed rc=%d (%s)\n", rc, address);
        MQTTClient_destroy(&client);
        return NULL;
    }

    printf("[MQTT] ✅ Connected: %s (clientId=%s)\n", address, client_id);

    rc = MQTTClient_subscribe(client, sub_topic, MQTT_QOS);
    if(rc!=MQTTCLIENT_SUCCESS){
        fprintf(stderr,"[MQTT] subscribe failed rc=%d topic='%s'\n", rc, sub_topic);
        MQTTClient_disconnect(client, 10000);
        MQTTClient_destroy(&client);
        return NULL;
    }
    printf("[MQTT] 📡 Subscribed: topic='%s' qos=%d\n", sub_topic, MQTT_QOS);

    // 수동 재연결 스레드 시작
    memset(&g_reconn,0,sizeof(g_reconn));
    g_reconn.client = client;
    strncpy(g_reconn.sub_topic, sub_topic, sizeof(g_reconn.sub_topic)-1);
    g_reconn.conn_opts = conn_opts; // 구조체 복사(포인터 없음)
    g_reconn.stop = 0;
    if(pthread_create(&g_reconn.th, NULL, reconn_thread, &g_reconn)!=0){
        fprintf(stderr,"[MQTT] WARN: reconn thread spawn failed (continue without auto-reconnect)\n");
    }

    return client;
}

void mqtt_disconnect(mqtt_client_t* client){
    if(client && *client){
        // 재연결 스레드 종료
        g_reconn.stop = 1;
        if(g_reconn.th){
            pthread_join(g_reconn.th, NULL);
            g_reconn.th = 0;
        }
        MQTTClient_disconnect(*client, 10000);
        MQTTClient_destroy(client);
        *client = NULL;
        printf("[MQTT] Disconnected\n");
    }
}

