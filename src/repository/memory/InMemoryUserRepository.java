package repository.memory;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import model.User;
import repository.RepositoryException;
import repository.UserRepository;

public final class InMemoryUserRepository implements UserRepository {
    private final Map<String, User> usersByUsername = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Optional<User> findByUsername(String username) {
        Objects.requireNonNull(username, "username");
        return Optional.ofNullable(usersByUsername.get(username));
    }

    @Override
    public long nextId() {
        return nextId;
    }

    @Override
    public void insert(User user) {
        Objects.requireNonNull(user, "user");
        if (user.getId() != nextId || usersByUsername.containsKey(user.getUsername())) {
            throw new RepositoryException("Account identity or username conflicts with stored data.");
        }
        if (nextId == Long.MAX_VALUE) {
            throw new RepositoryException("Account ID range exhausted.");
        }
        usersByUsername.put(user.getUsername(), user);
        nextId++;
    }
}
