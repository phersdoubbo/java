package com.example.taskboard.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.SimpleCacheErrorHandler;

/**
 * A cache is an optimization, never a dependency: log the failure and let the call
 * proceed to the source of truth.
 *
 * <p>The default {@link SimpleCacheErrorHandler} rethrows, which turns a Redis hiccup
 * into a 500 on endpoints the database could have served normally.
 */
class LenientCacheErrorHandler extends SimpleCacheErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(LenientCacheErrorHandler.class);

    @Override
    public void handleCacheGetError(RuntimeException ex, Cache cache, Object key) {
        log.warn("Cache get failed ({} key={}): {} — reading from the database instead",
                cache.getName(), key, ex.toString());
    }

    @Override
    public void handleCachePutError(RuntimeException ex, Cache cache, Object key, Object value) {
        log.warn("Cache put failed ({} key={}): {}", cache.getName(), key, ex.toString());
    }

    @Override
    public void handleCacheEvictError(RuntimeException ex, Cache cache, Object key) {
        log.warn("Cache evict failed ({} key={}): {}", cache.getName(), key, ex.toString());
    }

    @Override
    public void handleCacheClearError(RuntimeException ex, Cache cache) {
        log.warn("Cache clear failed ({}): {}", cache.getName(), ex.toString());
    }
}
