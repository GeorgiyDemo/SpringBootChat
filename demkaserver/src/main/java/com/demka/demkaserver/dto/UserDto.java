package com.demka.demkaserver.dto;

import com.demka.demkaserver.entities.User;

/**
 * Публичные данные пользователя. Без пароля, мастер-ключа и API-ключа.
 */
public record UserDto(String id, String name, long timeCreated) {

    public static UserDto from(User user) {
        return new UserDto(
                user.getId(),
                user.getName(),
                user.getTimeCreated() == null ? 0L : user.getTimeCreated()
        );
    }
}
