package com.ssafy.ssokdak.login.service;

import com.ssafy.ssokdak.global.exception.CustomException;
import com.ssafy.ssokdak.global.exception.ErrorCode;
import com.ssafy.ssokdak.global.jwt.JwtUtil;
import com.ssafy.ssokdak.login.dto.*;
import com.ssafy.ssokdak.login.entity.RefreshToken;
import com.ssafy.ssokdak.login.entity.User;
import com.ssafy.ssokdak.login.repository.RefreshTokenRepository;
import com.ssafy.ssokdak.login.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RefreshTokenRepository refreshTokenRepository;
    private final StringRedisTemplate redisTemplate;

    // 1. 회원가입 로직 - 중복 체크 추가
    @Transactional
    public void signup(SignupRequest request) {
        log.info("회원가입 시도: {}", request.email());

        // 이메일 인증 플래그 확인
        String verifiedKey = "EMAIL_VERIFIED:" + request.email();
        String verified = redisTemplate.opsForValue().get(verifiedKey);
        if (!"true".equals(verified)) {
            throw new CustomException(ErrorCode.EMAIL_NOT_VERIFIED);
        }

        // 1. 이메일 중복 검사
        if (userRepository.existsByEmail(request.email())) {
            throw new CustomException(ErrorCode.DUPLICATE_EMAIL);
        }

        // 2. 닉네임 중복 검사
        if (userRepository.existsByNickname(request.nickname())) {
            throw new CustomException(ErrorCode.DUPLICATE_NICKNAME);
        }

        // 3. 비밀번호 암호화 후 User 엔티티 생성
        User user = User.builder()
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .nickname(request.nickname())
                .build();

        userRepository.save(user);

        redisTemplate.delete(verifiedKey);

        log.info("회원가입 완료: email={}", user.getEmail());
    }

    // 2. 이메일 중복 검사
    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email);
    }

    // 3. 닉네임 중복 검사
    public boolean nicknameExists(String nickname) {
        return userRepository.existsByNickname(nickname);
    }

    // 4. 로그인 로직
    @Transactional
    public LoginResponse login(LoginRequest request) {
        log.info("로그인 시도: {}", request.email());

        // 1. 이메일로 유저 조회 (없으면 예외)
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // 2. 비밀번호 일치 확인
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new CustomException(ErrorCode.INVALID_PASSWORD);
        }

        // 3. JWT 액세스/리프레시 토큰 발급
        String accessToken = jwtUtil.generateAccessToken(user.getEmail());
        String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());

        // 4. 리프레시 토큰 DB 저장 (기존 토큰 있으면 삭제 후 새로 저장)
        saveOrUpdateRefreshToken(user, refreshToken);

        // 5. 응답 데이터 생성
        long expiresIn = jwtUtil.getExpirationFromToken(accessToken).getTime() - System.currentTimeMillis();

        log.info("로그인 성공: userId={}, email={}", user.getUserId(), user.getEmail());
        return new LoginResponse(accessToken, refreshToken, expiresIn);
    }

    // 리프레시 토큰 저장/갱신 메서드
    @Transactional
    public void saveOrUpdateRefreshToken(User user, String refreshToken) {
        // 기존 리프레시 토큰 삭제
        refreshTokenRepository.deleteByUser(user);

        // Date를 LocalDateTime으로 변환
        Date expirationDate = jwtUtil.getExpirationFromToken(refreshToken);
        LocalDateTime expiredAt = expirationDate.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();

        // 새 리프레시 토큰 저장
        RefreshToken newRefreshToken = RefreshToken.builder()
                .user(user)
                .token(refreshToken)
                .expiredAt(expiredAt)
                .build();

        refreshTokenRepository.save(newRefreshToken);
        log.debug("리프레시 토큰 저장 완료: userId={}", user.getUserId());
    }

    // 토큰 갱신 메서드 (추가 기능)
    @Transactional
    public LoginResponse refreshToken(String refreshToken) {
        // 1. 리프레시 토큰 검증
        if (!jwtUtil.validateToken(refreshToken)) {
            throw new CustomException(ErrorCode.INVALID_TOKEN);
        }

        // 2. DB에서 리프레시 토큰 조회
        RefreshToken storedToken = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new CustomException(ErrorCode.INVALID_TOKEN));

        // 3. 만료 시간 체크
        if (storedToken.getExpiredAt().isBefore(LocalDateTime.now())) {
            refreshTokenRepository.delete(storedToken);
            throw new CustomException(ErrorCode.TOKEN_EXPIRED);
        }

        // 4. 새로운 액세스 토큰 발급
        User user = storedToken.getUser();
        String newAccessToken = jwtUtil.generateAccessToken(user.getEmail());

        long expiresIn = jwtUtil.getExpirationFromToken(newAccessToken).getTime() - System.currentTimeMillis();

        log.info("토큰 갱신 완료: userId={}", user.getUserId());
        return new LoginResponse(newAccessToken, refreshToken, expiresIn);
    }

    // 로그아웃 메서드 (추가 기능)
    @Transactional
    public void logout(String refreshToken, String accessToken) {
        // 1. 리프레시 토큰 DB 삭제 (기존과 동일)
        RefreshToken storedToken = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new CustomException(ErrorCode.INVALID_TOKEN));

        refreshTokenRepository.delete(storedToken);

        // 2. 액세스 토큰 블랙리스트에 등록
        long remain = jwtUtil.getExpirationFromToken(accessToken).getTime() - System.currentTimeMillis();
        if (remain > 0) {
            redisTemplate.opsForValue().set("BL_TOKEN:" + accessToken, "logout", remain, TimeUnit.MILLISECONDS);
        }

        log.info("로그아웃: 블랙리스트 등록 userId={}, 남은 ms={}", storedToken.getUser().getUserId(), remain);
    }

    // 회원 탈퇴
    @Transactional
    public void withdraw(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // 연관 리프레시 토큰 삭제
        refreshTokenRepository.deleteByUser(user);

        // 유저 데이터 실제 삭제
        userRepository.delete(user);

        log.info("회원 탈퇴 완료: {}", email);
    }

    @Transactional
    public void changePassword(String email, PasswordChangeRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new CustomException(ErrorCode.INVALID_PASSWORD);
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        log.info("비밀번호 변경 완료: userId={}, email={}", user.getUserId(), user.getEmail());
    }

    @Transactional
    public void resetPassword(String email, String newPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
        user.updatePassword(passwordEncoder.encode(newPassword));
    }

    @Transactional(readOnly = true)
    public UserDetailResponse getCurrentUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        return new UserDetailResponse(
                user.getUserId(),
                user.getEmail(),
                user.getNickname(),
                user.getCreatedAt()
        );
    }

}
