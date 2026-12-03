package com.gpdf.catalog.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.http.HttpStatus;

public record ErrorResponseDto(
    LocalDateTime timestamp,
    int status,
    String error,
    String message,
    Map<String, String> fieldErrors
) {
    public static ErrorResponseDto of(HttpStatus status, String message) {
        return of(status, message, null);
    }

    public static ErrorResponseDto of(HttpStatus status, String message, Map<String, String> fieldErrors) {
        return new ErrorResponseDto(LocalDateTime.now(), status.value(), status.getReasonPhrase(), message, fieldErrors);
    }
}
