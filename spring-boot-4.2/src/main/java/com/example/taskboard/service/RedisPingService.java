package com.example.taskboard.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Tiny Redis access demo ({@link StringRedisTemplate}) against vazquezulloa Redis.
 * Only created when Redis auto-config is active.
 */
@Service
@ConditionalOnBean(StringRedisTemplate.class)
public class RedisPingService {

    private final StringRedisTemplate redis;
    private final String counterKey;

    public RedisPingService(
            StringRedisTemplate redis,
            @Value("${taskboard.redis.key-prefix:taskboard:}") String keyPrefix) {
        this.redis = redis;
        this.counterKey = keyPrefix + "demo:counter";
    }

    public String ping() {
        String pong = redis.getConnectionFactory().getConnection().ping();
        return pong == null ? "NO_PONG" : pong;
    }

    /** Demo key write/read (rate-limit style counter). Key uses configured prefix. */
    public long bumpDemoCounter() {
        Long value = redis.opsForValue().increment(counterKey);
        return value == null ? 0L : value;
    }
}
