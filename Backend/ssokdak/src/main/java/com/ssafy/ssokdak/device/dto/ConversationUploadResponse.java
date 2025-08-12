package com.ssafy.ssokdak.device.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ConversationUploadResponse {
    private Long conversationId;
    private String serial;
}

