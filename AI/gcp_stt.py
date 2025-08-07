    def run(self, audio_path, language="ko-KR"):
        logging.info(f"📥 오디오 파일 불러오기: {audio_path}")
        start = time.time()

        with open(audio_path, "rb") as audio_file:
            content = audio_file.read()

        audio = speech.RecognitionAudio(content=content)
        config = speech.RecognitionConfig(
            encoding=speech.RecognitionConfig.AudioEncoding.LINEAR16,
            sample_rate_hertz=16000,
            language_code=language
        )

        response = self.model.recognize(config=config, audio=audio)

        dic_list = []
        result_text = ""
        for result in response.results:
            result_text += result.alternatives[0].transcript
            for word_info in result.alternatives[0].words:
                dic_list.append([
                    word_info.word,
                    round(word_info.start_time.total_seconds(), 2),
                    round(word_info.end_time.total_seconds(), 2)
                ])

        logging.info(f"[🗣️ 최종 STT 결과]: {result_text}")
        logging.debug(f"⏱️ 처리 시간: {round(time.time() - start, 2)}초")
        return dic_list, result_text

        # ============================
        # Whisper 로컬 모델
        # from faster_whisper import WhisperModel
        #
        # model = WhisperModel("base", device="cpu")
        # segments, _ = model.transcribe(audio_path, language=language)
        #
        # dic_list = []
        # result_text = ""
        # for seg in segments:
        #     result_text += seg.text
        #     for word in seg.words:
        #         dic_list.append([
        #             word.word,
        #             round(word.start, 2),
        #             round(word.end, 2)
        #         ])
        #
        # return dic_list, result_text.strip()
        # ============================
