package com.demka.demkaserver.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Регистрация нового пользователя.
 */
public record RegisterRequest(
        @NotBlank(message = "Укажите e-mail")
        @Email(message = "Некорректный e-mail")
        @Size(max = 190, message = "E-mail слишком длинный")
        String login,

        @NotBlank(message = "Придумайте пароль")
        @Size(min = 8, max = 128, message = "Пароль должен содержать от 8 до 128 символов")
        String password,

        @NotBlank(message = "Придумайте ник")
        @Size(min = 2, max = 32, message = "Ник должен содержать от 2 до 32 символов")
        String name,

        @NotBlank(message = "Придумайте мастер-ключ")
        @Size(min = 8, max = 128, message = "Мастер-ключ должен содержать от 8 до 128 символов")
        String masterKey
) {
}
