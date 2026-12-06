package com.example.taskboard.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class DiAndEventsTest {

    @Autowired
    private TaskService taskService;

    @Autowired
    private TaskTitleNormalizer primaryNormalizer;

    @Autowired
    @Qualifier("upper")
    private TaskTitleNormalizer upperNormalizer;

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TaskCompletedEventListener listener;

    @Test
    void taskService_injectsPrimaryImplementation() {
        assertInstanceOf(DefaultTaskService.class, taskService);
    }

    @Test
    void primaryVsQualifier_normalizersDiffer() {
        assertEquals("hello", primaryNormalizer.normalize("  hello  "));
        assertEquals("HELLO", upperNormalizer.normalize("  hello  "));
        assertInstanceOf(TrimTitleNormalizer.class, primaryNormalizer);
        assertInstanceOf(UpperCaseTitleNormalizer.class, upperNormalizer);
    }

    @Test
    void applicationEvent_reachesListener() {
        int before = listener.getEventsSeen();
        events.publishEvent(new TaskCompletedEvent(42L, "demo"));
        assertTrue(listener.getEventsSeen() > before);
    }
}
