package com.ssafy.ssokdak.login.controller;

import com.ssafy.ssokdak.global.email.EmailAuthService;
import com.ssafy.ssokdak.global.exception.CustomException;
import com.ssafy.ssokdak.global.exception.ErrorCode;
import com.ssafy.ssokdak.global.jwt.JwtUtil;
import com.ssafy.ssokdak.login.dto.*;
import com.ssafy.ssokdak.login.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "사용자 인증", description = "회원가입, 로그인, 이메일 인증, 비밀번호 변경 등 사용자 관련 API")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;
    private final EmailAuthService emailAuthService;
    private final StringRedisTemplate redisTemplate;

    // 회원가입 API
    @Operation(summary = "회원가입", description = "사용자의 이메일, 닉네임, 비밀번호 정보를 받아 회원가입을 수행합니다.")
    @PostMapping("/signup")
    public ResponseEntity<String> signup(@Valid @RequestBody SignupRequest request) {
        authService.signup(request);
        return ResponseEntity.ok("회원가입 성공");
    }

    // 이메일 중복 체크
    @Operation(summary = "이메일 중복 체크", description = "입력한 이메일이 이미 사용 중인지 확인합니다.")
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
    @Operation(summary = "닉네임 중복 체크", description = "입력한 닉네임이 이미 사용 중인지 확인합니다.")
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
    @Operation(summary = "로그인", description = "이메일과 비밀번호를 입력받아 로그인 후 JWT 토큰을 발급합니다.")
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    // 토큰 갱신 API
    @Operation(summary = "토큰 갱신", description = "Refresh Token을 이용하여 Access Token을 갱신합니다.")
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refreshToken(@RequestBody Map<String, String> request) {
        String refreshToken = request.get("refreshToken");
        LoginResponse response = authService.refreshToken(refreshToken);
        return ResponseEntity.ok(response);
    }

    // 로그아웃 API
    @Operation(summary = "로그아웃", description = "Refresh Token과 Access Token을 받아 로그아웃 처리하고 블랙리스트에 등록합니다.")
    @PostMapping("/logout")
    public ResponseEntity<String> logout(@RequestHeader("Authorization") String token, @RequestBody Map<String, String> request) {
        String accessToken = jwtUtil.extractToken(token);
        String refreshToken = request.get("refreshToken");

        // 1. 블랙리스트 등록
        authService.logout(refreshToken, accessToken);

        return ResponseEntity.ok("로그아웃 성공");
    }

    // 회원 탈퇴
    @Operation(summary = "회원 탈퇴", description = "로그인된 사용자가 본인 계정을 탈퇴합니다.")
    @DeleteMapping("/me")
    public ResponseEntity<Void> withdraw(@RequestHeader("Authorization") String token) {
        String email = jwtUtil.getEmailFromToken(token);
        authService.withdraw(email);
        return ResponseEntity.ok().build();
    }

    // 비밀번호 변경
    @Operation(summary = "비밀번호 변경", description = "로그인된 사용자가 본인의 비밀번호를 변경합니다.")
    @PutMapping("/me/password")
    public ResponseEntity<String> changePassword(@RequestHeader("Authorization") String token, @Valid @RequestBody PasswordChangeRequest request) {
        String email = jwtUtil.getEmailFromToken(token);
        authService.changePassword(email, request);
        return ResponseEntity.ok("비밀번호가 변경되었습니다.");
    }

    // 비밀 번호 찾기 - 이메일 인증코드 전송
    @Operation(summary = "비밀번호 찾기 - 인증코드 전송", description = "비밀번호 재설정을 위해 이메일로 인증 코드를 발송합니다.")
    @PostMapping("/password-reset/send")
    public ResponseEntity<Void> sendPasswordResetCode(@RequestBody PasswordResetEmailRequest request) {
        emailAuthService.sendAuthCode(request.email());
        return ResponseEntity.ok().build();
    }

    // 비밀 번호 재설정
    @Operation(summary = "비밀번호 재설정", description = "이메일 인증 후 새로운 비밀번호를 설정합니다.")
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

    @Operation(summary = "내 정보 조회", description = "인증된 사용자의 상세 정보를 조회합니다.")
    @GetMapping("/me")
    public ResponseEntity<UserDetailResponse> getMe(@RequestHeader("Authorization") String authHeader) {
        String accessToken = jwtUtil.extractToken(authHeader);
        String email = jwtUtil.getEmailFromToken(accessToken);
        UserDetailResponse dto = authService.getCurrentUser(email);
        return ResponseEntity.ok(dto);
    }
}
