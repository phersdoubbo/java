package com.example.taskboard.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the in-memory board: id assignment, status defaults, unique titles and
 * deletion.
 */
class InMemoryTaskBoardTest {

    private InMemoryTaskBoard board;

    @BeforeEach
    void setUp() {
        board = new InMemoryTaskBoard();
    }

    @Test
    void create_assignsIncrementalIdsAndDefaultsToTodo() {
        // Arrange / Act
        Task first = board.create("Alpha", "a");
        Task second = board.create("Beta", "b");

        // Assert
        assertEquals(1L, first.getId());
        assertEquals(2L, second.getId());
        assertEquals(TaskStatus.TODO, first.getStatus());
        assertEquals(2, board.all().size());
    }

    @Test
    void countByStatus_returnsZeroWhenBoardIsEmpty() {
        assertEquals(0, board.countByStatus(TaskStatus.TODO));
        assertEquals(0, board.countByStatus(TaskStatus.IN_PROGRESS));
        assertEquals(0, board.countByStatus(TaskStatus.DONE));
    }

    @Test
    void countByStatus_countsOnlyMatchingStatus() {
        board.create("A", null);                 // TODO
        Task b = board.create("B", null);
        b.start();                               // IN_PROGRESS
        Task c = board.create("C", null);
        c.complete();                            // DONE
        board.create("D", null);                 // TODO

        assertEquals(2, board.countByStatus(TaskStatus.TODO));
        assertEquals(1, board.countByStatus(TaskStatus.IN_PROGRESS));
        assertEquals(1, board.countByStatus(TaskStatus.DONE));
    }

    @Test
    void create_rejectsDuplicateTitle() {
        board.create("Same", "one");

        InvalidTaskException ex = assertThrows(
                InvalidTaskException.class,
                () -> board.create("Same", "two"));

        assertTrue(ex.getMessage().contains("duplicate title"));
    }

    @Test
    void findByStatus_filtersWithStream() {
        board.create("Todo task", null);
        Task doing = board.create("Doing task", null);
        doing.start();

        assertEquals(1, board.findByStatus(TaskStatus.TODO).size());
        assertEquals(1, board.findByStatus(TaskStatus.IN_PROGRESS).size());
        assertEquals("Doing task", board.findByStatus(TaskStatus.IN_PROGRESS).get(0).getTitle());
    }

    @Test
    void delete_removesTaskSoFindByIdIsEmpty() {
        Task task = board.create("Remove me", "gone");

        board.delete(task.getId());

        assertTrue(board.findById(task.getId()).isEmpty());
        assertEquals(0, board.all().size());
    }

    @Test
    void delete_freesTitleSoItCanBeReused() {
        Task task = board.create("Reusable", null);
        board.delete(task.getId());

        Task again = board.create("Reusable", "second life");

        assertEquals("Reusable", again.getTitle());
        assertEquals(1, board.all().size());
    }

    @Test
    void delete_missingId_throwsTaskNotFound() {
        assertThrows(TaskNotFoundException.class, () -> board.delete(999L));
    }

    @Test
    void require_missingId_throwsTaskNotFound() {
        assertThrows(TaskNotFoundException.class, () -> board.require(42L));
    }
}
