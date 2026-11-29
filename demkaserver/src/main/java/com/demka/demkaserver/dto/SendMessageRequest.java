package com.demka.demkaserver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Новое сообщение.
 */
public record SendMessageRequest(
        @NotBlank(message = "Сообщение не может быть пустым")
        @Size(max = 4000, message = "Сообщение не должно быть длиннее 4000 символов")
        String text
) {
}
