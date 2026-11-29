package com.demka.demkaserver.security;

/**
 * Пара токенов сессии.
 */
public record SessionTokens(
        String accessToken,
        String refreshToken,
        long accessExpiresAt,
        String refreshTokenHash,
        long refreshExpiresAt
) {
}
