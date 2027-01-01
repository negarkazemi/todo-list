package service;

import java.util.function.Supplier;

import repository.RepositoryException;

/** Translates only repository failures, preserving normal empty results. */
final class RepositoryAccess {
    private RepositoryAccess() {
    }

    static <T> T read(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (RepositoryException exception) {
            throw new DataAccessException(exception);
        }
    }

    static void write(Runnable operation) {
        try {
            operation.run();
        } catch (RepositoryException exception) {
            throw new DataAccessException(exception);
        }
    }
}
