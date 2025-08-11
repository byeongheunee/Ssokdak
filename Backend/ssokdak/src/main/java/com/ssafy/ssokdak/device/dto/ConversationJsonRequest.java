package com.ssafy.ssokdak.device.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ConversationJsonRequest {
    @NotNull
    private Map<String, List<ChatMessage>> chat_logs;

    @NotNull
    private List<CriticalSegment> critical_segments;

    @NotNull
    @JsonAlias({"emotion"})
    private EmotionSummary emotion;

    @Data
    public static class ChatMessage {
        @Pattern(regexp = "user|bot")
        private String role;
        @NotBlank
        private String text;
    }

    @Data
    public static class CriticalSegment {
        private String timestamp;           // "2025-08-08T08:55:19.471037"
        private String file;                // "20250808_173900.wav"
        private String text;                // 세그먼트 텍스트

        @JsonAlias("top_emotion")
        private String topEmotion;

        @JsonAlias("top_score")
        private Double topScore;

        @JsonAlias("emotion_scores")
        private List<List<Object>> emotionScores;

        @JsonAlias("matched_emotions")
        private List<List<Object>> matchedEmotions;

        @JsonAlias("danger_keywords")
        private List<String> dangerKeywords;

        @JsonAlias("target_keywords")
        private List<String> targetKeywords;
    }


    @Data
    public static class EmotionSummary {
        @NotBlank
        private String date;     // yyyyMMdd
        @NotBlank
        private String emotion;  // 대표 감정
        @NotNull
        private Double score;
        @NotNull
        private Map<String, Double> scores; // {"행복":1.0, ...}
    }
}
