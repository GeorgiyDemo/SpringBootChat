package com.demka.demkaserver.dto;

/**
 * Ответ авторизации: постоянный токен и публичные данные пользователя.
 */
public record AuthResponse(String token, UserDto user) {
}
