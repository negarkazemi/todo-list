package repository.memory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import model.Task;
import model.TodoList;
import repository.RepositoryException;
import repository.TodoListRepository;

public final class InMemoryTodoListRepository implements TodoListRepository {
    private final Map<Long, TodoList> lists = new LinkedHashMap<>();
    private long nextListId = 1;
    private long nextTaskId = 1;

    @Override
    public Optional<TodoList> findById(long id) {
        return Optional.ofNullable(lists.get(id)).map(TodoList::copy);
    }

    @Override
    public List<TodoList> findByOwnerId(long ownerId) {
        return lists.values().stream()
                .filter(list -> list.getOwnerId() == ownerId)
                .map(TodoList::copy)
                .toList();
    }

    @Override
    public long nextListId() {
        return nextListId;
    }

    @Override
    public long nextTaskId() {
        return nextTaskId;
    }

    @Override
    public void insert(TodoList list) {
        Objects.requireNonNull(list, "list");
        boolean duplicateName = lists.values().stream()
                .anyMatch(existing -> existing.getOwnerId() == list.getOwnerId()
                        && existing.getName().equals(list.getName()));
        if (list.getId() != nextListId || !list.isEmpty() || duplicateName) {
            throw new RepositoryException("Invalid new list or list identity conflict.");
        }
        if (nextListId == Long.MAX_VALUE) {
            throw new RepositoryException("List ID range exhausted.");
        }
        TodoList snapshot = list.copy();
        lists.put(snapshot.getId(), snapshot);
        nextListId++;
    }

    @Override
    public void update(TodoList list) {
        Objects.requireNonNull(list, "list");
        TodoList previous = requireStoredList(list.getId());
        if (previous.getOwnerId() != list.getOwnerId()
                || !previous.getName().equals(list.getName())) {
            throw new RepositoryException("List owner or name cannot change.");
        }

        boolean addedTask = false;
        for (Task task : list.getTasks()) {
            if (previous.findTask(task.getId()).isEmpty()) {
                if (addedTask || task.getId() != nextTaskId
                        || nextTaskId == Long.MAX_VALUE) {
                    throw new RepositoryException("New task ID conflicts with stored data.");
                }
                addedTask = true;
            }
        }
        // Copy before replacing storage, so rejected operations cannot commit partial data.
        TodoList snapshot = list.copy();
        lists.put(snapshot.getId(), snapshot);
        if (addedTask) {
            nextTaskId++;
        }
    }

    @Override
    public void deleteById(long id) {
        TodoList previous = requireStoredList(id);
        if (!previous.isEmpty()) {
            throw new RepositoryException("Cannot delete a nonempty stored list.");
        }
        lists.remove(id);
    }

    private TodoList requireStoredList(long id) {
        TodoList list = lists.get(id);
        if (list == null) {
            throw new RepositoryException("Stored list does not exist.");
        }
        return list;
    }
}
