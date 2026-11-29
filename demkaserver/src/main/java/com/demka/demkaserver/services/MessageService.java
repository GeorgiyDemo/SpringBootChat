package com.demka.demkaserver.services;

import com.demka.demkaserver.entities.DeletedMessage;
import com.demka.demkaserver.entities.Message;
import com.demka.demkaserver.entities.Room;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.errors.ApiException;
import com.demka.demkaserver.repos.DeletedMessageRepository;
import com.demka.demkaserver.repos.MessageRepository;
import com.demka.demkaserver.utils.UUIDUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
/**
 * Отправка, история и удаление сообщений.
 */
@Service
@RequiredArgsConstructor
public class MessageService {

    public static final int MAX_PAGE_SIZE = 200;

    private final MessageRepository messageRepository;
    private final DeletedMessageRepository deletedMessageRepository;
    private final RoomService roomService;
    private final MessageClock messageClock;

    public Message send(Room room, User sender, String text) {
        String normalizedText = text == null ? "" : text.trim();
        if (normalizedText.isEmpty()) {
            throw ApiException.badRequest("EMPTY_MESSAGE", "Сообщение не может быть пустым");
        }

        Message message = new Message();
        message.setId(UUIDUtil.newId());
        message.setRoomId(room.getId());
        message.setUserId(sender.getId());
        message.setUserName(sender.getName());
        message.setText(normalizedText);
        message.setTimeCreated(messageClock.next());
        Message saved = messageRepository.save(message);
        roomService.recordLastMessage(room, saved);
        return saved;
    }

    public List<Message> history(Room room, Long before, int limit) {
        int pageSize = Math.max(1, Math.min(limit, MAX_PAGE_SIZE));
        Pageable pageable = PageRequest.of(0, pageSize);

        List<Message> messages = before == null || before <= 0
                ? messageRepository.findByRoomIdOrderByTimeCreatedDesc(room.getId(), pageable)
                : messageRepository.findByRoomIdAndTimeCreatedLessThanEqualOrderByTimeCreatedDesc(
                        room.getId(),
                        before,
                        pageable
                );

        List<Message> chronological = new ArrayList<>(messages);
        Collections.reverse(chronological);
        return chronological;
    }

    public void delete(User requester, String messageId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> ApiException.notFound("MESSAGE_NOT_FOUND", "Сообщение не найдено"));

        Room room = roomService.requireMember(message.getRoomId(), requester.getId());
        boolean isAuthor = requester.getId().equals(message.getUserId());
        boolean isRoomCreator = requester.getId().equals(room.getCreatorId());

        if (!isAuthor && !isRoomCreator) {
            throw ApiException.forbidden("Можно удалять только свои сообщения");
        }
        messageRepository.delete(message);

        DeletedMessage tombstone = new DeletedMessage();
        tombstone.setId(message.getId());
        tombstone.setRoomId(message.getRoomId());
        tombstone.setDeletedAt(messageClock.next());
        tombstone.setDeletedAtDate(Instant.ofEpochMilli(tombstone.getDeletedAt()));
        deletedMessageRepository.save(tombstone);

        if (message.getTimeCreated() != null && message.getTimeCreated().equals(room.getLastMessageAt())) {
            messageRepository.findFirstByRoomIdOrderByTimeCreatedDesc(room.getId())
                    .ifPresentOrElse(
                            lastMessage -> roomService.recordLastMessage(room, lastMessage),
                            () -> roomService.clearLastMessage(room.getId(), message.getTimeCreated())
                    );
        }
    }

    public List<Message> updates(Collection<Room> rooms, long ts) {
        if (rooms == null || rooms.isEmpty()) {
            return List.of();
        }
        List<String> roomIds = rooms.stream().map(Room::getId).toList();
        return messageRepository.findByRoomIdInAndTimeCreatedGreaterThanOrderByTimeCreatedAsc(
                roomIds,
                ts,
                PageRequest.of(0, MAX_PAGE_SIZE)
        );
    }

    public List<DeletedMessage> deletions(Collection<Room> rooms, long ts) {
        if (rooms == null || rooms.isEmpty()) {
            return List.of();
        }
        List<String> roomIds = rooms.stream().map(Room::getId).toList();
        return deletedMessageRepository.findByRoomIdInAndDeletedAtGreaterThan(roomIds, ts);
    }
}
