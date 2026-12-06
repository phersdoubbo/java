package com.example.taskboard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Application entry point.
 *
 * <p>Default profile → hosted Postgres/Redis (credentials from environment variables):
 * {@code ./mvnw spring-boot:run}; offline H2: {@code SPRING_PROFILES_ACTIVE=local
 * ./mvnw spring-boot:run}.
 */
@SpringBootApplication
public class Main {

    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }
}
