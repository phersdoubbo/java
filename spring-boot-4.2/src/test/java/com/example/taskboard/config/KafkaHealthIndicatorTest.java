package com.example.taskboard.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The Kafka health check, without a broker.
 *
 * <p>Probing Kafka goes through {@link KafkaHealthIndicator.ClusterProbe}, an interface,
 * so this test mocks the interface only: Mockito cannot instrument classes on JDK 25, and
 * {@code DescribeClusterResult} is one.
 */
class KafkaHealthIndicatorTest {

    @Test
    void brokerReachable_isUpWithClusterId() throws Exception {
        KafkaHealthIndicator.ClusterProbe probe = mock(KafkaHealthIndicator.ClusterProbe.class);
        when(probe.clusterId()).thenReturn("aqGtRu4eTnqp_sTDUELf2A");

        Health health = new KafkaHealthIndicator(probe).health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsEntry("clusterId", "aqGtRu4eTnqp_sTDUELf2A");
    }

    @Test
    void brokerUnreachable_isDownAndDoesNotThrow() throws Exception {
        KafkaHealthIndicator.ClusterProbe probe = mock(KafkaHealthIndicator.ClusterProbe.class);
        when(probe.clusterId()).thenThrow(new java.util.concurrent.TimeoutException("no broker in 2s"));

        KafkaHealthIndicator indicator = new KafkaHealthIndicator(probe);

        assertThatCode(indicator::health).doesNotThrowAnyException();
        Health health = indicator.health();
        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("error", "TimeoutException: no broker in 2s");
    }
}
