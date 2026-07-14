package com.edubook.backend.service.ai;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class OpenRouterAiService extends OpenAiCompatibleService {

    private static final String ENDPOINT = "https://openrouter.ai/api/v1/chat/completions";
    private static final String MODEL = "meta-llama/llama-3.3-70b-instruct:free";

    private final String apiKey;

    public OpenRouterAiService(
            @Qualifier("aiRestTemplate") RestTemplate rest,
            @Value("${openrouter.api.key}") String apiKey) {
        super(rest);
        this.apiKey = apiKey;
    }

    @Override protected String endpoint()      { return ENDPOINT; }
    @Override protected String model()         { return MODEL; }
    @Override protected String providerName()  { return "openrouter"; }

    @Override
    protected HttpHeaders extraHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(apiKey);
        headers.set("HTTP-Referer", "https://edubook.app");
        headers.set("X-Title", "EduBook");
        return headers;
    }
}
