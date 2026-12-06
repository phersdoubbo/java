package com.example.taskboard.service;

import com.example.taskboard.domain.TaskStatus;
import com.example.taskboard.web.dto.CreateTaskRequest;
import com.example.taskboard.web.dto.TaskResponse;
import com.example.taskboard.web.dto.UpdateTaskRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Task use cases. Controllers depend on this contract; Spring injects the
 * {@code @Primary} implementation.
 */
public interface TaskService {

    TaskResponse create(CreateTaskRequest request);

    Page<TaskResponse> list(TaskStatus status, Pageable pageable);

    TaskResponse get(long id);

    TaskResponse update(long id, UpdateTaskRequest request);

    TaskResponse complete(long id);

    void delete(long id);
}
