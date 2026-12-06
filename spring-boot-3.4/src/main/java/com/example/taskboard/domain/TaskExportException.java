package com.example.taskboard.domain;

/**
 * Checked (extends Exception): callers MUST handle or declare throws.
 * Use sparingly — for recoverable, expected external failures.
 */
public class TaskExportException extends Exception {

    public TaskExportException(String message) {
        super(message);
    }

    public TaskExportException(String message, Throwable cause) {
        super(message, cause);
    }
}
