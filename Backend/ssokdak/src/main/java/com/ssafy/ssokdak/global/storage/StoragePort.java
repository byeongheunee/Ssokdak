package com.ssafy.ssokdak.global.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StoragePort {
    /** key 경로로 파일 저장, 절대경로(OS 경로) 문자열 반환 */
    String save(String key, MultipartFile file);

    /** key 경로로 바이트 저장, 절대경로(OS 경로) 문자열 반환 */
    String saveBytes(String key, byte[] bytes);

    /** key를 절대경로(OS 경로)로 변환 */
    String uriOf(String key);

    /** 음성 원본 저장용 key 생성: devices/{serial}/records/{yyyyMMdd}/{originalName} */
    String pathForRecord(String serial, String originalName);

    /** 대화 클립 저장용 key 생성: devices/{serial}/conversations/{convId}/clips/{clipName} */
    String pathForClip(String serial, Long convId, String clipName);
}
