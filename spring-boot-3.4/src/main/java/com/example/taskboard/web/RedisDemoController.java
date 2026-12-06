package com.example.taskboard.web;

import com.example.taskboard.service.RedisPingService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Redis endpoints, registered only when Redis is available.
 */
@RestController
@RequestMapping("/api/redis")
@ConditionalOnBean(RedisPingService.class)
public class RedisDemoController {

    private final RedisPingService redisPingService;

    public RedisDemoController(RedisPingService redisPingService) {
        this.redisPingService = redisPingService;
    }

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("pong", redisPingService.ping());
    }

    @PostMapping("/counter")
    public Map<String, Long> counter() {
        return Map.of("value", redisPingService.bumpDemoCounter());
    }
}
