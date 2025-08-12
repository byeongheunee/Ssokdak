package com.ssafy.ssokdak.child.service;

import com.ssafy.ssokdak.child.entity.AudioClip;
import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.child.entity.Conversation;
import com.ssafy.ssokdak.child.repository.AudioClipRepository;
import com.ssafy.ssokdak.child.repository.ChildRepository;
import com.ssafy.ssokdak.child.repository.ConversationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final AudioClipRepository audioClipRepository;
    private final ChildRepository childRepository;
    private final ChatGPTService chatGPTService;

    /** childId → deviceSerialNumber 해상 */
    @Transactional(readOnly = true)
    protected String resolveSerialByChildId(Long childId) {
        Child child = childRepository.findById(childId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 childId: " + childId));
        String serial = child.getDeviceSerialNumber(); // ← Child 엔티티의 getter
        if (serial == null || serial.isBlank()) {
            throw new IllegalArgumentException("childId에 연결된 device_serial_number가 없습니다: " + childId);
        }
        return serial;
    }

    /** 자녀의 하루치 리포트 조회 */
    @Transactional(readOnly = true)
    public Conversation getDailyReport(Long childId, LocalDate date) {
        return conversationRepository
                .findByChildIdAndDate(childId, date)
                .orElseThrow(() -> new IllegalArgumentException("해당 날짜의 리포트를 찾을 수 없습니다."));
    }

    /** 자녀의 가장 최근 리포트 (홈, 요약용) */
    @Transactional(readOnly = true)
    public Conversation getLatestReport(Long childId) {
        return conversationRepository
                .findTopByChildIdOrderByDateDesc(childId)
                .orElseThrow(() -> new IllegalArgumentException("리포트가 없습니다."));
    }

    /** 자녀의 모든 리포트 날짜 목록 */
    @Transactional(readOnly = true)
    public List<LocalDate> getAllReportDates(Long childId) {
        return conversationRepository.findByChildId(childId).stream()
                .map(Conversation::getDate)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * ✅ childId + 날짜로 '그 child의 기기(serial)'에 해당하는 오디오 클립 조회
     * 저장 규칙: devices/{serial}/records/{yyyyMMdd}/{file}
     */
    @Transactional(readOnly = true)
    public List<AudioClip> getAudioClipsByChildAndDate(Long childId, LocalDate date) {
        String serial = resolveSerialByChildId(childId);
        String dateStr = date.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE); // yyyyMMdd
        return audioClipRepository.findBySerialAndDateInPath(serial, dateStr);
    }

    /**
     * (기존 시그니처 대체용) childId와 날짜만 받아서 위 메서드 호출
     */
    @Transactional(readOnly = true)
    public List<AudioClip> getAudioClipsByDate(Long childId, LocalDate date) {
        return getAudioClipsByChildAndDate(childId, date);
    }

    /** 하루 대화 저장 + GPT 리포트 생성 */
    @Transactional
    public Conversation saveDailyConversationAndReport(Long childId, LocalDate date, String conversationText) {
        Conversation conversation = new Conversation();
        conversation.setChildId(childId);
        conversation.setDate(date);
        conversation.setConversationText(conversationText == null ? "" : conversationText.trim());
        conversation = conversationRepository.save(conversation);

        String report;
        try {
            String r = chatGPTService.generateDailyReportFromTranscript(conversationText == null ? "" : conversationText);
            report = (r == null || r.isBlank()) ? "(리포트 생성 실패)" : r;
        } catch (Exception e) {
            report = "(리포트 생성 실패)";
        }

        conversation.setReportText(report);
        return conversationRepository.save(conversation);
    }
}
