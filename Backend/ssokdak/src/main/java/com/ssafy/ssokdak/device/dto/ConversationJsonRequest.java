package com.ssafy.ssokdak.device.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ConversationJsonRequest {


    @NotNull
    private Map<String, @Valid List<@Valid ChatMessage>> chatLogs;

    @NotNull
    private List<@Valid CriticalSegment> criticalSegments;

    @NotNull
    private EmotionSummary emotion;

    @Data
    public static class ChatMessage {
        @Pattern(regexp = "^(user|bot)$") // 앵커 추가
        @NotBlank(message = "role is required")
        private String role;

        @NotBlank
        private String text;
    }

    @Data
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class CriticalSegment {
        private String timestamp;                 // "2025-08-08T08:55:19.471037"
        private String file;                      // "20250808_173900.wav"
        private String text;                      // 세그먼트 텍스트
        private String topEmotion;                // "top_emotion"
        private Double topScore;                  // "top_score"

        private List<List<Object>> emotionScores;   // "emotion_scores"
        private List<List<Object>> matchedEmotions; // "matched_emotions"

        private List<List<Object>> dangerKeywords;      // "danger_keywords"
        private List<List<Object>> targetKeywords;      // "target_keywords"
    }

    @Data
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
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
