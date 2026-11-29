package com.demka.demkaserver.services;

import com.demka.demkaserver.entities.Message;
import com.demka.demkaserver.entities.Room;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.errors.ApiException;
import com.demka.demkaserver.repos.MessageRepository;
import com.demka.demkaserver.repos.RoomRepository;
import com.demka.demkaserver.repos.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private RoomEventService roomEventService;

    @InjectMocks
    private RoomService roomService;

    @Test
    void createAddsCreatorAndMembers() {
        User creator = user("u1", "Alice");
        User member = user("u2", "Bob");
        when(userRepository.findByIdIn(ArgumentMatchers.<String>anyCollection()))
                .thenReturn(List.of(creator, member));
        when(roomRepository.save(any(Room.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Room room = roomService.create(creator, "  Team chat  ", List.of("u2"));

        assertThat(room.getName()).isEqualTo("Team chat");
        assertThat(room.getCreatorId()).isEqualTo("u1");
        assertThat(room.getUsers()).containsExactly("u1", "u2");
        assertThat(room.getId()).isNotBlank();
        assertThat(room.getTimeCreated()).isPositive();
        verify(roomEventService).memberAdded(room, "u2");
    }

    @Test
    void createRejectsUnknownMember() {
        User creator = user("u1", "Alice");
        when(userRepository.findByIdIn(ArgumentMatchers.<String>anyCollection()))
                .thenReturn(List.of(creator));

        assertThatThrownBy(() -> roomService.create(creator, "Room", List.of("missing")))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("USER_NOT_FOUND");
    }

    @Test
    void requireMemberRejectsOutsider() {
        Room room = room("r1", "u1", List.of("u1"));
        when(roomRepository.findById("r1")).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> roomService.requireMember("r1", "u2"))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("FORBIDDEN");
    }

    @Test
    void addMemberRejectsNonCreator() {
        User outsider = user("u2", "Bob");
        Room room = room("r1", "u1", List.of("u1", "u2"));
        when(roomRepository.findById("r1")).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> roomService.addMember(outsider, "r1", "u3"))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("FORBIDDEN");
    }

    @Test
    void removeMemberCannotRemoveCreator() {
        User creator = user("u1", "Alice");
        Room room = room("r1", "u1", List.of("u1", "u2"));
        when(roomRepository.findById("r1")).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> roomService.removeMember(creator, "r1", "u1"))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("CANNOT_REMOVE_CREATOR");
    }

    @Test
    void deleteRemovesMessagesBeforeRoom() {
        User creator = user("u1", "Alice");
        Room room = room("r1", "u1", List.of("u1"));
        when(roomRepository.findById("r1")).thenReturn(Optional.of(room));

        roomService.delete(creator, "r1");

        verify(messageRepository).deleteByRoomId(eq("r1"));
        verify(roomRepository).delete(room);
        verify(roomEventService).roomDeleted(room);
    }

    @Test
    void addMemberUsesAtomicUpdateAndReturnsFreshRoom() {
        User creator = user("u1", "Alice");
        User newMember = user("u2", "Bob");
        Room before = room("r1", "u1", List.of("u1"));
        Room after = room("r1", "u1", List.of("u1", "u2"));

        when(roomRepository.findById("r1"))
                .thenReturn(Optional.of(before))
                .thenReturn(Optional.of(after));
        when(userRepository.findById("u2")).thenReturn(Optional.of(newMember));

        Room result = roomService.addMember(creator, "r1", "u2");

        assertThat(result.getUsers()).containsExactly("u1", "u2");
        verify(roomRepository).addUser("r1", "u2");
        verify(roomEventService).memberAdded(after, "u2");
        verify(roomRepository, never()).save(any(Room.class));
    }

    @Test
    void removeMemberUsesAtomicUpdateAndReturnsFreshRoom() {
        User creator = user("u1", "Alice");
        Room before = room("r1", "u1", List.of("u1", "u2"));
        Room after = room("r1", "u1", List.of("u1"));

        when(roomRepository.findById("r1"))
                .thenReturn(Optional.of(before))
                .thenReturn(Optional.of(after));

        Room result = roomService.removeMember(creator, "r1", "u2");

        assertThat(result.getUsers()).containsExactly("u1");
        verify(roomRepository).removeUser("r1", "u2");
        verify(roomEventService).memberRemoved(after, "u2");
        verify(roomRepository, never()).save(any(Room.class));
    }

    @Test
    void recordLastMessageUpdatesOnlyDenormalizedFields() {
        Room room = room("r1", "u1", List.of("u1"));
        Message message = new Message();
        message.setId("m1");
        message.setRoomId("r1");
        message.setUserName("Alice");
        message.setText("Hello");
        message.setTimeCreated(1_700_000_000_000L);

        roomService.recordLastMessage(room, message);

        verify(roomRepository).updateLastMessage("r1", 1_700_000_000_000L, "Hello", "Alice");
        verify(roomRepository, never()).save(any(Room.class));
    }

    private User user(String id, String name) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        return user;
    }

    private Room room(String id, String creatorId, List<String> users) {
        Room room = new Room();
        room.setId(id);
        room.setName("Room");
        room.setCreatorId(creatorId);
        room.setUsers(users);
        room.setTimeCreated(1_700_000_000_000L);
        return room;
    }
}
