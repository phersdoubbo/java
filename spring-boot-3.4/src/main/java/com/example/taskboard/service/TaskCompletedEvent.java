package com.example.taskboard.service;

/**
 * In-process application event: something happened, interested listeners react, and the
 * publisher does not need to know who they are.
 */
public record TaskCompletedEvent(long taskId, String title) {
}
