package com.example.taskboard.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Consumer side: logs the notification a downstream service would send.
 *
 * <p>Own consumer group, so it sees every event independently of any future real
 * consumer. Counters are exposed for tests; a real notification service would replace
 * them with a side effect that is safe to repeat, because at-least-once delivery means
 * this method can run twice for the same event.
 */
@Component
@ConditionalOnProperty(prefix = "taskboard.kafka", name = "enabled", havingValue = "true")
public class TaskEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(TaskEventConsumer.class);

    private final AtomicInteger received = new AtomicInteger();
    private final AtomicInteger createdSeen = new AtomicInteger();
    private final AtomicInteger completedSeen = new AtomicInteger();

    @KafkaListener(
            topics = "${taskboard.kafka.topic:taskboard.task-events}",
            groupId = "${taskboard.kafka.group-id:taskboard-events-logger}")
    public void onTaskEvent(TaskEventMessage message) {
        received.incrementAndGet();
        switch (message.eventType()) {
            case TaskEventMessage.CREATED -> {
                createdSeen.incrementAndGet();
                log.info("Notification: task {} created (\"{}\")", message.taskId(), message.title());
            }
            case TaskEventMessage.COMPLETED -> {
                completedSeen.incrementAndGet();
                log.info("Notification: task {} completed (\"{}\")", message.taskId(), message.title());
            }
            default -> log.warn("Unknown task event type: {}", message.eventType());
        }
    }

    public int getReceived() {
        return received.get();
    }

    public int getCreatedSeen() {
        return createdSeen.get();
    }

    public int getCompletedSeen() {
        return completedSeen.get();
    }
}
