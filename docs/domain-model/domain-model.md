# مدل‌سازی دامنهٔ سامانه مدیریت کارهای روزانه (ToDo List)

مبنای این طرح، ۱۲ داستان کاربری و شرایط پذیرش صفحات ۲ تا ۴ صورت آزمون و دستورهای مراحل صفحه ۵ است. این مستند مدل پیشنهادی قبل از پیاده‌سازی است؛ کدهای نمونه صرفاً امضای متدها و فیلدها هستند، نه فایل جاوای قابل کامپایل. نمودار SVG همراه، نمای مدل کسب‌وکار است و فایل DOT منبع قابل ویرایش آن است.

## ۱. تفکیک مفاهیم دامنه

### موجودیت‌ها — Entities

|کلاس|مفهوم|علت موجودیت‌بودن|
|---|---|---|
|‏`User`|حساب کاربری|هویت حساب با نام کاربری یکتا و شناسه ثابت قابل پیگیری است.|
|‏`TodoList`|فهرست شخصی|حتی با اضافه و حذف کارها، همان فهرست با شناسه ثابت باقی می‌ماند.|
|‏`Task`|کار|عنوان، اولویت، مهلت و وضعیت تغییر می‌کنند، اما هویت کار ثابت می‌ماند.|

### اشیای مقداری — Value Objects

|کلاس|مفهوم|علت مقداری‌بودن|
|---|---|---|
|‏`TaskDetails`|مجموعه عنوان، اولویت و مهلت اختیاری|شناسه مستقل ندارد؛ با مقدار مقایسه می‌شود و هنگام ویرایش، یک مجموعه جدید معتبر جایگزین مجموعه قبلی می‌شود.|

موجودیت‌ها بر اساس نوع و شناسه و اشیای مقداری بر اساس مقادیر مقایسه می‌شوند. شیء مقداری تغییرناپذیر است. نوع‌های شمارشی `Priority` و `TaskStatus` مجموعه مقادیر مجازند؛ `OverdueTaskView` و سایر Viewها نیز داده‌های نمایشی ثابت‌اند، نه موجودیت جدید. نشست، خطا و CLI اجزای کاربردی‌اند و بخشی از مدل مفهومی کسب‌وکار نیستند.

## ۲. ارتباطات و تعدد

|رابطه|نوع|تعداد و جهت دسترسی|
|---|---|---|
|‏User — TodoList|مالکیت منطقی با شناسه|هر کاربر صفر تا چند فهرست؛ هر فهرست دقیقاً یک کاربر. فهرست شناسه مالک را نگه می‌دارد.|
|‏TodoList — Task|‏Composition (ترکیب)|هر فهرست صفر تا چند کار؛ هر کار دقیقاً در یک فهرست. فهرست مجموعه کارها را در اختیار دارد؛ جابه‌جایی کار تعریف نشده است.|
|‏Task — TaskDetails|وابستگی به مقدار / ارتباط|هر کار دقیقاً یک مقدار جزئیات دارد؛ صفر تا چند کار می‌توانند یک مقدار تغییرناپذیر را به اشتراک بگذارند.|
|‏TaskDetails — Priority|ویژگی شمارشی|هر مجموعه جزئیات دقیقاً یک اولویت دارد.|
|‏Task — TaskStatus|ویژگی شمارشی|هر کار دقیقاً یک وضعیت دارد.|
|‏TaskDetails — LocalDate|ویژگی اختیاری|صفر یا یک تاریخ میلادی معتبر؛ LocalDate نوع استاندارد جاوا است.|

ارتباط مالکیت از مسیر فهرست به کار منتقل می‌شود: مالک کار همان مالک فهرست آن است. شناسه مالک در Task تکرار نمی‌شود تا ناسازگاری ایجاد نشود. نام فهرست فقط در محدوده مالک یکتا است؛ عنوان کار یکتا نیست.

## ۳. فعالیت‌ها و نگاشت به متدها

|داستان|فعالیت|عملیات سرویس|رفتار مدل|
|---|---|---|---|
|‏US01|ثبت‌نام|‏AccountService.register|ایجاد User با نام استاندارد و هش رمز|
|‏US02|ورود|‏AccountService.login|بررسی حساب و هش؛ آغاز نشست|
|‏US03|خروج|‏AccountService.logout|پایان نشست؛ حساب و فهرست‌ها ثابت|
|‏US04|ایجاد فهرست|‏TodoService.createList|ساخت TodoList خالی با مالک جاری|
|‏US05|مشاهده فهرست‌ها|‏TodoService.getLists|خواندن نام و شناسه؛ remainingCount|
|‏US06|حذف فهرست|‏TodoService.deleteList|بررسی isEmpty|
|‏US07|افزودن کار|‏TodoService.addTask|ساخت TaskDetails و TodoList.addTask|
|‏US08|مشاهده کارها|‏TodoService.getTasks|‏TodoList.getTasks|
|‏US09|ویرایش کار|‏TodoService.editTask|‏TodoList.editTask؛ Task.edit|
|‏US10|تغییر وضعیت|‏TodoService.changeTaskStatus|‏TodoList.changeTaskStatus؛ Task.changeStatus|
|‏US11|حذف کار|‏TodoService.getTask؛ deleteTask|‏TodoList.removeTask پس از تأیید|
|‏US12|مشاهده عقب‌افتاده‌ها|‏TodoService.getOverdueTasks|‏Task.isOverdue؛ خواندن نام فهرست؛ مرتب‌سازی در سرویس|

‏CLI ورودی و خروجی را مدیریت می‌کند؛ Service سناریو را هماهنگ می‌کند؛ Model اعتبار و رفتار وضعیت دامنه را حفظ می‌کند.

## ۴. مشخصات کلاس‌ها

### ۴ـ۱. کلاس‌های Model

‏`Optional` برای نمایش غیبت مقدار، `final` برای فیلد ثابت و دسترسی بدون public/private برای package-private است. کلاس‌های مدل مستقل از CLI و Service هستند.

#### ‏User

```java
public final class User {
    private final long id;
    private final String username;
    private final String passwordHash;

    public User(long id, String username, String passwordHash);
    public long getId();
    public String getUsername();
    public String getPasswordHash();

    @Override public boolean equals(Object other);
    @Override public int hashCode();
}
```

سازنده نام غیرخالی را پس از حذف فاصله‌ها نگه می‌دارد؛ هش غیرخالی و شناسه مثبت لازم است. هش فقط برای احراز هویت داخل سرویس استفاده می‌شود و در CLI نمایش داده نمی‌شود.

#### ‏TodoList

```java
public final class TodoList {
    private static final int MAX_NAME_LENGTH = 40;
    private final long id;
    private final long ownerId;
    private final String name;
    private final List<Task> tasks;

    public TodoList(long id, long ownerId, String name);
    public long getId();
    public long getOwnerId();
    public String getName();
    public List<Task> getTasks();
    public Optional<Task> findTask(long taskId);

    public Task addTask(long taskId, TaskDetails details, LocalDate today);
    public void editTask(long taskId, TaskDetails details, LocalDate today);
    public void changeTaskStatus(long taskId, TaskStatus status);
    public void removeTask(long taskId);
    public long remainingCount();
    public boolean isEmpty();

    private Task requireTask(long taskId);

    @Override public boolean equals(Object other);
    @Override public int hashCode();
}
```

سازنده فهرست خالی ایجاد می‌کند. getTasks یک کپی غیرقابل‌تغییر از ساختار مجموعه برمی‌گرداند؛ ارجاعات Task در بسته Model قابل تغییرند، ولی متدهای تغییر Task خارج از بسته عمومی نیستند. خروجی عمومی سرویس View مستقل است. remainingCount محاسبه می‌شود، نه ذخیره.

#### ‏Task

```java
public final class Task {
    private final long id;
    private TaskDetails details;
    private TaskStatus status;

    Task(long id, TaskDetails details, LocalDate today);
    public long getId();
    public TaskDetails getDetails();
    public TaskStatus getStatus();

    void edit(TaskDetails details, LocalDate today);
    void changeStatus(TaskStatus status);
    public boolean isOverdue(LocalDate today);

    @Override public boolean equals(Object other);
    @Override public int hashCode();
}
```

سازنده و متدهای تغییردهنده فقط در بسته Model در دسترس‌اند. ساخت و تغییر کار از طریق فهرست انجام می‌شود. سازنده وضعیت PENDING می‌دهد. edit فقط وقتی مجاز است که وضعیت PENDING باشد؛ مهلت تغییر یافته در صورت وجود نباید قبل از today باشد؛ جایگزینی پس از تکمیل تمام بررسی‌ها انجام می‌شود.

#### ‏TaskDetails

```java
public final class TaskDetails {
    private static final int MAX_TITLE_LENGTH = 80;
    private final String title;
    private final Priority priority;
    private final Optional<LocalDate> deadline;

    public TaskDetails(String title, Priority priority,
                       Optional<LocalDate> deadline);
    public String getTitle();
    public Priority getPriority();
    public Optional<LocalDate> getDeadline();

    @Override public boolean equals(Object other);
    @Override public int hashCode();
}
```

سازنده عنوان استانداردشده و اولویت معتبر و Optional غیرnull را می‌پذیرد. نداشتن مهلت با Optional.empty مشخص می‌شود. اعتبار زمانی مهلت در عملیات ایجاد و ویرایش بررسی می‌شود، نه به عنوان شرط همیشگی شیء؛ در غیر این صورت گذشت زمان باعث نامعتبر شدن کارهای عقب‌افتاده می‌شود.

### ۴ـ۲. انواع شمارشی

```java
public enum Priority {
    LOW, MEDIUM, HIGH
}

public enum TaskStatus {
    PENDING, COMPLETED
}
```

معادل فارسی اولویت‌ها: کم، متوسط، زیاد؛ وضعیت‌ها: انجام‌نشده، انجام‌شده. تبدیل ورودی و نمایش فارسی در CLI است.

### ۴ـ۳. کلاس‌های Service و قرارداد خطا (نسخه اولیه)

در نسخه اولیه Mapها درون سرویس‌ها هستند؛ این بخش طرح پیاده‌سازی گام دوم است. شناسه کاربر جاری از نشست گرفته می‌شود، نه از ورودی کاربر. Clock برای تعیین تاریخ امروز و امکان آزمودن مرز تاریخ است. در این طرح DomainException یک خطای کسب‌وکار سبک است که Model و Service از آن استفاده می‌کنند؛ به CLI وابسته نیست.

#### ‏AccountService

```java
public final class AccountService {
    private static final int MIN_PASSWORD_LENGTH = 8;
    private final Map<Long, User> users;
    private final PasswordHasher passwordHasher;
    private OptionalLong currentUserId;
    private long nextUserId;

    public AccountService(PasswordHasher passwordHasher);
    public long register(String username, String password);
    public void login(String username, String password);
    public void logout();
    public boolean isLoggedIn();
    public long requireCurrentUserId();

    private Optional<User> findByUsername(String username);
}
```

‏register فقط شناسه حساب تازه را برمی‌گرداند و نشست نمی‌سازد. login فقط بعد از بررسی رمز درست نشست می‌سازد؛ در منوی مهمان قابل اجراست. خروج نشست را پاک می‌کند. requireCurrentUserId در نبود نشست خطا می‌دهد. حساب‌ها پس از خروج در حافظه باقی می‌مانند.

#### ‏PasswordHasher

```java
public final class PasswordHasher {
    public PasswordHasher();
    public String hash(String password);
    public boolean matches(String password, String storedHash);
}
```

هش رمز با نمک تصادفی مستقل و PBKDF2WithHmacSHA256 از امکانات استاندارد جاوا در نظر گرفته شده است؛ نمک و پارامترهای لازم در رشته ذخیره‌شده هستند. رمز خام در فیلد یا خروجی نگهداری نمی‌شود. به علت وجود این مسئولیت مستقل، AccountService خود الگوریتم رمزنگاری را پیاده نمی‌کند.

#### ‏TodoService

```java
public final class TodoService {
    private final AccountService accounts;
    private final Clock clock;
    private final Map<Long, TodoList> lists;
    private long nextListId;
    private long nextTaskId;

    public TodoService(AccountService accounts, Clock clock);

    public ListView createList(String name);
    public List<ListView> getLists();
    public void deleteList(long listId);

    public TaskView addTask(long listId, String title,
                            Priority priority, Optional<LocalDate> deadline);
    public List<TaskView> getTasks(long listId);
    public TaskView getTask(long taskId);
    public TaskView editTask(long taskId,
                             Optional<String> title,
                             Optional<Priority> priority,
                             boolean replaceDeadline,
                             Optional<LocalDate> deadline);
    public TaskView changeTaskStatus(long taskId, TaskStatus status);
    public boolean deleteTask(long taskId, boolean confirmed);
    public List<OverdueTaskView> getOverdueTasks();

    private TodoList requireOwnedList(long listId, long ownerId);
    private TodoList requireOwnedListContainingTask(long taskId, long ownerId);
    private List<TodoList> findListsByOwner(long ownerId);
    private ListView toListView(TodoList list);
    private TaskView toTaskView(Task task);
}
```

ویرایش: Optional.empty در title و priority یعنی مقدار قبلی حفظ شود؛ replaceDeadline=false یعنی مهلت حفظ شود و deadline باید خالی باشد؛ replaceDeadline=true و Optional.empty یعنی حذف مهلت؛ replaceDeadline=true و تاریخ موجود یعنی تعیین مهلت جدید که باید معتبر و از امروز به بعد باشد، حتی اگر با تاریخ قبلی برابر است. سرویس ابتدا مالکیت و وضعیت را بررسی، سپس جزئیات کامل پیشنهادی را ساخته و یک‌بار به مدل می‌دهد. date فعلی در هر عملیات یک‌بار خوانده می‌شود. همه شناسه‌ها در محدوده نوع خود یکتای کل برنامه و مثبت هستند؛ شمارنده هر نوع مستقل است و پس از موفقیت ایجاد پیش می‌رود. در حذف کار، false یعنی انصراف بدون تغییر؛ شناسه و نشست پیش از اعمال حذف بررسی می‌شوند.

#### ‏Viewهای خروجی

این اشیای مقداری نمایشی به لایه کاربرد تعلق دارند و فقط تصویر ثابت خروجی موردنیاز CLI را فراهم می‌کنند. رکوردهای زیر ساختار، سازنده و accessorها را به طور خلاصه مشخص می‌کنند (در صورت استفاده از نسخه جاوا قدیمی‌تر، کلاس final معادل قابل استفاده است).

```java
public record ListView(long id, String name, long remainingCount) {}

public record TaskView(long id, String title, Priority priority,
                       Optional<LocalDate> deadline, TaskStatus status) {}

public record OverdueTaskView(String listName, TaskView task) {}
```

هیچ View شامل رمز یا هش نیست و مجموعه Viewها کپی مستقل غیرقابل‌تغییر است.

#### خطاها

```java
public enum ErrorCode {
    USERNAME_REQUIRED, DUPLICATE_USERNAME, INVALID_PASSWORD,
    INVALID_CREDENTIALS, AUTH_REQUIRED, NOT_FOUND,
    INVALID_LIST_NAME, DUPLICATE_LIST_NAME, LIST_NOT_EMPTY,
    INVALID_TITLE, INVALID_PRIORITY, INVALID_DEADLINE,
    TASK_NOT_EDITABLE, INVALID_STATUS, SAME_STATUS
}

public final class DomainException extends RuntimeException {
    private final ErrorCode code;
    public DomainException(ErrorCode code);
    public ErrorCode getCode();
}
```

خطای اعتبار ورودی نمایشی (تاریخ غیرقابل تبدیل یا گزینه نامعتبر) در CLI نیز به پیام متناسب منتهی می‌شود. NOT_FOUND صرف‌نظر از وجود واقعی شناسه یا مالکیت دیگری یکسان است؛ مورد ناموجود اطلاعات خصوصی را افشا نمی‌کند. خالی بودن نتیجه جست‌وجوی مجاز خطا نیست.

### ۴ـ۴. CLI و Main

#### ‏TodoCli

```java
public final class TodoCli {
    private final Scanner scanner;
    private final PrintStream out;
    private final AccountService accounts;
    private final TodoService todos;
    private boolean running;

    public TodoCli(Scanner scanner, PrintStream out,
                   AccountService accounts, TodoService todos);
    public void run();

    private void showGuestMenu();
    private void showUserMenu();
    private void register();
    private void login();
    private void logout();
    private void createList();
    private void showLists();
    private void deleteList();
    private void addTask();
    private void showTasks();
    private void editTask();
    private void changeTaskStatus();
    private void deleteTask();
    private void showOverdueTasks();

    private String readLine(String prompt);
    private long readId(String prompt);
    private Priority readPriority();
    private TaskStatus readStatus();
    private Optional<LocalDate> readDeadline();
    private boolean confirmDeletion();
    private String formatDeadline(Optional<LocalDate> deadline);
    private String formatPriority(Priority priority);
    private String formatStatus(TaskStatus status);
    private void printTask(TaskView task);
    private void showError(ErrorCode code);
    private void runAction(Runnable action);
}
```

منوی مهمان ثبت‌نام و ورود، و منوی کاربر خروج و عملیات ۴ تا ۱۲ را دارد. پیش از حذف کار CLI با getTask وجود و مالکیت را بررسی کرده، تأیید می‌گیرد و سپس deleteTask را فراخوانی می‌کند؛ در انصراف هیچ حذف انجام نمی‌شود. ورودی مهلت به صورت میلادی yyyy-MM-dd با بررسی سخت‌گیرانه تاریخ تفسیر می‌شود؛ مهلت خالی در ایجاد یعنی بدون مهلت؛ در ویرایش میان «حفظ»، «حذف» و «تعیین» تفکیک می‌شود. نمایش فهرست‌ها از ListView و کارها از TaskView است.

#### ‏Main

```java
public final class Main {
    public static void main(String[] args);
    private static TodoCli buildApplication();
}
```

‏Main وابستگی‌ها، Clock، Scanner، خروجی و سرویس‌ها را می‌سازد و run را فراخوانی می‌کند. ذخیره اولیه خالی است؛ پایگاه‌داده و داده نمونه اجباری نیست.

## ۵. قواعد دامنه و قرارداد هر سناریو (مسیریابی همه ۳۲ داستان دامنه)

|داستان و مسیر|پیش‌شرط / حالت موفق|رد یا حالت جایگزین / اثر|
|---|---|---|
|‏US01-success؛ A1، A2، A3|نام پس از trim غیرخالی و یکتا؛ رمز حداقل ۸ نویسه؛ ایجاد حساب با هش|نام خالی، تکراری یا رمز نامعتبر → خطای متناظر؛ حساب ساخته نمی‌شود.|
|‏US02-success؛ A1|نام استاندارد و رمز درست؛ نشست کاربر ایجاد می‌شود|نام یا رمز نادرست → INVALID_CREDENTIALS؛ همچنان مهمان.|
|‏US03-success|پایان نشست کاربر|حساب و فهرست‌ها باقی می‌مانند؛ دسترسی بعدی نیاز به ورود دارد.|
|‏COMMON-A1|عملیات ۴ تا ۱۲ فقط با نشست معتبر|‏AUTH_REQUIRED؛ هیچ داده تغییر نمی‌کند.|
|‏COMMON-A2|شناسه موجود و متعلق به کاربر جاری|‏NOT_FOUND برای ناموجود و متعلق به دیگری؛ پیام «مورد یافت نشد»؛ بدون تغییر.|
|‏US04-success؛ A1، A2|نام ۱ تا ۴۰ نویسه پس از trim و یکتای مالک؛ فهرست خالی|‏INVALID_LIST_NAME یا DUPLICATE_LIST_NAME؛ فهرستی ایجاد نمی‌شود.|
|‏US05-success؛ A1|فقط فهرست‌های مالک؛ شناسه، نام، شمار PENDING حتی صفر|نتیجه خالی معتبر؛ پیام نبود فهرست؛ بدون تغییر.|
|‏US06-success؛ A1|فهرست متعلق به مالک، بدون هیچ Task؛ حذف|‏LIST_NOT_EMPTY حتی اگر همه کارها COMPLETED باشند؛ فهرست و کارها باقی می‌مانند.|
|‏US07-success؛ A1، A2، A3|فهرست مجاز؛ عنوان ۱ تا ۸۰؛ اولویت مجاز؛ مهلت اختیاری معتبر از امروز؛ شناسه یکتا و PENDING|‏INVALID_TITLE، INVALID_PRIORITY یا INVALID_DEADLINE؛ هیچ کاری افزوده نمی‌شود. عنوان تکراری مجاز است.|
|‏US08-success؛ A1|مشاهده همه کارهای فهرست مجاز با همه فیلدهای لازم|مجموعه خالی معتبر؛ پیام مناسب؛ Optional.empty به صورت «بدون مهلت» نمایش داده می‌شود.|
|‏US09-success؛ A1، A2|کار PENDING متعلق به مالک؛ همه مقادیر جدید معتبر؛ حذف مهلت مجاز|‏TASK_NOT_EDITABLE یا خطای اعتبار؛ هیچ یک از فیلدها تغییر نمی‌کند.|
|‏US10-success؛ A1، A2|‏PENDING → COMPLETED یا COMPLETED → PENDING؛ remainingCount به ترتیب یک واحد کم یا زیاد|‏SAME_STATUS در درخواست وضعیت برابر؛ بدون تغییر. وضعیت خارج از enum مجاز نیست.|
|‏US11-success؛ A1|کار متعلق به مالک در هر دو وضعیت؛ تأیید قبل از حذف؛ true یعنی حذف|‏false یعنی انصراف؛ کار باقی می‌ماند. شناسه ناموجود یا غیرمجاز → NOT_FOUND.|
|‏US12-success؛ A1|همه فهرست‌های مالک؛ PENDING و deadline موجود و قبل از امروز؛ همراه نام فهرست؛ ترتیب مهلت سپس شناسه صعودی|نتیجه خالی معتبر؛ پیام نبود کار عقب‌افتاده؛ بدون تغییر.|

نام‌های مسیرها مطابق فایل‌های US01 تا US12 و COMMON پوشه domain-stories هستند.

### ناورداها و قراردادهای مشترک

- هویت: شناسه موجودیت ثابت است. هیچ کار در دو فهرست نگهداری نمی‌شود. تمام فهرست‌ها به حساب موجود تعلق دارند.
- اعتبار: مدل فقط عنوان و نام استانداردشده و طول معتبر را نگه می‌دارد؛ اولویت و وضعیت همیشه از مقادیر مجازند. تاریخ گذشته که در زمان ایجاد معتبر بوده، همچنان عضو معتبر مدل است.
- اتمی بودن: تمامی بررسی‌های هویت، مالکیت و ورودی پیش از تغییر انجام می‌شوند. عملیات ردشده تغییر جزئی در حساب، فهرست، کار یا شمارنده شناسه ایجاد نمی‌کند.
- امنیت: رمز خام ذخیره نمی‌شود. شناسه مالک از نشست تعیین می‌شود. هیچ عملیاتی برای فهرست یا کار دیگری داده خصوصی بازنمی‌گرداند.
- خواندن: متدهای مشاهده تغییری در داده کسب‌وکار ایجاد نمی‌کنند. نتیجه خالی با نبود شناسه در عملیات تکی متفاوت است.
- حالت‌های مرزی تاریخ: مهلت امروز عقب‌افتاده نیست؛ مهلت دیروز برای کار انجام‌نشده عقب‌افتاده است؛ کار بدون مهلت و کار انجام‌شده هرگز عقب‌افتاده محسوب نمی‌شوند؛ برگرداندن وضعیت به PENDING می‌تواند کار را دوباره عقب‌افتاده کند.

### تصمیم‌های رفع ابهام و محدوده

- مقایسه نام‌های کاربری و فهرست بعد از حذف فاصله‌های دو طرف حساس به بزرگی/کوچکی حروف فرض شده است. نام فهرست پاک‌شده می‌تواند دوباره استفاده شود.
- ثبت‌نام خودکار باعث ورود نمی‌شود؛ خروج داده‌ها را حذف نمی‌کند. نشست تک‌کاربره در اجرای CLI کافی است.
- برای ویرایش عنوان یا اولویت، مهلت قدیمی حتی اگر گذشته باشد قابل حفظ است؛ فقط مهلت جدیدِ صریح از امروز به بعد اعتبارسنجی می‌شود. این برداشت از عبارت «مقادیر جدید» در US09 است.
- شناسه عددی مثبت (long) برای موجودیت‌ها انتخاب شده است؛ شناسه Task در تمام فهرست‌ها یکتا است. ترتیب عددی تساوی مهلت به همین دلیل روشن است.
- امروز از تاریخ سیستم با Clock تزریق‌شده در سرویس تعیین می‌شود. در CLI تاریخ‌ها میلادی‌اند؛ زمان روز در دامنه لازم نیست.
- برنامه تک‌فرآیندی و حافظه‌ای است. بازیابی رمز، تغییر نام فهرست، انتقال کار و پایگاه‌داده در صورت آزمون تعریف نشده‌اند.

## ۶. ماژولار بودن و مراحل بعدی

- ‏Model شامل موجودیت‌ها، Value Object و enumها است و به Service یا CLI وابسته نیست.
- ‏Service احراز هویت، یکتایی بین موجودیت‌ها، مالکیت، هماهنگی رفتار و ساخت خروجی را انجام می‌دهد.
- ‏CLI فقط از سرویس‌ها استفاده می‌کند و مستقیماً Map، موجودیت قابل تغییر، ذخیره‌سازی یا هش را نمی‌خواند.
- ‏Main نقطه ساخت وابستگی‌هاست.
- در نسخه اولیه Mapهای حافظه‌ای داخل سرویس هستند. در گام بازطراحی، UserRepository و TodoListRepository به عنوان واسط معرفی و از سازنده به سرویس متناظر تزریق می‌شوند؛ پیاده‌سازی حافظه‌ای جدا خواهد شد. کارها درون فهرست تجمیع می‌شوند و مخزن مستقل Task ضروری نیست. در قرارداد مخزن، داده ناموجود با Optional.empty یا مجموعه خالی و خطای دسترسی با استثنای مستقل نمایش داده خواهد شد.
- این بخش صرفاً برنامه معماری مرحله بعد را مشخص می‌کند. قرارداد کامل مخزن‌ها، پیاده‌سازی، جدول مقایسه رفتار و UML نهایی پس از پیاده‌سازی و بازطراحی تهیه می‌شوند. نمودار فعلی فقط مدل دامنه است، نه کلاس‌دیاگرام نهایی معماری.

