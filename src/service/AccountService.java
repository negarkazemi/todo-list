package service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import model.DomainException;
import model.ErrorCode;
import model.User;

public final class AccountService {
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final Map<Long, User> users;
    private final PasswordHasher passwordHasher;
    private OptionalLong currentUserId;
    private long nextUserId;

    public AccountService(PasswordHasher passwordHasher) {
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.users = new LinkedHashMap<>();
        this.currentUserId = OptionalLong.empty();
        this.nextUserId = 1;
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

        long id = nextUserId;
        long followingId = Math.incrementExact(id);
        String passwordHash = passwordHasher.hash(password);
        User user = new User(id, normalizedUsername, passwordHash);
        users.put(id, user);
        nextUserId = followingId;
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
        return users.values().stream()
                .filter(user -> user.getUsername().equals(username))
                .findFirst();
    }
}
