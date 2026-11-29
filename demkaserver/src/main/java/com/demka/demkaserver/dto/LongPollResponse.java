package com.demka.demkaserver.dto;

import java.util.List;

/**
 * Результат long polling: новые сообщения, удалённые сообщения и курсор.
 */
public record LongPollResponse(
        List<MessageDto> messages,
        List<String> deletedMessageIds,
        long ts
) {
}
