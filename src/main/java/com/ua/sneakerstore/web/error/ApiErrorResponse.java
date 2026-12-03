package com.ua.sneakerstore.web.error;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** Єдиний контракт помилки для всіх HTTP-відповідей застосунку. */
public record ApiErrorResponse(
        OffsetDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> details
) {
    public ApiErrorResponse {
        details = details == null
                ? Map.of()
                : Collections.unmodifiableMap(new TreeMap<>(details));
    }
}
