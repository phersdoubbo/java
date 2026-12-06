package com.example.taskboard.web.dto;

import com.example.taskboard.domain.Task;
import com.example.taskboard.domain.TaskStatus;
import com.example.taskboard.persistence.TaskEntity;

/**
 * Response DTO — shape returned to clients (do not expose entity/domain directly).
 */
public record TaskResponse(
        long id,
        String title,
        String description,
        TaskStatus status
) {
    public static TaskResponse from(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus());
    }

    public static TaskResponse from(TaskEntity entity) {
        return new TaskResponse(
                entity.getId(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getStatus());
    }
}
