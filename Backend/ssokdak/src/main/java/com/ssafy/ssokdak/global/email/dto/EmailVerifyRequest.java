package com.ssafy.ssokdak.global.email.dto;

public record EmailVerifyRequest(
        String email,
        String code
) {}
