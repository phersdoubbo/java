package com.example.taskboard.web.dto;

import jakarta.validation.constraints.NotBlank;

/** Request DTO for PUT /api/tasks/{id}. */
public record UpdateTaskRequest(
        @NotBlank(message = "title must not be blank")
        String title,
        String description
) {
}
