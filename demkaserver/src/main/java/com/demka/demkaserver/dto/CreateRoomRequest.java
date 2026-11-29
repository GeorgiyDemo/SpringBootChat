package com.demka.demkaserver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Создание комнаты. Пустой список участников означает комнату только для себя.
 */
public record CreateRoomRequest(
        @NotBlank(message = "Укажите название комнаты")
        @Size(min = 2, max = 80, message = "Название должно содержать от 2 до 80 символов")
        String name,

        @Size(max = 100, message = "В комнате может быть не больше 100 участников")
        List<@NotBlank(message = "Некорректный идентификатор участника")
             @Size(max = 64, message = "Некорректный идентификатор участника") String> memberIds
) {

    public CreateRoomRequest {
        memberIds = memberIds == null ? List.of() : List.copyOf(memberIds);
    }
}
