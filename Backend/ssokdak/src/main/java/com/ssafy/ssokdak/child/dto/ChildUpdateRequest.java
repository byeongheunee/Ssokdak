package com.ssafy.ssokdak.child.dto;

import java.time.LocalDate;

public record ChildUpdateRequest(
        String childName,
        LocalDate birth,
        String gender,
        String deviceSerialNumber,
        String wakeWord
) {}