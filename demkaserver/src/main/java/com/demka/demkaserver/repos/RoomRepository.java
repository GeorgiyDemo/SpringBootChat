package com.demka.demkaserver.repos;

import com.demka.demkaserver.entities.Room;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

import java.util.List;

/**
 * Репозиторий чат-комнат.
 */
public interface RoomRepository extends MongoRepository<Room, String> {

    List<Room> findByUsersContainingOrderByTimeCreatedDesc(String userId);

    @Query("{ '_id' : ?0 }")
    @Update("{ '$addToSet' : { 'users' : ?1 } }")
    void addUser(String roomId, String userId);

    @Query("{ '_id' : ?0 }")
    @Update("{ '$pull' : { 'users' : ?1 } }")
    void removeUser(String roomId, String userId);

    /**
     * Обновляет только денормализованные поля последнего сообщения,
     * не перезаписывая список участников и остальные поля комнаты.
     * Более старое сообщение не может откатить превью назад.
     */
    @Query("{ '_id' : ?0, 'last_message_at' : { '$not' : { '$gt' : ?1 } } }")
    @Update("{ '$set' : { 'last_message_at' : ?1, 'last_message_text' : ?2, 'last_message_user_name' : ?3 } }")
    void updateLastMessage(String roomId, Long lastMessageAt, String lastMessageText, String lastMessageUserName);

    @Query("{ '_id' : ?0, 'last_message_at' : ?1 }")
    @Update("{ '$set' : { 'last_message_at' : null, 'last_message_text' : null, 'last_message_user_name' : null } }")
    void clearLastMessage(String roomId, Long lastMessageAt);
}
