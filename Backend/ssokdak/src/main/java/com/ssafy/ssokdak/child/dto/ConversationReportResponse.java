package com.ssafy.ssokdak.child.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class ConversationReportResponse {

    private String reportText;

    private Float joyScore;
    private Float sadnessScore;
    private Float angerScore;
    private Float fearScore;
    private Float surpriseScore;
    private Float neutralScore;

    private Long durationSeconds;
    private LocalDate date;
    private List<AudioClipResponse> audioClips;

    @Getter
    @Builder
    public static class AudioClipResponse {
        private String detectedWord;
        private String emotion;
        private String audioUrl;
        private Float startTime;
        private Float endTime;
        private String segmentText;
    }
}
