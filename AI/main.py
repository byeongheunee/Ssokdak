import os
import time
import re
from datetime import datetime
from stt_module import CustomWhisper, load_single_wakeword, fuzzy_contains_wakeword
from llm_module import LLMChat

session_state = {"is_talking": False}

def get_sorted_audio_files(folder):
    files = [f for f in os.listdir(folder) if re.match(r"voice_\d+\.wav", f)]
    return sorted(files, key=lambda x: int(re.findall(r"\d+", x)[0]))

def is_terminate_command(text):
    return text.strip().lower() in ["end", "끝", "종료", "그만"]

def main():
    print("\n🎙️ [시작] 실시간 STT → 웨이크워드 → LLM → 무응답 30초 시 종료 흐름\n")

    stt = CustomWhisper()
    stt.set_model("small")
    wakewords = load_single_wakeword("./prompt/wakewords.txt")
    stt.set_wakewords(wakewords)

    llm = LLMChat(
        model_path="./llm/llama-3-korean-bllossom-8b-q4_k_m.gguf",
        base_path="./prompt/base.txt",
        info_path="./prompt/informations.txt"
    )
    llm.reset()

    processed_files = set()
    last_active_time = time.time()

    while True:
        audio_files = get_sorted_audio_files("data")
        new_files = [f for f in audio_files if f not in processed_files]

        if new_files:
            for fname in new_files:
                audio_path = os.path.join("data", fname)
                print(f"\n📥 새 오디오 처리: {fname}")

                try:
                    _, user_text = stt.run(audio_path)
                    print(f"[🗣️ STT 결과]: {user_text}")
                except Exception as e:
                    print(f"❌ STT 실패: {e}")
                    continue

                # 웨이크워드
                if not session_state["is_talking"]:
                    if fuzzy_contains_wakeword(user_text, wakewords):
                        session_state["is_talking"] = True
                        print("🎯 웨이크워드 감지됨 → 대화 시작")
                    else:
                        print("⏭️ 웨이크워드 미감지 → 무시")
                        processed_files.add(fname)
                        continue

                # LLM 응답
                response = llm.generate_response(user_text)
                print(f"[🤖 응답]: {response}")
                processed_files.add(fname)

                # 마지막 활성화 시간 업데이트
                last_active_time = time.time()

                # 종료 커맨드
                if is_terminate_command(user_text):
                    print("🛑 종료 트리거 감지됨 → 종료")
                    break

        else:
            # 새 파일이 없는 상태 → 무응답 타이머 체크
            elapsed = time.time() - last_active_time
            if session_state["is_talking"] and elapsed > 30:
                print(f"⏳ 30초 동안 입력 없음 → 자동 종료")
                break

        time.sleep(1)

    # 종료 시 저장
    if llm.count_tokens() > 0:
        timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
        save_path = f"chat_logs/chat_{timestamp}.json"
        llm.save_chat(save_path)
        print(f"💾 대화 저장 완료: {save_path}")

    print("\n✅ [완료] 전체 대화 종료 및 저장\n")

if __name__ == "__main__":
    main()
