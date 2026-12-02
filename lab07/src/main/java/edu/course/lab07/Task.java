package edu.course.lab07;

import java.util.Objects;

public record Task(
        String title,
        String category,
        TaskStatus status,
        double effort
) {
    public Task {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(status, "status");
        if (effort < 0) {
            throw new IllegalArgumentException("effort must be >= 0");
        }
    }
}