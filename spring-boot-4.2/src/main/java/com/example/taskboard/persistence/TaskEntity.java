package com.example.taskboard.persistence;

import com.example.taskboard.domain.InvalidTaskException;
import com.example.taskboard.domain.TaskStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * JPA entity mapped to the {@code tasks} table.
 *
 * <p>Separate from the in-memory {@code domain.Task}: this one is managed by Hibernate and
 * carries the unique-title rule as a database constraint as well.
 */
@Entity
@Table(name = "tasks", uniqueConstraints = @UniqueConstraint(name = "uk_tasks_title", columnNames = "title"))
public class TaskEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TaskStatus status;

    protected TaskEntity() {
        // JPA
    }

    public TaskEntity(String title, String description) {
        rename(title);
        this.description = description;
        this.status = TaskStatus.TODO;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void updateDetails(String newTitle, String newDescription) {
        rename(newTitle);
        this.description = newDescription;
    }

    public void complete() {
        this.status = TaskStatus.DONE;
    }

    private void rename(String newTitle) {
        if (newTitle == null || newTitle.isBlank()) {
            throw new InvalidTaskException("title must not be blank");
        }
        this.title = newTitle.trim();
    }
}
