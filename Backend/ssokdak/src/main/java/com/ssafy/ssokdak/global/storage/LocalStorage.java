package com.ssafy.ssokdak.global.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class LocalStorage implements StoragePort {

    @Value("${app.storage.local.base:/var/ssokdak}")
    private String base;

    @Override
    public String save(String key, MultipartFile file) {
        try {
            Path p = Path.of(base, key);
            Files.createDirectories(p.getParent());
            file.transferTo(p.toFile());
            return p.toAbsolutePath().toString();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    @Override
    public String saveBytes(String key, byte[] bytes) {
        try {
            Path p = Path.of(base, key);
            Files.createDirectories(p.getParent());
            Files.write(p, bytes);
            return p.toAbsolutePath().toString();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    @Override
    public String uriOf(String key) { return Path.of(base, key).toAbsolutePath().toString(); }

    @Override
    public String pathForRecord(String serial, String originalName) {
        String date = LocalDate.now().toString();
        return "devices/%s/records/%s/%s".formatted(serial, date, originalName);
    }

    @Override
    public String pathForClip(String serial, Long convId, String clipName) {
        return "devices/%s/conversations/%d/clips/%s".formatted(serial, convId, clipName);
    }
}