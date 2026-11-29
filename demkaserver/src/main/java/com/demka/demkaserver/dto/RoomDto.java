package com.demka.demkaserver.dto;

import com.demka.demkaserver.entities.Room;

import java.util.List;

/**
 * Комната в ответах API. Последнее сообщение денормализовано для списка чатов.
 */
public record RoomDto(
        String id,
        String name,
        String creatorId,
        List<String> users,
        long timeCreated,
        Long lastMessageAt,
        String lastMessageText,
        String lastMessageUserName
) {

    public static RoomDto from(Room room) {
        return new RoomDto(
                room.getId(),
                room.getName(),
                room.getCreatorId(),
                room.getUsers() == null ? List.of() : List.copyOf(room.getUsers()),
                room.getTimeCreated() == null ? 0L : room.getTimeCreated(),
                room.getLastMessageAt(),
                room.getLastMessageText(),
                room.getLastMessageUserName()
        );
    }
}
