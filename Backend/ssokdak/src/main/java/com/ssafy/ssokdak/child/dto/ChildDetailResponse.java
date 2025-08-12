package com.ssafy.ssokdak.child.dto;

import java.time.LocalDate;

public record ChildDetailResponse(
        Long childId,
        String childName,
        LocalDate birth,
        String gender,
        String deviceSerialNumber,
        String wakeWord,
        String deviceStatus,
        String firmwareVersion,
        String profileImagePath
) {}