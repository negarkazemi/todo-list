package service;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import model.DomainException;
import model.ErrorCode;
import model.User;
import repository.UserRepository;

public final class AccountService {
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private OptionalLong currentUserId;

    public AccountService(UserRepository users, PasswordHasher passwordHasher) {
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.users = Objects.requireNonNull(users, "users");
        this.currentUserId = OptionalLong.empty();
    }

    public long register(String username, String password) {
        String normalizedUsername = username == null ? "" : username.strip();
        if (normalizedUsername.isEmpty()) {
            throw new DomainException(ErrorCode.USERNAME_REQUIRED);
        }
        if (findByUsername(normalizedUsername).isPresent()) {
            throw new DomainException(ErrorCode.DUPLICATE_USERNAME);
        }
        if (password == null || password.isBlank()
                || password.codePointCount(0, password.length()) < MIN_PASSWORD_LENGTH) {
            throw new DomainException(ErrorCode.INVALID_PASSWORD);
        }

        long id = RepositoryAccess.read(users::nextId);
        String passwordHash = passwordHasher.hash(password);
        User user = new User(id, normalizedUsername, passwordHash);
        RepositoryAccess.write(() -> users.insert(user));
        return id;
    }

    public void login(String username, String password) {
        String normalizedUsername = username == null ? "" : username.strip();
        User user = findByUsername(normalizedUsername)
                .orElseThrow(() -> new DomainException(ErrorCode.INVALID_CREDENTIALS));
        if (!passwordHasher.matches(password, user.getPasswordHash())) {
            throw new DomainException(ErrorCode.INVALID_CREDENTIALS);
        }
        currentUserId = OptionalLong.of(user.getId());
    }

    public void logout() {
        currentUserId = OptionalLong.empty();
    }

    public boolean isLoggedIn() {
        return currentUserId.isPresent();
    }

    public long requireCurrentUserId() {
        return currentUserId.orElseThrow(
                () -> new DomainException(ErrorCode.AUTH_REQUIRED));
    }

    private Optional<User> findByUsername(String username) {
        return RepositoryAccess.read(() -> users.findByUsername(username));
    }
}
