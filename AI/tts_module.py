# tts_module.py

import os
import torch
import torchaudio
from datetime import datetime
from TTS.tts.configs.xtts_config import XttsConfig
from TTS.tts.models.xtts import Xtts
import logging


class XTTSGenerator:
    def __init__(self,
                 model_dir="./tts_model",
                 speaker_wav="IU.wav",
                 device="cuda" if torch.cuda.is_available() else "cpu"):

        self.device = device
        self.model_dir = model_dir
        self.speaker_wav_path = os.path.join(model_dir, speaker_wav)

        self.config_path = os.path.join(model_dir, "config.json")
        self.checkpoint_path = os.path.join(model_dir, "xtts_quantized_model.pth")
        self.vocab_path = os.path.join(model_dir, "vocab.json")

        # Load config
        logging.info("XTTS 모델 로딩 중...")
        self.config = XttsConfig()
        self.config.load_json(self.config_path)
        self.model = Xtts.init_from_config(self.config)
        self.model.load_checkpoint(
            self.config,
            checkpoint_path=self.checkpoint_path,
            vocab_path=self.vocab_path,
            checkpoint_dir=self.model_dir,
            speaker_file_path=None,
            use_deepspeed=False
        )
        self.model.to(self.device)

        self.gpt_cond_latent, self.speaker_embedding = self.model.get_conditioning_latents(
            audio_path=[self.speaker_wav_path]
        )

    def synthesize(self, text, lang="ko", output_dir="./output"):
        os.makedirs(output_dir, exist_ok=True)

        timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
        output_path = os.path.join(output_dir, f"{timestamp}.wav")

        logging.info("TTS 추론 시작...")
        out = self.model.inference(
            text,
            lang,
            self.gpt_cond_latent,
            self.speaker_embedding,
            temperature=0.7,
        )
        wav_tensor = torch.tensor(out["wav"]).unsqueeze(0)
        torchaudio.save(output_path, wav_tensor, 24000)

        logging.info(f"TTS 오디오 저장 완료: {output_path}")
        return output_path
