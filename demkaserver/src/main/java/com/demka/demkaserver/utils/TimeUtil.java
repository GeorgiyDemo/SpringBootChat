package com.demka.demkaserver.utils;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Время в UNIX-миллисекундах.
 */
public final class TimeUtil {

    private static final AtomicLong LAST_UNIQUE_TIMESTAMP = new AtomicLong();

    private TimeUtil() {
    }

    public static long now() {
        return Instant.now().toEpochMilli();
    }

    /**
     * Строго возрастающая метка времени в пределах JVM.
     * Нужна сообщениям и tombstone-записям, чтобы курсор long polling
     * не терял события, созданные в одну и ту же миллисекунду.
     */
    public static long uniqueNow() {
        return LAST_UNIQUE_TIMESTAMP.updateAndGet(previous ->
                Math.max(System.currentTimeMillis(), previous + 1)
        );
    }
}
