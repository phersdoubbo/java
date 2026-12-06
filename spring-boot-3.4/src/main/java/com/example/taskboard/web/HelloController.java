package com.example.taskboard.web;

import com.example.taskboard.config.TaskBoardProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Hello endpoint.
 *
 * <p>Two ways to read configuration side by side: {@link TaskBoardProperties} for the
 * grouped {@code taskboard.*} block and {@code @Value} for a single property.
 */
@RestController
public class HelloController {

    private final TaskBoardProperties taskBoardProperties;
    private final String applicationName;

    public HelloController(
            TaskBoardProperties taskBoardProperties,
            @Value("${spring.application.name}") String applicationName) {
        this.taskBoardProperties = taskBoardProperties;
        this.applicationName = applicationName;
    }

    @GetMapping("/api/hello")
    public Map<String, Object> hello() {
        return Map.of(
                "message", taskBoardProperties.getGreeting(),
                "application", applicationName
        );
    }
}
