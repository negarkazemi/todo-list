package repository;

import java.util.List;
import java.util.Optional;

import model.TodoList;

/** Stores each list as an aggregate containing its tasks. */
public interface TodoListRepository {

    /**
     * Returns an independent aggregate snapshot for the ID, or Optional.empty()
     * if absent. Access failure throws RepositoryException.
     */
    Optional<TodoList> findById(long id);

    /**
     * Returns all lists of the owner in insertion order as independent snapshots
     * in an unmodifiable collection. No matches returns an empty list.
     * Access failure throws RepositoryException, never an empty list.
     */
    List<TodoList> findByOwnerId(long ownerId);

    /** Returns the next list ID without consuming it; failure throws RepositoryException. */
    long nextListId();

    /** Returns the next globally unique task ID without consuming it; failure throws RepositoryException. */
    long nextTaskId();

    /**
     * Inserts a non-null, empty list with nextListId() and a name unique for its owner.
     * Stores a snapshot; advances the list ID only on success.
     * Storage or integrity failure throws RepositoryException without changing state.
     */
    void insert(TodoList list);

    /**
     * Replaces a stored list by a non-null independent snapshot of the same identity,
     * owner and name. Existing tasks may be edited or removed.
     * Each update may introduce at most one task, whose ID must equal nextTaskId().
     * The global task ID advances only if that new task is successfully stored.
     * No alias to mutable caller-owned state may be retained. Failure is atomic
     * and reported as RepositoryException. Updates assume a fresh snapshot and no
     * concurrent writers.
     */
    void update(TodoList list);

    /**
     * Deletes an existing empty list. IDs are not reused.
     * Absent/nonempty targets or access failure throw RepositoryException
     * without changing state.
     */
    void deleteById(long id);
}
