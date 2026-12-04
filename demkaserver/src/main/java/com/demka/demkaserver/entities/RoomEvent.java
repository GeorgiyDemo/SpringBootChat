package com.demka.demkaserver.entities;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.time.Instant;

/**
 * Событие комнаты для конкретного пользователя: удаление комнаты,
 * добавление или удаление участника. Доставляется через long polling.
 * Хранится 7 дней по TTL.
 */
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "RoomEvents")
@CompoundIndex(name = "user_created_idx", def = "{'user_id': 1, 'created_at': 1}")
public class RoomEvent {

    @Id
    private String id;

    @Field("user_id")
    private String userId;

    @Field("room_id")
    private String roomId;

    private RoomEventType type;

    @Field("room_name")
    private String roomName;

    @Field("created_at")
    private Long createdAt;

    @Indexed(expireAfter = "7d")
    @Field(value = "created_at_date", targetType = FieldType.DATE_TIME)
    private Instant createdAtDate;
}
