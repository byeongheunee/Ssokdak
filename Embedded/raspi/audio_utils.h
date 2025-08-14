#ifndef AUDIO_UTILS_H
#define AUDIO_UTILS_H

#include <alsa/asoundlib.h>

// 디렉터리 이름 및 ALSA 기본 설정
// #define OUTPUT_DIR는 임베디드 폴더안 data에 저장
#define OUTPUT_DIR "/home/pi/Desktop/S13P11A103/Embedded/raspi/data"
#define PCM_DEVICE "plughw:2,0"
#define RATE 16000
#define CHANNELS 1
#define FORMAT SND_PCM_FORMAT_S16_LE
#define FRAME_SIZE 1024

#define FRAMES_PER_CHUNK CHUNK_SIZE
#define SECONDS_PER_FILE 5
#define FRAMES_PER_FILE (RATE * SECONDS_PER_FILE)
#define TOTAL_FRAMES (RATE * 60)

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 🎙️ 마이크(캡처 디바이스)를 초기화합니다.
 * @param capture_handle 초기화된 캡처 핸들 포인터를 반환합니다.
 * @return 0: 성공, 음수: 실패
 */
int init_mic(snd_pcm_t **capture_handle);

/**
 * 🔊 스피커(재생 디바이스)를 초기화합니다.
 * @param playback_handle 초기화된 재생 핸들 포인터를 반환합니다.
 * @return 0: 성공, 음수: 실패
 */
int init_speaker(snd_pcm_t **playback_handle);

/**
 * 📁 OUTPUT_DIR(기본값: "audio_files") 디렉터리가 없으면 생성합니다.
 * @return 0: 성공 또는 이미 존재함, 1: 생성 실패
 */
int ensure_output_directory();

/**
 * @brief 16비트 오디오 샘플 배열의 Root Mean Square (RMS)를 계산합니다.
 *
 * @param samples    short 형 배열 (PCM 오디오 샘플)
 * @param frame_count 샘플 개수 (프레임 수)
 * @return double     RMS 값
 */
double calculate_rms(short* samples, int frame_count);

/**
 * @brief WAV 파일의 헤더(44바이트)를 작성합니다.
 *
 * @param f              fopen으로 연 파일 포인터 (wb 또는 r+b 모드)
 * @param sample_rate    샘플레이트 (예: 16000)
 * @param num_channels   채널 수 (1 = 모노, 2 = 스테레오)
 * @param bits_per_sample 샘플당 비트 수 (예: 16)
 * @param data_size      데이터 길이 (바이트 단위)
 */
void write_wav_header(FILE* f, int sample_rate, int num_channels, int bits_per_sample, unsigned int data_size);

#ifdef __cplusplus
}
#endif

#endif // AUDIO_UTILS_H

