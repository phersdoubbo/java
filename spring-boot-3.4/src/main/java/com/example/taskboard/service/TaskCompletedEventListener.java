package com.example.taskboard.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * {@code @EventListener} — Spring calls this when {@link TaskCompletedEvent} is published.
 * Default bean scope is singleton (one shared instance for the app).
 */
@Component
public class TaskCompletedEventListener {

    private static final Logger log = LoggerFactory.getLogger(TaskCompletedEventListener.class);

    private int eventsSeen;

    @EventListener
    public void onTaskCompleted(TaskCompletedEvent event) {
        eventsSeen++;
        log.info("Task completed event: id={} title={} (seen={})",
                event.taskId(), event.title(), eventsSeen);
    }

    /** Exposed for tests — proves the listener ran. */
    public int getEventsSeen() {
        return eventsSeen;
    }
}
