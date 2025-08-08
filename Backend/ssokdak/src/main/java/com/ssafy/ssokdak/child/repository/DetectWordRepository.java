package com.ssafy.ssokdak.child.repository;

import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.child.entity.DetectWord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DetectWordRepository extends JpaRepository<DetectWord, Long> {
    List<DetectWord> findByChild(Child child);
}
