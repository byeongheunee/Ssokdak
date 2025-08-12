package com.ssafy.ssokdak.global.email.controller;

import com.ssafy.ssokdak.global.email.EmailAuthService;
import com.ssafy.ssokdak.global.email.dto.EmailSendRequest;
import com.ssafy.ssokdak.global.email.dto.EmailVerifyRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "이메일 인증", description = "회원가입 및 비밀번호 재설정을 위한 이메일 인증 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class EmailAuthController {
    private final EmailAuthService emailAuthService;

    // 이메일 인증 코드 전송
    @Operation(
            summary = "이메일 인증 코드 발송",
            description = "사용자가 입력한 이메일 주소로 인증 코드를 발송합니다. 회원가입 시 또는 비밀번호 재설정 시 사용됩니다."
    )
    @PostMapping("/email-send")
    public ResponseEntity<Void> sendEmailCode(@RequestBody EmailSendRequest request) {
        emailAuthService.sendAuthCode(request.email());
        return ResponseEntity.ok().build();
    }

    // 인증번호 검증
    @Operation(
            summary = "이메일 인증 코드 검증",
            description = "사용자가 받은 인증 코드를 검증합니다. 성공 시 true를 반환하며, 이후 가입 또는 비밀번호 재설정이 가능합니다."
    )
    @PostMapping("/email-verify")
    public ResponseEntity<Boolean> verifyEmailCode(@RequestBody EmailVerifyRequest request) {
        boolean result = emailAuthService.verifyCode(request.email(), request.code());
        return ResponseEntity.ok(result);
    }
}
