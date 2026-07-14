package com.edubook.backend.service.ai;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class GroqAiService extends OpenAiCompatibleService {

    private static final String ENDPOINT = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL = "llama-3.3-70b-versatile";

    private final String apiKey;

    public GroqAiService(
            @Qualifier("aiRestTemplate") RestTemplate rest,
            @Value("${groq.api.key}") String apiKey) {
        super(rest);
        this.apiKey = apiKey;
    }

    @Override protected String endpoint()      { return ENDPOINT; }
    @Override protected String model()         { return MODEL; }
    @Override protected String providerName()  { return "groq"; }

    @Override
    protected HttpHeaders extraHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(apiKey);
        return headers;
    }
}
