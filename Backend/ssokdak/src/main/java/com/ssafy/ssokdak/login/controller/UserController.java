package com.ssafy.ssokdak.login.controller;

import com.ssafy.ssokdak.global.jwt.JwtUtil;
import com.ssafy.ssokdak.login.dto.LoginRequest;
import com.ssafy.ssokdak.login.dto.LoginResponse;
import com.ssafy.ssokdak.login.dto.PasswordChangeRequest;
import com.ssafy.ssokdak.login.dto.SignupRequest;
import com.ssafy.ssokdak.login.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;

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
    public ResponseEntity<String> logout(@RequestBody Map<String, String> request) {
        String refreshToken = request.get("refreshToken");
        authService.logout(refreshToken);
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
}
