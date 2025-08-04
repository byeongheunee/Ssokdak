package com.ssafy.ssokdak.child.repository;

import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.login.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChildRepository extends JpaRepository<Child, Long> {
    List<Child> findByUser(User user);
}
