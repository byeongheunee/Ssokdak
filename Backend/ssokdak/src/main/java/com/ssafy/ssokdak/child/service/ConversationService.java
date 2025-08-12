package com.ssafy.ssokdak.child.service;

import com.ssafy.ssokdak.child.entity.Conversation;
import com.ssafy.ssokdak.child.entity.AudioClip;
import com.ssafy.ssokdak.child.repository.ConversationRepository;
import com.ssafy.ssokdak.child.repository.AudioClipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final AudioClipRepository audioClipRepository;

    /**
     * 자녀의 하루치 리포트 조회
     */
    @Transactional(readOnly = true)
    public Conversation getDailyReport(Long childId, LocalDate date) {
        return conversationRepository
                .findByChildIdAndDate(childId, date)
                .orElseThrow(() -> new IllegalArgumentException("해당 날짜의 리포트를 찾을 수 없습니다."));
    }



    /**
     * 자녀의 가장 최근 리포트 (홈, 요약용)
     */
    @Transactional(readOnly = true)
    public Conversation getLatestReport(Long childId) {
        return conversationRepository
                .findTopByChildIdOrderByDateDesc(childId)
                .orElseThrow(() -> new IllegalArgumentException("리포트가 없습니다."));
    }

    @Transactional(readOnly = true)
    public List<LocalDate> getAllReportDates(Long childId) {
        return conversationRepository.findByChildId(childId).stream()
                .map(Conversation::getDate)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    public List<AudioClip> getAudioClipsByDate(LocalDate date) {
        String dateStr = date.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE); // yyyyMMdd
        return audioClipRepository.findByDateInPath(dateStr);
    }

    private final ConversationRepository conversationRepo;
    private final ChatGPTService chatGPTService;

    // 하루 대화 저장 + GPT 리포트 생성
    public Conversation saveDailyConversationAndReport(Long childId, LocalDate date, String conversationText) {

        // 1. Conversation 저장
        Conversation conversation = new Conversation();
        conversation.setChildId(childId);
        conversation.setDate(date);
        conversation.setConversationText(conversationText);

        conversation = conversationRepo.save(conversation);

        // 2. GPT 요청
        String prompt = String.format(
                "다음은 아이의 하루 대화 내용입니다. 이 대화를 분석하여 하루 요약 보고서를 작성해 주세요.\n\n%s",
                conversationText
        );

        String gptReport = chatGPTService.generateDailyReportFromTranscript(prompt);

        // 3. reportText 저장
        conversation.setReportText(gptReport);
        return conversationRepo.save(conversation);
    }
}
