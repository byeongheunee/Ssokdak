package com.ssafy.ssokdak.global.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StoragePort {
    String save(String key, MultipartFile file);
    String saveBytes(String key, byte[] bytes);
    String uriOf(String key);

    String pathForRecord(String serial, String originalName);
    String pathForClip(String serial, Long convId, String clipName);
}