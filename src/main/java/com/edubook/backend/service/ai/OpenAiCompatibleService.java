package com.edubook.backend.service.ai;

import com.edubook.backend.dto.request.AiRequest.MessageDto;
import com.edubook.backend.exception.AiRateLimitException;
import com.edubook.backend.exception.AiUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shared HTTP logic for providers that expose an OpenAI-compatible chat endpoint
 * (Groq, OpenRouter, etc.). Subclasses supply the URL, model, auth header, and
 * any extra headers.
 */
@Slf4j
public abstract class OpenAiCompatibleService {

    protected final RestTemplate rest;

    protected OpenAiCompatibleService(RestTemplate rest) {
        this.rest = rest;
    }

    protected abstract String endpoint();
    protected abstract String model();
    protected abstract String providerName();
    protected abstract HttpHeaders extraHeaders();

    public String ask(String question, String systemPrompt, List<MessageDto> history) {
        List<Map<String, String>> messages = buildMessages(systemPrompt, history, question);

        Map<String, Object> body = Map.of(
                "model", model(),
                "messages", messages,
                "max_tokens", 800,
                "temperature", 0.7
        );

        HttpHeaders headers = extraHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            ResponseEntity<Map> response = rest.exchange(
                    endpoint(),
                    HttpMethod.POST,
                    new HttpEntity<>(body, headers),
                    Map.class);

            return extractContent(response.getBody());

        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
                log.warn("{} rate limit reached", providerName());
                throw new AiRateLimitException(providerName());
            }
            log.error("{} API error: {}", providerName(), e.getStatusCode());
            throw new AiUnavailableException(providerName() + " error");
        } catch (Exception e) {
            log.error("{} call failed: {}", providerName(), e.getClass().getSimpleName());
            throw new AiUnavailableException(providerName() + " unreachable");
        }
    }

    private List<Map<String, String>> buildMessages(String systemPrompt,
                                                    List<MessageDto> history,
                                                    String currentQuestion) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));

        for (MessageDto msg : history) {
            messages.add(Map.of("role", msg.getRole(), "content", msg.getContent()));
        }

        messages.add(Map.of("role", "user", "content", currentQuestion));
        return messages;
    }

    @SuppressWarnings("unchecked")
    private String extractContent(Map<?, ?> body) {
        try {
            List<?> choices = (List<?>) body.get("choices");
            Map<?, ?> first = (Map<?, ?>) choices.get(0);
            Map<?, ?> message = (Map<?, ?>) first.get("message");
            return (String) message.get("content");
        } catch (Exception e) {
            log.error("Failed to parse {} response", providerName());
            throw new AiUnavailableException("Unparseable " + providerName() + " response");
        }
    }
}
