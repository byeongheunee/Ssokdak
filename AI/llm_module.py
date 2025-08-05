import os
import json
from datetime import datetime, timedelta, timezone
from llama_cpp import Llama
import logging


# 한국 시간 기준
KST = timezone(timedelta(hours=9))

class LLMChat:
    def __init__(self, model_path, base_path, info_path, max_tokens=2048):
        self.llm = Llama(model_path=model_path, n_ctx=max_tokens, n_gpu_layers=30, verbose=False)
        self.max_tokens = max_tokens
        self.chat_log = []

        self.base = self._load_file(base_path)
        self.info = self._load_file(info_path)

        self.few_shots = """유저: 속닥아 안녕
너: 응 안녕. 오늘 기분이 어때?
유저: 오늘 기분이 안 좋아.
너: 힘들었겠구나. 무슨 일이야?"""

    def _load_file(self, filepath):
        with open(filepath, encoding='utf-8') as f:
            return f.read().strip()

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

        with open("prompt/wakewords.txt", "r", encoding="utf-8") as f:
            wakewords = f.read().strip()

        prompt = f"""{self.base}
            예시 : {self.few_shots}
            아동 정보: {self.info}
            너의 이름: {wakewords}
            최근 대화 내역: {context}
            유저: {query}
            """


        result = self.llm(prompt, max_tokens=60)
        response = result["choices"][0]["text"].replace(prompt, "").strip().split("유저:")[0].strip()
        self.add_bot_message(response)
        return response


    def load_chat(self, filename=None):
        if filename is None:
            today = datetime.now(KST).strftime("%Y%m%d")
            filename = f"chat_logs/{today}/chat_history.json"

        if os.path.exists(filename):
            with open(filename, "r", encoding="utf-8") as f:
                self.chat_log = json.load(f)
            logging.info(f"대화 불러오기 완료: {filename}")
        else:
            logging.warning(f"이전 대화 기록 없음: {filename}")

    def count_tokens(self):
        context = self.get_chat_context()
        return len(self.llm.tokenize(context.encode("utf-8")))

    def save_chat(self, filename):
        os.makedirs(os.path.dirname(filename), exist_ok=True)
        with open(filename, "w", encoding="utf-8") as f:
            json.dump(self.chat_log, f, indent=2, ensure_ascii=False)
