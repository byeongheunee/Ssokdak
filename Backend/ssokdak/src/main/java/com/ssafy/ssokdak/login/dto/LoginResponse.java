package com.ssafy.ssokdak.login.dto;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        long expiresIn // 단위: ms (1시간 등)
) {}