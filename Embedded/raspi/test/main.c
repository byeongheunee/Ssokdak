#include <stdio.h>
#include <stdlib.h>
#include <math.h>
#include <signal.h>
#include <unistd.h>
#include <alsa/asoundlib.h>
#include <pthread.h>
#include <time.h>
#include <string.h>
#include <dirent.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <limits.h>

#include "audio_utils.h"
#include "mqtt_utils.h"   // 추가: MQTT 전송 유틸

#define MAX_PLAYED_FILES 1000

volatile int stop_flag = 0;
pthread_mutex_t lock = PTHREAD_MUTEX_INITIALIZER;

char played_files[MAX_PLAYED_FILES][256];
int played_count = 0;

int is_file_played(const char* filename) {
    for (int i = 0; i < played_count; ++i) {
        if (strcmp(played_files[i], filename) == 0) return 1;
    }
    return 0;
}

void mark_file_played(const char* filename) {
    if (played_count < MAX_PLAYED_FILES) {
        snprintf(played_files[played_count], sizeof(played_files[played_count]), "%s", filename);
        played_count++;
    }
}

void* record_thread(void* arg) {
    snd_pcm_t* capture_handle;
    if (init_mic(&capture_handle) != 0) return NULL;

    printf("녹음 스레드 시작\n");
    int is_recording = 0;
    short buffer[FRAME_SIZE];
    FILE* wav_file = NULL;
    unsigned int wav_data_size = 0;
    time_t quiet_start = 0;
    char fullpath[512] = { 0 };  // 파일 경로 저장용

    while (!stop_flag) {
        int frames = snd_pcm_readi(capture_handle, buffer, FRAME_SIZE);

        if (frames == -EPIPE) {
            printf("초기화 (오버런 발생)\n");
            snd_pcm_prepare(capture_handle);
            continue;
        }
        else if (frames < 0) {
            fprintf(stderr, "캡처 에러: %s\n", snd_strerror(frames));
            snd_pcm_prepare(capture_handle);
            continue;
        }

        double rms = calculate_rms(buffer, frames);
        double db = 20.0 * log10(rms / 32768.0 + 1e-6);
        printf("dB: %.2f\n", db);

        pthread_mutex_lock(&lock);

        if (db >= -30.0) {
            quiet_start = 0;
            if (!is_recording) {
                time_t rawtime;
                struct tm* timeinfo;
                char date_folder[64];
                char filename[256];

                time(&rawtime);
                timeinfo = localtime(&rawtime);

                // 날짜 폴더 경로 생성: OUTPUT_DIR/%Y%m%d
                strftime(date_folder, sizeof(date_folder), OUTPUT_DIR"/%Y%m%d", timeinfo);

                // 날짜 폴더가 없다면 생성
                if (access(date_folder, F_OK) == -1) {
                    if (mkdir(date_folder, 0777) == -1) {
                        perror("날짜 폴더 생성 실패");
                        pthread_mutex_unlock(&lock);
                        continue;
                    }
                }

                // 파일 경로: OUTPUT_DIR/%Y%m%d/%Y%m%d_%H%M%S.wav
                strftime(filename, sizeof(filename), "%Y%m%d_%H%M%S.wav", timeinfo);
                snprintf(fullpath, sizeof(fullpath), "%s/%s", date_folder, filename);

                wav_file = fopen(fullpath, "wb");
                if (!wav_file) {
                    perror("녹음 파일 열기 실패");
                    pthread_mutex_unlock(&lock);
                    continue;
                }

                char header[44] = { 0 };
                fwrite(header, sizeof(header), 1, wav_file);
                wav_data_size = 0;
                is_recording = 1;
                printf("녹음 시작: %s\n", fullpath);
            }

            if (is_recording && wav_file) {
                fwrite(buffer, sizeof(short), frames, wav_file);
                fflush(wav_file);
                wav_data_size += frames * CHANNELS * sizeof(short);
            }
        }
        else {
            if (quiet_start == 0) {
                quiet_start = time(NULL);
            }
            else {
                time_t now = time(NULL);
                if (now - quiet_start >= 5 && is_recording) {
                    printf("녹음 중지\n");
                    is_recording = 0;
                    if (wav_file) {
                        write_wav_header(wav_file, RATE, CHANNELS, 16, wav_data_size);
                        fclose(wav_file);
                        wav_file = NULL;

                        // MQTT 전송
                        mqtt_client_t mqtt = mqtt_connect();
                        if (mqtt) {
                            mqtt_send_file(mqtt, fullpath);
                            mqtt_disconnect(&mqtt);   // 포인터 주소 전달로 수정
                        }
                        wav_data_size = 0;
                    }
                }
            }
        }

        pthread_mutex_unlock(&lock);
        usleep(20000);
    }

    pthread_mutex_lock(&lock);
    if (is_recording && wav_file) {
        write_wav_header(wav_file, RATE, CHANNELS, 16, wav_data_size);
        fclose(wav_file);
        printf("녹음 파일 저장 완료\n");

        // MQTT 전송
        mqtt_client_t mqtt = mqtt_connect();
        if (mqtt) {
            mqtt_send_file(mqtt, fullpath);
            mqtt_disconnect(&mqtt);    // 포인터 주소 전달로 수정
        }
    }
    pthread_mutex_unlock(&lock);

    snd_pcm_close(capture_handle);
    return NULL;
}

void* play_thread(void* arg) {
    snd_pcm_t* playback_handle;
    if (init_speaker(&playback_handle) != 0) return NULL;

    printf("재생 스레드 시작\n");

    while (!stop_flag) {
        DIR* dir;
        struct dirent* entry;
        char filepath[512];

        dir = opendir(OUTPUT_DIR);
        if (!dir) {
            perror("디렉터리 열기 실패");
            break;
        }

        time_t oldest_time = LONG_MAX;
        char oldest_file[512] = "";

        while ((entry = readdir(dir)) != NULL) {
            if (strstr(entry->d_name, ".wav") != NULL) {
                snprintf(filepath, sizeof(filepath), OUTPUT_DIR"/%s", entry->d_name);
                if (is_file_played(filepath)) continue;
                struct stat st;
                if (stat(filepath, &st) == 0 && st.st_mtime < oldest_time) {
                    oldest_time = st.st_mtime;
                    snprintf(oldest_file, sizeof(oldest_file), "%s", filepath);
                }
            }
        }
        closedir(dir);

        if (strlen(oldest_file) > 0) {
            printf("재생 중: %s\n", oldest_file);

            FILE* fp = fopen(oldest_file, "rb");
            if (!fp) {
                perror("파일 열기 실패");
                continue;
            }

            fseek(fp, 44, SEEK_SET);
            short temp_buffer[FRAME_SIZE];
            int read_frames;

            while ((read_frames = fread(temp_buffer, sizeof(short), FRAME_SIZE, fp)) > 0 && !stop_flag) {
                snd_pcm_prepare(playback_handle);
                int written = snd_pcm_writei(playback_handle, temp_buffer, read_frames);
                if (written < 0) {
                    fprintf(stderr, "재생 오류: %s\n", snd_strerror(written));
                    snd_pcm_prepare(playback_handle);
                }
            }

            fclose(fp);
            mark_file_played(oldest_file);
            usleep(500000);
        }

        usleep(1000000);
    }

    snd_pcm_close(playback_handle);
    return NULL;
}

int main() {
    if (ensure_output_directory() != 0) {
        return 1;
    }

    pthread_t rec_thread, pl_thread;

    if (pthread_create(&rec_thread, NULL, record_thread, NULL) != 0) {
        fprintf(stderr, "녹음 스레드 생성 실패\n");
        return 1;
    }

    if (pthread_create(&pl_thread, NULL, play_thread, NULL) != 0) {
        fprintf(stderr, "재생 스레드 생성 실패\n");
        stop_flag = 1;
        pthread_join(rec_thread, NULL);
        return 1;
    }

    printf("녹음 중... 종료하려면 'd' 입력 후 Enter\n");

    char input[10];
    while (1) {
        if (fgets(input, sizeof(input), stdin) != NULL) {
            if (input[0] == 'd' || input[0] == 'D') {
                stop_flag = 1;
                break;
            }
        }
    }

    pthread_join(rec_thread, NULL);
    pthread_join(pl_thread, NULL);
    printf("프로그램 종료\n");

    return 0;
}
