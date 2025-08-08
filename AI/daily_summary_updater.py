import os
import json
from datetime import datetime, timedelta
from emotion_analyzer import EmotionAnalyzer
from gcp_llm import GCPChatbot  # 요약 요청용 LLM

# 오늘 날짜 기준 설정
today = datetime.now().strftime("%Y%m%d")
log_path = os.path.join("chat_logs", today, f"chat_{today}_*.json")
info_path = "./prompt/informations.txt"
model_dir = "./emotion_model"

# 감정 분석기 및 요약 LLM 초기화
emotion_analyzer = EmotionAnalyzer(model_dir=model_dir)
chatbot = GCPChatbot(
    model_name="gemini-1.5-flash-latest",
    info_path=info_path
)

def load_all_conversations(chat_logs_folder):
    conversations = []
    for fname in os.listdir(chat_logs_folder):
        if fname.startswith("chat_") and fname.endswith(".json") and "history" not in fname:
            with open(os.path.join(chat_logs_folder, fname), encoding="utf-8") as f:
                data = json.load(f)
                if isinstance(data, dict) and "chat" in data:
                    conversations.extend(data["chat"])
                elif isinstance(data, list):
                    conversations.extend(data)
    return conversations

def summarize_day(conversations):
    user_dialogue = [
        {"speaker": "유저", "text": x["text"]} for x in conversations if x["role"] == "user"
    ]
    emotion, score, scores = emotion_analyzer.analyze_conversations(user_dialogue, speaker="유저")

    dialogue_text = "\n".join([x["text"] for x in user_dialogue])
    prompt = f"다음은 아이의 하루 대화 내용입니다. 이 내용을 1~2문장으로 간단히 요약해줘:\n{dialogue_text}"
    summary = chatbot.generate_response(prompt)

    return {
        "date": today,
        "summary": summary.strip(),
        "emotion": emotion,
        "emotion_score": round(score, 3),
        "emotion_all": [(label, round(s, 3)) for label, s in scores]
    }

def update_information_txt(summary_obj, info_path):
    if os.path.exists(info_path):
        with open(info_path, encoding="utf-8") as f:
            lines = f.read().splitlines()
    else:
        lines = []

    # '최근 요약:' 구분선을 기준으로 나누기
    if "최근 대화 요약:" in lines:
        split_idx = lines.index("최근 대화 요약:")
        header = lines[:split_idx + 1]
        summary_lines = lines[split_idx + 1:]
    else:
        header = lines + ["최근 대화 요약:"]
        summary_lines = []

    # 날짜 포맷 변경
    formatted_date = datetime.strptime(summary_obj['date'], "%Y%m%d").strftime("%Y.%m.%d")
    new_summary_line = f"{formatted_date} : {summary_obj['summary']} ({summary_obj['emotion']})"

    # 기존 요약 중 해당 날짜 갱신
    updated = False
    for idx, line in enumerate(summary_lines):
        if line.startswith(formatted_date):
            summary_lines[idx] = new_summary_line
            updated = True
            break

    if not updated:
        summary_lines.append(new_summary_line)

    # 최근 7일 요약만 유지
    today_dt = datetime.now()
    recent_dates = [
        (today_dt - timedelta(days=i)).strftime('%Y.%m.%d') for i in range(7)
    ]
    summary_lines = [line for line in summary_lines if any(line.startswith(d) for d in recent_dates)]

    with open(info_path, "w", encoding="utf-8") as f:
        f.write("\n".join(header + summary_lines))

    print(f"✅ informations.txt 업데이트 완료: {new_summary_line}")

if __name__ == "__main__":
    chat_logs_folder = os.path.join("chat_logs", today)
    conversations = load_all_conversations(chat_logs_folder)
    if not conversations:
        print("오늘 대화 없음.")
    else:
        summary = summarize_day(conversations)
        update_information_txt(summary, info_path)

        emotion_log_path = os.path.join(chat_logs_folder, f"emotion_{today}.json")
        emotion_data = {
            "date": summary["date"],
            "emotion": summary["emotion"],
            "score": summary["emotion_score"],
            "scores": dict(summary["emotion_all"])
        }
        with open(emotion_log_path, "w", encoding="utf-8") as f:
            json.dump(emotion_data, f, indent=2, ensure_ascii=False)
        print(f"📊 감정 로그 저장 완료: {emotion_log_path}")
