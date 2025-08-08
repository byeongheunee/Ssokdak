# gcp_llm_module.py

import os
import json
import logging
import google.generativeai as genai
from datetime import datetime, timedelta, timezone
from dotenv import load_dotenv


load_dotenv(dotenv_path="ssokdak.env")


KST = timezone(timedelta(hours=9))
genai.configure(api_key=os.getenv("GCP_API_KEY"))

class GCPChatbot:
    def __init__(self, model_name="gemini-1.5-flash-latest", base_path=None, info_path=None):
        self.model = genai.GenerativeModel(model_name)
        self.chat_log = []

        self.base = self._load_file(base_path)
        self.info = self._load_file(info_path)

        self.few_shots = """유저: 속닥아 안녕
너: 응 안녕. 오늘 기분이 어때?
유저: 오늘 기분이 안 좋아.
너: 힘들었겠구나. 무슨 일이야?"""

    def _load_file(self, filepath):
        if filepath and os.path.exists(filepath):
            with open(filepath, encoding='utf-8') as f:
                return f.read().strip()
        return ""

    def add_user_message(self, text):
        self.chat_log.append({"role": "user", "text": text})

    def add_bot_message(self, text):
        if text.startswith("너:"):
            text = text.split("너:", 1)[1].strip()
        self.chat_log.append({"role": "bot", "text": text})

    def get_chat_context(self):
        return '\n'.join(
            f"{'유저' if msg['role'] == 'user' else '너'}: {msg['text']}"
            for msg in self.chat_log
        )

    def reset(self):
        self.chat_log = []

    def generate_response(self, query):
        self.add_user_message(query)

        context = self.get_chat_context()
        prompt = f"""{self.base}
예시: {self.few_shots}
아동 정보: {self.info}
너의 이름: 쏙닥이
최근 대화 내역: {context}
유저: {query}
너:"""

        result = self.model.generate_content(prompt)
        response = result.text.strip().split("유저:")[0].strip()
        self.add_bot_message(response)
        return response

    def save_chat(self, filename):
        os.makedirs(os.path.dirname(filename), exist_ok=True)
        with open(filename, "w", encoding="utf-8") as f:
            json.dump(self.chat_log, f, indent=2, ensure_ascii=False)

    def count_tokens(self):
        return len(self.get_chat_context().split())
