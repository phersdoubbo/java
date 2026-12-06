package com.example.taskboard.service;

import com.example.taskboard.domain.TaskStatus;
import com.example.taskboard.web.dto.CreateTaskRequest;
import com.example.taskboard.web.dto.TaskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Service against real JPA/H2 (profile {@code test}).
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DefaultTaskServiceTest {

    @Autowired
    private TaskService taskService;

    @Autowired
    private TaskCompletedEventListener listener;

    @Test
    void create_normalizesTitleViaPrimaryNormalizer() {
        TaskResponse response = taskService.create(new CreateTaskRequest("  Trimmed  ", "d"));

        assertEquals("Trimmed", response.title());
        assertEquals(TaskStatus.TODO, response.status());
    }

    @Test
    void complete_publishesTaskCompletedEvent() {
        int before = listener.getEventsSeen();
        TaskResponse created = taskService.create(new CreateTaskRequest("Done soon", null));

        taskService.complete(created.id());

        assertEquals(before + 1, listener.getEventsSeen());
    }
}
