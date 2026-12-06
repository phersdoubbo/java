package com.example.taskboard.domain;

/**
 * A title that already belongs to another task. Mapped to 409 Conflict by the API layer:
 * the request is well formed, it just collides with existing state.
 */
public class DuplicateTaskTitleException extends RuntimeException {

    public DuplicateTaskTitleException(String title) {
        super("duplicate title: " + title);
    }
}
