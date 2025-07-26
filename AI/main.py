from stt_module import CustomWhisper, load_single_wakeword, fuzzy_contains_wakeword
from emotion_analyzer import EmotionAnalyzer
from llm_module import LLMChat
from finalizer import finalize_conversation

session_state = {"is_talking": False}

def main():
    print("\n🎙️ [시작] STT → 웨이크워드 → LLM 응답 → 최종 감정 분석 흐름\n")

    # 1. STT 초기화
    print("🔧 [1단계] STT 모델 준비 중...")
    stt = CustomWhisper()
    stt.set_model("small")

    wakewords = load_single_wakeword("./prompt/wakewords.txt")
    stt.set_wakewords(wakewords)
    print("📥 오디오 파일 불러오기: ./data/sample.wav")

    # 2. STT 수행
    audio_path = "./data/sample.wav"
    try:
        _, user_text = stt.run(audio_path)
        print(f"[🗣️ STT 결과]: {user_text}")
    except Exception as e:
        print(f"❌ STT 처리 중 오류 발생: {e}")
        return

    # 3. 웨이크워드 감지
    if fuzzy_contains_wakeword(user_text, wakewords):
        session_state["is_talking"] = True
        print("🎯 웨이크워드 유사하게 감지됨 → 대화 시작")
    else:
        print("🙅 웨이크워드 감지 실패 → 대화 중단")
        return

    # 4. LLM 초기화
    print("\n🤖 [2단계] LLM 초기화 및 이전 대화 불러오기...")
    llm = LLMChat(
        model_path="./llm/llama-3-korean-bllossom-8b-q4_k_m.gguf",
        base_path="./prompt/base.txt",
        info_path="./prompt/informations.txt"
    )
    llm.load_chat("chat_logs/chat_history.json")

    # 5. 감정 분석기 준비
    print("🎭 [3단계] 감정 분석기 준비 중...")
    emotion_model = EmotionAnalyzer(model_dir="./emotion_model")

    # 6. 대화 응답 생성
    if session_state["is_talking"]:
        print("\n🧪 [4단계] LLM 응답 생성 중...")
        response = llm.generate_response(user_text)
        print(f"[🤖 챗봇 응답]: {response}")

        llm.save_chat("chat_logs/chat_history.json")
        print("💾 대화 저장 완료")

        # 종료 조건 확인
        if llm.count_tokens() > 2000:
            print("🧾 토큰 2000 초과 감지 → 대화 종료 처리")
            session_state["is_talking"] = False
            finalize_conversation(llm, emotion_model)

        elif user_text.strip().lower() in ["end", "끝", "종료"]:
            print("🛑 종료 트리거 감지됨 → 대화 종료 처리")
            session_state["is_talking"] = False
            finalize_conversation(llm, emotion_model)
    else:
        print("⚠️ 상태가 '대화 중'이 아님 → 응답 생략됨")

    print("\n✅ [완료] 전체 흐름 종료\n")

if __name__ == "__main__":
    main()
