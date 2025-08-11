package com.ssafy.ssokdak.device.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RecordUploadResponse {
    private Long recordId;
    private String serial;
    private String filePath;
    private Integer durationMs; // optional
}
