package com.example.taskboard.messaging;

import com.example.taskboard.domain.TaskStatus;

import java.time.Instant;

/**
 * Event payload published to Kafka.
 *
 * <p>Flat and self-describing on purpose: a consumer in another service sees the event
 * type without having to unwrap an envelope, and {@code occurredAt} lets it order
 * events without trusting the broker's timestamp (which is set on produce, not on the
 * change itself).
 */
public record TaskEventMessage(
        String eventType,
        long taskId,
        String title,
        TaskStatus status,
        Instant occurredAt) {

    public static final String CREATED = "TaskCreated";
    public static final String COMPLETED = "TaskCompleted";

    public static TaskEventMessage created(long taskId, String title) {
        return new TaskEventMessage(CREATED, taskId, title, TaskStatus.TODO, Instant.now());
    }

    public static TaskEventMessage completed(long taskId, String title) {
        return new TaskEventMessage(COMPLETED, taskId, title, TaskStatus.DONE, Instant.now());
    }
}
