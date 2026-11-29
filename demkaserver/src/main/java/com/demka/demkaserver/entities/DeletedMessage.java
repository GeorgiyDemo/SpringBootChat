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
 * Tombstone удалённого сообщения. Нужен, чтобы long polling мог сообщить
 * об удалении клиентам, у которых сообщение уже было загружено.
 * Документы автоматически удаляются через 7 дней по TTL-индексу на BSON Date.
 */
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "DeletedMessages")
@CompoundIndex(name = "room_deleted_idx", def = "{'room_id': 1, 'deleted_at': 1}")
public class DeletedMessage {

    @Id
    private String id;

    @Field("room_id")
    private String roomId;

    /** Числовой курсор для long polling. */
    @Field("deleted_at")
    private Long deletedAt;

    /** BSON Date для TTL-индекса. */
    @Indexed(expireAfter = "7d")
    @Field(value = "deleted_at_date", targetType = FieldType.DATE_TIME)
    private Instant deletedAtDate;
}
