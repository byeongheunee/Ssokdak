package com.ssafy.ssokdak.global.storage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class LocalStorage implements StoragePort {

    @Value("${app.storage.local.base-dir}")
    private String baseDir; // 예: /var/ssokdak/files

    @Override
    public String pathForRecord(String serial, String fileName) {
        // fileName 앞 8자 (yyyyMMdd) 사용
        if (fileName == null || fileName.length() < 8) {
            throw new IllegalArgumentException("파일명 형식이 올바르지 않습니다: " + fileName);
        }
        String yyyymmdd = fileName.substring(0, 8);
        return Paths.get("devices", serial, "records", yyyymmdd, fileName).toString();
    }

    @Override
    public String save(String key, MultipartFile file) {
        Path abs = Paths.get(baseDir, key);
        try {
            Files.createDirectories(abs.getParent());
            file.transferTo(abs);
            return abs.toString(); // 절대경로 반환
        } catch (IOException e) {
            throw new RuntimeException("파일 저장 실패: " + abs, e);
        }
    }

    @Override
    public boolean exists(String key) {
        Path abs = Paths.get(baseDir, key);
        return Files.exists(abs);
    }

    @Override
    public List<String> listDayRecordFiles(String serial, String yyyymmdd) {
        Path dayDir = Paths.get(baseDir, "devices", serial, "records", yyyymmdd);
        if (!Files.isDirectory(dayDir)) return Collections.emptyList();
        try (var stream = Files.list(dayDir)) {
            List<String> names = new ArrayList<>();
            stream.filter(Files::isRegularFile)
                    .forEach(p -> names.add(p.getFileName().toString()));
            return names;
        } catch (IOException e) {
            log.warn("날짜 폴더 목록 조회 실패: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
