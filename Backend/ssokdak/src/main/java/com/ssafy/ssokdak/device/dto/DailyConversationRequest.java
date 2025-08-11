package com.ssafy.ssokdak.device.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter
@NoArgsConstructor
public class DailyConversationRequest {

    /** 하루 대화 전체 텍스트 (줄바꿈 포함 가능) */
    @NotBlank
    private String transcript;
}