package com.example.taskboard.domain;

/** Unchecked: looking up a missing id is a common domain error. */
public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(long id) {
        super("Task not found: id=" + id);
    }
}
