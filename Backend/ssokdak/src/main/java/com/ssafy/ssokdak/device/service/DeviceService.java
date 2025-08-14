package com.ssafy.ssokdak.device.service;

import com.ssafy.ssokdak.child.entity.AudioClip;
import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.child.entity.Conversation;
import com.ssafy.ssokdak.child.entity.DetectWord;
import com.ssafy.ssokdak.child.repository.AudioClipRepository;
import com.ssafy.ssokdak.child.repository.ChildRepository;
import com.ssafy.ssokdak.child.repository.ConversationRepository;
import com.ssafy.ssokdak.child.repository.DetectWordRepository;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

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
    private final DetectWordRepository detectWordRepo;

    // 파일명 패턴
    private static final Pattern POINT_WAV =
            Pattern.compile("^(\\d{8})_(\\d{6})\\.wav$", Pattern.CASE_INSENSITIVE);
    private static final Pattern RANGE_WAV =
            Pattern.compile("^(\\d{8})_(\\d{6})_(\\d{6})\\.wav$", Pattern.CASE_INSENSITIVE);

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

        List<String> targetWords = detectWordRepo.findByChild(child).stream()
                .map(DetectWord::getWord)
                .filter(w -> w != null && !w.isBlank())
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());

        String voiceType = deviceRepo.findBySerial(serial)
                .map(Device::getVoiceType)
                .filter(v -> "A".equals(v) || "D".equals(v))
                .orElse("A");

        return new DescriptionPayload(info, wakewords, targetWords, voiceType);
    }

    // ---------------- 2) 오디오 업로드 ----------------
    @Transactional
    public String uploadAudio(String serial, MultipartFile audioFile) {
        if (isBlank(serial)) throw new IllegalArgumentException("serial 값을 입력하세요.");
        if (audioFile == null || audioFile.isEmpty()) throw new IllegalArgumentException("오디오 파일이 비어 있습니다.");
        String original = audioFile.getOriginalFilename();
        if (original == null || !original.toLowerCase(Locale.ROOT).endsWith(".wav")) {
            throw new IllegalArgumentException("지원하지 않는 파일 형식입니다. (.wav)");
        }
        String key = storage.pathForRecord(serial, original);
        return storage.save(key, audioFile);
    }

    // ---------------- 3) 대화/감정 JSON 업로드 ----------------
    @Transactional
    public ConversationUploadResponse handleConversationJson(String serial, Long ignored, ConversationJsonRequest req) {
        if (isBlank(serial)) throw new IllegalArgumentException("serial 값을 입력하세요.");
        if (req == null) throw new IllegalArgumentException("요청 본문이 비어 있습니다.");

        Long childId = resolveChildIdBySerial(serial);

        ChatAgg agg = aggregateChatLogs(req.getChatLogs());

        Conversation c = new Conversation();
        c.setChildId(childId);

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

        c.setJoyScore(toF(scores.get("행복")));
        c.setFearScore(toF(scores.get("공포")));
        c.setSadnessScore(toF(scores.get("슬픔")));
        c.setAngerScore(toF(scores.get("분노")));
        c.setSurpriseScore(toF(scores.get("놀람")));
        c.setNeutralScore(toF(scores.get("중립")));

        LocalDate date = null;
        if (req.getEmotion() != null && req.getEmotion().getDate() != null) {
            date = parseYyyyMmDd(req.getEmotion().getDate());
        }
        if (date == null && !agg.sessions.isEmpty() && agg.sessions.get(0).start != null) {
            date = agg.sessions.get(0).start.toLocalDate();
        }
        if (date == null) date = LocalDate.now();
        c.setDate(date);

        String report = "";
        if (!isBlank(agg.transcript)) {
            try {
                report = chatGPTService.generateDailyReportFromTranscript(agg.transcript);
                if (isBlank(report)) report = "(리포트 생성 실패)";
            } catch (Exception e) {
                log.warn("GPT 리포트 생성 실패: {}", e.toString());
                report = "(리포트 생성 실패)";
            }
        }
        c.setReportText(report);

        c = conversationRepo.save(c);

        if (req.getCriticalSegments() == null) {
            log.warn("critical_segments 가 null 입니다. 빈 리스트로 대체합니다.");
        }

        // critical segments에서 오디오 클립 연결 (실패해도 전체 트랜잭션 유지)
        try {
            linkClipsFromJson(serial, c.getConversationId(), req);
        } catch (Exception e) {
            log.warn("linkClipsFromJson 실패: {}", e.toString(), e);
        }

        return new ConversationUploadResponse(c.getConversationId(), serial);
    }

    // ---------------- 4) voice_type 업데이트 ----------------
    @Transactional
    public void updateVoiceTypeBySerial(String serial, String voiceType) {
        if (isBlank(serial)) throw new IllegalArgumentException("serial 값을 입력하세요.");
        if (isBlank(voiceType) || !(voiceType.equals("A") || "D".equals(voiceType))) {
            throw new IllegalArgumentException("voiceType 값이 올바르지 않습니다. (A|D)");
        }
        Device device = deviceRepo.findBySerial(serial)
                .orElseThrow(() -> new IllegalArgumentException("해당 시리얼의 기기를 찾을 수 없습니다: " + serial));
        device.setVoiceType(voiceType);
    }

    @Transactional(readOnly = true)
    public Long resolveChildIdBySerial(String serial) {
        return childRepo.findByDeviceSerialNumber(serial)
                .map(Child::getChildId)
                .orElseThrow(() -> new IllegalArgumentException("미등록 시리얼입니다: " + serial));
    }

    @Getter @Setter @AllArgsConstructor @NoArgsConstructor
    public static class DescriptionPayload {
        private String informations;
        private List<String> wakewords;
        private List<String> targetWords;
        private String voice_type;
    }

    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
    private static String nvl(String s, String d) { return s == null ? d : s; }
    private static String nvlAge(Object birth) { return birth == null ? "-" : "만 6세"; }
    private static float toF(Double d) { return d == null ? 0f : d.floatValue(); }

    private static LocalDate parseYyyyMmDd(String s) {
        if (isBlank(s)) return null;
        try { return LocalDate.parse(s, DateTimeFormatter.BASIC_ISO_DATE); }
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
        // DTO 타입
        List<ConversationJsonRequest.ChatMessage> logs;
        Session(LocalDateTime s, LocalDateTime e) { this.start = s; this.end = e; }
    }

    // DTO 타입 그대로 받는 집계기
    private static ChatAgg aggregateChatLogs(Map<String, List<ConversationJsonRequest.ChatMessage>> chatLogs) {
        if (chatLogs == null || chatLogs.isEmpty()) {
            return new ChatAgg("", Collections.emptyList());
        }

        List<Session> sessions = new ArrayList<>();
        for (Map.Entry<String, List<ConversationJsonRequest.ChatMessage>> e : chatLogs.entrySet()) {
            Session s = parseSessionKey(e.getKey());
            if (s == null) continue;
            s.logs = e.getValue();
            sessions.add(s);
        }
        sessions.sort(Comparator.comparing(a -> a.start));

        StringBuilder sb = new StringBuilder();
        for (Session s : sessions) {
            if (sb.length() > 0) sb.append("\n");
            sb.append("=== 세션 ").append(formatSessionHeader(s)).append(" ===\n");
            if (s.logs != null) {
                for (ConversationJsonRequest.ChatMessage line : s.logs) {
                    String role = safe(line.getRole());
                    String text = safe(line.getText());
                    if (text.isEmpty()) continue;
                    sb.append((role.isEmpty() ? "발화" : role)).append(": ").append(text).append("\n");
                }
            }
        }
        return new ChatAgg(sb.toString().trim(), sessions);
    }

    private static Session parseSessionKey(String key) {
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

    // 컨테이너 파일 매칭 로직
    private static int hhmmssToSec(String hhmmss) {
        int hh = Integer.parseInt(hhmmss.substring(0, 2));
        int mm = Integer.parseInt(hhmmss.substring(2, 4));
        int ss = Integer.parseInt(hhmmss.substring(4, 6));
        return hh * 3600 + mm * 60 + ss;
    }

    private Optional<String> selectContainerFile(String serial, String pointFileName) {
        Matcher pm = POINT_WAV.matcher(pointFileName);
        if (!pm.matches()) return Optional.empty();
        String date = pm.group(1);
        int pointSec = hhmmssToSec(pm.group(2));

        for (String fn : storage.listDayRecordFiles(serial, date)) {
            Matcher rm = RANGE_WAV.matcher(fn);
            if (!rm.matches()) continue;
            if (!date.equals(rm.group(1))) continue;

            int startSec = hhmmssToSec(rm.group(2));
            int endSec   = hhmmssToSec(rm.group(3));
            if (pointSec >= startSec && pointSec <= endSec) {
                return Optional.of(fn);
            }
        }
        return Optional.empty();
    }

    // ======== 변경 핵심: 리스트의 리스트 파싱 유틸 ========
    private static String asString(Object o) { return (o == null) ? null : String.valueOf(o).trim(); }

    private static Double asDouble(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.doubleValue();
        try { return Double.valueOf(o.toString()); } catch (Exception e) { return null; }
    }

    /** [["그만", 0.92, "anger"], ["도와줘", 0.88]] -> ["그만","도와줘"] */
    private static List<String> extractTokens(List<List<Object>> rows) {
        if (rows == null || rows.isEmpty()) return List.of();
        List<String> out = new ArrayList<>();
        for (List<Object> r : rows) {
            if (r == null || r.isEmpty()) continue;
            String token = asString(r.get(0));
            if (token != null && !token.isBlank()) out.add(token);
        }
        return out;
    }

    /** [["분노",0.91], ["슬픔",0.2]] -> "분노"(최대점수) */
    private static String pickTopLabel(List<List<Object>> rows) {
        if (rows == null || rows.isEmpty()) return null;
        String best = null;
        double bestScore = -1;
        for (List<Object> r : rows) {
            if (r == null || r.isEmpty()) continue;
            String label = asString(r.get(0));
            Double score = (r.size() > 1) ? asDouble(r.get(1)) : null;
            if (label != null && !label.isBlank() && score != null && score > bestScore) {
                bestScore = score; best = label;
            }
        }
        return best;
    }

    @Transactional
    public void linkClipsFromJson(String serial, Long conversationId, ConversationJsonRequest req) {
        if (req.getCriticalSegments() == null) return;

        Long childId = resolveChildIdBySerial(serial);
        if (childId == null) {
            log.warn("childId 조회 실패 (serial={})", serial);
            return;
        }

        for (var seg : req.getCriticalSegments()) {
            if (seg == null) continue;

            String raw = seg.getFile();
            if (isBlank(raw)) continue;
            String pointName = java.nio.file.Paths.get(raw).getFileName().toString();

            // 포인트 파일명 검증: yyyyMMdd_HHmmss.wav
            java.util.regex.Matcher pm = POINT_WAV.matcher(pointName);
            if (!pm.matches()) {
                log.warn("무시: 포인트 파일명 형식 아님 {}", pointName);
                continue;
            }

            // 같은 날짜 폴더에서 point를 포함하는 컨테이너 파일 찾기
            java.util.Optional<String> containerOpt = selectContainerFile(serial, pointName);
            if (containerOpt.isEmpty()) {
                log.warn("무시: 매칭되는 컨테이너 없음 (serial={}, point={})", serial, pointName);
                continue;
            }
            String containerName = containerOpt.get();

            // 컨테이너에서 start/end 추출: yyyyMMdd_HHmmss_HHmmss.wav
            java.util.regex.Matcher rm = RANGE_WAV.matcher(containerName);
            if (!rm.matches()) {
                log.warn("무시: 컨테이너 파일명 형식 불일치 {}", containerName);
                continue;
            }
            float startSec = hhmmssToSec(rm.group(2));
            float endSec   = hhmmssToSec(rm.group(3));

            // 규칙 경로 생성 + 존재 확인
            String key = storage.pathForRecord(serial, containerName); // devices/{serial}/records/{date}/{file}
            if (!storage.exists(key)) {
                log.warn("무시: 컨테이너 파일 없음 {}", key);
                continue;
            }

            AudioClip clip = audioClipRepo.findBySerialAndAudioPath(serial, key)
                    .orElseGet(AudioClip::new);

            // ====== 새 구조 반영: 키워드/감정 안전 파싱 ======
            List<String> dangerTokens = extractTokens(seg.getDangerKeywords());
            List<String> targetTokens = extractTokens(seg.getTargetKeywords());

            // detectedWord 우선순위: danger → target → topEmotion → matchedEmotions(최고 점수)
            String detectedWord = null;
            if (!dangerTokens.isEmpty()) {
                detectedWord = String.join(",", dangerTokens);
            } else if (!targetTokens.isEmpty()) {
                detectedWord = String.join(",", targetTokens);
            } else if (seg.getTopEmotion() != null && !seg.getTopEmotion().isBlank()) {
                detectedWord = seg.getTopEmotion().trim();
            } else {
                detectedWord = pickTopLabel(seg.getMatchedEmotions());
            }

            // emotion 우선순위: topEmotion → matchedEmotions(최고 점수)
            String emotion = null;
            if (seg.getTopEmotion() != null && !seg.getTopEmotion().isBlank()) {
                emotion = seg.getTopEmotion().trim();
            } else {
                emotion = pickTopLabel(seg.getMatchedEmotions());
            }

            String audioUrl = "/audio/" + key.replace("\\", "/");

            clip.setSerial(serial);
            clip.setChildId(childId);
            clip.setStartTime(startSec);
            clip.setEndTime(endSec);
            clip.setDetectedWord(isBlank(detectedWord) ? null : detectedWord);
            clip.setEmotion(isBlank(emotion) ? null : emotion);
            clip.setSegmentText(seg.getText());
            clip.setAudioPath(audioUrl);
            clip.setCreatedAt(java.time.LocalDateTime.now());

            audioClipRepo.save(clip);
        }
    }

    @Transactional(readOnly = true)
    public boolean existsSerial(String serial) {
        if (serial == null || serial.isBlank()) throw new IllegalArgumentException("serial 값을 입력하세요.");

        return deviceRepo.existsBySerial(serial.trim());
    }
}
