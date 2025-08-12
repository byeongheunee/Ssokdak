package com.ssafy.ssokdak.login.dto;

import java.time.LocalDateTime;

public record UserDetailResponse(
        Long userId,
        String email,
        String nickname,
        LocalDateTime createdAt
) {}
