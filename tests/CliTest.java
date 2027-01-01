package tests;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Scanner;

import cli.TodoCli;
import model.Priority;
import model.TaskStatus;
import repository.memory.InMemoryUserRepository;
import repository.memory.InMemoryTodoListRepository;
import service.AccountService;
import service.PasswordHasher;
import service.TaskView;
import service.TodoService;

/** Scripted CLI checks; a fixed date makes the same scenarios repeatable. */
public final class CliTest {
    private static int passed;
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 1);

    private CliTest() {
    }

    public static void main(String[] args) {
        AccountService accounts = new AccountService(new InMemoryUserRepository(), new PasswordHasher());
        MutableClock clock = new MutableClock(TODAY);
        TodoService service = new TodoService(accounts, new InMemoryTodoListRepository(), clock);

        String first = run(accounts, service,
                "4",
                "1", " ", "password1",
                "1", "alice", "1234567",
                "1", "  alice  ", "password1",
                "1", "alice", "password2",
                "2", "alice", "wrong",
                "2", "alice", "password1",
                "5", "12",
                "4", " ",
                "4", "  Work  ",
                "4", "Work",
                "4", "Home",
                "5", "8", "1",
                "6", "2",
                "7", "1", " ", "1", "",
                "7", "1", "Bad priority", "4",
                "7", "1", "Bad date", "1", "2027-02-30",
                "7", "1", "Past date", "1", "2026-12-31",
                "7", "1", "  Read  ", "3", "2027-01-01",
                "7", "1", "Read", "1", "",
                "8", "1",
                "9", "1", "New title", "2", "3", "2026-12-31",
                "9", "1", "Revised", "2", "1",
                "9", "1", "", "", "2",
                "9", "1", "", "", "3", "2027-01-01",
                "10", "1", "2",
                "10", "1", "2",
                "9", "1", "Rejected", "", "1",
                "5", "6", "1",
                "11", "2", "0",
                "11", "2", "invalid",
                "11", "2", "1",
                "10", "1", "1",
                "3", "8",
                "0");

        contains(first, "Guest Menu", "English guest menu");
        contains(first, "User Menu", "English user menu");
        contains(first, "Please log in first.", "Guest protection");
        contains(first, "Username is required.", "Empty username");
        contains(first, "Password is required", "Short password");
        contains(first, "Registration successful. Account ID: 1", "Register");
        contains(first, "Username already exists.", "Duplicate username");
        contains(first, "Incorrect username or password.", "Failed login");
        contains(first, "Login successful.", "Successful login");
        contains(first, "You have no lists.", "Empty lists");
        contains(first, "You have no overdue tasks.", "Empty overdue");
        contains(first, "List name must be", "Invalid list name");
        contains(first, "List created. ID: 1", "Create list");
        contains(first, "A list with this name already exists.", "Duplicate list");
        contains(first, "ID: 1 | Name: Work | Remaining tasks: 0", "Empty list count");
        contains(first, "This list has no tasks.", "Empty tasks");
        contains(first, "List deleted.", "Delete empty list");
        contains(first, "Task title must be", "Invalid task title");
        contains(first, "Invalid priority.", "Invalid priority");
        contains(first, "Deadline must be a valid Gregorian date on or after today.",
                "Invalid calendar date and deadline");
        contains(first, "Task created. ID: 1", "Add task");
        contains(first, "Task created. ID: 2", "Duplicate title allowed");
        contains(first, "ID: 1 | Title: Read | Priority: High | Deadline: 2027-01-01 | Status: Pending",
                "All task fields");
        contains(first, "ID: 2 | Title: Read | Priority: Low | Deadline: No deadline (بدون مهلت)", "Optional deadline");
        contains(first, "Title: Revised | Priority: Medium | Deadline: 2027-01-01", "Edit title and priority");
        contains(first, "Title: Revised | Priority: Medium | Deadline: No deadline (بدون مهلت)", "Remove deadline");
        contains(first, "Task status changed: Completed", "Complete task");
        contains(first, "Requested status is already the current status.", "Reject same status");
        contains(first, "Only pending tasks can be edited.", "Reject editing completed task");
        contains(first, "List is not empty and cannot be deleted.", "Reject deleting nonempty list");
        contains(first, "Task deletion cancelled.", "Cancel deletion");
        contains(first, "Invalid confirmation. Task was not deleted.", "Invalid confirmation");
        contains(first, "Task deleted.", "Confirm deletion");
        contains(first, "Task status changed: Pending", "Reopen task");
        contains(first, "Logged out.", "Logout");
        check(!accounts.isLoggedIn(), "Session ended");

        accounts.login("alice", "password1");
        TaskView task = service.getTask(1);
        check(task.title().equals("Revised") && task.priority() == Priority.MEDIUM
                        && task.status() == TaskStatus.PENDING && task.deadline().orElseThrow().equals(TODAY),
                "Final task state matches valid operations only");
        check(service.getTasks(1).size() == 1, "Only confirmed deletion was applied");
        accounts.logout();
        clock.setDate(TODAY.plusDays(1));

        String second = run(accounts, service,
                "2", "alice", "password1", "12", "3",
                "1", "bob", "password2", "2", "bob", "password2",
                "5", "12", "8", "1", "8", "999",
                "6", "1", "9", "1", "10", "1", "11", "1",
                "4", "Work", "3",
                "2", "alice", "password1", "5", "8", "1",
                "10", "1", "2", "5", "6", "1",
                "11", "1", "1", "6", "1", "5", "12", "0");

        contains(second, "List name: Work", "Overdue results include list name");
        contains(second, "Title: Revised | Priority: Medium | Deadline: 2027-01-01", "Overdue fields");
        check(count(second, "Item not found (مورد یافت نشد)") == 6, "Foreign and missing IDs use identical error");
        contains(second, "ID: 1 | Name: Work | Remaining tasks: 1", "Alice's task survives rejection");
        contains(second, "ID: 1 | Name: Work | Remaining tasks: 0", "Completion updates count");
        contains(second, "List is not empty and cannot be deleted.", "Completed task prevents list deletion");
        contains(second, "Task deleted.", "Delete completed task");
        contains(second, "List deleted.", "Delete now empty list");
        contains(second, "You have no lists.", "Empty after deletion");
        contains(second, "You have no overdue tasks.", "No overdue results after deletion");
        check(!accounts.isLoggedIn(), "Exit ends session");
        accounts.login("bob", "password2");
        check(service.getLists().size() == 1 && service.getLists().get(0).name().equals("Work"),
                "Bob's own list remains");

        accounts.logout();
        String unfinished = run(accounts, service,
                "2", "bob", "password2", "7", "3", "unfinished");
        contains(unfinished, "Goodbye.", "EOF handled gracefully");
        accounts.login("bob", "password2");
        check(service.getTasks(3).isEmpty(), "EOF before complete input leaves data unchanged");
        accounts.logout();

        System.out.println("CLI tests passed: " + passed);
    }

    private static String run(AccountService accounts, TodoService service, String... inputs) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (Scanner scanner = new Scanner(String.join("\n", inputs) + "\n");
             PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            new TodoCli(scanner, out, accounts, service).run();
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private static void contains(String text, String expected, String description) {
        check(text.contains(expected), description + ": missing " + expected);
    }

    private static int count(String text, String target) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(target, index)) >= 0) {
            count++;
            index += target.length();
        }
        return count;
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
        passed++;
    }

    private static final class MutableClock extends Clock {
        private LocalDate date;

        private MutableClock(LocalDate date) {
            this.date = date;
        }

        private void setDate(LocalDate date) {
            this.date = date;
        }

        @Override public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant(), zone);
        }

        @Override public Instant instant() {
            return date.atStartOfDay(ZoneOffset.UTC).toInstant();
        }
    }
}
