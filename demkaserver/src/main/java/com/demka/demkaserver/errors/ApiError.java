package com.demka.demkaserver.errors;

import java.util.Map;

/**
 * Единый формат ошибки API.
 */
public record ApiError(
        String code,
        String message,
        String path,
        String timestamp,
        Map<String, String> fields
) {
}
