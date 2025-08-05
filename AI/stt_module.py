import os
import time
import numpy as np
import soundfile as sf
import librosa
from faster_whisper import WhisperModel
from rapidfuzz import fuzz
import logging

class CustomWhisper:
    def __init__(self):
        os.environ["HF_HUB_DISABLE_SYMLINKS_WARNING"] = "true"
        os.environ["KMP_DUPLICATE_LIB_OK"] = "TRUE"
        self.last_denoised_audio = None
        self.model = None
        self.wakewords = []

    def set_model(self, model_name):
        self.model = WhisperModel(model_name, device="cpu", compute_type="int8")
        logging.info(f"✅ STT 모델 로드 완료: {model_name}")

    def set_wakewords(self, wakewords):
        self.wakewords = wakewords
        logging.info(f"✅ 웨이크워드 설정: {self.wakewords}")

    def run(self, audio_path, language=None):
        logging.debug(f"📥 오디오 파일 불러오기: {audio_path}")
        start = time.time()

        # 1. 오디오 로드
        audio, sr = sf.read(audio_path)
        logging.debug(f"🔍 샘플링레이트: {sr}, 길이: {len(audio)}프레임, 최대 볼륨: {np.max(np.abs(audio)):.6f}")

        logging.info("🔎 STT 추론 시작...")
        segments, _ = self.model.transcribe(
            audio,
            beam_size=1,
            word_timestamps=True,
            language=language,
            vad_filter=False,
            no_speech_threshold=0.3
        )

        # 4. 후처리
        dic_list = []
        segment_count = 0
        for seg in segments:
            segment_count += 1
            if seg.no_speech_prob > 0.4:
                logging.warning(f"⚠️ 무음 확률 높아 제외됨: {seg.no_speech_prob:.2f}")
                continue
            for word in seg.words:
                dic_list.append([word.word, round(word.start, 2), round(word.end, 2)])

        result_txt = self._make_txt(dic_list)
        logging.debug(f"🧾 총 세그먼트 수: {segment_count}, 포함된 단어 수: {len(dic_list)}")
        logging.info(f"[🗣️ 최종 STT 결과]: {result_txt}")
        logging.debug(f"⏱️ STT 처리 시간: {round(time.time() - start, 2)}초")
        return dic_list, result_txt

    def _make_txt(self, dic_list):
        return ''.join([w[0] for w in dic_list])

    def save_last_audio(self, filename="denoised_output.wav"):
        if self.last_denoised_audio is not None:
            sf.write(filename, self.last_denoised_audio, 16000)
            logging.info(f"✅ 오디오 저장 완료: {filename}")
        else:
            logging.info("⚠️ 아직 STT가 수행되지 않았습니다.")


# 웨이크워드 관련
def load_single_wakeword(filepath):
    with open(filepath, encoding='utf-8') as f:
        for line in f:
            word = line.strip()
            if word:
                return [word]
    return []

def contains_wakeword(text, wakewords):
    return any(w in text for w in wakewords)

def fuzzy_contains_wakeword(text, wakewords, threshold=0.5):
    for word in wakewords:
        score = fuzz.partial_ratio(word, text)
        if score >= threshold:
            logging.info(f"🔍 유사도 {score} → 웨이크워드 '{word}' 감지됨")
            return True
    return False
