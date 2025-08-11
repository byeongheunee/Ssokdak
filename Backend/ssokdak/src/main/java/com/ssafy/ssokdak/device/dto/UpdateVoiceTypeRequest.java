package com.ssafy.ssokdak.device.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;


@Data
@AllArgsConstructor
public class UpdateVoiceTypeRequest {
    @NotBlank
    @Pattern(regexp = "A|D")
    private String voiceType;
}
