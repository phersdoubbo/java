package com.example.taskboard.domain;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * In-memory implementation of the board: insertion order in a list, an id index for O(1)
 * lookup, and a set of titles so a duplicate is rejected without scanning.
 *
 * <p>The Spring API persists through {@code TaskJpaRepository}; this class enforces the
 * same rules without a database and backs the unit tests.
 */
public class InMemoryTaskBoard {

    private final List<Task> tasks = new ArrayList<>();
    private final Map<Long, Task> byId = new HashMap<>();
    private final Set<String> titles = new HashSet<>();
    private long nextId = 1;

    public Task create(String title, String description) {
        Task task = new Task(nextId++, title, description);
        if (!titles.add(task.getTitle())) {
            throw new InvalidTaskException("duplicate title: " + task.getTitle());
        }
        tasks.add(task);
        byId.put(task.getId(), task);
        return task;
    }

    /** @return empty when no task has that id; {@link #require(long)} is the throwing variant */
    public Optional<Task> findById(long id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Task require(long id) {
        return findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }

    /** Removes the task from the list, the id index and the title set, freeing the title. */
    public void delete(long id) {
        Task task = require(id);
        tasks.remove(task);
        byId.remove(id);
        titles.remove(task.getTitle());
    }

    /** Updates title/description and keeps the unique-title set consistent. */
    public Task update(long id, String title, String description) {
        Task task = require(id);
        String oldTitle = task.getTitle();
        String newTitle = title == null ? "" : title.trim();
        if (!oldTitle.equalsIgnoreCase(newTitle) && titles.contains(newTitle)) {
            throw new InvalidTaskException("duplicate title: " + newTitle);
        }
        task.updateDetails(title, description);
        if (!oldTitle.equals(task.getTitle())) {
            titles.remove(oldTitle);
            titles.add(task.getTitle());
        }
        return task;
    }

    /** Defensive copy — callers cannot mutate the internal list. */
    public List<Task> all() {
        return List.copyOf(tasks);
    }

    /** Tasks in the given status, in board order. */
    public List<Task> findByStatus(TaskStatus status) {
        return tasks.stream()
                .filter(task -> task.getStatus() == status)
                .toList();
    }

    /** Number of tasks in the given status. */
    public int countByStatus(TaskStatus status) {
        return (int) tasks.stream()
                .filter(task -> task.getStatus() == status)
                .count();
    }

    /** Titles, in board order. */
    public List<String> titles() {
        return tasks.stream()
                .map(Task::getTitle)
                .toList();
    }

    /** Sorted by title (natural order). */
    public List<Task> sortedByTitle() {
        return tasks.stream()
                .sorted()
                .toList();
    }

    /** Sorted by id, newest first. */
    public List<Task> sortedByIdDescending() {
        return tasks.stream()
                .sorted(Comparator.comparingLong(Task::getId).reversed())
                .toList();
    }

    /** Tasks grouped by status, in an enum-keyed map. */
    public Map<TaskStatus, List<Task>> groupByStatus() {
        return tasks.stream()
                .collect(Collectors.groupingBy(
                        Task::getStatus,
                        () -> new EnumMap<>(TaskStatus.class),
                        Collectors.toList()));
    }

    public Set<String> uniqueTitles() {
        return Set.copyOf(titles);
    }

    /** Writes every task, one per line, closing the writer and wrapping IO errors. */
    public void exportToFile(Path path) throws TaskExportException {
        try (var writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            for (Task task : tasks) {
                writer.write(task.toString());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new TaskExportException("failed to export tasks to " + path, e);
        }
    }
}
