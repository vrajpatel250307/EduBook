package com.edubook.backend.exception;

/** Thrown by an AI provider service when the upstream returns HTTP 429. */
public class AiRateLimitException extends RuntimeException {

    private final String provider;

    public AiRateLimitException(String provider) {
        super(provider + " rate limit reached");
        this.provider = provider;
    }

    public String getProvider() {
        return provider;
    }
}
