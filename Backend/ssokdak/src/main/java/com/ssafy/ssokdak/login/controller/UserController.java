package com.ssafy.ssokdak.login.controller;

import com.ssafy.ssokdak.global.email.EmailAuthService;
import com.ssafy.ssokdak.global.exception.CustomException;
import com.ssafy.ssokdak.global.exception.ErrorCode;
import com.ssafy.ssokdak.global.jwt.JwtUtil;
import com.ssafy.ssokdak.login.dto.*;
import com.ssafy.ssokdak.login.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;
    private final EmailAuthService emailAuthService;
    private final StringRedisTemplate redisTemplate;

    // 회원가입 API
    @PostMapping("/signup")
    public ResponseEntity<String> signup(@Valid @RequestBody SignupRequest request) {
        authService.signup(request);
        return ResponseEntity.ok("회원가입 성공");
    }

    // 이메일 중복 체크
    @PostMapping("/email-check")
    public ResponseEntity<Map<String, Object>> checkEmail(@RequestBody Map<String, String> req) {
        boolean exists = authService.emailExists(req.get("email"));
        if(exists) {
            return ResponseEntity.ok(Map.of(
                    "available", false,
                    "message", "이미 사용 중인 이메일입니다."
            ));
        }
        return ResponseEntity.ok(Map.of("available", true));
    }

    // 닉네임 중복 체크
    @PostMapping("/nickname-check")
    public ResponseEntity<Map<String, Object>> checkNickname(@RequestBody Map<String, String> req) {
        boolean exists = authService.nicknameExists(req.get("nickname"));
        if (exists) {
            return ResponseEntity.ok(Map.of(
                    "available", false,
                    "message", "이미 사용 중인 닉네임입니다."
            ));
        }
        return ResponseEntity.ok(Map.of("available", true));
    }

    // 로그인 API
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    // 토큰 갱신 API
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refreshToken(@RequestBody Map<String, String> request) {
        String refreshToken = request.get("refreshToken");
        LoginResponse response = authService.refreshToken(refreshToken);
        return ResponseEntity.ok(response);
    }

    // 로그아웃 API
    @PostMapping("/logout")
    public ResponseEntity<String> logout(@RequestHeader("Authorization") String token, @RequestBody Map<String, String> request) {
        String accessToken = jwtUtil.extractToken(token);
        String refreshToken = request.get("refreshToken");

        // 1. 블랙리스트 등록
        authService.logout(refreshToken, accessToken);

        return ResponseEntity.ok("로그아웃 성공");
    }

    // 회원 탈퇴
    @DeleteMapping("/me")
    public ResponseEntity<Void> withdraw(@RequestHeader("Authorization") String token) {
        String email = jwtUtil.getEmailFromToken(token);
        authService.withdraw(email);
        return ResponseEntity.ok().build();
    }

    // 비밀번호 변경
    @PutMapping("/me/password")
    public ResponseEntity<String> changePassword(@RequestHeader("Authorization") String token, @Valid @RequestBody PasswordChangeRequest request) {
        String email = jwtUtil.getEmailFromToken(token);
        authService.changePassword(email, request);
        return ResponseEntity.ok("비밀번호가 변경되었습니다.");
    }

    // 비밀 번호 찾기 - 이메일 인증코드 전송
    @PostMapping("/password-reset/send")
    public ResponseEntity<Void> sendPasswordResetCode(@RequestBody PasswordResetEmailRequest request) {
        emailAuthService.sendAuthCode(request.email());
        return ResponseEntity.ok().build();
    }

    // 비밀 번호 재설정
    @PostMapping("/password-reset")
    public ResponseEntity<String> resetPassword(@RequestBody PasswordResetRequest request) {
        // 1. 이메일 인증 여부(플래그) 체크
        if (!emailAuthService.isEmailVerified(request.email())) {
            throw new CustomException(ErrorCode.EMAIL_NOT_VERIFIED);
        }

        // 2. 비밀번호 변경
        authService.resetPassword(request.email(), request.newPassword());

        // 3. 인증 플래그 삭제(재사용 방지)
        emailAuthService.deleteVerifiedFlag(request.email());

        return ResponseEntity.ok("비밀번호가 재설정되었습니다.");
    }
}
