import os
import time
import re
import json
from datetime import datetime, timedelta, timezone
from stt_module import CustomWhisper, load_single_wakeword, fuzzy_contains_wakeword
from llm_module import LLMChat
from emotion_analyzer import EmotionAnalyzer
from finalizer import analyze_and_check
from tts_module import XTTSGenerator
import warnings
import logging
import sys
import absl.logging
import gc
import torch


# 불필요한 외부 경고 제거
warnings.filterwarnings("ignore", category=FutureWarning)
warnings.filterwarnings("ignore", category=UserWarning)
os.environ["TF_CPP_MIN_LOG_LEVEL"] = "3"
os.environ["TRANSFORMERS_VERBOSITY"] = "error"
logging.getLogger("transformers").setLevel(logging.ERROR)
absl.logging.set_verbosity(absl.logging.ERROR)

# sys.stderr.flush()
# with open(os.devnull, 'w') as f:
#     os.dup2(f.fileno(), sys.stderr.fileno())
# level을 바꾸면서 프린트 내용 양을 바꿀 수 있음
logging.basicConfig(
    level=logging.INFO,  
    #level=logging.DEBUG,
    #level=logging.WARNING,
    format="%(asctime)s [%(levelname)s] %(message)s"
)

# 한국 시간 설정
KST = timezone(timedelta(hours=9))
session_state = {"is_talking": False}

def get_sorted_audio_files(folder):
    today = datetime.now(KST).strftime("%Y%m%d")
    day_folder = os.path.join(folder, today)
    if not os.path.exists(day_folder):
        return [], day_folder
    files = [f for f in os.listdir(day_folder) if f.endswith(".wav")]
    return sorted(files), day_folder

def is_terminate_command(text):
    return text.strip().lower() in ["end", "끝", "종료", "그만"]

def append_to_history(chat_log, path):
    if os.path.exists(path):
        with open(path, "r", encoding="utf-8") as f:
            history = json.load(f)
    else:
        history = []

    history.extend(chat_log)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(history, f, indent=2, ensure_ascii=False)

def extract_bot_response(text: str) -> str:
    if "너:" in text:
        return text.split("너:", 1)[-1].strip()
    return text.strip()

def main():
    logging.info("\n🎙️ [시작] 실시간 STT → 웨이크워드 → LLM → TTS 흐름\n")

    now = datetime.now(KST)
    start_time_str = now.strftime("%H%M%S")
    today = now.strftime("%Y%m%d")
    save_dir = os.path.join("chat_logs", today)
    os.makedirs(save_dir, exist_ok=True)
    history_path = os.path.join(save_dir, "chat_history.json")

    stt = CustomWhisper()
    stt.set_model("small")
    wakewords = load_single_wakeword("./prompt/wakewords.txt")
    stt.set_wakewords(wakewords)

    llm = LLMChat(
        model_path="./llm/model_v2_q4_k_m.gguf",
        base_path="./prompt/base.txt",
        info_path="./prompt/informations.txt"
    )
    llm.reset()

    emotion_analyzer = EmotionAnalyzer(model_dir="./emotion_model")
    tts = None
    critical_segments = []
    processed_files = set()
    last_active_time = time.time()
    
    while True:
        audio_files, folder_path = get_sorted_audio_files("data")
        new_files = [f for f in audio_files if f not in processed_files]

        if new_files:
            for fname in new_files:
                audio_path = os.path.join(folder_path, fname)
                logging.info(f"\n📥 새 오디오 처리: {fname}")

                try:
                    _, user_text = stt.run(audio_path)
                    logging.info(f"[🗣️ STT 결과]: {user_text}")
                    torch.cuda.empty_cache()
                    gc.collect()

                except Exception as e:
                    logging.info(f"❌ STT 실패: {e}")
                    continue

                if not session_state["is_talking"]:
                    if fuzzy_contains_wakeword(user_text, wakewords):
                        session_state["is_talking"] = True
                        logging.info("🎯 웨이크워드 감지됨 → 대화 시작")
                    else:
                        logging.debug("⏭️ 웨이크워드 미감지 → 무시")
                        processed_files.add(fname)
                        continue

                response = llm.generate_response(user_text)
                logging.info(f"[🤖 응답]: {response}")
                torch.cuda.empty_cache()
                gc.collect()
                
                processed_files.add(fname)

                append_to_history(llm.chat_log[-2:], history_path)
                last_active_time = time.time()

                log_entry = analyze_and_check(user_text, fname, emotion_analyzer)
                torch.cuda.empty_cache()
                gc.collect()
                if log_entry:
                    logging.warning("🚨 감정/위험 감지됨 → 기록")
                    critical_segments.append(log_entry)
                else:
                    logging.info("감정/위험 감지안됨")

                # ✅ TTS 실행
                if tts is None:
                    tts = XTTSGenerator(model_dir="./tts_model", speaker_wav="IU.wav")
                    logging.info("✅ TTS 모델 초기화 완료")
                tts_text = extract_bot_response(response)
                tts_path = tts.synthesize(tts_text)
                logging.info(f"🔊 TTS 생성 완료 → {tts_path}")
                del tts
                torch.cuda.empty_cache()
                gc.collect()

                if is_terminate_command(user_text):
                    logging.info("🛑 종료 트리거 감지됨 → 종료")
                    break
        else:
            if is_terminate_command(user_text):
                logging.info("🛑 종료 트리거 감지됨 → 종료")

                # 전체 감정 분석
                converted_log = [{"speaker": "유저" if log["role"] == "user" else "봇", "text": log["text"]} for log in chat_log]
                summary_emotion, score, _ = emotion_analyzer.analyze_conversations(converted_log, speaker="유저")

                # 세션 로그 저장
                end_time_str = datetime.now(KST).strftime("%H%M%S")
                session_path = os.path.join(save_dir, f"chat_{today}_{start_time_str}_{end_time_str}.json")
                session_data = {
                "session_id": f"{today}_{start_time_str}_{end_time_str}",
                "chat": chat_log,
                "emotion_summary": {
                    "label": summary_emotion,
                    "score": round(score, 3)
                    }
                }
                with open(session_path, "w", encoding="utf-8") as f:
                    json.dump(session_data, f, ensure_ascii=False, indent=2)
                logging.info(f"💾 대화 세션 저장 완료: {session_path}")

                # 위험 로그 저장
                if critical_segments:
                    critical_path = os.path.join(save_dir, f"critical_segments_{today}_{start_time_str}.json")
                with open(critical_path, "w", encoding="utf-8") as f:
                    json.dump(critical_segments, f, ensure_ascii=False, indent=2)
                logging.info(f"⚠️ 위험 로그 저장 완료: {critical_path}")

                # 히스토리 초기화
                with open(history_path, "w", encoding="utf-8") as f:
                    json.dump([], f, indent=2, ensure_ascii=False)

                logging.info("\n✅ [완료] 전체 대화 종료 및 저장\n")
                break


        time.sleep(0.5)

    if llm.count_tokens() > 0:
        end_time_str = datetime.now(KST).strftime("%H%M%S")
        session_filename = f"chat_{today}_{start_time_str}_{end_time_str}.json"
        session_path = os.path.join(save_dir, session_filename)
        llm.save_chat(session_path)
        logging.info(f"💾 대화 세션 저장 완료: {session_path}")
        torch.cuda.empty_cache()
        gc.collect()
        
    if critical_segments:
        critical_path = os.path.join(save_dir, f"critical_segments_{today}_{start_time_str}.json")
        with open(critical_path, "w", encoding="utf-8") as f:
            json.dump(critical_segments, f, ensure_ascii=False, indent=2)
        logging.info(f"⚠️ 위험 로그 저장 완료: {critical_path}")

    logging.info("\n✅ [완료] 전체 대화 종료 및 저장\n")
    with open(history_path, "w", encoding="utf-8") as f:
        json.dump([], f, indent=2, ensure_ascii=False)

if __name__ == "__main__":
    main()
