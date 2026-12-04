package com.demka.demkaserver.dto;

import java.util.List;

/**
 * Результат long polling: новые сообщения, удалённые сообщения,
 * события комнат и курсор.
 */
public record LongPollResponse(
        List<MessageDto> messages,
        List<String> deletedMessageIds,
        List<RoomEventDto> roomEvents,
        long ts
) {
}
