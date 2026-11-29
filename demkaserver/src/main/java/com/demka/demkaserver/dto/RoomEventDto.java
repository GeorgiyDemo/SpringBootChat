package com.demka.demkaserver.dto;

import com.demka.demkaserver.entities.RoomEvent;

/**
 * Событие комнаты в ответе long polling.
 */
public record RoomEventDto(String type, String roomId, String roomName) {

    public static RoomEventDto from(RoomEvent event) {
        return new RoomEventDto(
                event.getType().name(),
                event.getRoomId(),
                event.getRoomName()
        );
    }
}
