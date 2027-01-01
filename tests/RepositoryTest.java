package tests;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import model.Priority;
import model.TaskDetails;
import model.TaskStatus;
import model.TodoList;
import model.User;
import repository.RepositoryException;
import repository.TodoListRepository;
import repository.UserRepository;
import repository.memory.InMemoryTodoListRepository;
import repository.memory.InMemoryUserRepository;

public final class RepositoryTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 1);
    private static int passed;

    private RepositoryTest() {
    }

    public static void main(String[] args) {
        UserRepository users = new InMemoryUserRepository();
        check(users.findByUsername("alice").isEmpty(), "Missing user is empty");
        check(users.nextId() == 1 && users.nextId() == 1, "Reading ID does not consume it");
        User alice = new User(users.nextId(), "alice", "test-hash");
        users.insert(alice);
        check(users.findByUsername("alice").orElseThrow().equals(alice), "Stored account found");
        check(users.findByUsername("Alice").isEmpty(), "Case-sensitive lookup");
        check(users.nextId() == 2, "Account ID advanced after insert");
        expectFailure(() -> users.insert(new User(2, "alice", "test-hash")));
        expectFailure(() -> users.insert(new User(1, "other", "test-hash")));
        check(users.nextId() == 2 && users.findByUsername("other").isEmpty(),
                "Rejected insertion did not consume ID or create user");
        users.insert(new User(users.nextId(), "bob", "test-hash"));
        check(users.findByUsername("bob").orElseThrow().getId() == 2, "Second account");

        TodoListRepository lists = new InMemoryTodoListRepository();
        check(lists.findById(99).isEmpty(), "Missing list is empty");
        check(lists.findByOwnerId(1).isEmpty(), "Missing owner lists are empty");
        check(lists.nextListId() == 1 && lists.nextTaskId() == 1, "Initial IDs");
        TodoList work = new TodoList(1, 1, "Work");
        lists.insert(work);
        expectFailure(() -> lists.insert(new TodoList(2, 1, "Work")));
        check(lists.nextListId() == 2, "Duplicate list does not consume ID");
        lists.insert(new TodoList(2, 2, "Work"));
        lists.insert(new TodoList(3, 1, "Home"));
        check(lists.findByOwnerId(1).stream().map(TodoList::getId).toList()
                .equals(List.of(1L, 3L)), "Owner filtering preserves insertion order");
        check(lists.findByOwnerId(2).size() == 1, "Other owner isolated");
        try {
            lists.findByOwnerId(1).clear();
            throw new AssertionError("Collection should be unmodifiable");
        } catch (UnsupportedOperationException expected) {
            passed++;
        }

        TaskDetails details = new TaskDetails("Test", Priority.HIGH, Optional.of(TODAY));
        work.addTask(lists.nextTaskId(), details, TODAY);
        check(lists.findById(1).orElseThrow().isEmpty(), "Insert does not retain caller reference");
        lists.update(work);
        check(lists.nextTaskId() == 2, "Successful task insertion advances ID");
        work.changeTaskStatus(1, TaskStatus.COMPLETED);
        check(lists.findById(1).orElseThrow().findTask(1).orElseThrow().getStatus()
                == TaskStatus.PENDING, "Update does not retain caller task reference");

        TodoList copy = lists.findById(1).orElseThrow();
        copy.changeTaskStatus(1, TaskStatus.COMPLETED);
        check(lists.findById(1).orElseThrow().findTask(1).orElseThrow().getStatus()
                == TaskStatus.PENDING, "Find returns detached task state");
        lists.update(copy);
        check(lists.findById(1).orElseThrow().findTask(1).orElseThrow().getStatus()
                == TaskStatus.COMPLETED, "Update commits new state");
        check(lists.nextTaskId() == 2, "Updating existing task does not consume ID");

        TodoList ownerCopy = lists.findByOwnerId(1).get(0);
        check(ownerCopy.findTask(1).orElseThrow().getDetails().getDeadline()
                .orElseThrow().equals(TODAY), "Copy preserves original deadline");
        check(ownerCopy.findTask(1).orElseThrow().getStatus() == TaskStatus.COMPLETED,
                "Copy preserves completed state");
        ownerCopy.removeTask(1);
        check(!lists.findById(1).orElseThrow().isEmpty(), "Owner query snapshot detached");
        expectFailure(() -> lists.deleteById(1));
        check(!lists.findById(1).orElseThrow().isEmpty(), "Rejected deletion unchanged");

        TodoList bob = lists.findById(2).orElseThrow();
        bob.addTask(1, details, TODAY);
        final TodoList conflictingTask = bob;
        expectFailure(() -> lists.update(conflictingTask));
        check(lists.findById(2).orElseThrow().isEmpty() && lists.nextTaskId() == 2,
                "Task ID cannot be reused across owners");
        bob = lists.findById(2).orElseThrow();
        bob.addTask(2, details, TODAY);
        bob.addTask(3, details, TODAY);
        final TodoList tooManyTasks = bob;
        expectFailure(() -> lists.update(tooManyTasks));
        check(lists.findById(2).orElseThrow().isEmpty() && lists.nextTaskId() == 2,
                "Rejected aggregate update is atomic");

        lists.update(ownerCopy);
        lists.deleteById(1);
        check(lists.findById(1).isEmpty(), "Delete empty stored list");
        check(lists.nextListId() == 4 && lists.nextTaskId() == 2, "Deleted IDs not reused");
        expectFailure(() -> lists.deleteById(1));
        expectFailure(() -> lists.update(new TodoList(2, 1, "Work")));
        check(lists.findById(2).orElseThrow().getOwnerId() == 2, "Owner is unchanged");
        expectFailure(() -> lists.update(new TodoList(99, 1, "Unknown")));

        TodoList oldDeadline = lists.findById(3).orElseThrow();
        oldDeadline.addTask(lists.nextTaskId(), details, TODAY);
        lists.update(oldDeadline);
        TodoList readAgain = lists.findById(3).orElseThrow();
        check(readAgain.findTask(2).orElseThrow().isOverdue(TODAY.plusDays(1)),
                "Copy preserves overdue behavior");

        System.out.println("Repository tests passed: " + passed);
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
        passed++;
    }

    private static void expectFailure(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected repository failure");
        } catch (RepositoryException expected) {
            passed++;
        }
    }
}
