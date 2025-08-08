from rapidfuzz import fuzz
import logging

def load_word_list(filepath):
    """ .txt 파일에서 단어 리스트 로딩 """
    with open(filepath, encoding="utf-8") as f:
        return [line.strip() for line in f if line.strip()]

def detect_words_fuzzy(text, word_list, threshold=90):
    """
    텍스트 내 단어 리스트 중 유사도가 높은 항목 반환
    - text: 대상 텍스트
    - word_list: 위험어/관심어 리스트
    - threshold: 유사도 기준
    반환 예시: [("죽여", 91), ("욕", 85)]
    """
    detected = []
    for word in word_list:
        score = fuzz.partial_ratio(word, text)
        if score >= threshold:
            logging.debug(f"단어 '{word}' 감지됨 (유사도: {score})")
            detected.append((word, score))
    return detected
