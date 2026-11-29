package com.demka.demkaserver.repos;

import com.demka.demkaserver.entities.DeletedMessage;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;

/**
 * Репозиторий tombstone-записей удалённых сообщений.
 */
public interface DeletedMessageRepository extends MongoRepository<DeletedMessage, String> {

    List<DeletedMessage> findByRoomIdInAndDeletedAtGreaterThan(Collection<String> roomIds, long deletedAt);
}
