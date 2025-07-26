import os
import time
import numpy as np
import soundfile as sf
import noisereduce as nr
import librosa
from faster_whisper import WhisperModel
from rapidfuzz import fuzz

class CustomWhisper:
    def __init__(self):
        try: os.environ["HF_HUB_DISABLE_SYMLINKS_WARNING"] = "true"
        except: pass
        try: os.environ["KMP_DUPLICATE_LIB_OK"] = "TRUE"
        except: pass
        self.last_denoised_audio = None
        self.model = None
        self.wakewords = []

    def set_model(self, model_name):
        self.model = WhisperModel(model_name, device="cpu", compute_type="int8")
        print(f"✅ STT 모델 로드 완료: {model_name}")

    def set_wakewords(self, wakewords):
        self.wakewords = wakewords
        print(f"✅ 웨이크워드 설정: {self.wakewords}")

    def run(self, audio_path, language=None):
        start = time.time()

        # 1. 오디오 로드
        audio, sr = sf.read(audio_path)
        if sr != 16000:
            print(f"⚠️ 샘플링 레이트 변환 중: {sr} → 16000")
            audio = librosa.resample(audio, orig_sr=sr, target_sr=16000)
            sr = 16000

        audio = audio.astype(np.float32)

        # 2. 노이즈 제거
        
        noise_clip = audio[:int(sr * 0.5)]
        if np.max(np.abs(audio)) < 1e-4:
            print("⚠️ 오디오 신호가 너무 작아서 노이즈 제거 생략")
            denoised = audio
        else:
            denoised = nr.reduce_noise(y=audio, y_noise=noise_clip, sr=sr, prop_decrease=0.2)
        denoised = audio
        self.last_denoised_audio = denoised

        # 3. STT 추론
        segments, _ = self.model.transcribe(
            denoised,
            beam_size=5,
            word_timestamps=True,
            language=language,
            vad_filter=True,
            no_speech_threshold=0.3
        )

        # 4. 후처리
        dic_list = []
        for seg in segments:
            if seg.no_speech_prob > 0.6:
                continue
            for word in seg.words:
                dic_list.append([word.word, round(word.start, 2), round(word.end, 2)])

        result_txt = self._make_txt(dic_list)
        self.spent_time = round(time.time() - start, 2)
        return dic_list, result_txt

    def _make_txt(self, dic_list):
        return ''.join([w[0] for w in dic_list])

    def save_last_audio(self, filename="denoised_output.wav"):
        if self.last_denoised_audio is not None:
            sf.write(filename, self.last_denoised_audio, 16000)
            print(f"✅ 노이즈 제거 오디오 저장됨: {filename}")
        else:
            print("⚠️ 아직 STT가 수행되지 않았습니다.")

# 🔹 웨이크워드 텍스트 파일 로딩 함수
def load_single_wakeword(filepath):
    with open(filepath, encoding='utf-8') as f:
        for line in f:
            word = line.strip()
            if word:
                return [word]
    return []

# 🔸 단순 포함 여부 판단 (백업용)
def contains_wakeword(text, wakewords):
    return any(w in text for w in wakewords)

# ✅ 유사도 기반 웨이크워드 판단
def fuzzy_contains_wakeword(text, wakewords, threshold=85):
    for word in wakewords:
        score = fuzz.partial_ratio(word, text)
        if score >= threshold:
            print(f"🔍 유사도 {score} → 웨이크워드 '{word}' 감지됨")
            return True
    return False