package com.demka.demkaserver.services;

import com.demka.demkaserver.entities.Room;
import com.demka.demkaserver.entities.RoomEvent;
import com.demka.demkaserver.entities.RoomEventType;
import com.demka.demkaserver.repos.RoomEventRepository;
import com.demka.demkaserver.utils.UUIDUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Создание и выдача событий комнат/участников.
 */
@Service
@RequiredArgsConstructor
public class RoomEventService {

    public static final int MAX_PAGE_SIZE = 200;

    private final RoomEventRepository roomEventRepository;
    private final MessageClock messageClock;

    public void memberAdded(Room room, String userId) {
        create(room, userId, RoomEventType.MEMBER_ADDED);
    }

    public void memberRemoved(Room room, String userId) {
        create(room, userId, RoomEventType.MEMBER_REMOVED);
    }

    public void roomDeleted(Room room) {
        if (room.getUsers() == null) {
            return;
        }
        for (String userId : room.getUsers()) {
            create(room, userId, RoomEventType.ROOM_DELETED);
        }
    }

    public List<RoomEvent> updates(String userId, long ts) {
        return roomEventRepository.findByUserIdAndCreatedAtGreaterThanOrderByCreatedAtAsc(
                userId,
                ts,
                PageRequest.of(0, MAX_PAGE_SIZE)
        );
    }

    private void create(Room room, String userId, RoomEventType type) {
        RoomEvent event = new RoomEvent();
        event.setId(UUIDUtil.newId());
        event.setUserId(userId);
        event.setRoomId(room.getId());
        event.setRoomName(room.getName());
        event.setType(type);
        event.setCreatedAt(messageClock.next());
        event.setCreatedAtDate(Instant.ofEpochMilli(event.getCreatedAt()));
        roomEventRepository.save(event);
    }
}
