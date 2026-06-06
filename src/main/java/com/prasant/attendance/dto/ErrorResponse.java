package com.prasant.attendance.dto;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        String error,
        String message,
        Instant timestamp,
        Map<String, String> details
) {
    public ErrorResponse(String error, String message, Instant timestamp) {
        this(error, message, timestamp, null);
    }
}
