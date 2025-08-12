package com.ssafy.ssokdak.child.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class UpdateVoiceTypeRequest {
    @NotBlank
    @Pattern(regexp = "A|D")
    private String voiceType;
}
