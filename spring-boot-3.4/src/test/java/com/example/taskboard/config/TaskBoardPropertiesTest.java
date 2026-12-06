package com.example.taskboard.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The {@code test} profile overrides the bound configuration without any code change.
 */
@SpringBootTest
@ActiveProfiles("test")
class TaskBoardPropertiesTest {

    @Autowired
    private TaskBoardProperties properties;

    @Test
    void testProfile_overridesGreeting() {
        assertEquals("Task Board (test profile)", properties.getGreeting());
    }
}
