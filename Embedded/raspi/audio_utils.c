#include "audio_utils.h"
#include <sys/stat.h>
#include <stdio.h>
#include <math.h>

int init_mic(snd_pcm_t** capture_handle) {
    snd_pcm_hw_params_t* params;
    unsigned int rate = RATE;

    if (snd_pcm_open(capture_handle, PCM_DEVICE, SND_PCM_STREAM_CAPTURE, 0) < 0) {
        perror("Failed to open microphone");
        return -1;
    }

    snd_pcm_hw_params_malloc(&params);
    snd_pcm_hw_params_any(*capture_handle, params);
    snd_pcm_hw_params_set_access(*capture_handle, params, SND_PCM_ACCESS_RW_INTERLEAVED);
    snd_pcm_hw_params_set_format(*capture_handle, params, FORMAT);
    snd_pcm_hw_params_set_rate_near(*capture_handle, params, &rate, 0);
    snd_pcm_hw_params_set_channels(*capture_handle, params, CHANNELS);
    snd_pcm_hw_params(*capture_handle, params);
    snd_pcm_prepare(*capture_handle);
    snd_pcm_hw_params_free(params);

    return 0;
}

int init_speaker(snd_pcm_t** playback_handle) {
    snd_pcm_hw_params_t* params;
    unsigned int rate = RATE;

    if (snd_pcm_open(playback_handle, PCM_DEVICE, SND_PCM_STREAM_PLAYBACK, 0) < 0) {
        perror("Failed to open speaker");
        return -1;
    }

    snd_pcm_hw_params_malloc(&params);
    snd_pcm_hw_params_any(*playback_handle, params);
    snd_pcm_hw_params_set_access(*playback_handle, params, SND_PCM_ACCESS_RW_INTERLEAVED);
    snd_pcm_hw_params_set_format(*playback_handle, params, FORMAT);
    snd_pcm_hw_params_set_rate_near(*playback_handle, params, &rate, 0);
    snd_pcm_hw_params_set_channels(*playback_handle, params, CHANNELS);
    snd_pcm_hw_params(*playback_handle, params);
    snd_pcm_prepare(*playback_handle);
    snd_pcm_hw_params_free(params);

    return 0;
}

void write_wav_header(FILE* f, int sample_rate, int num_channels, int bits_per_sample, unsigned int data_size) {
    unsigned int byte_rate = sample_rate * num_channels * bits_per_sample / 8;
    unsigned short block_align = num_channels * bits_per_sample / 8;
    unsigned int chunk_size = 36 + data_size;

    fseek(f, 0, SEEK_SET);
    fwrite("RIFF", 1, 4, f);
    fwrite(&chunk_size, 4, 1, f);
    fwrite("WAVE", 1, 4, f);
    fwrite("fmt ", 1, 4, f);

    unsigned int subchunk1_size = 16;
    unsigned short audio_format = 1; // PCM

    fwrite(&subchunk1_size, 4, 1, f);
    fwrite(&audio_format, 2, 1, f);
    fwrite(&num_channels, 2, 1, f);
    fwrite(&sample_rate, 4, 1, f);
    fwrite(&byte_rate, 4, 1, f);
    fwrite(&block_align, 2, 1, f);
    fwrite(&bits_per_sample, 2, 1, f);

    fwrite("data", 1, 4, f);
    fwrite(&data_size, 4, 1, f);
}

int ensure_output_directory() {
    struct stat st = { 0 };
    if (stat(OUTPUT_DIR, &st) == -1) {
        if (mkdir(OUTPUT_DIR, 0755) == 0) {
            printf("Directory '%s' created\n", OUTPUT_DIR);
        }
        else {
            perror("Failed to create directory");
            return 1;
        }
    }
    return 0;
}

double calculate_rms(short* samples, int frame_count) {
    double sum_squares = 0.0;
    for (int i = 0; i < frame_count; i++) {
        sum_squares += samples[i] * samples[i];
    }
    return sqrt(sum_squares / frame_count);
}
