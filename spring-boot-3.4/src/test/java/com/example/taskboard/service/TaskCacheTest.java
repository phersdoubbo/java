package com.example.taskboard.service;

import com.example.taskboard.persistence.TaskJpaRepository;
import com.example.taskboard.web.dto.CreateTaskRequest;
import com.example.taskboard.web.dto.TaskResponse;
import com.example.taskboard.web.dto.UpdateTaskRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * {@code @Cacheable} / {@code @CachePut} / eviction, without real Redis
 * ({@code spring.cache.type=simple} under the test profile).
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TaskCacheTest {

    @Autowired
    private TaskService taskService;

    @Autowired
    private CacheManager cacheManager;

    @MockitoSpyBean
    private TaskJpaRepository tasks;

    @BeforeEach
    void clearTaskCache() {
        Cache cache = cacheManager.getCache(DefaultTaskService.TASKS_CACHE);
        if (cache != null) {
            cache.clear();
        }
    }

    @Test
    void create_warmsCache_soGetDoesNotHitDb() {
        TaskResponse created = taskService.create(new CreateTaskRequest("Cache me", null));
        long id = created.id();

        clearInvocations(tasks);
        taskService.get(id);
        taskService.get(id);

        // @CachePut on create already stored the value — no DB read
        verify(tasks, never()).findById(id);
    }

    @Test
    void get_afterCacheClear_hitsDbOnlyOnce() {
        TaskResponse created = taskService.create(new CreateTaskRequest("Miss then hit", null));
        long id = created.id();
        clearTaskCache();

        clearInvocations(tasks);
        taskService.get(id); // miss → DB
        taskService.get(id); // hit → cache

        verify(tasks, times(1)).findById(id);
    }

    @Test
    void update_refreshesCacheValue() {
        TaskResponse created = taskService.create(new CreateTaskRequest("Before", null));
        long id = created.id();

        TaskResponse updated = taskService.update(id, new UpdateTaskRequest("After", "x"));
        assertEquals("After", updated.title());
        assertEquals("After", taskService.get(id).title());
    }

    @Test
    void delete_evictsCache_soReloadHitsDb() {
        TaskResponse created = taskService.create(new CreateTaskRequest("Gone", null));
        long id = created.id();
        taskService.get(id);

        taskService.delete(id);

        clearInvocations(tasks);
        try {
            taskService.get(id);
        } catch (RuntimeException ignored) {
            // expected not found
        }
        verify(tasks, atLeastOnce()).findById(id);
    }
}
