package com.ssafy.ssokdak.global.email.controller;

import com.ssafy.ssokdak.global.email.EmailAuthService;
import com.ssafy.ssokdak.global.email.dto.EmailSendRequest;
import com.ssafy.ssokdak.global.email.dto.EmailVerifyRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class EmailAuthController {
    private final EmailAuthService emailAuthService;

    // 이메일 인증 코드 전송
    @PostMapping("/email-send")
    public ResponseEntity<Void> sendEmailCode(@RequestBody EmailSendRequest request) {
        emailAuthService.sendAuthCode(request.email());
        return ResponseEntity.ok().build();
    }

    // 인증번호 검증
    @PostMapping("/email-verify")
    public ResponseEntity<Boolean> verifyEmailCode(@RequestBody EmailVerifyRequest request) {
        boolean result = emailAuthService.verifyCode(request.email(), request.code());
        return ResponseEntity.ok(result);
    }
}
