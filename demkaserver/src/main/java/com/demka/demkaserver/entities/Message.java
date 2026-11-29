package com.demka.demkaserver.entities;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Сообщение в комнате.
 */
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "Messages")
@CompoundIndex(name = "room_time_idx", def = "{'room_id': 1, 'time_created': 1}")
public class Message implements Timestamped {

    @Id
    private String id;

    @Field("user_name")
    private String userName;

    @Field("user_id")
    private String userId;

    private String text;

    @Field("room_id")
    private String roomId;

    @Indexed
    @Field("time_created")
    private Long timeCreated;

    @Override
    public String toString() {
        return "Message{id='" + id + "', roomId='" + roomId + "', userId='" + userId + '\'' +
                ", text='" + text + "', timeCreated=" + timeCreated + '}';
    }
}
