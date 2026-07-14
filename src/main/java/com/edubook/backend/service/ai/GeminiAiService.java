package com.edubook.backend.service.ai;

import com.edubook.backend.dto.request.AiRequest.MessageDto;
import com.edubook.backend.exception.AiRateLimitException;
import com.edubook.backend.exception.AiUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class GeminiAiService {

    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=";

    private final RestTemplate rest;
    private final String apiKey;

    public GeminiAiService(
            @Qualifier("aiRestTemplate") RestTemplate rest,
            @Value("${gemini.api.key}") String apiKey) {
        this.rest = rest;
        this.apiKey = apiKey;
    }

    public String ask(String question, String systemPrompt, List<MessageDto> history) {
        List<Map<String, Object>> contents = buildContents(history, question);

        Map<String, Object> body = Map.of(
                "system_instruction", Map.of(
                        "parts", List.of(Map.of("text", systemPrompt))),
                "contents", contents,
                "generationConfig", Map.of(
                        "maxOutputTokens", 800,
                        "temperature", 0.7)
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            ResponseEntity<Map> response = rest.exchange(
                    ENDPOINT + apiKey,
                    HttpMethod.POST,
                    new HttpEntity<>(body, headers),
                    Map.class);

            return extractText(response.getBody());

        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
                log.warn("Gemini rate limit reached");
                throw new AiRateLimitException("gemini");
            }
            log.error("Gemini API error: {}", e.getStatusCode());
            throw new AiUnavailableException("Gemini error");
        } catch (Exception e) {
            log.error("Gemini call failed: {}", e.getClass().getSimpleName());
            throw new AiUnavailableException("Gemini unreachable");
        }
    }

    private List<Map<String, Object>> buildContents(List<MessageDto> history, String currentQuestion) {
        List<Map<String, Object>> contents = new ArrayList<>();

        for (MessageDto msg : history) {
            // Gemini uses "model" for assistant turns
            String geminiRole = "assistant".equals(msg.getRole()) ? "model" : "user";
            contents.add(Map.of(
                    "role", geminiRole,
                    "parts", List.of(Map.of("text", msg.getContent()))));
        }

        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", currentQuestion))));

        return contents;
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<?, ?> body) {
        try {
            List<?> candidates = (List<?>) body.get("candidates");
            Map<?, ?> first = (Map<?, ?>) candidates.get(0);
            Map<?, ?> content = (Map<?, ?>) first.get("content");
            List<?> parts = (List<?>) content.get("parts");
            return (String) ((Map<?, ?>) parts.get(0)).get("text");
        } catch (Exception e) {
            log.error("Failed to parse Gemini response");
            throw new AiUnavailableException("Unparseable Gemini response");
        }
    }
}
