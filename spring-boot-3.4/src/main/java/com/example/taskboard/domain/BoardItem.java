package com.example.taskboard.domain;

/**
 * Abstract class = shared state/behavior; cannot be instantiated directly.
 * Subclasses (like Task) fill in the abstract pieces.
 */
public abstract class BoardItem implements Identifiable {

    private final long id;
    private String title;

    // protected: subclasses (e.g. Task) may call super(...), but outside code cannot
    // `new BoardItem(...)` — BoardItem is abstract and only meant to be constructed via a subclass.
    // protected means only subclasses (and the same package) can call this constructor 
    protected BoardItem(long id, String title) {
        if (title == null || title.isBlank()) {
            throw new InvalidTaskException("title must not be blank");
        }
        this.id = id;
        this.title = title.trim();
    }

    @Override
    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void rename(String newTitle) {
        if (newTitle == null || newTitle.isBlank()) {
            throw new InvalidTaskException("title must not be blank");
        }
        this.title = newTitle.trim();
    }

    /** Subclasses decide how to summarize themselves. */
    public abstract String summary();
}
