package com.demka.demkaserver;

import com.demka.demkaserver.dto.RegisterRequest;
import com.demka.demkaserver.entities.Message;
import com.demka.demkaserver.entities.Room;
import com.demka.demkaserver.entities.RoomEvent;
import com.demka.demkaserver.entities.RoomEventType;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.errors.ApiException;
import com.demka.demkaserver.security.AuthSession;
import com.demka.demkaserver.services.LongPollService;
import com.demka.demkaserver.services.MessageService;
import com.demka.demkaserver.services.RoomEventService;
import com.demka.demkaserver.services.RoomService;
import com.demka.demkaserver.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Интеграционный тест с настоящей MongoDB в Testcontainers:
 * контекст Spring, индексы, миграции, токены, комнаты и long polling.
 */
@ActiveProfiles("test")
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class MongoIntegrationTest {

    @Container
    @ServiceConnection
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:8");

    @Autowired
    private UserService userService;

    @Autowired
    private RoomService roomService;

    @Autowired
    private MessageService messageService;

    @Autowired
    private RoomEventService roomEventService;

    @Autowired
    private LongPollService longPollService;

    @Test
    void fullChatFlowWithTokensAndRoomEvents() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User alice = userService.register(new RegisterRequest(
                "alice-" + suffix + "@example.com",
                "password123",
                "Alice" + suffix,
                "master-key-alice"
        ));
        User bob = userService.register(new RegisterRequest(
                "bob-" + suffix + "@example.com",
                "password123",
                "Bob" + suffix,
                "master-key-bob"
        ));

        AuthSession aliceSession = userService.startSession(alice);
        assertThat(aliceSession.tokens().accessToken()).isNotBlank();
        assertThat(aliceSession.tokens().refreshToken()).isNotBlank();
        assertThat(aliceSession.tokens().accessExpiresAt()).isGreaterThan(System.currentTimeMillis());

        Room room = roomService.create(alice, "Integration room", List.of(bob.getId()));

        List<RoomEvent> bobEvents = roomEventService.updates(bob.getId(), 0);
        assertThat(bobEvents)
                .anyMatch(event -> event.getType() == RoomEventType.MEMBER_ADDED
                        && event.getRoomId().equals(room.getId()));

        Message message = messageService.send(room, alice, "hello");
        LongPollService.Updates updates = longPollService.waitForUpdates(bob, message.getTimeCreated() - 1);
        assertThat(updates.messages()).extracting(Message::getId).contains(message.getId());

        roomService.removeMember(alice, room.getId(), bob.getId());
        List<RoomEvent> removedEvents = roomEventService.updates(bob.getId(), message.getTimeCreated());
        assertThat(removedEvents)
                .anyMatch(event -> event.getType() == RoomEventType.MEMBER_REMOVED
                        && event.getRoomId().equals(room.getId()));

        AuthSession refreshed = userService.refreshSession(aliceSession.tokens().refreshToken());
        assertThat(refreshed.tokens().accessToken()).isNotEqualTo(aliceSession.tokens().accessToken());
        assertThat(userService.requireByKey(refreshed.tokens().accessToken()).getId())
                .isEqualTo(alice.getId());
        assertThatThrownBy(() -> userService.requireByKey(aliceSession.tokens().accessToken()))
                .isInstanceOf(ApiException.class);

        userService.endSession(alice.getId());
        assertThatThrownBy(() -> userService.requireByKey(refreshed.tokens().accessToken()))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("UNAUTHORIZED");
    }
}
