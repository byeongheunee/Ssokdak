# gcp_tts_module.py

import os
from datetime import datetime
from google.cloud import texttospeech
import logging

class GCPTTSClient:
    def __init__(self, model_dir=None, speaker_wav=None):
        self.client = texttospeech.TextToSpeechClient()
        logging.info("GCP TTS 클라이언트 초기화 완료")

    def synthesize(self, text, lang="ko", output_dir="./output"):
        os.makedirs(output_dir, exist_ok=True)
        timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
        output_path = os.path.join(output_dir, f"{timestamp}.wav")

        input_text = texttospeech.SynthesisInput(text=text)
        voice = texttospeech.VoiceSelectionParams(
            language_code="ko-KR",
            name="ko-KR-Wavenet-A"
        )
        audio_config = texttospeech.AudioConfig(
            audio_encoding=texttospeech.AudioEncoding.LINEAR16,
            pitch=1.5,              # 음 높이
            speaking_rate=1.1      # 속도 
        )

        logging.info("🎙️ TTS 생성 중...")
        response = self.client.synthesize_speech(
            input=input_text,
            voice=voice,
            audio_config=audio_config
        )

        with open(output_path, "wb") as out:
            out.write(response.audio_content)
        logging.info(f"✅ TTS 저장 완료: {output_path}")

        return output_path
