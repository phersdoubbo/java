package com.example.taskboard.messaging;

import com.example.taskboard.web.dto.TaskResponse;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.stereotype.Component;

/**
 * Producer side of the task events.
 *
 * <p>Keyed by task id: every event for one task lands in the same partition, so a
 * consumer group sees that task's events in order (a key is what buys ordering;
 * partitions alone give it only per-partition).
 *
 * <p>Publishing never fails the HTTP request. A broker outage is a WARN and a dropped
 * event, not a 500 on {@code POST /api/tasks} — availability of the API wins, and this
 * is the honest trade-off: no outbox yet, so delivery is at-most-once on a broker
 * failure.
 */
@Component
@ConditionalOnProperty(prefix = "taskboard.kafka", name = "enabled", havingValue = "true")
public class KafkaTaskEventPublisher implements TaskEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaTaskEventPublisher.class);

    // KafkaOperations, not KafkaTemplate: the publisher only sends. Depending on the
    // narrower interface keeps it testable without a Kafka context (and without mocking
    // a concrete Spring class).
    private final KafkaOperations<String, TaskEventMessage> kafka;
    private final String topic;

    public KafkaTaskEventPublisher(
            KafkaOperations<String, TaskEventMessage> kafka,
            @Value("${taskboard.kafka.topic:taskboard.task-events}") String topic) {
        this.kafka = kafka;
        this.topic = topic;
    }

    @Override
    public void taskCreated(TaskResponse task) {
        publish(TaskEventMessage.created(task.id(), task.title()));
    }

    @Override
    public void taskCompleted(TaskResponse task) {
        publish(TaskEventMessage.completed(task.id(), task.title()));
    }

    private void publish(TaskEventMessage message) {
        try {
            kafka.send(topic, Long.toString(message.taskId()), message)
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.warn("Kafka publish failed for {} id={}: {}",
                                    message.eventType(), message.taskId(), error.toString());
                        } else if (result != null && log.isDebugEnabled()) {
                            RecordMetadata meta = result.getRecordMetadata();
                            log.debug("Published {} id={} to {} partition={} offset={}",
                                    message.eventType(), message.taskId(),
                                    meta.topic(), meta.partition(), meta.offset());
                        }
                    });
        } catch (RuntimeException ex) {
            // Serialization or a closed producer — still must not break the request.
            log.warn("Kafka publish threw for {} id={}: {}",
                    message.eventType(), message.taskId(), ex.toString());
        }
    }
}
