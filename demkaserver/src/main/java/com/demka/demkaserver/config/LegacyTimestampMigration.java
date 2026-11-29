package com.demka.demkaserver.config;

import com.demka.demkaserver.entities.Message;
import com.demka.demkaserver.entities.Room;
import com.demka.demkaserver.entities.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.BulkOperations.BulkMode;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.AggregationUpdate;
import org.springframework.data.mongodb.core.aggregation.ArithmeticOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Одноразовая миграция старых данных: раньше время хранилось в секундах,
 * теперь — в миллисекундах. Обновляются только поля времени, без перезаписи
 * документов целиком. Выполняется до открытия HTTP-трафика.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LegacyTimestampMigration implements InitializingBean {

    private static final long MILLIS_THRESHOLD = 100_000_000_000L;

    private final MongoTemplate mongoTemplate;

    @Override
    public void afterPropertiesSet() {
        migrateSimple(User.class, "Users");
        migrateSimple(Room.class, "Rooms");
        migrateMessages();
        backfillLastMessages();
    }

    private <T> void migrateSimple(Class<T> type, String collection) {
        Query query = new Query(Criteria.where("time_created").lt(MILLIS_THRESHOLD));
        AggregationUpdate update = AggregationUpdate.update()
                .set("time_created")
                .toValue(ArithmeticOperators.Multiply.valueOf("$time_created").multiplyBy(1000));

        long modified = mongoTemplate.updateMulti(query, update, collection).getModifiedCount();
        if (modified > 0) {
            log.info("Переведено в миллисекунды {} документов в коллекции {}", modified, collection);
        }
    }

    /**
     * Старые секунды могут давать одинаковые миллисекунды. Для сообщений
     * дополнительно разводим такие метки на 1 мс, чтобы курсор long polling
     * не терял события.
     */
    private void migrateMessages() {
        Query query = new Query(Criteria.where("time_created").lt(MILLIS_THRESHOLD));
        List<Message> messages = mongoTemplate.find(query, Message.class, "Messages");
        if (messages.isEmpty()) {
            return;
        }

        messages.sort(Comparator.comparing(
                Message::getTimeCreated,
                Comparator.nullsLast(Long::compareTo)
        ));

        BulkOperations bulk = mongoTemplate.bulkOps(BulkMode.UNORDERED, "Messages");
        long previous = 0;
        int updated = 0;

        for (Message message : messages) {
            if (message.getTimeCreated() == null || message.getId() == null) {
                continue;
            }

            long timestamp = message.getTimeCreated() * 1000L;
            if (timestamp <= previous) {
                timestamp = previous + 1;
            }
            previous = timestamp;

            bulk.updateOne(
                    Query.query(Criteria.where("_id").is(message.getId())),
                    new Update().set("time_created", timestamp)
            );
            updated++;
        }

        if (updated > 0) {
            bulk.execute();
            log.info("Переведено в миллисекунды {} сообщений", updated);
        }
    }

    private void backfillLastMessages() {
        Query roomsQuery = new Query(Criteria.where("last_message_at").is(null));
        List<Room> rooms = mongoTemplate.find(roomsQuery, Room.class, "Rooms");
        int updated = 0;

        for (Room room : rooms) {
            Query lastMessageQuery = new Query(Criteria.where("room_id").is(room.getId()))
                    .with(Sort.by(Sort.Direction.DESC, "time_created"))
                    .limit(1);
            Message lastMessage = mongoTemplate.findOne(lastMessageQuery, Message.class, "Messages");
            if (lastMessage == null) {
                continue;
            }

            mongoTemplate.updateFirst(
                    Query.query(Criteria.where("_id").is(room.getId())),
                    new Update()
                            .set("last_message_at", lastMessage.getTimeCreated())
                            .set("last_message_text", lastMessage.getText())
                            .set("last_message_user_name", lastMessage.getUserName()),
                    "Rooms"
            );
            updated++;
        }

        if (updated > 0) {
            log.info("Заполнено последнее сообщение для {} комнат", updated);
        }
    }
}
