import os
import time
import json
import gc
import shutil
import logging
from datetime import datetime, timedelta, timezone
from gcp_stt import GCPSTTClient
from gcp_llm import GCPChatbot
from gcp_tts import GCPTTSClient
from emotion_analyzer import EmotionAnalyzer
from finalizer import analyze_and_check
from stt_module import fuzzy_contains_wakeword, load_single_wakeword
from dotenv import load_dotenv

load_dotenv(dotenv_path="ssokdak.env")

KST = timezone(timedelta(hours=9))
logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(message)s")
session_state = {"is_talking": False}

def unique_path(path: str) -> str:
    """동일 파일명이 있으면 _1, _2 ... 접미사를 붙여 충돌 없이 저장 경로를 반환"""
    if not os.path.exists(path):
        return path
    root, ext = os.path.splitext(path)
    i = 1
    while True:
        cand = f"{root}_{i}{ext}"
        if not os.path.exists(cand):
            return cand
        i += 1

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

def extract_bot_response(full_text):
    if "너:" in full_text:
        return full_text.split("너:", 1)[-1].strip()
    return full_text.strip()

def main():
    logging.info("\n🎙️ [시작] 실시간 GCP STT → 웨이크워드 → Gemini → GCP TTS 흐름\n")

    cred_path = os.getenv("GOOGLE_APPLICATION_CREDENTIALS")
    if not cred_path or not os.path.exists(cred_path):
        raise FileNotFoundError("❌ GCP 인증 파일 경로가 올바르지 않거나 없습니다.")
    os.environ["GOOGLE_APPLICATION_CREDENTIALS"] = cred_path

    now = datetime.now(KST)
    start_time_str = now.strftime("%H%M%S")
    today = now.strftime("%Y%m%d")
    save_dir = os.path.join("chat_logs", today)
    os.makedirs(save_dir, exist_ok=True)
    history_path = os.path.join(save_dir, "chat_history.json")

    wakewords = load_single_wakeword("./prompt/wakewords.txt")
    stt = GCPSTTClient()
    chatbot = GCPChatbot(
        model_name="gemini-1.5-flash-latest",
        base_path="./prompt/base.txt",
        info_path="./prompt/informations.txt"
    )
    emotion_analyzer = EmotionAnalyzer(model_dir="./emotion_model")
    tts = GCPTTSClient()

    critical_segments = []
    last_active_time = time.time()
    chat_log = []
    print("wakewords: ", wakewords)

    while True:
        audio_files, folder_path = get_sorted_audio_files("data")
        if not audio_files:
            if session_state["is_talking"] and time.time() - last_active_time > 30:
                logging.info("⏳ 30초 동안 입력 없음 → 자동 종료")
                break
            time.sleep(0.5)
            continue

        for fname in audio_files:
            audio_path = os.path.join(folder_path, fname)
            logging.info(f"\n📥 새 오디오 처리: {fname}")
            logging.info(f"📥 오디오 파일 불러오기: {audio_path}")

            try:
                _, user_text = stt.run(audio_path)
                logging.info(f"[🗣️ STT 결과]: {user_text}")
                gc.collect()
            except Exception as e:
                logging.warning(f"❌ STT 실패: {e}")
                # 실패한 파일은 삭제(옵션)
                try:
                    os.remove(audio_path)
                    logging.info(f"🧹 STT 실패 파일 삭제: {audio_path}")
                except Exception:
                    pass
                continue

            # 🔍 웨이크워드 감지
            if not session_state["is_talking"]:
                if fuzzy_contains_wakeword(user_text, wakewords):
                    session_state["is_talking"] = True
                    logging.info("🎯 웨이크워드 감지됨 → 대화 시작")
                else:
                    logging.debug("⏭️ 웨이크워드 미감지 → 무시")
                    try:
                        os.remove(audio_path)
                        logging.info(f"🧹 처리 완료 후 삭제: {audio_path}")
                    except Exception:
                        pass
                    continue

            full_response = chatbot.generate_response(user_text)
            bot_text = extract_bot_response(full_response)
            logging.info(f"[🤖 응답]: {bot_text}")  # ← 응답 로그 먼저
            gc.collect()

            # 📁 원본 오디오 received 백업 (응답 로깅 '뒤에')
            try:
                today_str = datetime.now(KST).strftime("%Y%m%d")
                recv_dir = os.path.join("/home/a103/Desktop/S13P11A103/Embedded/records/received", today_str)
                os.makedirs(recv_dir, exist_ok=True)

                recv_dst = os.path.join(recv_dir, os.path.basename(audio_path))
                recv_dst = unique_path(recv_dst)
                shutil.copy2(audio_path, recv_dst)
                logging.info(f"📁 원본 오디오 백업 완료 (received): {recv_dst}")
            except Exception as e:
                logging.warning(f"⚠️ 원본 오디오 백업 실패: {e}")

            chat_log.append({"role": "user", "text": user_text})
            chat_log.append({"role": "bot", "text": bot_text})
            append_to_history(chat_log[-2:], history_path)
            last_active_time = time.time()

            # 🚨 감정/위험 분석
            log_entry = analyze_and_check(user_text, fname, emotion_analyzer)
            if log_entry:
                logging.warning("🚨 감정/위험 감지됨 → 기록")
                critical_segments.append(log_entry)
            else:
                logging.info("감정/위험 감지안됨")

            # 🔊 TTS 생성 및 백업 (records/YYYYMMDD + /home/.../records/response/YYYYMMDD)
            try:
                tts_path = tts.synthesize(bot_text)
                if tts_path and os.path.exists(tts_path):
                    today_str = datetime.now(KST).strftime("%Y%m%d")

                    # 1) 상대경로 백업 (기존)
                    rel_dir = os.path.join("records", today_str)
                    # 2) 절대경로 백업 (추가)
                    abs_dir = os.path.join("/home/a103/Desktop/S13P11A103/Embedded/records/response", today_str)

                    # 폴더 생성
                    for d in (rel_dir, abs_dir):
                        os.makedirs(d, exist_ok=True)
                        logging.debug(f"📂 백업 폴더 확인/생성: {d}")

                    base = os.path.basename(tts_path)
                    rel_dst = unique_path(os.path.join(rel_dir, base))
                    abs_dst = unique_path(os.path.join(abs_dir, base))

                    # 두 위치에 복사
                    shutil.copy2(tts_path, rel_dst)
                    logging.info(f"📁 TTS 백업 완료 (상대경로): {rel_dst}")

                    shutil.copy2(tts_path, abs_dst)
                    logging.info(f"📁 TTS 백업 완료 (절대경로): {abs_dst}")

                    # 원본 임시 파일 정리
                    try:
                        os.remove(tts_path)
                    except Exception:
                        pass
                else:
                    logging.warning("⚠️ TTS 반환 경로 없음 또는 파일 미존재")
            except Exception as e:
                logging.warning(f"❌ TTS 실패: {e}")

            # ✅ 오디오 파일 삭제
            try:
                os.remove(audio_path)
                logging.info(f"🧹 처리 완료 후 삭제: {audio_path}")
            except Exception as e:
                logging.warning(f"⚠️ 오디오 파일 삭제 실패: {audio_path}, {e}")

            if is_terminate_command(user_text):
                logging.info("🛑 종료 트리거 감지됨 → 종료")
                break

    # 💾 전체 로그 저장
    end_time_str = datetime.now(KST).strftime("%H%M%S")
    session_path = os.path.join(save_dir, f"chat_{today}_{start_time_str}_{end_time_str}.json")
    session_data = {
        "session_id": f"{today}_{start_time_str}_{end_time_str}",
        "chat": chat_log,
    }
    with open(session_path, "w", encoding="utf-8") as f:
        json.dump(session_data, f, ensure_ascii=False, indent=2)
    logging.info(f"💾 대화 세션 저장 완료: {session_path}")

    # ⚠️ 위험 로그 저장
    if critical_segments:
        critical_path = os.path.join(save_dir, f"critical_segments_{today}_{start_time_str}.json")
        with open(critical_path, "w", encoding="utf-8") as f:
            json.dump(critical_segments, f, ensure_ascii=False, indent=2)
        logging.info(f"⚠️ 위험 로그 저장 완료: {critical_path}")

    # 🧹 세션 종료 후 대화 초기화
    with open(history_path, "w", encoding="utf-8") as f:
        json.dump([], f, indent=2, ensure_ascii=False)

    logging.info("\n✅ [완료] 전체 대화 종료 및 저장\n")
    session_state["is_talking"] = False

if __name__ == "__main__":
    try:
        while True:
            main()
    except KeyboardInterrupt:
        print("\n🛑 강제 종료됨")

