package com.example.taskboard.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * {@code @Configuration} — declares Spring configuration for this app.
 * {@code @EnableConfigurationProperties} — registers TaskBoardProperties as a bean.
 */
@Configuration
@EnableConfigurationProperties(TaskBoardProperties.class)
public class AppConfig {
}
