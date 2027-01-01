package tests;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

import cli.TodoCli;
import model.DomainException;
import model.ErrorCode;
import model.Priority;
import model.TaskStatus;
import model.TodoList;
import model.User;
import repository.RepositoryException;
import repository.TodoListRepository;
import repository.UserRepository;
import repository.memory.InMemoryTodoListRepository;
import repository.memory.InMemoryUserRepository;
import service.AccountService;
import service.DataAccessException;
import service.PasswordHasher;
import service.TaskView;
import service.TodoService;

public final class DependencyInjectionTest {
    private static int passed;
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 1);

    private DependencyInjectionTest() {
    }

    public static void main(String[] args) {
        FaultyUserRepository users = new FaultyUserRepository();
        FaultyTodoListRepository lists = new FaultyTodoListRepository();
        PasswordHasher hasher = new PasswordHasher();
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(),
                ZoneOffset.UTC);
        AccountService accounts = new AccountService(users, hasher);
        TodoService todos = new TodoService(accounts, lists, clock);

        expectDomain(ErrorCode.INVALID_CREDENTIALS,
                () -> accounts.login("missing", "password1"));
        users.failRead = true;
        expectData(() -> accounts.login("missing", "password1"));
        expectData(() -> accounts.register("alice", "password1"));
        check(!accounts.isLoggedIn(), "Read failure leaves guest session");
        users.failRead = false;
        users.failWrite = true;
        expectData(() -> accounts.register("alice", "password1"));
        check(users.nextId() == 1 && users.findByUsername("alice").isEmpty(),
                "Failed account write preserves data and ID");
        users.failWrite = false;
        check(accounts.register("alice", "password1") == 1, "Account registered");
        accounts.login("alice", "password1");

        check(todos.getLists().isEmpty(), "Successful empty owner query");
        check(todos.getOverdueTasks().isEmpty(), "Successful empty overdue query");
        expectDomain(ErrorCode.NOT_FOUND, () -> todos.getTasks(99));

        lists.failRead = true;
        expectData(todos::getLists);
        expectData(todos::getOverdueTasks);
        expectData(() -> todos.getTasks(99));
        expectData(() -> todos.getTask(99));
        expectData(() -> todos.createList("Work"));
        lists.failRead = false;

        lists.failWrite = true;
        expectData(() -> todos.createList("Work"));
        check(todos.getLists().isEmpty() && lists.nextListId() == 1,
                "Failed list insert leaves no list or consumed ID");
        lists.failWrite = false;
        long listId = todos.createList("Work").id();

        lists.failWrite = true;
        expectData(() -> todos.addTask(listId, "Read", Priority.HIGH, Optional.of(TODAY)));
        check(todos.getTasks(listId).isEmpty() && lists.nextTaskId() == 1,
                "Failed task save leaves no task or consumed ID");
        lists.failWrite = false;
        long taskId = todos.addTask(listId, "Read", Priority.HIGH, Optional.of(TODAY)).id();
        TaskView original = todos.getTask(taskId);

        lists.failWrite = true;
        expectData(() -> todos.editTask(taskId, Optional.of("New"), Optional.of(Priority.LOW),
                true, Optional.empty()));
        check(todos.getTask(taskId).equals(original), "Failed edit does not mutate stored task");
        expectData(() -> todos.changeTaskStatus(taskId, TaskStatus.COMPLETED));
        check(todos.getTask(taskId).equals(original), "Failed status change leaves original");
        check(!todos.deleteTask(taskId, false), "Cancellation does not attempt a write");
        expectData(() -> todos.deleteTask(taskId, true));
        check(todos.getTask(taskId).equals(original), "Failed deletion preserves task");
        expectDomain(ErrorCode.LIST_NOT_EMPTY, () -> todos.deleteList(listId));
        lists.failWrite = false;
        todos.deleteTask(taskId, true);

        lists.failWrite = true;
        expectData(() -> todos.deleteList(listId));
        check(todos.getLists().size() == 1 && todos.getTasks(listId).isEmpty(),
                "Failed list deletion preserves empty list");
        lists.failWrite = false;

        // Alternate service instance uses the same repository contract and stored data.
        TodoService otherInstance = new TodoService(accounts, lists, clock);
        check(otherInstance.getLists().get(0).id() == listId, "Repository can be shared");
        TaskView recreated = otherInstance.addTask(listId, "Next", Priority.LOW, Optional.empty());
        check(recreated.id() == taskId + 1, "Repository owns ID sequence across service instances");

        accounts.logout();
        lists.failRead = true;
        expectDomain(ErrorCode.AUTH_REQUIRED, todos::getLists);
        expectDomain(ErrorCode.AUTH_REQUIRED, () -> todos.getTask(99));

        // The CLI only sees a service-layer failure, never a raw repository error.
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (Scanner input = new Scanner("2\nalice\npassword1\n5\n0\n");
                PrintStream output = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            new TodoCli(input, output, accounts, todos).run();
        }
        String transcript = buffer.toString(StandardCharsets.UTF_8);
        check(transcript.contains("Data access failed. Please try again."),
                "CLI reports a storage failure");
        check(!transcript.contains("You have no lists."), "Failure is not an empty result");
        check(!transcript.contains("Simulated repository failure"), "Internal details hidden");

        System.out.println("Dependency injection tests passed: " + passed);
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
        passed++;
    }

    private static void expectData(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected data access failure");
        } catch (DataAccessException error) {
            check(error.getCause() instanceof RepositoryException,
                    "Service translates repository failure and retains cause");
        }
    }

    private static void expectDomain(ErrorCode code, Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected " + code);
        } catch (DomainException error) {
            check(error.getCode() == code, "Expected " + code + ", got " + error.getCode());
        }
    }

    private static void failIf(boolean failure) {
        if (failure) {
            throw new RepositoryException("Simulated repository failure");
        }
    }

    private static final class FaultyUserRepository implements UserRepository {
        private final UserRepository delegate = new InMemoryUserRepository();
        private boolean failRead;
        private boolean failWrite;

        @Override public Optional<User> findByUsername(String username) {
            failIf(failRead);
            return delegate.findByUsername(username);
        }

        @Override public long nextId() {
            failIf(failRead);
            return delegate.nextId();
        }

        @Override public void insert(User user) {
            failIf(failWrite);
            delegate.insert(user);
        }
    }

    private static final class FaultyTodoListRepository implements TodoListRepository {
        private final TodoListRepository delegate = new InMemoryTodoListRepository();
        private boolean failRead;
        private boolean failWrite;

        @Override public Optional<TodoList> findById(long id) {
            failIf(failRead);
            return delegate.findById(id);
        }

        @Override public List<TodoList> findByOwnerId(long ownerId) {
            failIf(failRead);
            return delegate.findByOwnerId(ownerId);
        }

        @Override public long nextListId() {
            failIf(failRead);
            return delegate.nextListId();
        }

        @Override public long nextTaskId() {
            failIf(failRead);
            return delegate.nextTaskId();
        }

        @Override public void insert(TodoList list) {
            failIf(failWrite);
            delegate.insert(list);
        }

        @Override public void update(TodoList list) {
            failIf(failWrite);
            delegate.update(list);
        }

        @Override public void deleteById(long id) {
            failIf(failWrite);
            delegate.deleteById(id);
        }
    }
}
