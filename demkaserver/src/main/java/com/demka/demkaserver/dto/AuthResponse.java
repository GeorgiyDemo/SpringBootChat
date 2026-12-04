package com.demka.demkaserver.dto;

/**
 * Ответ авторизации: access-токен, refresh-токен, срок access-токена и пользователь.
 */
public record AuthResponse(
        String token,
        String refreshToken,
        long expiresAt,
        UserDto user
) {
}
