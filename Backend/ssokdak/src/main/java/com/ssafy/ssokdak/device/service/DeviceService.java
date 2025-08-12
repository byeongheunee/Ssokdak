package com.ssafy.ssokdak.device.service;

import com.ssafy.ssokdak.child.entity.AudioClip;
import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.child.entity.Conversation;
import com.ssafy.ssokdak.child.repository.AudioClipRepository;
import com.ssafy.ssokdak.child.repository.ChildRepository;
import com.ssafy.ssokdak.child.repository.ConversationRepository;
import com.ssafy.ssokdak.child.service.ChatGPTService;
import com.ssafy.ssokdak.device.dto.ConversationJsonRequest;
import com.ssafy.ssokdak.device.dto.ConversationUploadResponse;
import com.ssafy.ssokdak.device.entity.Device;
import com.ssafy.ssokdak.device.repository.DeviceRepository;
import com.ssafy.ssokdak.global.storage.StoragePort;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceService {

    private final StoragePort storage;
    private final ChildRepository childRepo;
    private final ConversationRepository conversationRepo;
    private final AudioClipRepository audioClipRepo;
    private final DeviceRepository deviceRepo;
    private final ChatGPTService chatGPTService;

    // ---------------- 1) 기기 설명 조회 ----------------
    @Transactional(readOnly = true)
    public DescriptionPayload getDescriptionPayload(String serial) {
        if (isBlank(serial)) throw new IllegalArgumentException("serial 값을 입력하세요.");

        var child = childRepo.findByDeviceSerialNumber(serial)
                .orElseThrow(() -> new IllegalArgumentException("미등록 시리얼입니다: " + serial));

        String info = String.format("이름: %s, 나이: %s, 성별: %s",
                nvl(child.getChildName(), "-"),
                nvlAge(child.getBirth()),
                nvl(child.getGender(), "-"));

        List<String> wakewords = new ArrayList<>();
        if (!isBlank(child.getWakeWord())) {
            for (String w : child.getWakeWord().split("[,\\s]+")) {
                if (!isBlank(w)) wakewords.add(w.trim());
            }
        }

        // TODO: 필요 시 실제 타깃 워드로 교체
        List<String> targetWords = new ArrayList<>();

        String voiceType = deviceRepo.findBySerial(serial)
                .map(Device::getVoiceType)
                .filter(v -> "A".equals(v) || "D".equals(v))
                .orElse("A");

        return new DescriptionPayload(info, wakewords, targetWords, voiceType);
    }

    // ---------------- 2) 오디오 업로드 (파일만 저장) ----------------
    @Transactional
    public String uploadAudio(String serial, MultipartFile audioFile) {
        if (isBlank(serial)) throw new IllegalArgumentException("serial 값을 입력하세요.");
        if (audioFile == null || audioFile.isEmpty()) throw new IllegalArgumentException("오디오 파일이 비어 있습니다.");
        String original = audioFile.getOriginalFilename();
        if (original == null || !original.toLowerCase(Locale.ROOT).endsWith(".wav")) {
            throw new IllegalArgumentException("지원하지 않는 파일 형식입니다. (.wav)");
        }
        String key = storage.pathForRecord(serial, original); // yyyyMMdd 폴더
        return storage.save(key, audioFile);                  // 절대경로 문자열 반환
    }

    // ---------------- 3) 대화/감정 JSON 업로드 ----------------
    @Transactional
    public ConversationUploadResponse handleConversationJson(String serial, Long ignored, ConversationJsonRequest req) {
        if (isBlank(serial)) throw new IllegalArgumentException("serial 값을 입력하세요.");
        if (req == null) throw new IllegalArgumentException("요청 본문이 비어 있습니다.");

        Long childId = resolveChildIdBySerial(serial);

        // chat_logs 집계
        ChatAgg agg = aggregateChatLogs(req.getChatLogs());

        Conversation c = new Conversation();
        c.setChildId(childId);
        c.setConversationText(agg.transcript == null ? "" : agg.transcript);

        long totalSec = 0L;
        for (Session s : agg.sessions) {
            if (s.start != null && s.end != null && !s.end.isBefore(s.start)) {
                totalSec += Duration.between(s.start, s.end).getSeconds();
            }
        }
        c.setDurationSeconds(Math.max(totalSec, 0L));

        Map<String, Double> scores =
                (req.getEmotion() == null || req.getEmotion().getScores() == null)
                        ? Collections.emptyMap()
                        : req.getEmotion().getScores();

        c.setJoyScore(     toF(scores.get("행복")));
        c.setFearScore(    toF(scores.get("공포")));
        c.setSadnessScore( toF(scores.get("슬픔")));
        c.setAngerScore(   toF(scores.get("분노")));
        c.setSurpriseScore(toF(scores.get("놀람")));
        c.setNeutralScore( toF(scores.get("중립")));

        // 날짜 결정: emotion.date(yyyyMMdd) > 첫 세션 날짜 > 오늘
        LocalDate date = null;
        if (req.getEmotion() != null && req.getEmotion().getDate() != null) {
            date = parseYyyyMmDd(req.getEmotion().getDate());
        }
        if (date == null && !agg.sessions.isEmpty() && agg.sessions.getFirst().start != null) {
            date = agg.sessions.getFirst().start.toLocalDate();
        }
        if (date == null) date = LocalDate.now();
        c.setDate(date);

        // 대화 선저장
        c.setReportText("(자동 리포트 생성 중)");
        c = conversationRepo.saveAndFlush(c);

        // 리포트 생성 시도 (실패해도 대화는 유지)
        if (!isBlank(agg.transcript)) {
            try {
                String report = chatGPTService.generateDailyReportFromTranscript(agg.transcript);
                if (!isBlank(report)) {
                    c.setReportText(report);
                    conversationRepo.save(c);
                }
            } catch (Exception e) {
                log.warn("GPT 리포트 생성 실패: {}", e.toString());
            }
        }

        // 위험 세그먼트 저장 (key 저장)
        saveClipsFromJson(serial, req);

        return new ConversationUploadResponse(c.getConversationId(), serial);
    }

    // ---------------- 4) voice_type 업데이트 ----------------
    @Transactional
    public void updateVoiceTypeBySerial(String serial, String voiceType) {
        if (isBlank(serial)) throw new IllegalArgumentException("serial 값을 입력하세요.");
        if (isBlank(voiceType) || !(voiceType.equals("A") || voiceType.equals("D"))) {
            throw new IllegalArgumentException("voiceType 값이 올바르지 않습니다. (A|D)");
        }
        Device device = deviceRepo.findBySerial(serial)
                .orElseThrow(() -> new IllegalArgumentException("해당 시리얼의 기기를 찾을 수 없습니다: " + serial));
        device.setVoiceType(voiceType);
    }

    // ---------------- 공용 ----------------
    @Transactional(readOnly = true)
    public Long resolveChildIdBySerial(String serial) {
        return childRepo.findByDeviceSerialNumber(serial)
                .map(Child::getChildId)
                .orElseThrow(() -> new IllegalArgumentException("미등록 시리얼입니다: " + serial));
    }

    // ---------------- 내부 DTO ----------------
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor
    public static class DescriptionPayload {
        private String informations;
        private List<String> wakewords;
        private List<String> targetWords;
        private String voice_type;
    }

    // ---------------- 내부 헬퍼 ----------------
    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
    private static String nvl(String s, String d) { return s == null ? d : s; }
    private static String nvlAge(Object birth) { return birth == null ? "-" : "만 6세"; } // TODO 실제 로직
    private static float toF(Double d) { return d == null ? 0f : d.floatValue(); }

    private static LocalDate parseYyyyMmDd(String s) {
        if (isBlank(s)) return null;
        try { return LocalDate.parse(s, DateTimeFormatter.BASIC_ISO_DATE); } // yyyyMMdd
        catch (DateTimeParseException e) { return null; }
    }

    @Getter
    private static class ChatAgg {
        final String transcript;
        final List<Session> sessions;
        ChatAgg(String t, List<Session> ss) { transcript = t; sessions = ss; }
    }

    private static class Session {
        final LocalDateTime start, end;
        List<Map<String, String>> logs;
        Session(LocalDateTime s, LocalDateTime e) { this.start = s; this.end = e; }
    }

    @SuppressWarnings("unchecked")
    private static ChatAgg aggregateChatLogs(Object chatLogsRaw) {
        if (!(chatLogsRaw instanceof Map)) return new ChatAgg("", Collections.emptyList());
        Map<String, List<Map<String, String>>> chatLogs = (Map<String, List<Map<String, String>>>) chatLogsRaw;

        List<Session> sessions = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, String>>> e : chatLogs.entrySet()) {
            Session s = parseSessionKey(e.getKey());
            if (s == null) continue;
            s.logs = e.getValue();
            sessions.add(s);
        }
        sessions.sort(Comparator.comparing(a -> a.start));

        StringBuilder sb = new StringBuilder();
        for (Session s : sessions) {
            if (!sb.isEmpty()) sb.append("\n");
            sb.append("=== 세션 ").append(formatSessionHeader(s)).append(" ===\n");
            if (s.logs != null) {
                for (Map<String, String> line : s.logs) {
                    String role = safe(line.get("role"));
                    String text = safe(line.get("text"));
                    if (text.isEmpty()) continue;
                    sb.append((role.isEmpty() ? "발화" : role)).append(": ").append(text).append("\n");
                }
            }
        }
        return new ChatAgg(sb.toString().trim(), sessions);
    }

    private static Session parseSessionKey(String key) {
        // chat_yyyyMMdd_HHmmss_HHmmss
        if (isBlank(key) || !key.startsWith("chat_")) return null;
        String[] parts = key.substring(5).split("_");
        if (parts.length != 3) return null;

        LocalDate d = parseYyyyMmDd(parts[0]);
        LocalTime t1 = parseHMS(parts[1]);
        LocalTime t2 = parseHMS(parts[2]);
        if (d == null || t1 == null || t2 == null) return null;

        return new Session(LocalDateTime.of(d, t1), LocalDateTime.of(d, t2));
    }

    private static String formatSessionHeader(Session s) {
        return s.start.toLocalDate() + " " + s.start.toLocalTime() + " ~ " + s.end.toLocalTime();
    }

    private static LocalTime parseHMS(String s) {
        if (isBlank(s) || s.length() != 6) return null;
        try {
            int hh = Integer.parseInt(s.substring(0, 2));
            int mm = Integer.parseInt(s.substring(2, 4));
            int ss = Integer.parseInt(s.substring(4, 6));
            return LocalTime.of(hh, mm, ss);
        } catch (RuntimeException e) { return null; }
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }

    private static Long coalesceMs(Long ms, Long sec) {
        if (ms != null) return ms;
        if (sec != null) return sec * 1000L;
        return null;
    }

    // critical_segments 저장 (audio_path에는 key 저장)
    @Transactional
    public void saveClipsFromJson(String serial, ConversationJsonRequest req) {
        for (var seg : req.getCriticalSegments()) {
            if (seg == null) continue;

            String fileName = seg.getFile(); // 예: 20250811_102530.wav
            if (isBlank(fileName)) continue;

            // 파일명 날짜(yyyyMMdd) 규칙으로 key 생성
            String key = storage.pathForRecord(serial, fileName);

            // 위험어 선택: danger > target > top_emotion > "unknown"
            String detected = pickDetected(seg);

            AudioClip clip = new AudioClip();
            clip.setSerial(serial);
            clip.setAudioPath(key);                 // key만 저장
            clip.setDetectedWord(detected);
            clip.setSegmentText(nvl(seg.getText(), ""));

            try { clip.setCreatedAt(java.time.LocalDateTime.now()); } catch (Throwable ignore) {}

            audioClipRepo.save(clip);
        }
    }


    // detectedWord 선택: 위험어 > 타깃어 > top_emotion > "unknown"
    private static String pickDetected(ConversationJsonRequest.CriticalSegment seg) {
        String w = firstKeyword(seg.getDangerKeywords());
        if (!isBlank(w)) return w;
        w = firstKeyword(seg.getTargetKeywords());
        if (!isBlank(w)) return w;
        String top = safe(seg.getTopEmotion());
        return top.isEmpty() ? "unknown" : top;
    }

    @SuppressWarnings({"rawtypes"})
    private static String firstKeyword(Object keywords) {
        if (keywords == null) return null;

        if (keywords instanceof List list) {
            if (list.isEmpty()) return null;
            Object first = list.get(0);
            if (first == null) return null;

            if (first instanceof List inner) {
                if (inner.isEmpty() || inner.get(0) == null) return null;
                String s = String.valueOf(inner.get(0)).trim();
                return s.isEmpty() ? null : s;
            } else {
                String s = String.valueOf(first).trim();
                return s.isEmpty() ? null : s;
            }
        }

        String s = String.valueOf(keywords).trim();
        return s.isEmpty() ? null : s;
    }
}
