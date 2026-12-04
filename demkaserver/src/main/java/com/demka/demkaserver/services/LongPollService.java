package com.demka.demkaserver.services;

import com.demka.demkaserver.config.AppProperties;
import com.demka.demkaserver.entities.DeletedMessage;
import com.demka.demkaserver.entities.Message;
import com.demka.demkaserver.entities.Room;
import com.demka.demkaserver.entities.RoomEvent;
import com.demka.demkaserver.entities.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Long polling: держит запрос, пока не появятся новые сообщения или не истечёт таймаут.
 *
 * <p>При включённых виртуальных потоках такой блокирующий цикл стоит дёшево
 * и не съедает платформенные потоки Tomcat.</p>
 */
@Service
@RequiredArgsConstructor
public class LongPollService {

    private final RoomService roomService;
    private final MessageService messageService;
    private final RoomEventService roomEventService;
    private final MessageClock messageClock;
    private final AppProperties properties;

    public long currentCursor() {
        return messageClock.current();
    }

    public Updates waitForUpdates(User user, long ts) {
        if (ts <= 0) {
            return new Updates(List.of(), List.of(), List.of(), currentCursor());
        }

        Duration timeout = properties.getLongPoll().getTimeout();
        Duration interval = properties.getLongPoll().getInterval();
        long timeoutNanos = timeout == null ? Duration.ofSeconds(25).toNanos() : timeout.toNanos();
        long intervalMillis = interval == null ? 700L : Math.max(50L, interval.toMillis());
        long deadline = System.nanoTime() + timeoutNanos;

        while (System.nanoTime() < deadline) {
            List<Room> rooms = roomService.listForUser(user.getId());
            List<Message> messages = messageService.updates(rooms, ts);
            List<DeletedMessage> deletions = messageService.deletions(rooms, ts);
            List<RoomEvent> roomEvents = roomEventService.updates(user.getId(), ts);

            if (!messages.isEmpty() || !deletions.isEmpty() || !roomEvents.isEmpty()) {
                long messageTs = messages.isEmpty()
                        ? 0
                        : messages.get(messages.size() - 1).getTimeCreated();
                long deletionTs = deletions.stream()
                        .map(DeletedMessage::getDeletedAt)
                        .filter(Objects::nonNull)
                        .mapToLong(Long::longValue)
                        .max()
                        .orElse(0L);
                long eventTs = roomEvents.stream()
                        .map(RoomEvent::getCreatedAt)
                        .filter(Objects::nonNull)
                        .mapToLong(Long::longValue)
                        .max()
                        .orElse(0L);

                long newTs;
                if (messages.isEmpty()) {
                    newTs = Math.max(deletionTs, eventTs);
                } else if (messages.size() < MessageService.MAX_PAGE_SIZE) {
                    newTs = Math.max(messageTs, Math.max(deletionTs, eventTs));
                } else {
                    // Если сообщений ровно на страницу, не перескакиваем через ещё не отданные.
                    newTs = messageTs;
                }
                if (newTs <= 0) {
                    newTs = ts;
                }

                List<String> deletedIds = deletions.stream().map(DeletedMessage::getId).toList();
                return new Updates(messages, deletedIds, roomEvents, newTs);
            }

            try {
                Thread.sleep(intervalMillis);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        return new Updates(List.of(), List.of(), List.of(), ts);
    }

    public record Updates(
            List<Message> messages,
            List<String> deletedMessageIds,
            List<RoomEvent> roomEvents,
            long ts
    ) {
    }
}
