package com.example.taskboard.domain;

import java.util.Objects;

/**
 * Domain task. Status changes go through intent methods ({@code start} / {@code complete})
 * rather than a setter, and equals/hashCode use the id so a task keeps its identity in a
 * Set or Map.
 */
public class Task extends BoardItem implements Comparable<Task> {

    private TaskStatus status;
    private String description;

    public Task(long id, String title) {
        this(id, title, null);
    }

    public Task(long id, String title, String description) {
        super(id, title);
        this.description = description;
        this.status = TaskStatus.TODO;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }

    /** Update title + description together (used by PUT /api/tasks/{id}). */
    public void updateDetails(String newTitle, String newDescription) {
        rename(newTitle);
        this.description = newDescription;
    }

    public void start() {
        if (status == TaskStatus.DONE) {
            throw new InvalidTaskException("cannot start a completed task id=" + getId());
        }
        status = TaskStatus.IN_PROGRESS;
    }

    public void complete() {
        status = TaskStatus.DONE;
    }

    @Override
    public String summary() {
        return "#" + getId() + " [" + status + "] " + getTitle();
    }

    @Override
    public String toString() {
        return summary() + (description != null ? " — " + description : "");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Task other)) {
            return false;
        }
        return getId() == other.getId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    /** Natural order: title A→Z, then id (stable when titles match). */
    @Override
    public int compareTo(Task other) {
        int byTitle = getTitle().compareToIgnoreCase(other.getTitle());
        if (byTitle != 0) {
            return byTitle;
        }
        return Long.compare(getId(), other.getId());
    }
}
