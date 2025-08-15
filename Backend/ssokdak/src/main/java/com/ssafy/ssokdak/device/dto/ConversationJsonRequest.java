package com.ssafy.ssokdak.device.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ConversationJsonRequest {

    @NotNull
    private Map<String, @Valid List<@Valid ChatMessage>> chatLogs;

    @NotNull
    private List<@Valid CriticalSegment> criticalSegments = new ArrayList<>();

    @NotNull
    private EmotionSummary emotion;

    @Data
    public static class ChatMessage {
        @Pattern(regexp = "^(user|bot)$")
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

        // 내부 저장은 항상 문자열 리스트로 보장
        private List<String> dangerKeywords = new ArrayList<>();
        private List<String> targetKeywords = new ArrayList<>();

        // ["화"] 또는 [["화", 100.0]] 모두 허용
        @JsonProperty("danger_keywords")
        public void setDangerKeywordsRaw(List<?> raw) {
            this.dangerKeywords = normalizeKeywords(raw);
        }

        @JsonProperty("target_keywords")
        public void setTargetKeywordsRaw(List<?> raw) {
            this.targetKeywords = normalizeKeywords(raw);
        }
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

    // ==== 여기에만 최소 추가 ====

    /** critical_segments가 [ {...}, {...} ] 또는 [ [ {...}, {...} ] ] 모두 들어오게 허용 */
    @SuppressWarnings("unchecked")
    @JsonProperty("critical_segments")
    public void setCriticalSegmentsFlexible(List<?> raw) {
        this.criticalSegments = new ArrayList<>();
        if (raw == null) return;

        for (Object child : raw) {
            if (child instanceof List<?> innerList) {
                // 한 겹 더 감싼 형태: [ [ {..}, {..} ] ]
                for (Object inner : innerList) {
                    if (inner instanceof CriticalSegment seg) {
                        this.criticalSegments.add(seg);
                    } else if (inner instanceof Map<?, ?> m) {
                        this.criticalSegments.add(mapToSegment((Map<String, Object>) m));
                    }
                }
            } else if (child instanceof CriticalSegment seg) {
                this.criticalSegments.add(seg);
            } else if (child instanceof Map<?, ?> m) {
                this.criticalSegments.add(mapToSegment((Map<String, Object>) m));
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static CriticalSegment mapToSegment(Map<String, Object> map) {
        CriticalSegment seg = new CriticalSegment();
        // 단순 매핑 (키는 snake_case로 들어옴)
        seg.setTimestamp(asText(map.get("timestamp")));
        seg.setFile(asText(map.get("file")));
        seg.setText(asText(map.get("text")));
        seg.setTopEmotion(asText(map.get("top_emotion")));
        seg.setTopScore(asDouble(map.get("top_score")));

        Object es = map.get("emotion_scores");
        if (es instanceof List<?>) seg.setEmotionScores((List<List<Object>>) (List<?>) es);

        Object me = map.get("matched_emotions");
        if (me instanceof List<?>) seg.setMatchedEmotions((List<List<Object>>) (List<?>) me);

        // 키워드는 정규화 세터 재사용
        seg.setDangerKeywordsRaw(asList(map.get("danger_keywords")));
        seg.setTargetKeywordsRaw(asList(map.get("target_keywords")));

        return seg;
    }

    /** ["화"] 또는 [["화", 100.0]] → ["화"] 로 정규화 */
    private static List<String> normalizeKeywords(List<?> raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;

        for (Object item : raw) {
            if (item instanceof String s) {
                s = s.trim();
                if (!s.isEmpty()) out.add(s);
            } else if (item instanceof List<?> tuple && !tuple.isEmpty()) {
                Object first = tuple.get(0);
                if (first instanceof String s) {
                    s = s.trim();
                    if (!s.isEmpty()) out.add(s);
                }
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static List<?> asList(Object o) {
        return (o instanceof List<?> l) ? l : null;
    }
    private static String asText(Object o) {
        return (o == null) ? null : String.valueOf(o);
    }
    private static Double asDouble(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        try { return (o == null) ? null : Double.valueOf(String.valueOf(o)); }
        catch (Exception e) { return null; }
    }
}
