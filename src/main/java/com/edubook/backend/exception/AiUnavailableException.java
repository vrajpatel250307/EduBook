package com.edubook.backend.exception;

/** Thrown when all AI providers are exhausted or erroring. */
public class AiUnavailableException extends RuntimeException {
    public AiUnavailableException(String message) {
        super(message);
    }
}
