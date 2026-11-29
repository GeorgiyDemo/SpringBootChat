package com.demka.demkaserver.security;

import com.demka.demkaserver.errors.ApiException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthRateLimiterTest {

    @Test
    void blocksAfterTwentyAttempts() {
        Clock clock = Clock.fixed(Instant.ofEpochMilli(1_700_000_000_000L), ZoneOffset.UTC);
        AuthRateLimiter limiter = new AuthRateLimiter(clock);

        for (int attempt = 0; attempt < 20; attempt++) {
            limiter.check("127.0.0.1:login");
        }

        assertThatThrownBy(() -> limiter.check("127.0.0.1:login"))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("RATE_LIMITED");
    }

    @Test
    void resetsAfterWindow() {
        AtomicLong now = new AtomicLong(1_700_000_000_000L);
        Clock clock = new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return Instant.ofEpochMilli(now.get());
            }
        };
        AuthRateLimiter limiter = new AuthRateLimiter(clock);

        for (int attempt = 0; attempt < 20; attempt++) {
            limiter.check("127.0.0.1:login");
        }
        now.addAndGet(Duration.ofMinutes(5).toMillis());

        assertThatCode(() -> limiter.check("127.0.0.1:login")).doesNotThrowAnyException();
    }
}
