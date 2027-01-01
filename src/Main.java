import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Scanner;

import cli.TodoCli;
import service.AccountService;
import service.PasswordHasher;
import service.TodoService;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        buildApplication().run();
    }

    private static TodoCli buildApplication() {
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        AccountService accounts = new AccountService(new PasswordHasher());
        TodoService todos = new TodoService(accounts, Clock.systemDefaultZone());
        return new TodoCli(scanner, out, accounts, todos);
    }
}
