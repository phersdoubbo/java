package com.example.taskboard.config;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Kafka wiring, enabled only when {@code taskboard.kafka.enabled=true}.
 *
 * <p>{@code @EnableKafka} is what starts listener containers; leaving the whole config
 * off when Kafka is disabled keeps tests and offline profiles free of broker connections.
 */
@Configuration
@EnableKafka
@ConditionalOnProperty(prefix = "taskboard.kafka", name = "enabled", havingValue = "true")
public class KafkaConfig {

    /**
     * Created on startup if the broker allows it, so the topic exists before the first
     * send. If an ACL forbids it, KafkaAdmin logs and startup continues.
     */
    @Bean
    NewTopic taskEventsTopic(
            @Value("${taskboard.kafka.topic:taskboard.task-events}") String topic,
            @Value("${taskboard.kafka.partitions:3}") int partitions) {
        return TopicBuilder.name(topic)
                .partitions(partitions)
                .replicas(1)
                .build();
    }

    @Bean
    NewTopic taskEventsDeadLetterTopic(
            @Value("${taskboard.kafka.topic:taskboard.task-events}") String topic) {
        return TopicBuilder.name(topic + ".dlt")
                .partitions(1)
                .replicas(1)
                .build();
    }

    /**
     * The client the health check probes with.
     *
     * <p>Timeouts are overridden to a couple of seconds: the admin defaults are 30–60 s,
     * which would make {@code /actuator/health} hang instead of reporting DOWN. Creating
     * the client opens no connection, so a broker outage still lets the app start.
     */
    @Bean(destroyMethod = "close")
    Admin adminClient(
            KafkaAdmin kafkaAdmin,
            @Value("${taskboard.kafka.health-timeout-ms:2000}") long timeoutMs) {
        Map<String, Object> properties = new HashMap<>(kafkaAdmin.getConfigurationProperties());
        properties.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, (int) timeoutMs);
        properties.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, (int) timeoutMs);
        return AdminClient.create(properties);
    }

    /** What {@link KafkaHealthIndicator} calls: describe the cluster, bounded by the timeout. */
    @Bean
    KafkaHealthIndicator.ClusterProbe kafkaClusterProbe(
            Admin adminClient,
            @Value("${taskboard.kafka.health-timeout-ms:2000}") long timeoutMs) {
        return () -> adminClient.describeCluster()
                .clusterId()
                .get(timeoutMs, TimeUnit.MILLISECONDS);
    }

    /**
     * Retry twice with a one-second pause, then publish the record to
     * {@code <topic>.dlt} instead of retrying forever and blocking the partition.
     * Poison payloads (bad JSON, unknown enum) are not retried at all: retrying a
     * deserialization error can never succeed.
     */
    @Bean
    CommonErrorHandler kafkaErrorHandler(
            KafkaTemplate<?, ?> kafka,
            @Value("${taskboard.kafka.topic:taskboard.task-events}") String topic) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafka,
                (record, ex) -> new TopicPartition(topic + ".dlt", -1));
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
        handler.addNotRetryableExceptions(
                org.springframework.kafka.support.serializer.DeserializationException.class,
                IllegalArgumentException.class);
        return handler;
    }
}
