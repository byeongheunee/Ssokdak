package com.ssafy.ssokdak.global.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
@RequiredArgsConstructor
public class LocalStorage implements StoragePort {

    /** 서버/로컬 공통: 절대경로 권장. 예) /var/ssokdak/files (Linux), C:/ssokdak/files (Windows) */
    @Value("${app.storage.local.base-dir:/var/ssokdak/files}")
    private String base;

    @Override
    public String save(String key, MultipartFile file) {

        try {
            Path p = resolveSafe(base, key);
            Files.createDirectories(p.getParent());
            file.transferTo(p.toFile());
            return toAbs(p);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public String saveBytes(String key, byte[] bytes) {
        try {
            Path p = resolveSafe(base, key);
            Files.createDirectories(p.getParent());
            Files.write(p, bytes);
            return toAbs(p);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public String uriOf(String key) {
        return toAbs(resolveSafe(base, key));
    }

    @Override
    public String pathForRecord(String serial, String originalName) {
        // 파일명 앞 8자리 yyyyMMdd 그대로 폴더명으로 사용
        String yyyymmdd = extractYyyyMmDd(originalName);
        return "devices/%s/records/%s/%s".formatted(serial, yyyymmdd, originalName);
    }

    @Override
    public String pathForClip(String serial, Long convId, String clipName) {
        return "devices/%s/conversations/%d/clips/%s".formatted(serial, convId, clipName);
    }

    // ---------- helpers ----------

    private static Path resolveSafe(String base, String key) {
        Path root = Path.of(base).normalize();
        // 앞 슬래시 제거 및 정규화 (base 이탈 방지)
        String safeKey = key == null ? "" : key.replaceFirst("^[/\\\\]+", "");
        Path p = root.resolve(safeKey).normalize();
        if (!p.startsWith(root)) {
            throw new IllegalArgumentException("잘못된 경로 요청: " + key);
        }
        return p;
    }

    private static String toAbs(Path p) {
        return p.toAbsolutePath().toString().replace('\\', '/');
    }

    private static String extractYyyyMmDd(String originalName) {
        if (originalName == null || originalName.length() < 8) {
            throw new IllegalArgumentException("파일명에서 날짜(yyyyMMdd)를 추출할 수 없습니다: " + originalName);
        }
        String ymd = originalName.substring(0, 8);
        if (!ymd.matches("\\d{8}")) {
            throw new IllegalArgumentException("파일명 시작 8자리는 yyyyMMdd 형식이어야 합니다: " + originalName);
        }
        return ymd;
    }
}
