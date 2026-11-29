package com.demka.demkaserver.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Вход в существующий аккаунт.
 */
public record LoginRequest(
        @NotBlank(message = "Укажите e-mail")
        @Size(max = 190, message = "E-mail слишком длинный")
        String login,

        @NotBlank(message = "Укажите пароль")
        @Size(max = 128, message = "Пароль слишком длинный")
        String password
) {
}
