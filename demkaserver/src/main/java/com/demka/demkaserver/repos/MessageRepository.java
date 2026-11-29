package com.demka.demkaserver.repos;

import com.demka.demkaserver.entities.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Репозиторий сообщений.
 */
public interface MessageRepository extends MongoRepository<Message, String> {

    List<Message> findByRoomIdOrderByTimeCreatedDesc(String roomId, Pageable pageable);

    List<Message> findByRoomIdAndTimeCreatedLessThanEqualOrderByTimeCreatedDesc(
            String roomId,
            long before,
            Pageable pageable
    );

    Optional<Message> findFirstByRoomIdOrderByTimeCreatedDesc(String roomId);

    List<Message> findByRoomIdInAndTimeCreatedGreaterThanOrderByTimeCreatedAsc(
            Collection<String> roomIds,
            long timeCreated,
            Pageable pageable
    );

    long deleteByRoomId(String roomId);
}
