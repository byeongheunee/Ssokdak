package com.ssafy.ssokdak.child.repository;

import com.ssafy.ssokdak.child.entity.BaseRiskyWord;
import com.ssafy.ssokdak.child.entity.BaseRiskyWord.RiskType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BaseRiskyWordRepository extends JpaRepository<BaseRiskyWord, Long> {

    List<BaseRiskyWord> findByType(RiskType type);

    // 단어 포함 여부 조회용
    boolean existsByWord(String word);
}
