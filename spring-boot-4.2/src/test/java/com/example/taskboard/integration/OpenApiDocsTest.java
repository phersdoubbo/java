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
 * The generated OpenAPI document and the Swagger UI that reads it.
 *
 * <p>The document is generated from the controllers, so these tests fail if a path is
 * renamed or a controller stops being scanned — the doc cannot silently drift.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
class OpenApiDocsTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    void apiDocs_describeTheTaskEndpoints() {
        ResponseEntity<String> response = http.getForEntity("/v3/api-docs", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        DocumentContext json = JsonPath.parse(response.getBody());
        assertThat(json.read("$.openapi", String.class)).startsWith("3.");
        assertThat(json.read("$.info.title", String.class)).isEqualTo("Task Board API");

        Map<String, Object> paths = json.read("$.paths", Map.class);
        assertThat(paths).containsKeys("/api/tasks", "/api/tasks/{id}", "/api/hello");
        assertThat(paths).containsKey("/api/tasks/{id}/complete");
    }

    @Test
    void swaggerUi_isServed() {
        ResponseEntity<String> response = http.getForEntity("/swagger-ui/index.html", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
