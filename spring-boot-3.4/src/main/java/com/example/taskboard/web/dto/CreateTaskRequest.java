package com.example.taskboard.web.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO — what the API accepts on create.
 * Keep validation on the DTO; domain still guards invariants.
 */
public record CreateTaskRequest(
        @NotBlank(message = "title must not be blank")
        String title,
        String description
) {
}
