# llm_module.py

import os
import json
from llama_cpp import Llama

class LLMChat:
    def __init__(self, model_path, base_path, info_path, max_tokens=2048):
        self.llm = Llama(model_path=model_path, n_ctx=max_tokens, n_gpu_layers=30, verbose=False)
        self.max_tokens = max_tokens
        self.chat_log = []  # 전체 대화 기록 저장

        # 프롬프트 요소 로드
        self.base = self._load_file(base_path)
        self.info = self._load_file(info_path)

        # few-shot 예시 (고정값)
        self.few_shots = """유저: 쏙닥아 안녕
너: 응 안녕. 오늘 기분이 어때?
유저: 오늘 기분이 안 좋아.
너: 힘들었겠구나. 무슨 일이야?"""

    def _load_file(self, filepath):
        with open(filepath, encoding='utf-8') as f:
            return f.read().strip()

    def add_user_message(self, text):
        self.chat_log.append({"role": "user", "text": text})

    def add_bot_message(self, text):
        self.chat_log.append({"role": "bot", "text": text})

    def get_chat_context(self):
        context = ""
        for msg in self.chat_log:
            prefix = "유저" if msg["role"] == "user" else "너"
            context += f"{prefix}: {msg['text']}\n"
        return context.strip()

    def reset(self):
        self.chat_log = []

    def generate_response(self, query):
        self.add_user_message(query)

        context = self.get_chat_context()
        prompt = f"""{self.base}
예시 : {self.few_shots}
아동 정보:
{self.info}

최근 대화 내역:
{context}

유저: {query}
너:"""

        result = self.llm(prompt, max_tokens=60)
        response = result["choices"][0]["text"].strip()
        self.add_bot_message(response)
        return response

    def summarize_chat(self):
        summary_prompt = f"""다음은 아이와의 대화입니다. 이 내용을 3~5문장 이내로 요약해주세요.

{self.get_chat_context()}

요약:"""
        result = self.llm(summary_prompt, max_tokens=100)
        summary = result["choices"][0]["text"].strip()

        # 요약으로 대화 리셋
        self.chat_log = [
            {"role": "user", "text": "요약된 대화"},
            {"role": "bot", "text": summary}
        ]
        return summary

    def count_tokens(self):
        return len(self.get_chat_context().split())

    def save_chat(self, path="chat_logs/chat_history.json"):
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            json.dump(self.chat_log, f, indent=2, ensure_ascii=False)

    def load_chat(self, path="chat_logs/chat_history.json"):
        if os.path.exists(path):
            with open(path, "r", encoding="utf-8") as f:
                self.chat_log = json.load(f)
