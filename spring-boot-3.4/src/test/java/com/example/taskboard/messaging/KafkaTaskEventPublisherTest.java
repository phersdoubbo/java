package com.example.taskboard.messaging;

import com.example.taskboard.domain.TaskStatus;
import com.example.taskboard.web.dto.TaskResponse;
import org.apache.kafka.common.KafkaException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaOperations;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Producer unit test: what is sent, under which key, and that a broker problem cannot
 * bubble up into the HTTP request.
 */
class KafkaTaskEventPublisherTest {

    private static final String TOPIC = "taskboard.task-events";

    // An interface, so Mockito needs no class instrumentation (which Byte Buddy cannot
    // do on the JDK 25 this machine runs tests with).
    @SuppressWarnings("unchecked")
    private final KafkaOperations<String, TaskEventMessage> kafka = mock(KafkaOperations.class);

    private final KafkaTaskEventPublisher publisher = new KafkaTaskEventPublisher(kafka, TOPIC);

    private static TaskResponse task(long id, String title, TaskStatus status) {
        return new TaskResponse(id, title, "demo", status);
    }

    @Test
    void taskCreated_sendsEventKeyedByTaskId() {
        when(kafka.send(anyString(), anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));

        publisher.taskCreated(task(7, "Kafka me", TaskStatus.TODO));

        ArgumentCaptor<TaskEventMessage> sent = ArgumentCaptor.forClass(TaskEventMessage.class);
        verify(kafka).send(eq(TOPIC), eq("7"), sent.capture());
        assertEquals(TaskEventMessage.CREATED, sent.getValue().eventType());
        assertEquals(7L, sent.getValue().taskId());
        assertEquals("Kafka me", sent.getValue().title());
        assertEquals(TaskStatus.TODO, sent.getValue().status());
        assertNotNull(sent.getValue().occurredAt());
    }

    @Test
    void taskCompleted_sendsDoneStatus() {
        when(kafka.send(anyString(), anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));

        publisher.taskCompleted(task(9, "Finished", TaskStatus.DONE));

        ArgumentCaptor<TaskEventMessage> sent = ArgumentCaptor.forClass(TaskEventMessage.class);
        verify(kafka).send(eq(TOPIC), eq("9"), sent.capture());
        assertEquals(TaskEventMessage.COMPLETED, sent.getValue().eventType());
        assertEquals(TaskStatus.DONE, sent.getValue().status());
    }

    @Test
    void brokerFailure_isLoggedAndNotThrown() {
        when(kafka.send(anyString(), anyString(), any())).thenThrow(new KafkaException("broker down"));

        assertDoesNotThrow(() -> publisher.taskCompleted(task(11, "Resilient", TaskStatus.DONE)));
    }
}
