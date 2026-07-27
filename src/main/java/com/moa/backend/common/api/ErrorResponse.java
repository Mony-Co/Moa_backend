package com.moa.backend.common.api;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        String code,
        String message,
        Map<String, String> fields,
        Instant timestamp
) {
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
