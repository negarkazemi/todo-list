package tests;

import model.DomainException;
import model.ErrorCode;
import repository.memory.InMemoryUserRepository;
import service.AccountService;
import service.PasswordHasher;

public final class AccountServiceTest {
    private static int passed;

    private AccountServiceTest() {
    }

    public static void main(String[] args) {
        PasswordHasher hasher = new PasswordHasher();
        String password = "Example123";
        String firstHash = hasher.hash(password);
        String secondHash = hasher.hash(password);

        check(!firstHash.equals(password), "Raw password not returned");
        check(!firstHash.equals(secondHash), "Independent random salts");
        check(hasher.matches(password, firstHash), "Correct password matches");
        check(hasher.matches(password, secondHash), "Both salted hashes match");
        check(!hasher.matches("incorrect", firstHash), "Wrong password rejected");
        check(!hasher.matches(password, "invalid"), "Malformed hash rejected");
        check(!hasher.matches(password, "pbkdf2-sha256$600000$!$!"),
                "Invalid Base64 rejected");
        check(!hasher.matches(null, firstHash), "Null password rejected");

        AccountService accounts = new AccountService(new InMemoryUserRepository(), hasher);
        check(!accounts.isLoggedIn(), "Initial guest session");
        expect(ErrorCode.AUTH_REQUIRED, accounts::requireCurrentUserId);

        expect(ErrorCode.USERNAME_REQUIRED, () -> accounts.register("  ", password));
        expect(ErrorCode.USERNAME_REQUIRED, () -> accounts.register(null, password));
        expect(ErrorCode.INVALID_PASSWORD, () -> accounts.register("negar", "1234567"));
        expect(ErrorCode.INVALID_PASSWORD, () -> accounts.register("negar", null));
        expect(ErrorCode.INVALID_PASSWORD, () -> accounts.register("negar", "        "));

        long firstId = accounts.register("  negar  ", "12345678");
        check(firstId == 1, "Failed registration does not consume ID");
        check(!accounts.isLoggedIn(), "Registration does not create session");
        expect(ErrorCode.DUPLICATE_USERNAME,
                () -> accounts.register("negar", password));

        String otherPassword = " second password ";
        long secondId = accounts.register("other", otherPassword);
        check(secondId == 2 && secondId != firstId, "Unique account IDs");

        expect(ErrorCode.INVALID_CREDENTIALS, () -> accounts.login("unknown", password));
        check(!accounts.isLoggedIn(), "Unknown account remains guest");
        expect(ErrorCode.INVALID_CREDENTIALS, () -> accounts.login("negar", "wrong"));
        check(!accounts.isLoggedIn(), "Wrong password remains guest");
        expect(ErrorCode.INVALID_CREDENTIALS, () -> accounts.login("negar", null));

        accounts.login("  negar ", "12345678");
        check(accounts.isLoggedIn(), "Login creates session");
        check(accounts.requireCurrentUserId() == firstId, "Correct identity");
        accounts.logout();
        check(!accounts.isLoggedIn(), "Logout ends session");
        expect(ErrorCode.AUTH_REQUIRED, accounts::requireCurrentUserId);
        expect(ErrorCode.INVALID_CREDENTIALS,
                () -> accounts.login("other", otherPassword.strip()));
        accounts.login("other", otherPassword);
        check(accounts.requireCurrentUserId() == secondId, "Second account login");
        accounts.logout();
        accounts.login("negar", "12345678");
        check(accounts.requireCurrentUserId() == firstId, "Account survives logout");
        accounts.logout();

        System.out.println("Account tests passed: " + passed);
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
        passed++;
    }

    private static void expect(ErrorCode code, Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected " + code);
        } catch (DomainException error) {
            check(error.getCode() == code,
                    "Expected " + code + ", got " + error.getCode());
        }
    }
}
