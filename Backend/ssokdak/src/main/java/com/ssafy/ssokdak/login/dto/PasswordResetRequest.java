package com.ssafy.ssokdak.login.dto;

public record PasswordResetRequest(
        String email,
        String newPassword
) {}
