package com.demka.demkaserver.services;

import com.demka.demkaserver.utils.TimeUtil;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

/**
 * Глобальный монотонный счётчик для времени сообщений и tombstone-записей.
 *
 * <p>Wall-clock времени недостаточно: два сообщения могут попасть в одну
 * миллисекунду, а после рестарта/на нескольких инстансах метки могут совпасть.
 * Курсор long polling должен быть строго уникальным, поэтому значение хранится
 * в MongoDB и увеличивается атомарно.</p>
 */
@Component
@RequiredArgsConstructor
public class MessageClock implements InitializingBean {

    private static final String COUNTER_ID = "messages";

    private final MongoTemplate mongoTemplate;

    @Override
    public void afterPropertiesSet() {
        mongoTemplate.upsert(
                Query.query(Criteria.where("_id").is(COUNTER_ID)),
                new Update().max("value", System.currentTimeMillis()),
                "Counters"
        );
    }

    public long next() {
        Document counter = mongoTemplate.findAndModify(
                Query.query(Criteria.where("_id").is(COUNTER_ID)),
                new Update().inc("value", 1),
                FindAndModifyOptions.options().returnNew(true).upsert(true),
                Document.class,
                "Counters"
        );

        if (counter == null || !(counter.get("value") instanceof Number value)) {
            return TimeUtil.uniqueNow();
        }
        return value.longValue();
    }
}
