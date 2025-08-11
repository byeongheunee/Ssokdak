package com.ssafy.ssokdak.device.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ssafy.ssokdak.child.entity.AudioClip;
import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.child.entity.Conversation;
import com.ssafy.ssokdak.child.entity.DetectWord;
import com.ssafy.ssokdak.child.repository.AudioClipRepository;
import com.ssafy.ssokdak.child.repository.ChildRepository;
import com.ssafy.ssokdak.child.repository.ConversationRepository;
import com.ssafy.ssokdak.child.repository.DetectWordRepository;
import com.ssafy.ssokdak.device.dto.ConversationJsonRequest;
import com.ssafy.ssokdak.device.dto.ConversationUploadResponse;
import com.ssafy.ssokdak.device.dto.RecordUploadResponse;
import com.ssafy.ssokdak.device.entity.Device;
import com.ssafy.ssokdak.device.repository.DeviceRepository;
import com.ssafy.ssokdak.global.storage.StoragePort;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class DeviceService {

    private final StoragePort storage;
    private final DeviceRepository deviceRepository;
    private final ChildRepository childRepo;
    private final DetectWordRepository detectWordRepo;

    private final ConversationRepository conversationRepo;
    private final AudioClipRepository audioClipRepo;

    private static final ObjectMapper OM = new ObjectMapper();

    // ─────────────────────────────────────────────────────────────
    // 1) 기기 설명: DescriptionPayload (DB DetectWord만 사용)
    // ─────────────────────────────────────────────────────────────
    @Getter
    @AllArgsConstructor
    public static class DescriptionPayload {
        private final String informations;      // 한 줄/멀티라인 텍스트
        private final List<String> wakewords;   // ["쏙닥아","속닥"]
        private final List<String> targetWords; // DetectWord(아동별, DB)
        private final String voiceType; // 목소리 타입(A/D)
    }

    public DescriptionPayload getDescriptionPayload(String serial) {
        Child child = childRepo.findByDeviceSerialNumber(serial)
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 기기 시리얼: " + serial));

        String infoText = buildInformationFromChild(child);
        List<String> wake = splitCsvNullable(child.getWakeWord());

        // targetWords는 오직 DB DetectWord(아동별)만
        List<String> targetWords = detectWordRepo.findByChild(child).stream()
                .map(DetectWord::getWord)
                .filter(w -> w != null && !w.isBlank())
                .map(String::trim)
                .distinct()
                .toList();

        String voiceType = deviceRepository.findBySerial(serial)
                .map(Device::getVoiceType)
                .filter(v -> v != null && !v.isBlank())
                .orElse("A");

        return new DescriptionPayload(infoText, wake, targetWords, voiceType);
    }

    // ─────────────────────────────────────────────────────────────
    // 2) 대화/감정 JSON 수신 → Conversation 저장 + 독립 AudioClip 저장
    // ─────────────────────────────────────────────────────────────
    @Transactional
    public ConversationUploadResponse handleConversationJson(String serial, Long childId, ConversationJsonRequest req) {
        LocalDateTime started = inferStartedAt(req);
        LocalDateTime ended   = inferEndedAt(req);
        String transcript     = buildTranscript(req.getChat_logs());

        // 2-1) Conversation 저장
        Conversation c = new Conversation();
        c.setChildId(childId);
        c.setConversationText(transcript);
        c.setReportText(buildReportText(req.getEmotion()));

        Map<String, Double> scores = (req.getEmotion() == null) ? Collections.emptyMap() : req.getEmotion().getScores();
        c.setJoyScore(     toF(scores.getOrDefault("행복", 0.0)));
        c.setSadnessScore( toF(scores.getOrDefault("슬픔", 0.0)));
        c.setAngerScore(   toF(scores.getOrDefault("분노", 0.0)));
        c.setFearScore(    toF(scores.getOrDefault("공포", 0.0)));
        c.setSurpriseScore(toF(scores.getOrDefault("놀람", 0.0)));
        c.setNeutralScore( toF(scores.getOrDefault("중립", 0.0)));

        LocalDate date = parseYyyyMmDd(req.getEmotion() == null ? null : req.getEmotion().getDate());
        c.setDate(date);

        if (started != null && ended != null && !ended.isBefore(started)) {
            long sec = java.time.Duration.between(started, ended).getSeconds();
            c.setDurationSeconds(sec);
        } else {
            c.setDurationSeconds(null);
        }

        c = conversationRepo.save(c);

        // 2-2) AudioClip 저장 (Conversation과 연결 없음, segmentText 저장)
        if (req.getCritical_segments() != null) {
            for (ConversationJsonRequest.CriticalSegment seg : req.getCritical_segments()) {
                AudioClip clip = new AudioClip();

                // 우선순위: target_keywords → danger_keywords → top_emotion
                clip.setDetectedWord(pickDetectedFromReqSeg(seg));

                // 세그먼트 본문 텍스트
                clip.setSegmentText(seg.getText() == null ? "" : seg.getText());

                // 파일명에서 날짜(yyyyMMdd) 뽑아 경로 구성: audio/<yyyyMMdd>/<파일명>
                clip.setAudioPath(buildAudioPathFromFilename(seg.getFile()));

                // start/end time이 JSON에 없으면 비워둠(정책 필요 시 확장)
                // if (seg.getStartTime() != null) clip.setStartTime(seg.getStartTime());
                // if (seg.getEndTime()   != null) clip.setEndTime(seg.getEndTime());

                audioClipRepo.save(clip);
            }
        }

        return new ConversationUploadResponse(c.getConversationId(), serial);
    }

    private static String pickDetectedFromReqSeg(ConversationJsonRequest.CriticalSegment seg) {
        if (seg.getTargetKeywords() != null && !seg.getTargetKeywords().isEmpty()) {
            return String.join(",", seg.getTargetKeywords());
        }
        if (seg.getDangerKeywords() != null && !seg.getDangerKeywords().isEmpty()) {
            return String.join(",", seg.getDangerKeywords());
        }
        return seg.getTopEmotion() == null ? "" : seg.getTopEmotion();
    }

    // ─────────────────────────────────────────────────────────────
    // 3) 위험 오디오 업로드 (파일명 구간 + critical JSON 매칭)
    //    저장 경로는 항상 파일명 날짜 기준: audio/<yyyyMMdd>/<원본파일명>
    // ─────────────────────────────────────────────────────────────
    @Transactional
    public RecordUploadResponse uploadAudioWithCriticalJson(
            MultipartFile audioFile,
            MultipartFile criticalJsonFile,
            Long conversationId // 현재는 사용 안 함(호환용)
    ) {
        if (audioFile == null || audioFile.isEmpty()) {
            throw new IllegalArgumentException("audioFile이 비었습니다.");
        }
        if (criticalJsonFile == null || criticalJsonFile.isEmpty()) {
            throw new IllegalArgumentException("criticalJsonFile이 비었습니다.");
        }

        String original = Optional.ofNullable(audioFile.getOriginalFilename()).orElse("");

        // 파일명에서 날짜 뽑아 S3 키 구성
        String audioPath = storage.save(buildKeyFromFilename(original), audioFile);

        // critical JSON 파싱
        List<CriticalSeg> segments = parseCriticalSegments(readAll(criticalJsonFile));

        // 파일명이 범위형(yyyyMMdd_HHmmss_HHmmss.wav)이면 그 범위에 포함되는 세그먼트만 저장
        TimeWindow window = parseWindowFromRangeFilename(original);
        List<CriticalSeg> targets = new ArrayList<>();
        if (window == null) {
            targets.addAll(segments);
        } else {
            for (CriticalSeg seg : segments) {
                if (seg.timestamp != null &&
                        !seg.timestamp.isBefore(window.start) &&
                        !seg.timestamp.isAfter(window.end)) {
                    targets.add(seg);
                }
            }
        }

        int saved = 0;
        for (CriticalSeg seg : targets) {
            AudioClip clip = new AudioClip();
            clip.setAudioPath(audioPath);
            clip.setDetectedWord(pickDetected(seg));
            clip.setSegmentText(seg.text == null ? "" : seg.text);
            audioClipRepo.save(clip);
            saved++;
        }

        return new RecordUploadResponse(null, null, audioPath, saved);
    }

    // ─────────────────────────────────────────────────────────────
    // Utilities
    // ─────────────────────────────────────────────────────────────

    // 범위형 파일명: yyyyMMdd_HHmmss_HHmmss.wav
    private static final Pattern FILENAME_RANGE =
            Pattern.compile("^(\\d{8})_(\\d{6})_(\\d{6})\\.wav$");

    // 단일형 파일명: yyyyMMdd_HHmmss.wav
    private static final Pattern FILENAME_SINGLE =
            Pattern.compile("^(\\d{8})_(\\d{6})\\.wav$");

    private static class TimeWindow {
        final LocalDateTime start;
        final LocalDateTime end;
        private TimeWindow(LocalDateTime s, LocalDateTime e) { this.start = s; this.end = e; }
    }

    private static String buildKeyFromFilename(String filename) {
        String ymd = extractYmd(filename);
        return (ymd == null) ? "audio/" + filename : "audio/" + ymd + "/" + filename;
    }

    private static String buildAudioPathFromFilename(String filename) {
        if (filename == null || filename.isBlank()) return "";
        String ymd = extractYmd(filename);
        return (ymd == null) ? filename : ("audio/" + ymd + "/" + filename);
    }

    private static String extractYmd(String filename) {
        if (filename == null) return null;
        Matcher mA = FILENAME_RANGE.matcher(filename);
        if (mA.matches()) return mA.group(1);
        Matcher mB = FILENAME_SINGLE.matcher(filename);
        if (mB.matches()) return mB.group(1);
        return null;
    }

    private static TimeWindow parseWindowFromRangeFilename(String filename) {
        Matcher m = FILENAME_RANGE.matcher(filename);
        if (!m.matches()) return null;

        String ymd = m.group(1);
        String s   = m.group(2);
        String e   = m.group(3);

        LocalDate date = LocalDate.of(
                Integer.parseInt(ymd.substring(0, 4)),
                Integer.parseInt(ymd.substring(4, 6)),
                Integer.parseInt(ymd.substring(6, 8))
        );

        LocalDateTime start = LocalDateTime.of(
                date,
                java.time.LocalTime.of(
                        Integer.parseInt(s.substring(0, 2)),
                        Integer.parseInt(s.substring(2, 4)),
                        Integer.parseInt(s.substring(4, 6))
                )
        );
        LocalDateTime end = LocalDateTime.of(
                date,
                java.time.LocalTime.of(
                        Integer.parseInt(e.substring(0, 2)),
                        Integer.parseInt(e.substring(2, 4)),
                        Integer.parseInt(e.substring(4, 6))
                )
        );

        if (end.isBefore(start)) end = end.plusDays(1);
        return new TimeWindow(start, end);
    }

    // --- critical_segments JSON 파싱용 내부 모델 ---
    private static class CriticalSeg {
        LocalDateTime timestamp;
        String topEmotion;
        Double topScore;
        List<List<Object>> emotionScores;
        List<List<Object>> matchedEmotions;
        List<String> dangerKeywords;
        List<String> targetKeywords;
        String file;
        String text;
    }

    @SuppressWarnings("unchecked")
    private List<CriticalSeg> parseCriticalSegments(String json) {
        try {
            List<CriticalSeg> out = new ArrayList<>();
            List<?> arr = OM.readValue(json, List.class);
            for (Object o : arr) {
                if (!(o instanceof Map)) continue;
                Map<String, Object> m = (Map<String, Object>) o;

                CriticalSeg seg = new CriticalSeg();
                seg.timestamp       = safeParseIso(str(m.get("timestamp")));
                seg.topEmotion      = str(m.get("top_emotion"));
                seg.topScore        = toD(m.get("top_score"));
                seg.emotionScores   = (List<List<Object>>) m.get("emotion_scores");
                seg.matchedEmotions = (List<List<Object>>) m.get("matched_emotions");
                seg.dangerKeywords  = toStrList(m.get("danger_keywords"));
                seg.targetKeywords  = toStrList(m.get("target_keywords"));
                seg.file            = str(m.get("file"));
                seg.text            = str(m.get("text"));

                out.add(seg);
            }
            return out;
        } catch (Exception e) {
            throw new RuntimeException("critical_segments JSON 파싱 실패", e);
        }
    }

    private static String pickDetected(CriticalSeg seg) {
        if (seg.targetKeywords != null && !seg.targetKeywords.isEmpty()) {
            return String.join(",", seg.targetKeywords);
        }
        if (seg.dangerKeywords != null && !seg.dangerKeywords.isEmpty()) {
            return String.join(",", seg.dangerKeywords);
        }
        return seg.topEmotion == null ? "" : seg.topEmotion;
    }

    private static LocalDateTime safeParseIso(String iso) {
        if (iso == null || iso.isBlank()) return null;
        try {
            return OffsetDateTime.parse(iso).toLocalDateTime();
        } catch (Exception e) {
            try {
                return LocalDateTime.parse(iso, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            } catch (Exception ignore) {
                return null;
            }
        }
    }

    private static String readAll(MultipartFile mf) {
        try {
            return new String(mf.getBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("JSON 파일 읽기 실패", e);
        }
    }

    private static String str(Object o) { return o == null ? null : o.toString(); }
    private static Double toD(Object o) { if (o == null) return null; try { return Double.parseDouble(o.toString()); } catch (Exception e) { return null; } }

    private static List<String> toStrList(Object o) {
        if (!(o instanceof List<?> list)) return Collections.emptyList();
        List<String> out = new ArrayList<>(list.size());
        for (Object x : list) {
            if (x != null) {
                String s = x.toString().trim();
                if (!s.isBlank()) out.add(s);
            }
        }
        return out;
    }

    private static List<String> splitCsvNullable(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        return Arrays.stream(csv.split("[,\\s]+"))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .toList();
    }

    private static String buildInformationFromChild(Child c) {
        String name = nvl(c.getChildName(), "이름없음");
        String gender = switch (nvl(c.getGender(), "").toUpperCase()) {
            case "M" -> "남";
            case "F" -> "여";
            default -> "미상";
        };
        Integer age = calcAge(c.getBirth());
        String fw = nvl(c.getFirmwareVersion(), "N/A");
        String serial = nvl(c.getDeviceSerialNumber(), "N/A");

        return String.format("이름: %s, 나이: %s, 성별: %s, FW: %s, SN: %s",
                name, ageStr(age), gender, fw, serial);
    }

    private static String nvl(String s, String d) { return (s == null || s.isBlank()) ? d : s; }

    private static Integer calcAge(LocalDate birth) {
        if (birth == null) return null;
        var today = LocalDate.now();
        int age = today.getYear() - birth.getYear();
        if (today.getDayOfYear() < birth.getDayOfYear()) age--;
        return Math.max(age, 0);
    }
    private static String ageStr(Integer age) { return age == null ? "N/A" : age + "세"; }

    private static LocalDateTime inferStartedAt(ConversationJsonRequest req) {
        if (req.getCritical_segments() == null || req.getCritical_segments().isEmpty()) return null;
        return req.getCritical_segments().stream()
                .map(s -> safeParseIso(s.getTimestamp()))
                .filter(Objects::nonNull)
                .min(LocalDateTime::compareTo)
                .orElse(null);
    }

    private static LocalDateTime inferEndedAt(ConversationJsonRequest req) {
        if (req.getCritical_segments() == null || req.getCritical_segments().isEmpty()) return null;
        return req.getCritical_segments().stream()
                .map(s -> safeParseIso(s.getTimestamp()))
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);
    }

    private static String buildTranscript(Map<String, List<ConversationJsonRequest.ChatMessage>> logs) {
        if (logs == null || logs.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        logs.keySet().stream().sorted().forEach(k -> {
            List<ConversationJsonRequest.ChatMessage> list = logs.get(k);
            if (list == null) return;
            for (var m : list) {
                sb.append("user".equals(m.getRole()) ? "유저: " : "너: ")
                        .append(m.getText() == null ? "" : m.getText())
                        .append("\n");
            }
        });
        return sb.toString().trim();
    }

    private static String buildReportText(ConversationJsonRequest.EmotionSummary e) {
        if (e == null) return "";
        return "대표감정=" + e.getEmotion() + " (score=" + e.getScore() + ")\n" +
                "scores=" + (e.getScores() == null ? "{}" : e.getScores().toString());
    }

    private static LocalDate parseYyyyMmDd(String s) {
        if (s == null || s.length() != 8) return LocalDate.now();
        int y = Integer.parseInt(s.substring(0, 4));
        int m = Integer.parseInt(s.substring(4, 6));
        int d = Integer.parseInt(s.substring(6, 8));
        return LocalDate.of(y, m, d);
    }

    private static Float toF(Double d) { return d == null ? 0f : d.floatValue(); }

    public Long resolveChildIdBySerial(String serial) {
        return childRepo.findByDeviceSerialNumber(serial)
                .map(Child::getChildId)
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 기기 시리얼입니다: " + serial));
    }

    @Transactional
    public void updateVoiceTypeBySerial(String serial, String voiceType) {
        Device d = deviceRepository.findBySerial(serial)
                .orElseThrow(() -> new IllegalArgumentException("device not found: " + serial));
        d.setVoiceType(voiceType);
    }
}
