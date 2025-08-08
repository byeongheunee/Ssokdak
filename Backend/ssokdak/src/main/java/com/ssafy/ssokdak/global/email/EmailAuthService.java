package com.ssafy.ssokdak.global.email;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailAuthService {

    private final StringRedisTemplate redisTemplate;
    private final EmailSenderService emailSenderService;

    private static final String PREFIX = "EMAIL_AUTH:";
    private static final long EXPIRE_MINUTES = 3;
    private static final int CODE_LENGTH = 6;

    // 이메일 인증코드 발송
    public void sendAuthCode(String email) {
        // 기존 코드 삭제 (중복 방지)
        String key = PREFIX + email;
        redisTemplate.delete(key);

        // 새 인증코드 생성
        String code = generateCode();

        log.info("[이메일 인증] {}로 발송된 인증코드: {}", email, code);

        // Redis 저장
        redisTemplate.opsForValue().set(key, code, EXPIRE_MINUTES, TimeUnit.MINUTES);

        // HTML 이메일 발송
        emailSenderService.sendVerificationEmail(email, code);

        log.info("이메일 인증코드 발송: {} (만료: {}분)", email, EXPIRE_MINUTES);
    }

    // 인증코드 검증
    public boolean verifyCode(String email, String inputCode) {
        String key = PREFIX + email;
        String savedCode = redisTemplate.opsForValue().get(key);

        if (savedCode == null) {
            log.warn("인증코드 없음 또는 만료: {}", email);
            return false;
        }

        if (savedCode.equals(inputCode)) {
            // 인증 성공 시 즉시 삭제 (재사용 방지)
            redisTemplate.delete(key);

            // 10분간 이메일 인증 완료 플래그 저장
            String verifiedKey = "EMAIL_VERIFIED:" + email;
            redisTemplate.opsForValue().set(verifiedKey, "true", 10, TimeUnit.MINUTES);

            log.info("이메일 인증 성공, 인증 완료 플래그 저장: {}", email);
            return true;
        }

        log.warn("인증코드 불일치: {} (입력: {})", email, inputCode);
        return false;
    }

    // 남은 유효시간 조회 (초 단위)
    public long getRemainingTime(String email) {
        String key = PREFIX + email;
        Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        return ttl != null && ttl > 0 ? ttl : 0;
    }

    // 보안 강화된 숫자 인증코드 생성
    private String generateCode() {
        String numbers = "0123456789";
        SecureRandom random = new SecureRandom();
        StringBuilder code = new StringBuilder(CODE_LENGTH);

        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(numbers.charAt(random.nextInt(numbers.length())));
        }

        return code.toString();
    }

    // 이메일 인증 완료 여부 플래그 체크
    public boolean isEmailVerified(String email) {
        String verifiedKey = "EMAIL_VERIFIED:" + email;
        String verified = redisTemplate.opsForValue().get(verifiedKey);
        return "true".equals(verified);
    }

    // 이메일 인증 완료 플래그 삭제 (회원가입, 비번변경 등 후에 호출)
    public void deleteVerifiedFlag(String email) {
        String verifiedKey = "EMAIL_VERIFIED:" + email;
        redisTemplate.delete(verifiedKey);
    }
}