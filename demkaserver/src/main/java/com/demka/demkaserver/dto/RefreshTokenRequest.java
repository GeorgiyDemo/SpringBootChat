package com.demka.demkaserver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Обновление access-токена по refresh-токену.
 */
public record RefreshTokenRequest(
        @NotBlank(message = "Укажите refresh-токен")
        @Size(max = 128, message = "Некорректный refresh-токен")
        String refreshToken
) {
}
