package com.demka.demkaserver.entities;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.List;

/**
 * Чат-комната. В users лежат идентификаторы всех участников, включая создателя.
 */
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "Rooms")
@CompoundIndex(name = "users_time_idx", def = "{'users': 1, 'time_created': -1}")
public class Room implements Timestamped {

    @Id
    private String id;

    @Field("creator_id")
    private String creatorId;

    private List<String> users;

    private String name;

    @Indexed
    @Field("time_created")
    private Long timeCreated;

    @Field("last_message_at")
    private Long lastMessageAt;

    @Field("last_message_text")
    private String lastMessageText;

    @Field("last_message_user_name")
    private String lastMessageUserName;

    @Override
    public String toString() {
        return "Room{id='" + id + "', name='" + name + "', creatorId='" + creatorId + '\'' +
                ", users=" + users + ", timeCreated=" + timeCreated + '}';
    }
}
