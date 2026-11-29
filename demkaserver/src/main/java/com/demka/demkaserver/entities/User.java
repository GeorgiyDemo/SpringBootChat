package com.demka.demkaserver.entities;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Пользователь чата.
 */
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "Users")
public class User implements Timestamped {

    @Id
    private String id;

    @Indexed
    private String name;

    @Indexed(unique = true)
    private String login;

    /** BCrypt-хеш пароля. У старых пользователей может лежать SHA-256. */
    private String password;

    /** Постоянный API-ключ, он же Bearer-токен. */
    @Indexed(unique = true)
    private String key;

    @Field("key_expires_at")
    private Long keyExpiresAt;

    @Indexed(unique = true, sparse = true)
    @Field("refresh_token_hash")
    private String refreshTokenHash;

    @Field("refresh_expires_at")
    private Long refreshExpiresAt;

    /** BCrypt-хеш мастер-ключа. У старых пользователей может лежать открытый текст. */
    @Field("master_key")
    private String masterKey;

    @Indexed
    @Field("time_created")
    private Long timeCreated;

    @Override
    public String toString() {
        return "User{id='" + id + "', name='" + name + "', login='" + login + "', timeCreated=" + timeCreated + '}';
    }
}
