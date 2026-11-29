package com.demka.demkaserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Точка входа SpringBootChat API.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class DemkaserverApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemkaserverApplication.class, args);
    }
}
