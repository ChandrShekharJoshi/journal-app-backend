package com.MoonCrest.journalApp.dto;

import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;

public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> details) {

    public static ApiErrorResponse of(
            HttpStatus status,
            String message,
            String path) {
        return new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path,
                Map.of()
        );
    }

    public static ApiErrorResponse validation(
            String path,
            Map<String, String> details) {
        return new ApiErrorResponse(
                Instant.now(),
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "Validation failed",
                path,
                Map.copyOf(details)
        );
    }
}
