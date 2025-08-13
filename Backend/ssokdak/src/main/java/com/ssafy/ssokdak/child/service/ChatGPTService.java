package com.ssafy.ssokdak.child.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class ChatGPTService {

    @Value("${gms.api.key}")
    private String gmsApiKey;

    @Value("${gms.api.url:https://gms.ssafy.io/gmsapi/api.openai.com/v1/chat/completions}")
    private String gmsApiUrl;

    @Value("${gms.model:gpt-4o}")
    private String model;

    private final RestTemplate restTemplate;

    public ChatGPTService(RestTemplateBuilder builder) {
        this.restTemplate = builder
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(60))
                .build();
    }

    public String generateDailyReportFromTranscript(String fullTranscript) {
        // --- developer 역할 프롬프트 ---
        final String developerPrompt = """
            당신은 아동의 하루 대화를 기반으로 보호자에게 제공할 일일 보고서를 작성하는 도우미입니다.
            반드시 아래 JSON 구조를 정확히 따르세요.
            JSON 이외의 설명, 말머리, 마크다운은 출력하지 마세요.
            앞뒤에 어떤 단어도 붙이지 말고 정확히 아래 형식으로만 내용 구성해서 답변해야 합니다.

            {
              "highlight": "오늘의 하이라이트를 2~4문장으로 작성",
              "pattern": "대화 패턴 분석을 2~4문장으로 작성",
              "recommendations": ["추천 육아 방향1", "추천 육아 방향2", "추천 육아 방향3"]
            }

            모든 값은 한국어로 작성하며, 의료적 진단/낙인 표현은 피하고 따뜻하고 실용적인 톤을 유지하세요.
            """;

        final String userPrompt = """
            아래는 아이의 하루 전체 대화입니다.
            위 JSON 형식에 맞춰 작성해 주세요.

            [하루 대화 전문]
            %s
            """.formatted(fullTranscript == null ? "" : fullTranscript);

        // messages 구조
        List<Map<String, String>> messages = List.of(
                Map.of("role", "developer", "content", developerPrompt),
                Map.of("role", "user", "content", userPrompt)
        );

        // 요청 body
        Map<String, Object> body = Map.of(
                "model", model,
                "messages", messages,
                "temperature", 0.7
        );

        // 요청 헤더
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(gmsApiKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> resp = restTemplate.exchange(
                    gmsApiUrl,
                    HttpMethod.POST,
                    entity,
                    Map.class
            );

            Map<?, ?> respBody = resp.getBody();
            if (respBody == null) {
                throw new IllegalStateException("GMS/OpenAI 응답이 비었습니다.");
            }

            List<?> choices = (List<?>) respBody.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw new IllegalStateException("choices 비어있음");
            }

            Map<?, ?> firstChoice = (Map<?, ?>) choices.get(0);
            Map<?, ?> message = (Map<?, ?>) firstChoice.get("message");
            Object content = message.get("content");

            return content == null ? "" : content.toString().trim();

        } catch (HttpStatusCodeException e) {
            System.err.println("GPT API 응답 코드: " + e.getStatusCode());
            System.err.println("GPT API 응답 바디: " + e.getResponseBodyAsString());
            throw new RuntimeException("GPT 요청 실패", e);
        }
    }
}
