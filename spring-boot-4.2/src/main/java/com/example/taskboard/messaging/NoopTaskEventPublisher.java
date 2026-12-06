package com.example.taskboard.messaging;

import com.example.taskboard.web.dto.TaskResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default publisher when Kafka is off ({@code taskboard.kafka.enabled=false}).
 *
 * <p>Exists so the service always has a publisher: tests, the {@code local} H2 profile
 * and the tester suite run with no broker, and nothing has to be null-checked in the
 * service.
 */
@Component
@ConditionalOnProperty(prefix = "taskboard.kafka", name = "enabled", havingValue = "false", matchIfMissing = true)
public class NoopTaskEventPublisher implements TaskEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(NoopTaskEventPublisher.class);

    @Override
    public void taskCreated(TaskResponse task) {
        log.debug("Kafka disabled — dropped TaskCreated for id={}", task.id());
    }

    @Override
    public void taskCompleted(TaskResponse task) {
        log.debug("Kafka disabled — dropped TaskCompleted for id={}", task.id());
    }
}
