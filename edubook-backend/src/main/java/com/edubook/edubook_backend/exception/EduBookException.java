package com.edubook.edubook_backend.exception;

import org.springframework.http.HttpStatus;

public class EduBookException extends RuntimeException {

    private final HttpStatus status;

    public EduBookException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static EduBookException conflict(String message) {
        return new EduBookException(message, HttpStatus.CONFLICT);
    }

    public static EduBookException unauthorized(String message) {
        return new EduBookException(message, HttpStatus.UNAUTHORIZED);
    }

    public static EduBookException forbidden(String message) {
        return new EduBookException(message, HttpStatus.FORBIDDEN);
    }

    public static EduBookException notFound(String message) {
        return new EduBookException(message, HttpStatus.NOT_FOUND);
    }

    public static EduBookException badRequest(String message) {
        return new EduBookException(message, HttpStatus.BAD_REQUEST);
    }
}
