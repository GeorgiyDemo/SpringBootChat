package com.demka.demkaserver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Смена пароля по мастер-ключу.
 */
public record ResetPasswordRequest(
        @NotBlank(message = "Укажите e-mail")
        @Size(max = 190, message = "E-mail слишком длинный")
        String login,

        @NotBlank(message = "Укажите мастер-ключ")
        @Size(max = 128, message = "Мастер-ключ слишком длинный")
        String masterKey,

        @NotBlank(message = "Придумайте новый пароль")
        @Size(min = 8, max = 128, message = "Пароль должен содержать от 8 до 128 символов")
        String newPassword
) {
}
