package com.ssafy.ssokdak.child.controller;

import com.ssafy.ssokdak.child.dto.ChildResponse;
import com.ssafy.ssokdak.child.dto.ConversationReportResponse;
import com.ssafy.ssokdak.child.entity.AudioClip;
import com.ssafy.ssokdak.child.entity.Conversation;
import com.ssafy.ssokdak.child.service.ChildService;
import com.ssafy.ssokdak.child.service.ConversationService;
import com.ssafy.ssokdak.global.jwt.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;


import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import static com.ssafy.ssokdak.child.dto.ConversationReportResponse.*;

@Tag(name = "자녀 리포트 API", description = "자녀의 하루 대화, 감정, 위험 단어 리포트 관련 API")
@RestController
@RequestMapping("/api/children") // ← /api/children 권장(원하면 /api/child 유지 가능)
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;
    private final JwtUtil jwtUtil;
    private final ChildService childService;
    /**
     * 하루치 대화 리포트 조회
     * GET /api/children/{childId}/date/{yyyyMMdd}
     */
    @Operation(summary = "하루 리포트 조회", description = "선택된 날짜의 감정 분석 결과, GPT 리포트, 위험 감지어 및 음성 정보를 제공합니다.")
    @GetMapping("/{childId}/date/{date}")
    public ConversationReportResponse getDailyReport(
            @PathVariable Long childId,
            @PathVariable @DateTimeFormat(pattern = "yyyyMMdd") LocalDate date,
            @RequestHeader("Authorization") String token
    ) {

        // 1) JWT 토큰에서 보호자 이메일 추출
        String email = jwtUtil.getEmailFromToken(token);
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token");
        }

        // 2) 소유 자녀 검증: 로그인 사용자의 children 중 childId가 포함되는지 확인
        List<ChildResponse> children = childService.getChildren(email);
        boolean owner = children != null && children.stream()
                .anyMatch(ch -> Objects.equals(ch.childId(), childId));
        if (!owner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this child");
        }

        Conversation conversation = conversationService.getDailyReport(childId, date);

        if (conversation == null) {
            // 기록 없음 → 빈 값 반환 (오디오 클립도 빈 리스트)
            return ConversationReportResponse.builder()
                    .reportText("")
                    .joyScore(null)
                    .sadnessScore(null)
                    .angerScore(null)
                    .fearScore(null)
                    .surpriseScore(null)
                    .neutralScore(null)
                    .durationSeconds(0L)
                    .audioClips(List.of())
                    .date(date)
                    .build();
        }


        List<AudioClip> clips = conversationService.getAudioClipsByDate(childId, date);
        return buildReportResponse(conversation, clips);
    }


    /**
     * 최신 리포트 조회
     * GET /api/children/{childId}/date-latest
     */
    @Operation(summary = "최신 리포트 조회", description = "자녀의 가장 최근 하루 리포트를 조회합니다.")
    @GetMapping("/{childId}/date-latest")
    public ConversationReportResponse getLatestReport(@PathVariable Long childId,
                                                      @RequestHeader("Authorization") String token) {

        // 1) JWT 토큰에서 보호자 이메일 추출
        String email = jwtUtil.getEmailFromToken(token);
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token");
        }

        // 2) 소유 자녀 검증: 로그인 사용자의 children 중 childId가 포함되는지 확인
        List<ChildResponse> children = childService.getChildren(email);
        boolean owner = children != null && children.stream()
                .anyMatch(ch -> Objects.equals(ch.childId(), childId));
        if (!owner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this child");
        }


        Conversation conversation = conversationService.getLatestReport(childId);

        if (conversation == null) {
            // 기록 없음 → 빈 값 반환 (오디오 클립도 빈 리스트)
            return ConversationReportResponse.builder()
                    .reportText("")
                    .joyScore(null)
                    .sadnessScore(null)
                    .angerScore(null)
                    .fearScore(null)
                    .surpriseScore(null)
                    .neutralScore(null)
                    .durationSeconds(0L)
                    .audioClips(List.of())
                    .date(LocalDate.now())
                    .build();
        }


        List<AudioClip> clips = conversationService.getAudioClipsByDate(childId, conversation.getDate());
        return buildReportResponse(conversation, clips);
    }

    /**
     * 리포트 존재 날짜 목록(캘린더 마킹)
     * GET /api/children/{childId}/conversations
     */
    @Operation(summary = "리포트 존재 날짜 목록", description = "캘린더에서 표시할 리포트 존재 날짜들을 반환합니다.")
    @GetMapping("/{childId}/conversations")
    public List<LocalDate> getReportDates(@PathVariable Long childId, @RequestHeader("Authorization") String token) {

        // 1) JWT 토큰에서 보호자 이메일 추출
        String email = jwtUtil.getEmailFromToken(token);
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token");
        }

        // 2) 소유 자녀 검증: 로그인 사용자의 children 중 childId가 포함되는지 확인
        List<ChildResponse> children = childService.getChildren(email);
        boolean owner = children != null && children.stream()
                .anyMatch(ch -> Objects.equals(ch.childId(), childId));
        if (!owner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this child");
        }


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
