package com.example.taskboard.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskTest {

    @Test
    void start_movesTodoToInProgress() {
        Task task = new Task(1L, "Ship it");

        task.start();

        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());
    }

    @Test
    void complete_marksDone() {
        Task task = new Task(1L, "Ship it");
        task.start();

        task.complete();

        assertEquals(TaskStatus.DONE, task.getStatus());
    }

    @Test
    void start_afterDone_throws() {
        Task task = new Task(1L, "Ship it");
        task.complete();

        assertThrows(InvalidTaskException.class, task::start);
    }

    @Test
    void compareTo_ordersByTitleIgnoreCase() {
        Task a = new Task(2L, "bravo");
        Task b = new Task(1L, "Alpha");

        assertTrue(b.compareTo(a) < 0);
        assertTrue(a.compareTo(b) > 0);
    }
}
