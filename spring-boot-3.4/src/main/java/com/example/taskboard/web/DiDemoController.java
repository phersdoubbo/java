package com.example.taskboard.web;

import com.example.taskboard.service.TaskTitleNormalizer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Exposes two {@link TaskTitleNormalizer} beans side by side: the {@code @Primary} one and
 * the {@code upper} qualifier. Not part of the Task Board CRUD API.
 */
@RestController
@RequestMapping("/api/di-demo")
public class DiDemoController {

    private final TaskTitleNormalizer primaryNormalizer;
    private final TaskTitleNormalizer upperNormalizer;

    public DiDemoController(
            TaskTitleNormalizer primaryNormalizer,
            @Qualifier("upper") TaskTitleNormalizer upperNormalizer) {
        this.primaryNormalizer = primaryNormalizer;
        this.upperNormalizer = upperNormalizer;
    }

    @GetMapping
    public Map<String, String> normalize(@RequestParam(defaultValue = "  hello Task ") String title) {
        return Map.of(
                "primary", primaryNormalizer.normalize(title),
                "upper", upperNormalizer.normalize(title)
        );
    }
}
