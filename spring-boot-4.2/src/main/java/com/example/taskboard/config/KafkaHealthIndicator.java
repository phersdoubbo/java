package com.example.taskboard.config;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Kafka shows up in {@code /actuator/health} as a {@code kafka} component.
 *
 * <p>Only registered when {@code taskboard.kafka.enabled=true}, so an app that was never
 * given a broker does not advertise a component it cannot reach.
 *
 * <p>The check is a cluster-id lookup with a short timeout (see
 * {@link KafkaConfig#adminClient}); it must never make the health endpoint hang the way a
 * default 60-second produce would.
 */
@Component
@ConditionalOnProperty(prefix = "taskboard.kafka", name = "enabled", havingValue = "true")
public class KafkaHealthIndicator implements HealthIndicator {

    /**
     * The only thing this class needs from Kafka: the cluster id.
     *
     * <p>An interface, not {@code Admin}, because Mockito cannot instrument Kafka's
     * result classes on JDK 25 — and because a probe this small is trivially testable.
     */
    @FunctionalInterface
    public interface ClusterProbe {

        /** @return the broker's cluster id · throws when the cluster is unreachable */
        String clusterId() throws Exception;
    }

    private final ClusterProbe probe;

    public KafkaHealthIndicator(ClusterProbe probe) {
        this.probe = probe;
    }

    @Override
    public Health health() {
        try {
            return Health.up().withDetail("clusterId", probe.clusterId()).build();
        } catch (Exception ex) {
            // Connectivity problems are ordinary here: report DOWN with the reason rather
            // than letting the exception escape and 500 the whole health endpoint.
            return Health.down()
                    .withDetail("error", ex.getClass().getSimpleName() + ": " + ex.getMessage())
                    .build();
        }
    }
}
