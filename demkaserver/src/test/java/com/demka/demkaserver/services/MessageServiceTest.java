package com.demka.demkaserver.services;

import com.demka.demkaserver.entities.Message;
import com.demka.demkaserver.entities.DeletedMessage;
import com.demka.demkaserver.entities.Room;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.errors.ApiException;
import com.demka.demkaserver.repos.DeletedMessageRepository;
import com.demka.demkaserver.repos.MessageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private DeletedMessageRepository deletedMessageRepository;

    @Mock
    private RoomService roomService;

    @Mock
    private MessageClock messageClock;

    @InjectMocks
    private MessageService messageService;

    @Test
    void sendCreatesTrimmedMessage() {
        Room room = room("r1", "u1");
        User sender = user("u1", "Alice");
        when(messageRepository.save(any(Message.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(messageClock.next()).thenReturn(2000L);

        Message message = messageService.send(room, sender, "  Hello  ");

        assertThat(message.getRoomId()).isEqualTo("r1");
        assertThat(message.getUserId()).isEqualTo("u1");
        assertThat(message.getUserName()).isEqualTo("Alice");
        assertThat(message.getText()).isEqualTo("Hello");
        assertThat(message.getTimeCreated()).isEqualTo(2000L);
        assertThat(message.getId()).isNotBlank();
        verify(roomService).recordLastMessage(room, message);
    }

    @Test
    void sendRejectsBlankMessage() {
        assertThatThrownBy(() -> messageService.send(room("r1", "u1"), user("u1", "Alice"), "   "))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("EMPTY_MESSAGE");

        verify(messageRepository, never()).save(any());
    }

    @Test
    void historyReturnsMessagesInChronologicalOrder() {
        Message second = message("m2", "r1", "u1", 2000L);
        Message first = message("m1", "r1", "u1", 1000L);
        when(messageRepository.findByRoomIdOrderByTimeCreatedDesc(eq("r1"), any(Pageable.class)))
                .thenReturn(List.of(second, first));

        List<Message> history = messageService.history(room("r1", "u1"), null, 50);

        assertThat(history).extracting(Message::getId).containsExactly("m1", "m2");
    }

    @Test
    void historyUsesBeforeCursorForOlderMessages() {
        when(messageRepository.findByRoomIdAndTimeCreatedLessThanEqualOrderByTimeCreatedDesc(
                eq("r1"), eq(5000L), any(Pageable.class)
        )).thenReturn(List.of(message("m1", "r1", "u1", 4000L)));

        List<Message> history = messageService.history(room("r1", "u1"), 5000L, 50);

        assertThat(history).extracting(Message::getId).containsExactly("m1");
    }

    @Test
    void deleteAllowsMessageAuthor() {
        Message message = message("m1", "r1", "u1", 1000L);
        when(messageRepository.findById("m1")).thenReturn(Optional.of(message));
        when(roomService.requireMember("r1", "u1")).thenReturn(room("r1", "u2"));
        when(messageClock.next()).thenReturn(1_700_000_000_000L);

        messageService.delete(user("u1", "Alice"), "m1");

        verify(messageRepository).delete(message);
        ArgumentCaptor<DeletedMessage> tombstoneCaptor = ArgumentCaptor.forClass(DeletedMessage.class);
        verify(deletedMessageRepository).save(tombstoneCaptor.capture());
        assertThat(tombstoneCaptor.getValue().getId()).isEqualTo("m1");
        assertThat(tombstoneCaptor.getValue().getRoomId()).isEqualTo("r1");
        assertThat(tombstoneCaptor.getValue().getDeletedAt()).isEqualTo(1_700_000_000_000L);
        assertThat(tombstoneCaptor.getValue().getDeletedAtDate()).isNotNull();
    }

    @Test
    void deleteAllowsRoomCreator() {
        Message message = message("m1", "r1", "u2", 1000L);
        when(messageRepository.findById("m1")).thenReturn(Optional.of(message));
        when(roomService.requireMember("r1", "u1")).thenReturn(room("r1", "u1"));

        messageService.delete(user("u1", "Alice"), "m1");

        verify(messageRepository).delete(message);
    }

    @Test
    void deleteRejectsStranger() {
        Message message = message("m1", "r1", "u2", 1000L);
        when(messageRepository.findById("m1")).thenReturn(Optional.of(message));
        when(roomService.requireMember("r1", "u3")).thenReturn(room("r1", "u1"));

        assertThatThrownBy(() -> messageService.delete(user("u3", "Eve"), "m1"))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("FORBIDDEN");
    }

    @Test
    void deleteLastMessageRecalculatesRoomPreview() {
        Message deleted = message("m2", "r1", "u1", 2000L);
        Message previous = message("m1", "r1", "u2", 1000L);
        Room room = room("r1", "u1");
        room.setLastMessageAt(2000L);

        when(messageRepository.findById("m2")).thenReturn(Optional.of(deleted));
        when(roomService.requireMember("r1", "u1")).thenReturn(room);
        when(messageRepository.findFirstByRoomIdOrderByTimeCreatedDesc("r1"))
                .thenReturn(Optional.of(previous));

        messageService.delete(user("u1", "Alice"), "m2");

        verify(messageRepository).delete(deleted);
        verify(roomService).recordLastMessage(room, previous);
    }

    @Test
    void deleteLastMessageClearsPreviewWhenRoomIsEmpty() {
        Message deleted = message("m1", "r1", "u1", 2000L);
        Room room = room("r1", "u1");
        room.setLastMessageAt(2000L);

        when(messageRepository.findById("m1")).thenReturn(Optional.of(deleted));
        when(roomService.requireMember("r1", "u1")).thenReturn(room);
        when(messageRepository.findFirstByRoomIdOrderByTimeCreatedDesc("r1"))
                .thenReturn(Optional.empty());

        messageService.delete(user("u1", "Alice"), "m1");

        verify(roomService).clearLastMessage("r1", 2000L);
    }

    @Test
    void updatesSkipsQueryForEmptyRoomList() {
        assertThat(messageService.updates(List.of(), 1000L)).isEmpty();
        verify(messageRepository, never())
                .findByRoomIdInAndTimeCreatedGreaterThanOrderByTimeCreatedAsc(
                        any(),
                        anyLong(),
                        any(Pageable.class)
                );
    }

    @Test
    void updatesQueriesAllUserRooms() {
        when(messageRepository.findByRoomIdInAndTimeCreatedGreaterThanOrderByTimeCreatedAsc(
                any(), eq(1000L), any(Pageable.class)
        )).thenReturn(List.of(message("m1", "r1", "u1", 2000L)));

        List<Message> updates = messageService.updates(
                List.of(room("r1", "u1"), room("r2", "u1")),
                1000L
        );

        assertThat(updates).extracting(Message::getId).containsExactly("m1");
    }

    private User user(String id, String name) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        return user;
    }

    private Room room(String id, String creatorId) {
        Room room = new Room();
        room.setId(id);
        room.setCreatorId(creatorId);
        room.setUsers(List.of(creatorId));
        return room;
    }

    private Message message(String id, String roomId, String userId, long timeCreated) {
        Message message = new Message();
        message.setId(id);
        message.setRoomId(roomId);
        message.setUserId(userId);
        message.setUserName("User " + userId);
        message.setText("Text " + id);
        message.setTimeCreated(timeCreated);
        return message;
    }
}
