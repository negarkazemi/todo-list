package model;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

public final class TaskDetails {
    private static final int MAX_TITLE_LENGTH = 80;

    private final String title;
    private final Priority priority;
    private final Optional<LocalDate> deadline;

    public TaskDetails(String title, Priority priority,
                       Optional<LocalDate> deadline) {
        String normalizedTitle = title == null ? "" : title.strip();
        if (normalizedTitle.isEmpty()
                || normalizedTitle.codePointCount(0, normalizedTitle.length())
                > MAX_TITLE_LENGTH) {
            throw new DomainException(ErrorCode.INVALID_TITLE);
        }
        if (priority == null) {
            throw new DomainException(ErrorCode.INVALID_PRIORITY);
        }
        if (deadline == null) {
            throw new DomainException(ErrorCode.INVALID_DEADLINE);
        }

        this.title = normalizedTitle;
        this.priority = priority;
        this.deadline = deadline;
    }

    public String getTitle() {
        return title;
    }

    public Priority getPriority() {
        return priority;
    }

    public Optional<LocalDate> getDeadline() {
        return deadline;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TaskDetails)) {
            return false;
        }
        TaskDetails details = (TaskDetails) other;
        return title.equals(details.title)
                && priority == details.priority
                && deadline.equals(details.deadline);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, priority, deadline);
    }
}
