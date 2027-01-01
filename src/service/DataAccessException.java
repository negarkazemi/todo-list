package service;

/** Application-level storage failure; does not expose persistence details to the CLI. */
public final class DataAccessException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    DataAccessException(Throwable cause) {
        super("Data access failed. Please try again.", cause);
    }
}
