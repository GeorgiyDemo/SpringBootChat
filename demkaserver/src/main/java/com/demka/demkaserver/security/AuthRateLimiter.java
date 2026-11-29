package com.demka.demkaserver.security;

import com.demka.demkaserver.errors.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Простой in-memory rate limiter для auth-эндпоинтов.
 * В одном инстансе ограничивает перебор пароля/мастер-ключа и регистрацию.
 */
@Component
public class AuthRateLimiter {

    private static final int MAX_ATTEMPTS = 20;
    private static final long WINDOW_MILLIS = Duration.ofMinutes(5).toMillis();
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Clock clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public AuthRateLimiter() {
        this(Clock.systemUTC());
    }

    AuthRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public void check(String key) {
        long now = clock.millis();
        Window window = windows.compute(key, (ignored, previous) -> {
            if (previous == null || now - previous.start() >= WINDOW_MILLIS) {
                return new Window(now, 1);
            }
            return new Window(previous.start(), previous.count() + 1);
        });

        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.entrySet().removeIf(entry -> now - entry.getValue().start() >= WINDOW_MILLIS);
        }

        if (window.count() > MAX_ATTEMPTS) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "RATE_LIMITED",
                    "Слишком много попыток. Попробуйте позже"
            );
        }
    }

    private record Window(long start, int count) {
    }
}
