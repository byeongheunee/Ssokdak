package com.ssafy.ssokdak.child.repository;

import com.ssafy.ssokdak.child.entity.AudioClip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;   // ✅ 이걸로 교체

import java.util.List;

public interface AudioClipRepository extends JpaRepository<AudioClip, Long> {

    // 위험어 기준 검색 (ex. "죽고 싶어" 탐지된 클립들)
    List<AudioClip> findByDetectedWordContaining(String keyword);

    // 경로 규칙: audio/yyyyMMdd/파일명 → yyyyMMdd 추출 (7번째부터 8글자)
    @Query("SELECT a FROM AudioClip a WHERE a.audioPath LIKE CONCAT('audio/', :dateStr, '/%')")
    List<AudioClip> findByDateInPath(@Param("dateStr") String dateStr);
}
