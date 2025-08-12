package com.ssafy.ssokdak.global.storage;

import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface StoragePort {
    /** 규칙: devices/{serial}/records/{yyyyMMdd}/{file} */
    String pathForRecord(String serial, String fileName);

    /** 실제 저장하고, 절대경로(String) 반환 */
    String save(String key, MultipartFile file);

    /** 규칙 경로 기준 key가 가리키는 파일 존재여부 */
    boolean exists(String key);

    /** 특정 기기·날짜 폴더의 파일명 목록(파일명만 반환) */
    List<String> listDayRecordFiles(String serial, String yyyymmdd);
}
