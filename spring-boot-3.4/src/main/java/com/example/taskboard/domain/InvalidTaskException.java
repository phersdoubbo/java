package com.example.taskboard.domain;

/**
 * Unchecked (extends RuntimeException): callers are not forced to catch it.
 * Use for programming / validation mistakes that should fail fast.
 */
public class InvalidTaskException extends RuntimeException {

    public InvalidTaskException(String message) {
        super(message);
    }
}
