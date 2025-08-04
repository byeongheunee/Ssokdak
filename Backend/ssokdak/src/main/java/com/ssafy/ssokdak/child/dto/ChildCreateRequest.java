package com.ssafy.ssokdak.child.dto;

import java.time.LocalDate;
import java.util.List;

public record ChildCreateRequest(
        String childName,
        LocalDate birth,
        String gender,
        String deviceSerialNumber,
        String wakeWord,
        List<String> descriptions
) {}
