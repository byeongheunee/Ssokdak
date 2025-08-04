package com.ssafy.ssokdak.child.dto;

import java.time.LocalDate;

public record ChildCreateRequest(
        String childName,
        LocalDate birth,
        String gender,
        String deviceSerialNumber,
        String wakeWord
) {}
