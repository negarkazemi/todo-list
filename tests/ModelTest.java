package tests;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import model.DomainException;
import model.ErrorCode;
import model.Priority;
import model.Task;
import model.TaskDetails;
import model.TaskStatus;
import model.TodoList;
import model.User;

/** Standalone checks; no external testing library is required. */
public final class ModelTest {
    private static int passed;
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 1);

    private ModelTest() {
    }

    public static void main(String[] args) {
        User user = new User(1, "  negar  ", "test-hash");
        check(user.getUsername().equals("negar"), "Username normalization");
        check(user.equals(new User(1, "other", "test-hash")),
                "User identity equality");
        expect(ErrorCode.USERNAME_REQUIRED,
                () -> new User(2, "   ", "test-hash"));

        TodoList list = new TodoList(1, 1, "  Work  ");
        check(list.getName().equals("Work"), "List name normalization");
        check(list.isEmpty() && list.remainingCount() == 0, "Empty list");
        expect(ErrorCode.INVALID_LIST_NAME, () -> new TodoList(2, 1, ""));
        expect(ErrorCode.INVALID_LIST_NAME,
                () -> new TodoList(2, 1, "x".repeat(41)));
        check(new TodoList(2, 1, "x".repeat(40)).getName().length() == 40,
                "Maximum list name");

        TaskDetails details = new TaskDetails("  Read  ", Priority.HIGH,
                Optional.of(TODAY));
        check(details.equals(new TaskDetails("Read", Priority.HIGH,
                Optional.of(TODAY))), "Value equality");
        check(details.hashCode() == new TaskDetails("Read", Priority.HIGH,
                Optional.of(TODAY)).hashCode(), "Equal values have equal hash");
        expect(ErrorCode.INVALID_TITLE,
                () -> new TaskDetails(" ", Priority.LOW, Optional.empty()));
        expect(ErrorCode.INVALID_TITLE,
                () -> new TaskDetails("x".repeat(81), Priority.LOW, Optional.empty()));
        expect(ErrorCode.INVALID_PRIORITY,
                () -> new TaskDetails("Read", null, Optional.empty()));
        expect(ErrorCode.INVALID_DEADLINE,
                () -> new TaskDetails("Read", Priority.LOW, null));
        check(new TaskDetails("x".repeat(80), Priority.LOW, Optional.empty())
                .getTitle().length() == 80, "Maximum task title");
        expect(ErrorCode.INVALID_DEADLINE, () -> list.addTask(3,
                new TaskDetails("Past", Priority.LOW, Optional.of(TODAY.minusDays(1))),
                TODAY));
        check(list.isEmpty(), "Invalid addition leaves list unchanged");

        Task task = list.addTask(1, details, TODAY);
        Task second = list.addTask(2, new TaskDetails("Read", Priority.LOW,
                Optional.empty()), TODAY);
        check(task.getStatus() == TaskStatus.PENDING, "Initial status");
        check(list.remainingCount() == 2, "Duplicate title permitted");
        check(!task.isOverdue(TODAY), "Due today is not overdue");
        check(task.isOverdue(TODAY.plusDays(1)), "Past due pending is overdue");
        check(!second.isOverdue(TODAY.plusDays(1)), "No deadline is not overdue");
        try {
            list.addTask(1, details, TODAY);
            throw new AssertionError("Duplicate ID was accepted");
        } catch (IllegalArgumentException expected) {
            passed++;
        }
        List<Task> snapshot = list.getTasks();
        try {
            snapshot.clear();
            throw new AssertionError("Mutable collection escaped");
        } catch (UnsupportedOperationException expected) {
            passed++;
        }
        check(list.remainingCount() == 2, "Collection is protected");

        LocalDate tomorrow = TODAY.plusDays(1);
        list.editTask(1, new TaskDetails("Updated", Priority.MEDIUM,
                details.getDeadline()), tomorrow);
        check(task.getDetails().getTitle().equals("Updated"),
                "Unchanged overdue deadline may be retained");
        TaskDetails before = task.getDetails();
        expect(ErrorCode.INVALID_DEADLINE, () -> list.editTask(1,
                new TaskDetails("Invalid", Priority.HIGH,
                        Optional.of(TODAY.minusDays(1))), tomorrow));
        check(task.getDetails().equals(before), "Invalid edit is atomic");
        list.editTask(1, new TaskDetails("Updated", Priority.MEDIUM,
                Optional.empty()), tomorrow);
        check(task.getDetails().getDeadline().isEmpty(), "Deadline may be removed");
        list.editTask(1, new TaskDetails("Updated", Priority.MEDIUM,
                Optional.of(tomorrow)), tomorrow);
        check(task.getDetails().getDeadline().orElseThrow().equals(tomorrow),
                "New valid deadline");

        list.changeTaskStatus(1, TaskStatus.COMPLETED);
        check(list.remainingCount() == 1, "Completion updates remaining count");
        check(!task.isOverdue(tomorrow.plusDays(1)), "Completed is not overdue");
        expect(ErrorCode.TASK_NOT_EDITABLE,
                () -> list.editTask(1, details, tomorrow));
        expect(ErrorCode.SAME_STATUS,
                () -> list.changeTaskStatus(1, TaskStatus.COMPLETED));
        expect(ErrorCode.INVALID_STATUS, () -> list.changeTaskStatus(1, null));
        check(task.getStatus() == TaskStatus.COMPLETED, "Rejected status unchanged");
        list.changeTaskStatus(1, TaskStatus.PENDING);
        check(list.remainingCount() == 2 && task.isOverdue(tomorrow.plusDays(1)),
                "Reopening updates remaining count and overdue state");

        list.changeTaskStatus(1, TaskStatus.COMPLETED);
        list.removeTask(2);
        check(!list.isEmpty() && list.remainingCount() == 0,
                "Completed task still makes list nonempty");
        expect(ErrorCode.NOT_FOUND, () -> list.removeTask(99));
        list.removeTask(1);
        check(list.isEmpty(), "Completed task may be removed");
        check(snapshot.size() == 2, "Snapshot structure is independent");
        check(list.findTask(1).isEmpty(), "Deleted task absent");

        System.out.println("Model tests passed: " + passed);
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
        passed++;
    }

    private static void expect(ErrorCode code, Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected " + code);
        } catch (DomainException error) {
            check(error.getCode() == code,
                    "Expected " + code + ", got " + error.getCode());
        }
    }
}
