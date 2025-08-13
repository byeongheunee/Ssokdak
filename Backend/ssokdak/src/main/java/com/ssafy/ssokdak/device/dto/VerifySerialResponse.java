package com.ssafy.ssokdak.device.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VerifySerialResponse {
    private boolean ok;
    private String message;
    private String serial;
}
