package com.example.taskboard.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Enables Spring's cache abstraction ({@code @Cacheable} / {@code @CacheEvict}). The backing
 * store is chosen by {@code spring.cache.type}: {@code redis} in the hosted profiles, and
 * {@code simple} (an in-JVM map) for tests and the local profile.
 *
 * <p>Implements {@link CachingConfigurer} for one reason: to install the lenient error
 * handler, so a cache outage degrades to database reads instead of failing the request.
 */
@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    @Override
    @Bean
    public CacheErrorHandler errorHandler() {
        return new LenientCacheErrorHandler();
    }
}
