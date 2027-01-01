package service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import model.DomainException;
import model.ErrorCode;
import model.Priority;
import model.Task;
import model.TaskDetails;
import model.TaskStatus;
import model.TodoList;
import repository.TodoListRepository;

public final class TodoService {
    private final AccountService accounts;
    private final Clock clock;
    private final TodoListRepository lists;

    public TodoService(AccountService accounts, TodoListRepository lists, Clock clock) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.lists = Objects.requireNonNull(lists, "lists");
    }

    public ListView createList(String name) {
        long ownerId = accounts.requireCurrentUserId();
        TodoList list = new TodoList(RepositoryAccess.read(lists::nextListId), ownerId, name);
        boolean duplicate = findListsByOwner(ownerId).stream()
                .anyMatch(existing -> existing.getName().equals(list.getName()));
        if (duplicate) {
            throw new DomainException(ErrorCode.DUPLICATE_LIST_NAME);
        }
        RepositoryAccess.write(() -> lists.insert(list));
        return toListView(list);
    }

    public List<ListView> getLists() {
        long ownerId = accounts.requireCurrentUserId();
        return findListsByOwner(ownerId).stream()
                .map(this::toListView)
                .toList();
    }

    public void deleteList(long listId) {
        long ownerId = accounts.requireCurrentUserId();
        TodoList list = requireOwnedList(listId, ownerId);
        if (!list.isEmpty()) {
            throw new DomainException(ErrorCode.LIST_NOT_EMPTY);
        }
        RepositoryAccess.write(() -> lists.deleteById(listId));
    }

    public TaskView addTask(long listId, String title, Priority priority,
                            Optional<LocalDate> deadline) {
        long ownerId = accounts.requireCurrentUserId();
        TodoList list = requireOwnedList(listId, ownerId);
        LocalDate today = LocalDate.now(clock);
        TaskDetails details = new TaskDetails(title, priority, deadline);
        long taskId = RepositoryAccess.read(lists::nextTaskId);
        Task task = list.addTask(taskId, details, today);
        RepositoryAccess.write(() -> lists.update(list));
        return toTaskView(task);
    }

    public List<TaskView> getTasks(long listId) {
        long ownerId = accounts.requireCurrentUserId();
        return requireOwnedList(listId, ownerId).getTasks().stream()
                .map(this::toTaskView)
                .toList();
    }

    public TaskView getTask(long taskId) {
        long ownerId = accounts.requireCurrentUserId();
        TodoList list = requireOwnedListContainingTask(taskId, ownerId);
        return toTaskView(list.findTask(taskId).orElseThrow());
    }

    public TaskView editTask(long taskId, Optional<String> title,
                             Optional<Priority> priority, boolean replaceDeadline,
                             Optional<LocalDate> deadline) {
        long ownerId = accounts.requireCurrentUserId();
        TodoList list = requireOwnedListContainingTask(taskId, ownerId);
        Task task = list.findTask(taskId).orElseThrow();
        if (task.getStatus() != TaskStatus.PENDING) {
            throw new DomainException(ErrorCode.TASK_NOT_EDITABLE);
        }
        if (title == null) {
            throw new DomainException(ErrorCode.INVALID_TITLE);
        }
        if (priority == null) {
            throw new DomainException(ErrorCode.INVALID_PRIORITY);
        }
        if (deadline == null || (!replaceDeadline && deadline.isPresent())) {
            throw new DomainException(ErrorCode.INVALID_DEADLINE);
        }

        LocalDate today = LocalDate.now(clock);
        // Explicitly supplied deadlines must be valid even if equal to the old one.
        if (replaceDeadline && deadline.filter(date -> date.isBefore(today)).isPresent()) {
            throw new DomainException(ErrorCode.INVALID_DEADLINE);
        }

        TaskDetails oldDetails = task.getDetails();
        TaskDetails newDetails = new TaskDetails(
                title.orElse(oldDetails.getTitle()),
                priority.orElse(oldDetails.getPriority()),
                replaceDeadline ? deadline : oldDetails.getDeadline());
        list.editTask(taskId, newDetails, today);
        RepositoryAccess.write(() -> lists.update(list));
        return toTaskView(task);
    }

    public TaskView changeTaskStatus(long taskId, TaskStatus status) {
        long ownerId = accounts.requireCurrentUserId();
        TodoList list = requireOwnedListContainingTask(taskId, ownerId);
        list.changeTaskStatus(taskId, status);
        RepositoryAccess.write(() -> lists.update(list));
        return toTaskView(list.findTask(taskId).orElseThrow());
    }

    public boolean deleteTask(long taskId, boolean confirmed) {
        long ownerId = accounts.requireCurrentUserId();
        TodoList list = requireOwnedListContainingTask(taskId, ownerId);
        if (!confirmed) {
            return false;
        }
        list.removeTask(taskId);
        RepositoryAccess.write(() -> lists.update(list));
        return true;
    }

    public List<OverdueTaskView> getOverdueTasks() {
        long ownerId = accounts.requireCurrentUserId();
        LocalDate today = LocalDate.now(clock);
        List<OverdueTaskView> overdue = new ArrayList<>();
        for (TodoList list : findListsByOwner(ownerId)) {
            for (Task task : list.getTasks()) {
                if (task.isOverdue(today)) {
                    overdue.add(new OverdueTaskView(list.getName(), toTaskView(task)));
                }
            }
        }
        overdue.sort(Comparator
                .comparing((OverdueTaskView view) -> view.task().deadline().orElseThrow())
                .thenComparingLong(view -> view.task().id()));
        return List.copyOf(overdue);
    }

    private TodoList requireOwnedList(long listId, long ownerId) {
        return RepositoryAccess.read(() -> lists.findById(listId))
                .filter(list -> list.getOwnerId() == ownerId)
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND));
    }

    private TodoList requireOwnedListContainingTask(long taskId, long ownerId) {
        return findListsByOwner(ownerId).stream()
                .filter(list -> list.findTask(taskId).isPresent())
                .findFirst()
                .orElseThrow(() -> new DomainException(ErrorCode.NOT_FOUND));
    }

    private List<TodoList> findListsByOwner(long ownerId) {
        return RepositoryAccess.read(() -> lists.findByOwnerId(ownerId));
    }

    private ListView toListView(TodoList list) {
        return new ListView(list.getId(), list.getName(), list.remainingCount());
    }

    private TaskView toTaskView(Task task) {
        TaskDetails details = task.getDetails();
        return new TaskView(task.getId(), details.getTitle(), details.getPriority(),
                details.getDeadline(), task.getStatus());
    }
}
