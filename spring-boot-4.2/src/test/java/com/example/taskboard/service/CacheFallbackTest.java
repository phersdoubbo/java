package com.example.taskboard.service;

import com.example.taskboard.web.dto.CreateTaskRequest;
import com.example.taskboard.web.dto.TaskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A cache is an optimization: when Redis is unreachable, {@code get} must still answer
 * from the database instead of surfacing the cache failure as a 500.
 */
@SpringBootTest
@ActiveProfiles("test")
class CacheFallbackTest {

    @Autowired
    private TaskService taskService;

    @MockitoBean
    private CacheManager cacheManager;

    @Test
    void get_whenCacheReadFails_stillReadsFromDatabase() {
        Cache brokenCache = mock(Cache.class);
        when(cacheManager.getCache(DefaultTaskService.TASKS_CACHE)).thenReturn(brokenCache);
        when(brokenCache.get(any())).thenThrow(new RedisConnectionFailureException("redis is down"));
        doThrow(new RedisConnectionFailureException("redis is down"))
                .when(brokenCache).put(any(), any());

        // A failed cache write must not fail the write itself.
        TaskResponse created = taskService.create(
                new CreateTaskRequest("Cache fallback task", "redis is down"));

        // A failed cache read must not fail the read itself.
        TaskResponse fetched = taskService.get(created.id());

        assertEquals("Cache fallback task", fetched.title());
    }
}
