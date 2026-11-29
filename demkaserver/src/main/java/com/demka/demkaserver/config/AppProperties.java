package com.demka.demkaserver.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

/**
 * Настройки приложения, которые можно переопределить через переменные окружения.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Cors cors = new Cors();
    private LongPoll longPoll = new LongPoll();

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173", "http://127.0.0.1:5173");
    }

    @Getter
    @Setter
    public static class LongPoll {
        private Duration timeout = Duration.ofSeconds(25);
        private Duration interval = Duration.ofMillis(700);
    }
}
