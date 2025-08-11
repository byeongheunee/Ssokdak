package com.ssafy.ssokdak.child.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class ChatGPTService {

    @Value("${gms.api.key}")
    private String gmsApiKey;

    @Value("${gms.api.url}")
    private String gmsApiUrl;

    @Value("${gms.model:gpt-4.1}")
    private String model;

    private final RestTemplate rest;

    public ChatGPTService(RestTemplateBuilder builder) {
        this.rest = builder.connectTimeout(Duration.ofSeconds(10)).readTimeout(Duration.ofSeconds(60))
                .build();
    }

    /**
     * 하루 대화 전문만 입력으로 받아, 한국어 일일 보고서를 생성합니다.
     * 출력은 자연문(텍스트)으로 받습니다.
     */
    public String generateDailyReportFromTranscript(String fullTranscript) {
        // --- 한국어 프롬프트 ---
        final String developerPrompt = """
            당신은 아동의 하루 대화를 기반으로 보호자에게 제공할 일일 보고서를 작성하는 도우미입니다.
            반드시 한국어로, 따뜻하고 실용적인 톤으로 작성하세요.
            과도한 의학적 진단이나 낙인 표현은 피하고, 구체적이고 실행 가능한 조언을 제공합니다.
            보고서는 다음 4개 섹션을 포함하는 자연문 텍스트로 작성하세요:
            1) 오늘의 핵심 요약
            2) 대화에서 관찰된 패턴/신호
            3) 정서적 상태에 대한 해석(추정)
            4) 보호자를 위한 실천 팁(2~4개, 짧고 실행 가능하게)
            """;

        final String userPrompt = """
            아래는 아이의 하루 전체 대화입니다. 내용을 분석하여 위 형식을 따라 일일 보고서를 작성해 주세요.

            [하루 대화 전문]
            %s
            """.formatted(fullTranscript == null ? "" : fullTranscript);

        // 요청 본문 구성
        List<Map<String, String>> messages = List.of(
                Map.of("role", "developer", "content", developerPrompt),
                Map.of("role", "user", "content", userPrompt)
        );
        Map<String, Object> body = Map.of(
                "model", model,
                "messages", messages,
                "temperature", 0.7
        );

        // 헤더
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(gmsApiKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> resp = rest.exchange(gmsApiUrl, HttpMethod.POST, entity, Map.class);
            Map<?, ?> respBody = resp.getBody();
            if (respBody == null) throw new IllegalStateException("GMS/OpenAI 응답이 비었습니다.");

            List<?> choices = (List<?>) respBody.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw new IllegalStateException("choices 비어있음");
            }
            Map<?, ?> first = (Map<?, ?>) choices.get(0);
            Map<?, ?> message = (Map<?, ?>) first.get("message");
            Object content = message.get("content");
            return content == null ? "" : content.toString().trim();
        } catch (RestClientException e) {
            throw new RuntimeException("GPT 일일 보고서 생성 요청 실패", e);
        }
    }
}
