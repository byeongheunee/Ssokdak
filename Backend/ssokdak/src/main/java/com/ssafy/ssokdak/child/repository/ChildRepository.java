package com.ssafy.ssokdak.child.repository;

import com.ssafy.ssokdak.child.entity.Child;
import com.ssafy.ssokdak.login.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChildRepository extends JpaRepository<Child, Long> {
    List<Child> findByUser(User user);
    Optional<Child> findByDeviceSerialNumber(String deviceSerialNumber);
    boolean existsByDeviceSerialNumberAndUser_Email(String deviceSerialNumber, String email);
    boolean existsByChildIdAndUser_Email(Long childId, String email);
}
