package com.example.taskboard.service;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Default title normalizer. {@code @Primary} wins when injecting {@link TaskTitleNormalizer}
 * without a {@code @Qualifier}.
 */
@Component
@Primary
public class TrimTitleNormalizer implements TaskTitleNormalizer {

    @Override
    public String normalize(String title) {
        return title == null ? "" : title.trim();
    }
}
