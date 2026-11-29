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

import java.util.concurrent.atomic.AtomicLong;

/**
 * Глобальный монотонный счётчик для времени сообщений, tombstone-записей
 * и событий комнат.
 *
 * <p>Wall-clock времени недостаточно: два события могут попасть в одну
 * миллисекунду, а после рестарта/на нескольких инстансах метки могут совпасть.
 * Значение хранится в MongoDB и увеличивается атомарно. Периодически
 * синхронизируется с текущими часами, чтобы метки не отставали.</p>
 */
@Component
@RequiredArgsConstructor
public class MessageClock implements InitializingBean {

    private static final String COUNTER_ID = "messages";
    private static final long SYNC_INTERVAL_MILLIS = 1_000L;

    private final MongoTemplate mongoTemplate;
    private final AtomicLong lastSyncedAt = new AtomicLong();

    private Query counterQuery() {
        return Query.query(Criteria.where("_id").is(COUNTER_ID));
    }

    @Override
    public void afterPropertiesSet() {
        syncWithWallClock(System.currentTimeMillis());
    }

    public long next() {
        long now = System.currentTimeMillis();
        long lastSync = lastSyncedAt.get();
        if (now - lastSync >= SYNC_INTERVAL_MILLIS) {
            syncWithWallClock(now);
        }

        Document counter = mongoTemplate.findAndModify(
                counterQuery(),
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

    /**
     * Курсор, который гарантированно не больше следующего события.
     */
    public long current() {
        long now = System.currentTimeMillis();
        syncWithWallClock(now);
        Document counter = mongoTemplate.findOne(counterQuery(), Document.class, "Counters");
        if (counter == null || !(counter.get("value") instanceof Number value)) {
            return now;
        }
        return Math.max(value.longValue(), now);
    }

    private void syncWithWallClock(long now) {
        mongoTemplate.upsert(
                counterQuery(),
                new Update().max("value", now),
                "Counters"
        );
        lastSyncedAt.accumulateAndGet(now, Math::max);
    }
}
