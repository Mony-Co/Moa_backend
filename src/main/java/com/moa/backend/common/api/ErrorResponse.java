package com.moa.backend.common.api;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.time.Instant;
import java.util.Map;

@Getter
@AllArgsConstructor
public class ErrorResponse {
    private final String code;
    private final String message;
    private final Map<String, String> fields;
    private final Instant timestamp;

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, Map.of(), Instant.now());
    }

    public static ErrorResponse of(
            String code,
            String message,
            Map<String, String> fields
    ) {
        return new ErrorResponse(code, message, Map.copyOf(fields), Instant.now());
    }
}
