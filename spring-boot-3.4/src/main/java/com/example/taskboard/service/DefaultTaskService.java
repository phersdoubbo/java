package com.example.taskboard.service;

import com.example.taskboard.config.RedisCacheConfig;
import com.example.taskboard.domain.DuplicateTaskTitleException;
import com.example.taskboard.domain.InvalidTaskException;
import com.example.taskboard.domain.TaskNotFoundException;
import com.example.taskboard.domain.TaskStatus;
import com.example.taskboard.messaging.TaskEventPublisher;
import com.example.taskboard.persistence.TaskEntity;
import com.example.taskboard.persistence.TaskJpaRepository;
import com.example.taskboard.web.dto.CreateTaskRequest;
import com.example.taskboard.web.dto.TaskResponse;
import com.example.taskboard.web.dto.UpdateTaskRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * JPA-backed task service, with Spring Cache on get-by-id.
 *
 * <p>Cache name {@code tasks}, key = task id: a second {@code get(id)} is served from the
 * cache instead of the database (see {@code TaskCacheTest}).
 */
@Service
@Primary
@Transactional
public class DefaultTaskService implements TaskService {

    private static final Logger log = LoggerFactory.getLogger(DefaultTaskService.class);

    /** Same name used for simple cache and Redis ({@link RedisCacheConfig#TASKS_CACHE}). */
    public static final String TASKS_CACHE = "tasks";

    private final TaskJpaRepository tasks;
    private final TaskTitleNormalizer titleNormalizer;
    private final ApplicationEventPublisher events;
    private final TaskEventPublisher outbound;

    public DefaultTaskService(
            TaskJpaRepository tasks,
            TaskTitleNormalizer titleNormalizer,
            ApplicationEventPublisher events,
            TaskEventPublisher outbound) {
        this.tasks = tasks;
        this.titleNormalizer = titleNormalizer;
        this.events = events;
        this.outbound = outbound;
    }

    @Override
    @CachePut(cacheNames = TASKS_CACHE, key = "#result.id")
    public TaskResponse create(CreateTaskRequest request) {
        String title = titleNormalizer.normalize(request.title());
        // A repeated title returns the task that already has it instead of a 400. A
        // retried or re-run client then gets a usable id, rather than failing and
        // leaving its later steps without one.
        return tasks.findByTitleIgnoreCase(title)
                .map(TaskResponse::from)
                .orElseGet(() -> {
                    TaskResponse created = TaskResponse.from(tasks.save(new TaskEntity(title, request.description())));
                    // Only a real creation is published; reusing an existing task must not
                    // look like a second creation to Kafka consumers.
                    outbound.taskCreated(created);
                    return created;
                });
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TaskResponse> list(TaskStatus status, Pageable pageable) {
        Page<TaskEntity> page = status == null
                ? tasks.findAll(pageable)
                : tasks.findByStatus(status, pageable);
        return page.map(TaskResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = TASKS_CACHE, key = "#id")
    public TaskResponse get(long id) {
        log.info("Cache miss (or first load) for task id={} — loading from DB", id);
        return TaskResponse.from(require(id));
    }

    @Override
    @CachePut(cacheNames = TASKS_CACHE, key = "#id")
    public TaskResponse update(long id, UpdateTaskRequest request) {
        TaskEntity entity = require(id);
        String title = titleNormalizer.normalize(request.title());
        if (tasks.existsByTitleIgnoreCaseAndIdNot(title, id)) {
            throw new DuplicateTaskTitleException(title);
        }
        entity.updateDetails(title, request.description());
        return TaskResponse.from(entity);
    }

    @Override
    @CachePut(cacheNames = TASKS_CACHE, key = "#id")
    public TaskResponse complete(long id) {
        TaskEntity entity = require(id);
        entity.complete();
        TaskResponse response = TaskResponse.from(entity);
        events.publishEvent(new TaskCompletedEvent(entity.getId(), entity.getTitle()));
        // The same fact leaves the process for other services. Published inside the
        // transaction: a later rollback would leave a stale event downstream (an outbox is
        // the fix if that ever matters).
        outbound.taskCompleted(response);
        return response;
    }

    @Override
    @CacheEvict(cacheNames = TASKS_CACHE, key = "#id")
    public void delete(long id) {
        if (!tasks.existsById(id)) {
            throw new TaskNotFoundException(id);
        }
        tasks.deleteById(id);
    }

    private TaskEntity require(long id) {
        return tasks.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }
}
