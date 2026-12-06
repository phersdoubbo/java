package com.example.taskboard.messaging;

import com.example.taskboard.web.dto.TaskResponse;

/**
 * The seam between the service and the broker.
 *
 * <p>The service depends on this, never on {@code KafkaTemplate}, so tests and offline
 * profiles run with the no-op implementation and no broker.
 */
public interface TaskEventPublisher {

    /** A new task exists. */
    void taskCreated(TaskResponse task);

    /** A task moved to DONE. */
    void taskCompleted(TaskResponse task);
}
