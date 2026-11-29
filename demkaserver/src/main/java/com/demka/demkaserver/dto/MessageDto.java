package com.demka.demkaserver.dto;

import com.demka.demkaserver.entities.Message;

/**
 * Сообщение в ответах API.
 */
public record MessageDto(
        String id,
        String roomId,
        String userId,
        String userName,
        String text,
        long timeCreated
) {

    public static MessageDto from(Message message) {
        return new MessageDto(
                message.getId(),
                message.getRoomId(),
                message.getUserId(),
                message.getUserName(),
                message.getText(),
                message.getTimeCreated() == null ? 0L : message.getTimeCreated()
        );
    }
}
