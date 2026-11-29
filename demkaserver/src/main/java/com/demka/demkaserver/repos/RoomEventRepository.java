package com.demka.demkaserver.repos;

import com.demka.demkaserver.entities.RoomEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * Репозиторий событий комнат.
 */
public interface RoomEventRepository extends MongoRepository<RoomEvent, String> {

    List<RoomEvent> findByUserIdAndCreatedAtGreaterThanOrderByCreatedAtAsc(
            String userId,
            long createdAt,
            Pageable pageable
    );
}
