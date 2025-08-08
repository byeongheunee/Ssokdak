package com.ssafy.ssokdak.child.dto;

import java.time.LocalDate;

public record ChildResponse(
        Long childId,
        String childName,
        LocalDate birth,
        String gender,
        String wakeWord,
        String deviceStatus,
        String profileImagePath
) {}
