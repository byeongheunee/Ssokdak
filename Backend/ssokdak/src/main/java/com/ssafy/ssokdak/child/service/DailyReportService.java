package com.ssafy.ssokdak.child.service;

import com.ssafy.ssokdak.child.entity.Conversation;
import com.ssafy.ssokdak.child.repository.ConversationRepository;
import com.ssafy.ssokdak.child.service.ChatGPTService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class DailyReportService {

    private final ConversationRepository conversationRepository;
    private final ChatGPTService chatGPTService;

    /**
     * 하루 대화(conversation_text)를 저장하고, 즉시 GPT 보고서를 생성하여 report_text에 저장.
     * - 입력: childId, 날짜, 하루 대화 전문
     * - 출력: 저장 완료된 Conversation 엔티티
     */
    @Transactional
    public Conversation saveDailyConversationAndReport(Long childId, LocalDate date, String fullTranscript) {
        // 1) 대화 저장(신규 또는 갱신 정책은 필요 시 조정)
        Conversation conversation = new Conversation();
        conversation.setChildId(childId);
        conversation.setDate(date);
        conversation.setConversationText(fullTranscript == null ? "" : fullTranscript);
        conversation = conversationRepository.save(conversation);

        // 2) GPT 보고서 생성 (대화 전문만 전달)
        String report = chatGPTService.generateDailyReportFromTranscript(fullTranscript);

        // 3) 보고서 저장
        conversation.setReportText(report);
        return conversationRepository.save(conversation);
    }
}
