package com.example.taskboard.service;

import com.example.taskboard.messaging.TaskEventPublisher;
import com.example.taskboard.web.dto.CreateTaskRequest;
import com.example.taskboard.web.dto.TaskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * The service emits outbound events, proven under the {@code test} profile.
 *
 * <p>Kafka is disabled there, so the replaced bean is
 * {@link com.example.taskboard.messaging.NoopTaskEventPublisher}: this test covers the
 * service's decision to publish, while {@code KafkaTaskEventPublisherTest} covers how.
 * A mock (not a spy) is used because Mockito cannot instrument classes on JDK 25.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TaskEventPublishingTest {

    @Autowired
    private TaskService taskService;

    @MockitoBean
    private TaskEventPublisher eventPublisher;

    @Test
    void create_publishesTaskCreated() {
        TaskResponse created = taskService.create(new CreateTaskRequest("Kafka me", "d"));

        verify(eventPublisher).taskCreated(created);
    }

    @Test
    void repeatedTitle_publishesTaskCreatedOnlyOnce() {
        TaskResponse first = taskService.create(new CreateTaskRequest("Same title", null));
        TaskResponse second = taskService.create(new CreateTaskRequest("Same title", null));

        // Reuse is not a creation: downstream consumers must not see a second event.
        verify(eventPublisher, times(1)).taskCreated(any());
        org.junit.jupiter.api.Assertions.assertEquals(first.id(), second.id());
    }

    @Test
    void complete_publishesTaskCompleted() {
        TaskResponse created = taskService.create(new CreateTaskRequest("Kafka done", null));

        TaskResponse completed = taskService.complete(created.id());

        verify(eventPublisher).taskCompleted(completed);
    }
}
