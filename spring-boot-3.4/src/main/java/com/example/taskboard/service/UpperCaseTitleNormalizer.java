package com.example.taskboard.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Alternate bean of the same type. Inject only when asked for:
 * {@code @Qualifier("upperCaseTitleNormalizer")} or {@code @Qualifier("upper")}.
 */
@Component
@Qualifier("upper")
public class UpperCaseTitleNormalizer implements TaskTitleNormalizer {

    @Override
    public String normalize(String title) {
        return title == null ? "" : title.trim().toUpperCase();
    }
}
