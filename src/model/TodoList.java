package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class TodoList {
    private static final int MAX_NAME_LENGTH = 40;

    private final long id;
    private final long ownerId;
    private final String name;
    private final List<Task> tasks;

    public TodoList(long id, long ownerId, String name) {
        if (id <= 0 || ownerId <= 0) {
            throw new IllegalArgumentException("IDs must be positive.");
        }
        String normalizedName = name == null ? "" : name.strip();
        if (normalizedName.isEmpty()
                || normalizedName.codePointCount(0, normalizedName.length())
                > MAX_NAME_LENGTH) {
            throw new DomainException(ErrorCode.INVALID_LIST_NAME);
        }

        this.id = id;
        this.ownerId = ownerId;
        this.name = normalizedName;
        this.tasks = new ArrayList<>();
    }

    public long getId() {
        return id;
    }

    public long getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public List<Task> getTasks() {
        return List.copyOf(tasks);
    }

    /**
     * Returns an independent copy of this aggregate, including all mutable tasks.
     * Immutable task details can safely be shared.
     */
    public TodoList copy() {
        TodoList copy = new TodoList(id, ownerId, name);
        for (Task task : tasks) {
            copy.tasks.add(task.copy());
        }
        return copy;
    }

    public Optional<Task> findTask(long taskId) {
        return tasks.stream()
                .filter(task -> task.getId() == taskId)
                .findFirst();
    }

    public Task addTask(long taskId, TaskDetails details, LocalDate today) {
        if (findTask(taskId).isPresent()) {
            throw new IllegalArgumentException("Task ID already exists.");
        }
        Task task = new Task(taskId, details, today);
        tasks.add(task);
        return task;
    }

    public void editTask(long taskId, TaskDetails details, LocalDate today) {
        requireTask(taskId).edit(details, today);
    }

    public void changeTaskStatus(long taskId, TaskStatus status) {
        requireTask(taskId).changeStatus(status);
    }

    public void removeTask(long taskId) {
        tasks.remove(requireTask(taskId));
    }

    public long remainingCount() {
        return tasks.stream()
                .filter(task -> task.getStatus() == TaskStatus.PENDING)
                .count();
    }

    public boolean isEmpty() {
        return tasks.isEmpty();
    }

    private Task requireTask(long taskId) {
        return findTask(taskId)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND));
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TodoList)) {
            return false;
        }
        TodoList list = (TodoList) other;
        return id == list.id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }
}
