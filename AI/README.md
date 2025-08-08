# 🎙️ AIoT 실시간 대화 시스템 (STT → Wakeword → LLM → TTS → Emotion)

이 프로젝트는 IoT 기기에서 음성을 실시간으로 받아:
1. 음성 → 텍스트 (STT)
2. 웨이크워드 감지 후
3. LLM 기반 답변 생성
4. TTS를 통해 음성 응답
5. 감정 및 위험어 분석 후 기록

---

## 📦 설치 환경

- Python 3.10
- Conda 또는 venv 권장
- GPU 권장 (TTS 성능 향상)
- OS: Linux (Ubuntu 기반)

---

## ⚙️ 설치 방법

### 1. Conda 환경 생성

pip install -r requirements.txt >> 아래보다 이거 권장

```bash
conda create --name iot_chat --file conda_requirements.txt
conda activate iot_chat



### 2. TTS 수정사항 반영
XTTS 관련 버그로 인해, 아래 코드로 수정 필요: tts_setting.py

### 3. main.py 내부 log 설정 변경 (info, debug, warning) - info: 모든 정보, debug : 코드 실행 과정만, warning : 경고만

# 디렉토리 구조
project/
├── main.py                      # 전체 실행 흐름 (STT → LLM → TTS)
├── stt_module.py                # faster-whisper STT + wakeword
├── llm_module.py                # llama-cpp 기반 응답 생성
├── tts_module.py                # XTTS 기반 음성 생성
├── emotion_analyzer.py         # ONNX 감정분석 + 위험어 탐지
├── data/                        # 실시간 오디오 저장 폴더
├── chat_logs/                   # 대화 기록 및 위험 로그 저장 폴더
├── prompt/
│   ├── base.txt                 # LLM 기본 system prompt
│   ├── informations.txt         # 아동 정보 텍스트
│   └── wakewords.txt            # 웨이크워드 리스트
├── requirements.txt            # pip 설치용
└── conda_requirements.txt      # conda 설치용 ->

# 실행방법
python main.py
