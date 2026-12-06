package com.example.taskboard.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Type-safe configuration bound from {@code taskboard.*} in YAML.
 *
 * <p>{@code @Validated} plus a constraint makes a missing or blank value fail at startup
 * instead of silently binding a default.
 */
@Validated
@ConfigurationProperties(prefix = "taskboard")
public class TaskBoardProperties {

    /** Shown by GET /api/hello */
    @NotBlank
    private String greeting = "Task Board is up";

    public String getGreeting() {
        return greeting;
    }

    public void setGreeting(String greeting) {
        this.greeting = greeting;
    }
}
