package com.example.taskboard.messaging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Consumer unit test. No broker: the listener method is called directly, so the counting
 * and notification logic is covered without a container.
 */
class TaskEventConsumerTest {

    private final TaskEventConsumer consumer = new TaskEventConsumer();

    @Test
    void countsEventsPerType() {
        consumer.onTaskEvent(TaskEventMessage.created(1, "a"));
        consumer.onTaskEvent(TaskEventMessage.completed(1, "a"));
        consumer.onTaskEvent(TaskEventMessage.created(2, "b"));

        assertEquals(3, consumer.getReceived());
        assertEquals(2, consumer.getCreatedSeen());
        assertEquals(1, consumer.getCompletedSeen());
    }

    @Test
    void unknownEventType_isStillAcknowledged() {
        consumer.onTaskEvent(new TaskEventMessage("TaskArchived", 3, "c",
                com.example.taskboard.domain.TaskStatus.DONE, java.time.Instant.now()));

        // Counted as received so a future event type does not stall the partition.
        assertEquals(1, consumer.getReceived());
        assertEquals(0, consumer.getCreatedSeen());
        assertEquals(0, consumer.getCompletedSeen());
    }
}
