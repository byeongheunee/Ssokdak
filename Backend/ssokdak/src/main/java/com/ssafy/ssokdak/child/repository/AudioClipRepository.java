package com.ssafy.ssokdak.child.repository;

import com.ssafy.ssokdak.child.entity.AudioClip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AudioClipRepository extends JpaRepository<AudioClip, Long> {

    /** 위험어 키워드 포함 검색 */
    List<AudioClip> findByDetectedWordContaining(String keyword);

    /** 규칙: devices/{serial}/records/{yyyyMMdd}/{file} */
    @Query("SELECT a FROM AudioClip a " +
            "WHERE a.audioPath LIKE CONCAT('devices/', :serial, '/records/', :dateStr, '/%')")
    List<AudioClip> findBySerialAndDateInPath(@Param("serial") String serial,
                                              @Param("dateStr") String dateStr);

    /** DeviceService upsert용: (serial + audioPath) 고유 조회 */
    Optional<AudioClip> findBySerialAndAudioPath(String serial, String audioPath);

    @Query("SELECT a FROM AudioClip a " +
            "WHERE a.childId = :childId " +
            "AND a.audioPath LIKE %:dateStr%")
    List<AudioClip> findByChildIdAndDateInPath(Long childId, String dateStr);
}
