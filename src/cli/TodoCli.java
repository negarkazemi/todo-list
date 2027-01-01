package cli;

import java.io.PrintStream;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Scanner;

import model.DomainException;
import model.ErrorCode;
import model.Priority;
import model.TaskStatus;
import service.AccountService;
import service.DataAccessException;
import service.ListView;
import service.OverdueTaskView;
import service.TaskView;
import service.TodoService;

public final class TodoCli {
    private final Scanner scanner;
    private final PrintStream out;
    private final AccountService accounts;
    private final TodoService todos;
    private boolean running;

    public TodoCli(Scanner scanner, PrintStream out,
                   AccountService accounts, TodoService todos) {
        this.scanner = Objects.requireNonNull(scanner, "scanner");
        this.out = Objects.requireNonNull(out, "out");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.todos = Objects.requireNonNull(todos, "todos");
    }

    public void run() {
        running = true;
        out.println("To-Do List");
        try {
            while (running) {
                if (accounts.isLoggedIn()) {
                    showUserMenu();
                    runAction(() -> handleUserChoice(readChoice("Choice: ")));
                } else {
                    showGuestMenu();
                    runAction(() -> handleGuestChoice(readChoice("Choice: ")));
                }
            }
        } catch (NoSuchElementException endOfInput) {
            // End of input closes the CLI without changing unfinished operations.
        } finally {
            running = false;
            accounts.logout();
            out.println("Goodbye.");
        }
    }

    private void showGuestMenu() {
        out.println();
        out.println("Guest Menu");
        out.println("1) Register");
        out.println("2) Log in");
        out.println("0) Exit");
    }

    private void showUserMenu() {
        out.println();
        out.println("User Menu");
        out.println("3) Log out");
        out.println("4) Create list");
        out.println("5) View lists");
        out.println("6) Delete list");
        out.println("7) Add task");
        out.println("8) View tasks");
        out.println("9) Edit task");
        out.println("10) Change task status");
        out.println("11) Delete task");
        out.println("12) View overdue tasks");
        out.println("0) Exit");
    }

    private void handleGuestChoice(int choice) {
        switch (choice) {
            case 0 -> running = false;
            case 1 -> register();
            case 2 -> login();
            case 4, 5, 6, 7, 8, 9, 10, 11, 12 -> showError(ErrorCode.AUTH_REQUIRED);
            default -> out.println("Invalid option.");
        }
    }

    private void handleUserChoice(int choice) {
        switch (choice) {
            case 0 -> running = false;
            case 3 -> logout();
            case 4 -> createList();
            case 5 -> showLists();
            case 6 -> deleteList();
            case 7 -> addTask();
            case 8 -> showTasks();
            case 9 -> editTask();
            case 10 -> changeTaskStatus();
            case 11 -> deleteTask();
            case 12 -> showOverdueTasks();
            default -> out.println("Invalid option.");
        }
    }

    private void register() {
        String username = readLine("Username: ");
        String password = readLine("Password: ");
        long id = accounts.register(username, password);
        out.println("Registration successful. Account ID: " + id);
    }

    private void login() {
        String username = readLine("Username: ");
        String password = readLine("Password: ");
        accounts.login(username, password);
        out.println("Login successful.");
    }

    private void logout() {
        accounts.logout();
        out.println("Logged out.");
    }

    private void createList() {
        ListView list = todos.createList(readLine("List name: "));
        out.println("List created. ID: " + list.id());
    }

    private void showLists() {
        List<ListView> lists = todos.getLists();
        if (lists.isEmpty()) {
            out.println("You have no lists.");
            return;
        }
        for (ListView list : lists) {
            out.println("ID: " + list.id() + " | Name: " + list.name()
                    + " | Remaining tasks: " + list.remainingCount());
        }
    }

    private void deleteList() {
        todos.deleteList(readId("List ID: "));
        out.println("List deleted.");
    }

    private void addTask() {
        long listId = readId("List ID: ");
        String title = readLine("Task title: ");
        Priority priority = readPriority();
        Optional<LocalDate> deadline = readDeadline();
        TaskView task = todos.addTask(listId, title, priority, deadline);
        out.println("Task created. ID: " + task.id());
    }

    private void showTasks() {
        List<TaskView> tasks = todos.getTasks(readId("List ID: "));
        if (tasks.isEmpty()) {
            out.println("This list has no tasks.");
            return;
        }
        tasks.forEach(this::printTask);
    }

    private void editTask() {
        long id = readId("Task ID: ");
        printTask(todos.getTask(id));
        String newTitle = readLine("New title (blank = keep current): ");
        Optional<String> title = newTitle.isEmpty()
                ? Optional.empty() : Optional.of(newTitle);
        String priorityInput = readLine("New priority (1 Low, 2 Medium, 3 High, blank = keep current): ");
        Optional<Priority> priority = priorityInput.isEmpty()
                ? Optional.empty() : Optional.of(parsePriority(priorityInput));

        int deadlineChoice = readChoice("Deadline (1 Keep, 2 Remove, 3 Set new): ");
        boolean replaceDeadline;
        Optional<LocalDate> deadline;
        switch (deadlineChoice) {
            case 1 -> {
                replaceDeadline = false;
                deadline = Optional.empty();
            }
            case 2 -> {
                replaceDeadline = true;
                deadline = Optional.empty();
            }
            case 3 -> {
                replaceDeadline = true;
                deadline = readDeadline();
                if (deadline.isEmpty()) {
                    throw new DomainException(ErrorCode.INVALID_DEADLINE);
                }
            }
            default -> throw new DomainException(ErrorCode.INVALID_DEADLINE);
        }
        TaskView task = todos.editTask(id, title, priority, replaceDeadline, deadline);
        out.println("Task updated.");
        printTask(task);
    }

    private void changeTaskStatus() {
        long id = readId("Task ID: ");
        printTask(todos.getTask(id));
        TaskView task = todos.changeTaskStatus(id, readStatus());
        out.println("Task status changed: " + formatStatus(task.status()));
    }

    private void deleteTask() {
        long id = readId("Task ID: ");
        printTask(todos.getTask(id));
        boolean confirmed = confirmDeletion();
        if (todos.deleteTask(id, confirmed)) {
            out.println("Task deleted.");
        } else {
            out.println("Task deletion cancelled.");
        }
    }

    private void showOverdueTasks() {
        List<OverdueTaskView> tasks = todos.getOverdueTasks();
        if (tasks.isEmpty()) {
            out.println("You have no overdue tasks.");
            return;
        }
        for (OverdueTaskView item : tasks) {
            out.println("List name: " + item.listName());
            printTask(item.task());
        }
    }

    private String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        return scanner.nextLine();
    }

    private int readChoice(String prompt) {
        try {
            return Integer.parseInt(readLine(prompt).strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Choice must be an integer.");
        }
    }

    private long readId(String prompt) {
        try {
            return Long.parseLong(readLine(prompt).strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("ID must be an integer.");
        }
    }

    private Priority readPriority() {
        return parsePriority(readLine("Priority (1 Low, 2 Medium, 3 High): "));
    }

    private Priority parsePriority(String input) {
        return switch (input.strip().toLowerCase(Locale.ROOT)) {
            case "1", "۱", "low" -> Priority.LOW;
            case "2", "۲", "medium" -> Priority.MEDIUM;
            case "3", "۳", "high" -> Priority.HIGH;
            default -> throw new DomainException(ErrorCode.INVALID_PRIORITY);
        };
    }

    private TaskStatus readStatus() {
        return switch (readLine("New status (1 Pending, 2 Completed): ").strip().toLowerCase(Locale.ROOT)) {
            case "1", "۱", "pending" -> TaskStatus.PENDING;
            case "2", "۲", "completed" -> TaskStatus.COMPLETED;
            default -> throw new DomainException(ErrorCode.INVALID_STATUS);
        };
    }

    private Optional<LocalDate> readDeadline() {
        String input = readLine("Deadline (yyyy-MM-dd, blank = no deadline): ").strip();
        if (input.isEmpty()) {
            return Optional.empty();
        }
        if (!input.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw new DomainException(ErrorCode.INVALID_DEADLINE);
        }
        try {
            LocalDate deadline = LocalDate.parse(input);
            if (deadline.getYear() < 1) {
                throw new DomainException(ErrorCode.INVALID_DEADLINE);
            }
            return Optional.of(deadline);
        } catch (DateTimeParseException exception) {
            throw new DomainException(ErrorCode.INVALID_DEADLINE);
        }
    }

    private boolean confirmDeletion() {
        return switch (readLine("Confirm deletion (1 Yes, 0 No): ").strip().toLowerCase(Locale.ROOT)) {
            case "1", "۱", "yes", "y" -> true;
            case "0", "۰", "no", "n" -> false;
            default -> throw new IllegalArgumentException("Invalid confirmation. Task was not deleted.");
        };
    }

    private String formatDeadline(Optional<LocalDate> deadline) {
        return deadline.map(LocalDate::toString).orElse("No deadline (بدون مهلت)");
    }

    private String formatPriority(Priority priority) {
        return switch (priority) {
            case LOW -> "Low";
            case MEDIUM -> "Medium";
            case HIGH -> "High";
        };
    }

    private String formatStatus(TaskStatus status) {
        return switch (status) {
            case PENDING -> "Pending";
            case COMPLETED -> "Completed";
        };
    }

    private void printTask(TaskView task) {
        out.println("ID: " + task.id() + " | Title: " + task.title()
                + " | Priority: " + formatPriority(task.priority())
                + " | Deadline: " + formatDeadline(task.deadline())
                + " | Status: " + formatStatus(task.status()));
    }

    private void showError(ErrorCode code) {
        String message = switch (code) {
            case USERNAME_REQUIRED -> "Username is required.";
            case DUPLICATE_USERNAME -> "Username already exists.";
            case INVALID_PASSWORD -> "Password is required and must be at least 8 characters.";
            case INVALID_CREDENTIALS -> "Incorrect username or password.";
            case AUTH_REQUIRED -> "Please log in first.";
            case NOT_FOUND -> "Item not found (مورد یافت نشد)";
            case INVALID_LIST_NAME -> "List name must be 1 to 40 characters.";
            case DUPLICATE_LIST_NAME -> "A list with this name already exists.";
            case LIST_NOT_EMPTY -> "List is not empty and cannot be deleted.";
            case INVALID_TITLE -> "Task title must be 1 to 80 characters.";
            case INVALID_PRIORITY -> "Invalid priority.";
            case INVALID_DEADLINE -> "Deadline must be a valid Gregorian date on or after today.";
            case TASK_NOT_EDITABLE -> "Only pending tasks can be edited.";
            case INVALID_STATUS -> "Invalid status.";
            case SAME_STATUS -> "Requested status is already the current status.";
        };
        out.println(message);
    }

    private void runAction(Runnable action) {
        try {
            action.run();
        } catch (DomainException exception) {
            showError(exception.getCode());
        } catch (DataAccessException exception) {
            out.println(exception.getMessage());
        } catch (IllegalArgumentException exception) {
            out.println(exception.getMessage());
        }
    }
}
