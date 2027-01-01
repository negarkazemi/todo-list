package model;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

public final class Task {
    private final long id;
    private TaskDetails details;
    private TaskStatus status;

    Task(long id, TaskDetails details, LocalDate today) {
        if (id <= 0) {
            throw new IllegalArgumentException("Task ID must be positive.");
        }
        Objects.requireNonNull(details, "details");
        validateDeadline(details.getDeadline(), today);
        this.id = id;
        this.details = details;
        this.status = TaskStatus.PENDING;
    }

    // Copy existing state without treating a historical deadline as a new deadline.
    private Task(Task source) {
        this.id = source.id;
        this.details = source.details;
        this.status = source.status;
    }

    Task copy() {
        return new Task(this);
    }

    public long getId() {
        return id;
    }

    public TaskDetails getDetails() {
        return details;
    }

    public TaskStatus getStatus() {
        return status;
    }

    void edit(TaskDetails newDetails, LocalDate today) {
        if (status != TaskStatus.PENDING) {
            throw new DomainException(ErrorCode.TASK_NOT_EDITABLE);
        }
        Objects.requireNonNull(newDetails, "details");
        Objects.requireNonNull(today, "today");

        // An unchanged deadline may already be in the past.
        if (!details.getDeadline().equals(newDetails.getDeadline())) {
            validateDeadline(newDetails.getDeadline(), today);
        }
        details = newDetails;
    }

    void changeStatus(TaskStatus newStatus) {
        if (newStatus == null) {
            throw new DomainException(ErrorCode.INVALID_STATUS);
        }
        if (status == newStatus) {
            throw new DomainException(ErrorCode.SAME_STATUS);
        }
        status = newStatus;
    }

    public boolean isOverdue(LocalDate today) {
        Objects.requireNonNull(today, "today");
        return status == TaskStatus.PENDING
                && details.getDeadline().filter(date -> date.isBefore(today))
                .isPresent();
    }

    private static void validateDeadline(Optional<LocalDate> deadline,
                                         LocalDate today) {
        Objects.requireNonNull(today, "today");
        if (deadline.filter(date -> date.isBefore(today)).isPresent()) {
            throw new DomainException(ErrorCode.INVALID_DEADLINE);
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Task)) {
            return false;
        }
        Task task = (Task) other;
        return id == task.id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }
}
