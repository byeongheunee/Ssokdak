package com.ssafy.ssokdak.child.repository;

import com.ssafy.ssokdak.child.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    // 자녀 ID + 날짜로 하루치 리포트 조회 (기본)
    Optional<Conversation> findByChildIdAndDate(Long childId, LocalDate date);

    // 자녀의 리포트가 존재하는 날짜 전체 조회 (캘린더 마킹용)
    List<Conversation> findByChildId(Long childId);

    // 자녀별 가장 최근 리포트 조회 (홈 or 대시보드)
    Optional<Conversation> findTopByChildIdOrderByDateDesc(Long childId);

    // 날짜만 조회 (성능 최적화)
    @Query("select distinct c.date from Conversation c where c.childId = :childId order by c.date")
    List<LocalDate> findDatesByChildId(@Param("childId") Long childId);

}
