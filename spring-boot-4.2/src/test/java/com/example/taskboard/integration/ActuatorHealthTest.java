package com.example.taskboard.integration;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The health endpoint a load balancer or a human checks first.
 *
 * <p>The {@code test} profile has Kafka off and Redis excluded, so the only contributor
 * expected here is {@code db}; the Kafka component is covered by
 * {@code KafkaHealthIndicatorTest} and its absence by the second test below.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
class ActuatorHealthTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    void health_reportsUpWithDatabaseComponent() {
        ResponseEntity<String> response = http.getForEntity("/actuator/health", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        DocumentContext json = JsonPath.parse(response.getBody());
        assertThat(json.read("$.status", String.class)).isEqualTo("UP");

        Map<String, Object> components = json.read("$.components", Map.class);
        assertThat(components).containsKey("db");
        assertThat(json.read("$.components.db.status", String.class)).isEqualTo("UP");
    }

    @Test
    void health_hasNoKafkaComponentWhileKafkaIsDisabled() {
        DocumentContext json = JsonPath.parse(http.getForEntity("/actuator/health", String.class).getBody());

        Map<String, Object> components = json.read("$.components", Map.class);
        assertThat(components).doesNotContainKey("kafka");
    }
}
