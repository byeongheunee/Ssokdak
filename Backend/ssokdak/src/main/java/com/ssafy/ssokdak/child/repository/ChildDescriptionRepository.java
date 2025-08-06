package com.ssafy.ssokdak.child.repository;

import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.child.entity.ChildDescription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChildDescriptionRepository extends JpaRepository<ChildDescription, Long> {
    List<ChildDescription> findByChild(Child child);
}
