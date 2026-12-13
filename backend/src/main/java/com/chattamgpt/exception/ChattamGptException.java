package com.chattamgpt.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ChattamGptException extends RuntimeException {
    private final HttpStatus status;

    public ChattamGptException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static ChattamGptException notFound(String message) {
        return new ChattamGptException(HttpStatus.NOT_FOUND, message);
    }

    public static ChattamGptException forbidden(String message) {
        return new ChattamGptException(HttpStatus.FORBIDDEN, message);
    }

    public static ChattamGptException badRequest(String message) {
        return new ChattamGptException(HttpStatus.BAD_REQUEST, message);
    }

    public static ChattamGptException conflict(String message) {
        return new ChattamGptException(HttpStatus.CONFLICT, message);
    }

    public static ChattamGptException internal(String message) {
        return new ChattamGptException(HttpStatus.INTERNAL_SERVER_ERROR, message);
    }
}
