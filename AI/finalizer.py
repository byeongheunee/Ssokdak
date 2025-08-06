import json
import logging
from word_detector import load_word_list, detect_words_fuzzy
from datetime import datetime

# 단어 리스트는 처음 한 번만 로딩 (전역 캐시)
danger_words = load_word_list("./wordlists/danger_words.txt") + load_word_list("./wordlists/curse_words.txt")
target_words = load_word_list("./wordlists/target_words.txt")

def should_trigger_upload(scores, danger_keywords, target_keywords, threshold=0.9):
    danger_emotions = {"공포", "놀람", "분노", "슬픔", "혐오"}
    critical_emotions = [
        (label, score) for label, score in scores
        if label in danger_emotions and score >= threshold
    ]

    for label, score in scores:
        logging.debug(f"감정 분석 결과: {label} ({score:.2f})")

    logging.debug(f"위험어 감지: {danger_keywords}")
    logging.debug(f"관심어 감지: {target_keywords}")

    return (
        len(critical_emotions) > 0
        or len(danger_keywords) > 0
        or len(target_keywords) > 0
    ), critical_emotions


def analyze_and_check(text, filename, emotion_model):
    """
    - STT 텍스트를 받아 감정/위험 분석
    - 조건 충족 시 log_entry 반환, 그렇지 않으면 None 반환
    """
    # 1. 감정 분석
    label, score, emotions = emotion_model.analyze_text(text)

    # 2. 단어 유사도 탐지
    danger_found = detect_words_fuzzy(text, danger_words)
    target_found = detect_words_fuzzy(text, target_words)

    # 3. 조건 판단
    triggered, matched_emotions = should_trigger_upload(emotions, danger_found, target_found)


    if not triggered:
        logging.debug("위험 조건 불충족 → 로그 생략")
        return None  # 기록할 필요 없음

    # 4. log_entry 생성
    log_entry = {
        "timestamp": datetime.now().isoformat(),
        "file": filename,
        "text": text,
        "top_emotion": label,
        "top_score": round(score, 2),
        "emotion_scores": emotions,
        "matched_emotions": matched_emotions,
        "danger_keywords": danger_found,
        "target_keywords": target_found
    }

    logging.warning("🚨 위험 조건 만족 → 로그 엔트리 생성")
    return log_entry
