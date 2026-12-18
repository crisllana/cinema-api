package com.cinema.api.error;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

// Common format for all API error responses; the timestamp comes from the app Clock
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> details) {
    // Read-only copy of the details, keeping their insertion order
    public ApiError {
        if (details != null) {
            details = Collections.unmodifiableMap(new LinkedHashMap<>(details));
        }
    }
}
