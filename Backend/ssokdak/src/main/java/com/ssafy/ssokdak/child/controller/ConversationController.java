package com.ssafy.ssokdak.child.controller;

import com.ssafy.ssokdak.child.dto.ConversationReportResponse;
import com.ssafy.ssokdak.child.entity.AudioClip;
import com.ssafy.ssokdak.child.entity.Conversation;
import com.ssafy.ssokdak.child.service.ConversationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

import static com.ssafy.ssokdak.child.dto.ConversationReportResponse.*;

@Tag(name = "자녀 리포트 API", description = "자녀의 하루 대화, 감정, 위험 단어 리포트 관련 API")
@RestController
@RequestMapping("/api/children") // ← /api/children 권장(원하면 /api/child 유지 가능)
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;

    /**
     * 하루치 대화 리포트 조회
     * GET /api/children/{childId}/date/{yyyyMMdd}
     */
    @Operation(summary = "하루 리포트 조회", description = "선택된 날짜의 감정 분석 결과, GPT 리포트, 위험 감지어 및 음성 정보를 제공합니다.")
    @GetMapping("/{childId}/date/{date}")
    public ConversationReportResponse getDailyReport(
            @PathVariable Long childId,
            @PathVariable @DateTimeFormat(pattern = "yyyyMMdd") LocalDate date
    ) {
        Conversation conversation = conversationService.getDailyReport(childId, date);
        List<AudioClip> clips = conversationService.getAudioClipsByDate(childId, date);
        return buildReportResponse(conversation, clips);
    }

    /**
     * 최신 리포트 조회
     * GET /api/children/{childId}/date-latest
     */
    @Operation(summary = "최신 리포트 조회", description = "자녀의 가장 최근 하루 리포트를 조회합니다.")
    @GetMapping("/{childId}/date-latest")
    public ConversationReportResponse getLatestReport(@PathVariable Long childId) {
        Conversation conversation = conversationService.getLatestReport(childId);
        List<AudioClip> clips = conversationService.getAudioClipsByDate(childId, conversation.getDate());
        return buildReportResponse(conversation, clips);
    }

    /**
     * 리포트 존재 날짜 목록(캘린더 마킹)
     * GET /api/children/{childId}/conversations
     */
    @Operation(summary = "리포트 존재 날짜 목록", description = "캘린더에서 표시할 리포트 존재 날짜들을 반환합니다.")
    @GetMapping("/{childId}/conversations")
    public List<LocalDate> getReportDates(@PathVariable Long childId) {
        return conversationService.getAllReportDates(childId);
    }

    private ConversationReportResponse buildReportResponse(Conversation conversation, List<AudioClip> clips) {
        return ConversationReportResponse.builder()
                .reportText(conversation.getReportText())
                .joyScore(conversation.getJoyScore())
                .sadnessScore(conversation.getSadnessScore())
                .angerScore(conversation.getAngerScore())
                .fearScore(conversation.getFearScore())
                .surpriseScore(conversation.getSurpriseScore())
                .neutralScore(conversation.getNeutralScore())
                .durationSeconds(conversation.getDurationSeconds())
                .audioClips(clips.stream().map(c -> AudioClipResponse.builder()
                        .detectedWord(c.getDetectedWord())
                        .emotion(c.getEmotion())
                        .audioUrl(c.getAudioPath())
                        .segmentText(c.getSegmentText())
                        .startTime(c.getStartTime())
                        .endTime(c.getEndTime())
                        .build()).toList())
                .date(conversation.getDate())
                .build();
    }
}
