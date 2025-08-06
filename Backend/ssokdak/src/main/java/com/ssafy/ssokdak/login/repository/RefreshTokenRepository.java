package com.ssafy.ssokdak.login.repository;

import com.ssafy.ssokdak.login.entity.RefreshToken;
import com.ssafy.ssokdak.login.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByToken(String token);
    Optional<RefreshToken> findByUser(User user);

    @Transactional
    void deleteByUser(User user);

    // 기존 토큰 삭제 후 새로 저장하는 메서드
    @Transactional
    @Modifying
    @Query("DELETE FROM RefreshToken rt WHERE rt.user = :user")
    void deleteByUserCustom(@Param("user") User user);
}
