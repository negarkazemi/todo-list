package tests;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import model.DomainException;
import model.ErrorCode;
import model.Priority;
import model.TaskStatus;
import repository.memory.InMemoryUserRepository;
import repository.memory.InMemoryTodoListRepository;
import service.AccountService;
import service.ListView;
import service.OverdueTaskView;
import service.PasswordHasher;
import service.TaskView;
import service.TodoService;

public final class TodoServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 1);
    private static final Optional<LocalDate> NO_DEADLINE = Optional.empty();
    private static int passed;

    private TodoServiceTest() {
    }

    public static void main(String[] args) {
        AccountService accounts = new AccountService(new InMemoryUserRepository(), new PasswordHasher());
        MutableClock clock = new MutableClock(TODAY);
        TodoService todos = new TodoService(accounts, new InMemoryTodoListRepository(), clock);

        verifyGuestAccess(todos);
        accounts.register("alice", "password1");
        accounts.register("bob", "password2");
        accounts.login("alice", "password1");

        check(todos.getLists().isEmpty(), "US05: no lists");
        check(todos.getOverdueTasks().isEmpty(), "US12: no overdue tasks");
        expect(ErrorCode.INVALID_LIST_NAME, () -> todos.createList("  "));
        expect(ErrorCode.INVALID_LIST_NAME, () -> todos.createList("x".repeat(41)));
        ListView work = todos.createList("  Work  ");
        check(work.id() == 1 && work.name().equals("Work") && work.remainingCount() == 0,
                "US04: trim and create empty list");
        expect(ErrorCode.DUPLICATE_LIST_NAME, () -> todos.createList("Work "));
        ListView home = todos.createList("Home");
        check(home.id() == 2, "Failed list creations do not consume IDs");
        ListView empty = todos.createList("x".repeat(40));
        check(empty.name().length() == 40, "US04: max list name");
        check(todos.getTasks(empty.id()).isEmpty(), "US08: empty list");
        todos.deleteList(empty.id());
        check(todos.getLists().size() == 2, "US06: delete empty list");
        expect(ErrorCode.NOT_FOUND, () -> todos.getTasks(empty.id()));
        expect(ErrorCode.NOT_FOUND, () -> todos.deleteList(999));

        expect(ErrorCode.INVALID_TITLE,
                () -> todos.addTask(work.id(), "  ", Priority.LOW, NO_DEADLINE));
        expect(ErrorCode.INVALID_TITLE,
                () -> todos.addTask(work.id(), "x".repeat(81), Priority.LOW, NO_DEADLINE));
        expect(ErrorCode.INVALID_PRIORITY,
                () -> todos.addTask(work.id(), "Task", null, NO_DEADLINE));
        expect(ErrorCode.INVALID_DEADLINE,
                () -> todos.addTask(work.id(), "Task", Priority.HIGH, null));
        expect(ErrorCode.INVALID_DEADLINE, () -> todos.addTask(work.id(), "Past",
                Priority.HIGH, Optional.of(TODAY.minusDays(1))));
        check(todos.getTasks(work.id()).isEmpty(), "Rejected additions preserve data");

        TaskView later = todos.addTask(work.id(), "  Read ", Priority.HIGH,
                Optional.of(TODAY.plusDays(1)));
        TaskView early = todos.addTask(home.id(), "Read", Priority.MEDIUM,
                Optional.of(TODAY));
        TaskView same = todos.addTask(work.id(), "Read", Priority.LOW,
                Optional.of(TODAY));
        TaskView noDate = todos.addTask(work.id(), "x".repeat(80),
                Priority.LOW, NO_DEADLINE);
        TaskView dueToday = todos.addTask(home.id(), "Today", Priority.LOW,
                Optional.of(TODAY.plusDays(2)));
        TaskView completed = todos.addTask(home.id(), "Completed", Priority.HIGH,
                Optional.of(TODAY));
        check(later.id() == 1 && early.id() == 2 && same.id() == 3,
                "Task IDs are global, with no consumption on failed additions");
        check(later.title().equals("Read") && later.status() == TaskStatus.PENDING,
                "US07: trimmed title and initial state");
        check(noDate.title().length() == 80 && noDate.deadline().isEmpty(),
                "US07: max title and optional deadline");
        check(todos.getTasks(work.id()).size() == 3,
                "US08: list contents and duplicate task title");
        check(todos.getTask(later.id()).equals(later), "US08: all task fields");
        check(remaining(todos, work.id()) == 3, "US05: remaining tasks");
        expect(ErrorCode.LIST_NOT_EMPTY, () -> todos.deleteList(work.id()));
        check(todos.getLists().size() == 2, "Nonempty list deletion is rejected");

        todos.changeTaskStatus(completed.id(), TaskStatus.COMPLETED);
        check(remaining(todos, home.id()) == 2, "US10: completing decreases count");
        expect(ErrorCode.SAME_STATUS,
                () -> todos.changeTaskStatus(completed.id(), TaskStatus.COMPLETED));
        expect(ErrorCode.INVALID_STATUS, () -> todos.changeTaskStatus(completed.id(), null));
        expect(ErrorCode.TASK_NOT_EDITABLE, () -> todos.editTask(completed.id(),
                Optional.of("Changed"), Optional.empty(), false, NO_DEADLINE));
        check(todos.getTask(completed.id()).title().equals("Completed"),
                "Completed task cannot be edited");

        clock.setDate(TODAY.plusDays(2));
        List<OverdueTaskView> overdue = todos.getOverdueTasks();
        check(overdue.stream().map(view -> view.task().id()).toList()
                        .equals(List.of(early.id(), same.id(), later.id())),
                "US12: deadline then ID, across lists");
        check(overdue.get(0).listName().equals("Home")
                && overdue.get(1).listName().equals("Work"), "US12: list name included");
        check(overdue.stream().noneMatch(view ->
                        view.task().id() == noDate.id() || view.task().id() == completed.id()
                                || view.task().id() == dueToday.id()),
                "US12: exclude no-date, due-today and completed tasks");
        try {
            overdue.clear();
            throw new AssertionError("Mutable view collection");
        } catch (UnsupportedOperationException expected) {
            passed++;
        }

        TaskView original = todos.getTask(early.id());
        expect(ErrorCode.INVALID_DEADLINE, () -> todos.editTask(early.id(),
                Optional.of("New title"), Optional.of(Priority.LOW), true,
                Optional.of(TODAY)));
        check(todos.getTask(early.id()).equals(original),
                "US09: explicitly entering an old deadline is rejected atomically");
        expect(ErrorCode.INVALID_TITLE, () -> todos.editTask(early.id(),
                Optional.of(" "), Optional.of(Priority.LOW), true, NO_DEADLINE));
        check(todos.getTask(early.id()).equals(original), "US09: invalid title atomic");
        expect(ErrorCode.INVALID_PRIORITY, () -> todos.editTask(early.id(),
                Optional.of("New title"), null, false, NO_DEADLINE));
        check(todos.getTask(early.id()).equals(original), "US09: invalid priority atomic");
        expect(ErrorCode.INVALID_DEADLINE, () -> todos.editTask(early.id(),
                Optional.of("New title"), Optional.empty(), false, Optional.of(TODAY)));
        TaskView edited = todos.editTask(early.id(), Optional.of("  Revised  "),
                Optional.of(Priority.HIGH), false, NO_DEADLINE);
        check(edited.title().equals("Revised") && edited.priority() == Priority.HIGH
                        && edited.deadline().equals(original.deadline()),
                "US09: title and priority edit retains old deadline");
        check(original.title().equals("Read"), "Prior view snapshot is unchanged");
        edited = todos.editTask(early.id(), Optional.empty(), Optional.empty(),
                true, NO_DEADLINE);
        check(edited.deadline().isEmpty(), "US09: remove deadline");
        edited = todos.editTask(early.id(), Optional.empty(), Optional.empty(),
                true, Optional.of(TODAY.plusDays(3)));
        check(edited.deadline().orElseThrow().equals(TODAY.plusDays(3)),
                "US09: set valid new deadline");

        todos.changeTaskStatus(completed.id(), TaskStatus.PENDING);
        check(remaining(todos, home.id()) == 3, "US10: reopening increases count");
        check(todos.getOverdueTasks().stream()
                        .anyMatch(view -> view.task().id() == completed.id()),
                "Reopened past due task is overdue again");

        accounts.logout();
        verifyGuestAccess(todos);
        accounts.login("bob", "password2");
        check(todos.getLists().isEmpty(), "New owner sees no other user's lists");
        check(todos.getOverdueTasks().isEmpty(), "US12 excludes other owners");
        ListView bobList = todos.createList("Work");
        check(bobList.name().equals(work.name()) && bobList.id() != work.id(),
                "Same list name allowed for a different owner");
        TaskView bobTask = todos.addTask(bobList.id(), "Bob task", Priority.MEDIUM,
                Optional.of(TODAY.plusDays(2)));
        check(bobTask.id() > completed.id(), "Task IDs unique across owners");

        verifyNotFound(todos, work.id(), later.id());
        verifyNotFound(todos, 9999, 9999);
        check(todos.getLists().size() == 1 && todos.getTasks(bobList.id()).size() == 1,
                "Rejected operations preserve Bob's data");

        accounts.logout();
        accounts.login("alice", "password1");
        check(todos.getLists().size() == 2 && todos.getTasks(work.id()).size() == 3,
                "Alice's data survives other user's rejected operations and logout");
        verifyNotFound(todos, bobList.id(), bobTask.id());

        check(!todos.deleteTask(later.id(), false), "US11: cancel deletion");
        check(todos.getTask(later.id()).equals(later), "Cancelled task unchanged");
        check(todos.deleteTask(later.id(), true), "US11: delete pending task");
        expect(ErrorCode.NOT_FOUND, () -> todos.getTask(later.id()));

        todos.changeTaskStatus(same.id(), TaskStatus.COMPLETED);
        todos.deleteTask(noDate.id(), true);
        check(remaining(todos, work.id()) == 0, "Only completed task remains");
        expect(ErrorCode.LIST_NOT_EMPTY, () -> todos.deleteList(work.id()));
        check(todos.deleteTask(same.id(), true), "US11: delete completed task");
        todos.deleteList(work.id());
        check(todos.getLists().size() == 1, "US06: now list is empty and deletable");
        todos.deleteTask(completed.id(), true);
        check(todos.getOverdueTasks().isEmpty(), "US12: empty overdue result is normal");

        System.out.println("Todo service tests passed: " + passed);
    }

    private static long remaining(TodoService service, long listId) {
        return service.getLists().stream().filter(list -> list.id() == listId)
                .findFirst().orElseThrow().remainingCount();
    }

    private static void verifyGuestAccess(TodoService service) {
        expect(ErrorCode.AUTH_REQUIRED, () -> service.createList("X"));
        expect(ErrorCode.AUTH_REQUIRED, service::getLists);
        expect(ErrorCode.AUTH_REQUIRED, () -> service.deleteList(1));
        expect(ErrorCode.AUTH_REQUIRED, () -> service.addTask(1, "X", Priority.LOW,
                NO_DEADLINE));
        expect(ErrorCode.AUTH_REQUIRED, () -> service.getTasks(1));
        expect(ErrorCode.AUTH_REQUIRED, () -> service.getTask(1));
        expect(ErrorCode.AUTH_REQUIRED, () -> service.editTask(1, Optional.empty(),
                Optional.empty(), false, NO_DEADLINE));
        expect(ErrorCode.AUTH_REQUIRED, () -> service.changeTaskStatus(1, TaskStatus.COMPLETED));
        expect(ErrorCode.AUTH_REQUIRED, () -> service.deleteTask(1, true));
        expect(ErrorCode.AUTH_REQUIRED, service::getOverdueTasks);
    }

    private static void verifyNotFound(TodoService service, long listId, long taskId) {
        expect(ErrorCode.NOT_FOUND, () -> service.deleteList(listId));
        expect(ErrorCode.NOT_FOUND, () -> service.addTask(listId, "X", Priority.LOW,
                NO_DEADLINE));
        expect(ErrorCode.NOT_FOUND, () -> service.getTasks(listId));
        expect(ErrorCode.NOT_FOUND, () -> service.getTask(taskId));
        expect(ErrorCode.NOT_FOUND, () -> service.editTask(taskId, Optional.of("Changed"),
                Optional.empty(), false, NO_DEADLINE));
        expect(ErrorCode.NOT_FOUND, () -> service.changeTaskStatus(taskId, TaskStatus.COMPLETED));
        expect(ErrorCode.NOT_FOUND, () -> service.deleteTask(taskId, true));
        expect(ErrorCode.NOT_FOUND, () -> service.deleteTask(taskId, false));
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

    private static final class MutableClock extends Clock {
        private LocalDate date;

        private MutableClock(LocalDate date) {
            this.date = date;
        }

        private void setDate(LocalDate date) {
            this.date = date;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant(), zone);
        }

        @Override
        public Instant instant() {
            return date.atStartOfDay(ZoneOffset.UTC).toInstant();
        }
    }
}
