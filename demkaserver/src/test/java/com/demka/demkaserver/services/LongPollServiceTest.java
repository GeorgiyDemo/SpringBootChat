package com.demka.demkaserver.services;

import com.demka.demkaserver.config.AppProperties;
import com.demka.demkaserver.entities.DeletedMessage;
import com.demka.demkaserver.entities.Message;
import com.demka.demkaserver.entities.Room;
import com.demka.demkaserver.entities.RoomEvent;
import com.demka.demkaserver.entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LongPollServiceTest {

    @Mock
    private RoomService roomService;

    @Mock
    private MessageService messageService;

    @Mock
    private RoomEventService roomEventService;

    @Mock
    private MessageClock messageClock;

    private LongPollService longPollService;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties();
        properties.getLongPoll().setTimeout(Duration.ofMillis(150));
        properties.getLongPoll().setInterval(Duration.ofMillis(10));
        longPollService = new LongPollService(roomService, messageService, roomEventService, messageClock, properties);
    }

    @Test
    void returnsNewMessagesImmediately() {
        User user = user("u1");
        Room room = room("r1");
        Message message = message("m1", 2000L);
        when(roomService.listForUser("u1")).thenReturn(List.of(room));
        when(messageService.updates(List.of(room), 1000L)).thenReturn(List.of(message));
        when(messageService.deletions(List.of(room), 1000L)).thenReturn(List.of());
        when(roomEventService.updates("u1", 1000L)).thenReturn(List.of());

        LongPollService.Updates updates = longPollService.waitForUpdates(user, 1000L);

        assertThat(updates.messages()).containsExactly(message);
        assertThat(updates.deletedMessageIds()).isEmpty();
        assertThat(updates.ts()).isEqualTo(2000L);
    }

    @Test
    void returnsDeletedMessagesAndAdvancesCursor() {
        User user = user("u1");
        Room room = room("r1");
        DeletedMessage deletion = new DeletedMessage();
        deletion.setId("m1");
        deletion.setRoomId("r1");
        deletion.setDeletedAt(1500L);

        when(roomService.listForUser("u1")).thenReturn(List.of(room));
        when(messageService.updates(List.of(room), 1000L)).thenReturn(List.of());
        when(messageService.deletions(List.of(room), 1000L)).thenReturn(List.of(deletion));
        when(roomEventService.updates("u1", 1000L)).thenReturn(List.of());

        LongPollService.Updates updates = longPollService.waitForUpdates(user, 1000L);

        assertThat(updates.messages()).isEmpty();
        assertThat(updates.deletedMessageIds()).containsExactly("m1");
        assertThat(updates.ts()).isEqualTo(1500L);
    }

    @Test
    void returnsRoomEventsAndAdvancesCursor() {
        User user = user("u1");
        Room room = room("r1");
        RoomEvent event = new RoomEvent();
        event.setId("e1");
        event.setUserId("u1");
        event.setRoomId("r1");
        event.setType(com.demka.demkaserver.entities.RoomEventType.MEMBER_REMOVED);
        event.setCreatedAt(1800L);

        when(roomService.listForUser("u1")).thenReturn(List.of(room));
        when(messageService.updates(List.of(room), 1000L)).thenReturn(List.of());
        when(messageService.deletions(List.of(room), 1000L)).thenReturn(List.of());
        when(roomEventService.updates("u1", 1000L)).thenReturn(List.of(event));

        LongPollService.Updates updates = longPollService.waitForUpdates(user, 1000L);

        assertThat(updates.roomEvents()).containsExactly(event);
        assertThat(updates.ts()).isEqualTo(1800L);
    }

    @Test
    void returnsSameCursorOnTimeout() {
        User user = user("u1");
        Room room = room("r1");
        when(roomService.listForUser("u1")).thenReturn(List.of(room));
        when(messageService.updates(eq(List.of(room)), eq(1000L))).thenReturn(List.of());
        when(messageService.deletions(eq(List.of(room)), eq(1000L))).thenReturn(List.of());
        when(roomEventService.updates(eq("u1"), eq(1000L))).thenReturn(List.of());

        LongPollService.Updates updates = longPollService.waitForUpdates(user, 1000L);

        assertThat(updates.messages()).isEmpty();
        assertThat(updates.deletedMessageIds()).isEmpty();
        assertThat(updates.ts()).isEqualTo(1000L);
    }

    @Test
    void returnsServerTimeForInitialRequest() {
        when(messageClock.current()).thenReturn(123L);

        LongPollService.Updates updates = longPollService.waitForUpdates(user("u1"), 0);

        assertThat(updates.messages()).isEmpty();
        assertThat(updates.deletedMessageIds()).isEmpty();
        assertThat(updates.ts()).isPositive();
    }

    private User user(String id) {
        User user = new User();
        user.setId(id);
        return user;
    }

    private Room room(String id) {
        Room room = new Room();
        room.setId(id);
        return room;
    }

    private Message message(String id, long timeCreated) {
        Message message = new Message();
        message.setId(id);
        message.setTimeCreated(timeCreated);
        return message;
    }
}
