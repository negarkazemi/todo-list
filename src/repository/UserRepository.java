package repository;

import java.util.Optional;

import model.User;

/** Account persistence contract for the single-process, single-threaded application. */
public interface UserRepository {

    /**
     * Finds a user by an already normalized, non-null username, case-sensitively.
     * An absent account returns Optional.empty(); access failure throws RepositoryException.
     * User is immutable; the result cannot modify stored state.
     */
    Optional<User> findByUsername(String username);

    /**
     * Returns the next positive account ID without reserving or consuming it.
     * Access failure throws RepositoryException.
     */
    long nextId();

    /**
     * Inserts a non-null new account with the next ID and a unique username.
     * Consumes the ID on success only. No existing account is replaced.
     * A storage or integrity failure throws RepositoryException without changing state.
     */
    void insert(User user);
}
