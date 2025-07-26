import json

def detect_danger_words(text, danger_words):
    return [word for word in danger_words if word in text]

def finalize_conversation(llm, emotion_model, output_path="chat_logs/summary_emotion.json"):
    """
    - 전체 대화를 요약하고
    - 유저 발화에 대해 감정 분석 및 위험 단어 탐지
    - 결과 저장 및 요약 내용을 대화 시작 context에 이어붙임
    """
    # 1. 요약 생성
    summary = llm.summarize_chat()
    print(f"[📝 대화 요약]: {summary}")

    # 2. 유저 발화만 추출
    user_texts = [msg["text"] for msg in llm.chat_log if msg["role"] == "user"]
    combined_user_text = " ".join(user_texts)

    # 3. 감정 분석
    label, score, emotions = emotion_model.analyze_text(combined_user_text)
    print(f"[📌 감정 분석 결과] {label} ({score:.2f})")

    # 4. 위험 단어 탐지
    danger_words = [
        "죽고", "자살", "때려", "죽여", "폭력", "피", "울어", "괴롭힘",
        "욕했어", "욕", "화가", "짜증", "혼나", "맞았어", "무서워", "싫어졌어"
    ]
    danger_found = detect_danger_words(combined_user_text, danger_words)
    if danger_found:
        print(f"[🚨 위험 단어 감지됨]: {danger_found}")

    # 5. 결과 저장
    result = {
        "summary": summary,
        "top_emotion": label,
        "score": round(score, 2),
        "emotion_scores": emotions,
        "danger_keywords": danger_found
    }
    with open(output_path, "w", encoding="utf-8") as f:
        json.dump(result, f, ensure_ascii=False, indent=2)

    print("✅ 최종 감정 분석 및 저장 완료")

    # 6. 요약 내용으로 chat_log 초기화
    llm.chat_log = [{
        "role": "system",
        "text": f"(이전 대화 요약): {summary}"
    }]
