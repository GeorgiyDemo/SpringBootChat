package com.demka.demkaserver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Добавление участника в комнату.
 */
public record AddMemberRequest(
        @NotBlank(message = "Укажите идентификатор пользователя")
        @Size(max = 64, message = "Некорректный идентификатор пользователя")
        String userId
) {
}
