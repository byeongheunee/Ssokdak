package com.ssafy.ssokdak.device.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 전역 설정이 있어도 안전빵
public class ConversationJsonRequest {

    @NotNull
    private Map<String, List<ChatMessage>> chatLogs;

    @NotNull
    private List<CriticalSegment> criticalSegments;

    @NotNull
    private EmotionSummary emotion;

    @Data
    public static class ChatMessage {
        @Pattern(regexp = "^(user|bot)$") // 앵커 추가
        private String role;

        @NotBlank
        private String text;
    }

    @Data
    public static class CriticalSegment {
        private String timestamp;                 // "2025-08-08T08:55:19.471037"
        private String file;                      // "20250808_173900.wav"
        private String text;                      // 세그먼트 텍스트

        private String topEmotion;                // "top_emotion"
        private Double topScore;                  // "top_score"

        private List<List<Object>> emotionScores;   // "emotion_scores"
        private List<List<Object>> matchedEmotions; // "matched_emotions"

        private List<String> dangerKeywords;      // "danger_keywords"
        private List<String> targetKeywords;      // "target_keywords"
    }

    @Data
    public static class EmotionSummary {
        @NotBlank
        private String date;          // yyyyMMdd

        @NotBlank
        private String emotion;       // 대표 감정

        @NotNull
        private Double score;

        @NotNull
        private Map<String, Double> scores; // {"행복":1.0, ...}
    }
}
