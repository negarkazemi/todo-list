# مرحله سوم — معماری لایه‌ای و بازطراحی بر اساس SOLID

## ۱. هدف و وضعیت نسخه‌ها

صورت آزمون در مرحله سوم خواسته است وابستگی ذخیره‌سازی از سرویس جدا شود، قرارداد واسط‌های مخزن مشخص باشد، پیاده‌سازی حافظه‌ای ارائه شود و رفتار هر ۱۲ داستان کاربری حفظ شود. در نسخه اولیه، مدل، سرویس، CLI و Main به صورت جداگانه وجود داشتند، اما AccountService و TodoService خود Mapها و شمارنده‌های شناسه را نگهداری می‌کردند. بنابراین تغییر فناوری ذخیره‌سازی، تغییر در کلاس‌هایی را لازم می‌کرد که مسئول هماهنگی قوانین کسب‌وکار نیز بودند.

نسخه اولیه: برنچ `feature/initial-implementation`، آخرین Commit آن `d4d2c70`، ادغام در Pull Request شماره ۲ با Commit `2e9d279`.
نسخه بازطراحی: برنچ `feature/solid-refactoring`، Commit قراردادها و مخزن‌ها `14bc3f6` و Commit اتصال سرویس‌ها `231a48a`.

## ۲. ساختار معماری

### قبل از بازطراحی

```text
Main (ساخت وابستگی‌ها)
  └── TodoCli
       ├── AccountService ── Map<Long, User> + شناسه بعدی
       └── TodoService    ── Map<Long, TodoList> + شناسه‌های بعدی
                │
                ▼
              Model
```

### بعد از بازطراحی

```text
Main: Composition Root
  ├── InMemoryUserRepository     implements UserRepository
  ├── InMemoryTodoListRepository implements TodoListRepository
  ├── PasswordHasher / Clock
  ├── AccountService(UserRepository, PasswordHasher)
  ├── TodoService(AccountService, TodoListRepository, Clock)
  └── TodoCli(Scanner, PrintStream, AccountService, TodoService)

TodoCli ──> AccountService ──> UserRepository <.. InMemoryUserRepository
        └─> TodoService ────> TodoListRepository <.. InMemoryTodoListRepository
                   │
                   └─> AccountService (هویت نشست)

Service / Repository contracts / Repository implementations ──> Model
```

پیکان به معنی وابستگی یا فراخوانی، و علامت `<..` به معنی پیاده‌سازی واسط توسط کلاس سمت راست است. کلاس Main تنها نقطه ساخت و اتصال پیاده‌سازی‌های واقعی در برنامه است. CLI برای اطلاعات از Service و Viewهای خروجی استفاده می‌کند؛ برای نوع داده ورودی و نمایش خطا، enumها و خطای دامنه را می‌شناسد، اما مستقیماً هیچ موجودیت ذخیره‌شده یا Repository را نمی‌خواند و نمی‌نویسد.

| بخش | مسئولیت | وابستگی مجاز در کد فعلی |
|---|---|---|
| ‏Model | نگهداری وضعیت معتبر و قواعد داخلی موجودیت‌ها؛ امور مانند ویرایش کار، تغییر وضعیت، شمارش و عقب‌افتادگی | انواع استاندارد جاوا؛ بدون CLI، Service یا Repository |
| ‏Repository contracts | قرارداد ذخیره‌سازی؛ جست‌وجوی تکی و مجموعه، مدیریت شناسه و ثبت یا حذف | ‏Model و RepositoryException |
| ‏Repository implementations | ‏LinkedHashMap، ترتیب ایجاد، کپی مستقل و یکپارچگی شناسه‌ها | واسط‌ها و Model |
| ‏Service | هماهنگی use case، احراز هویت و مالکیت، قواعد بین موجودیت‌ها، فراخوانی مخزن و تهیه View | ‏Model، واسط‌های Repository و وابستگی‌های کاربردی |
| ‏CLI | متن انگلیسی منو، خواندن داده، تفسیر گزینه، تأیید حذف، نمایش نتیجه/خطا | ‏Service و انواع ورودی/خطای Model |
| ‏Main | ایجاد مخزن‌ها، سرویس‌ها، Clock، PasswordHasher و CLI | اجزای راه‌اندازی؛ بدون قانون کسب‌وکار |

### تصمیم‌های معماری (Trade-offs)

- انتخاب معماری لایه‌ای برای برنامه تک‌فرآیندی CLI، نه سرویس‌های شبکه‌ای یا پایگاه‌داده، به دلیل محدوده آزمون. هزینه راه‌اندازی و تست پایین باقی می‌ماند و جایگزینی مخزن ممکن می‌شود.
- فهرست و کارها یک Aggregate هستند. مخزن مستقل Task افزوده نشد، زیرا کار خارج از فهرست وجود ندارد. عملیات جست‌وجوی یک Task ابتدا میان فهرست‌های مالک صورت می‌گیرد. برای این اندازه داده، سادگی بر ایجاد اندیس جدا ترجیح داده شد.
- شناسه‌ها در مخزن تولید/مدیریت می‌شوند: خواندن nextId صرفاً کاندید شناسه است، ثبت موفق آن را مصرف می‌کند و حذف موجب استفاده مجدد نمی‌شود. فرض اجرا تک‌نخی است؛ رزرو هم‌زمان یا کنترل نسخه برای نویسندگان متعدد لازم نیست.
- اشیای mutable با کپی مستقل خوانده و ذخیره می‌شوند. مزیت: تغییر قبل از update و شکست update باعث تغییر ناخواسته داده ذخیره‌شده نمی‌شود. هزینه: کپی فهرست و کارها؛ برای این پروژه قابل قبول است. TaskDetails immutable است و قابل اشتراک است.
- قراردادهای مخزن در `repository-contracts.md` آمده‌اند. تفاوت نتیجه خالی و RepositoryException حفظ می‌شود. RepositoryAccess خطای مخزن را به DataAccessException در لایه Service تبدیل می‌کند تا CLI به نوع زیرساختی خطا وابسته نباشد.
- ‏Clock از سازنده TodoService تزریق می‌شود تا تاریخ امروز در آزمون تعیین‌پذیر باشد. نشست هنوز در AccountService نگهداری می‌شود، چون بخشی از وضعیت اجرای برنامه است، نه داده ذخیره‌شده حساب.
- ‏PasswordHasher از قبل مسئول مستقل هش رمز بود؛ همان کلاس و رفتار حفظ شدند. برای هر کلاس داخلی یک واسط مصنوعی ساخته نشد، چون نیاز مشخص در این مرحله جداسازی ذخیره‌سازی است.

## ۳. بررسی پنج اصل SOLID با شواهد کد

### ‏SRP — Single Responsibility Principle / اصل تک‌مسئولیتی

دلیل تغییر Service، تغییر قواعد یک سناریو است؛ دلیل تغییر Repository implementation، تغییر روش نگهداری یا خواندن داده است. قبل از بازطراحی این دو دلیل در AccountService و TodoService ترکیب شده بودند. بعد از بازطراحی، Mapها و شمارنده‌ها در InMemoryUserRepository و InMemoryTodoListRepository قرار گرفتند. TodoList و Task رفتار داخلی دامنه را نگه می‌دارند، PasswordHasher منطق هش را، TodoCli ورودی/خروجی را و Main راه‌اندازی را.

نمونه: تغییر نحوه ذخیره از Map به یک فایل، مستلزم تغییر الگوریتم ثبت‌نام یا ویرایش کار نیست، به شرط رعایت قرارداد مخزن.

### ‏OCP — Open/Closed Principle / اصل باز-بسته

در محور تغییر فناوری ذخیره‌سازی، AccountService و TodoService برای گسترش باز و برای تغییر رفتار موجود بسته‌تر شده‌اند؛ یک پیاده‌سازی جدید از UserRepository یا TodoListRepository می‌تواند جایگزین حافظه‌ای شود. صرفاً Main باید وابستگی جدید را بسازد و تزریق کند. ایجاد فایل/پایگاه‌داده در این مرحله انجام نشده و مثال آن یک امکان طراحی است، نه قابلیت پیاده‌سازی‌شده.

شاهد: DependencyInjectionTest پیاده‌سازی‌های آزمایشی را به همان سازنده‌های Service تزریق می‌کند و نیازی به تغییر کد سرویس برای این تست نیست.

### ‏LSP — Liskov Substitution Principle / اصل جانشینی لیسکوف

هر کلاس پیاده‌ساز باید قرارداد واسط خود را حفظ کند: اگر جست‌وجو موفق ولی بدون داده است Optional.empty یا مجموعه خالی بدهد؛ اگر دسترسی شکست خورد RepositoryException بدهد؛ هیچ ارجاع mutable به داده ذخیره‌شده افشا نکند و ذخیره ناموفق داده و شناسه را تغییر ندهد. نباید پیش‌شرط قرارداد را تنگ‌تر یا نتیجه تضمین‌شده را ضعیف‌تر کند.

شواهد: RepositoryTest رفتار پیاده‌سازی حافظه‌ای را از طریق نوع واسط می‌آزماید. DependencyInjectionTest پیاده‌سازی آزمایشیِ واگذارکننده با خطای کنترل‌شده را جایگزین می‌کند و سرویس بدون تغییر کد، شکست دسترسی را مدیریت می‌کند. این آزمون‌ها مؤید قرارداد در حالات آزموده‌شده‌اند، نه اثبات صحت همه پیاده‌سازی‌های آینده.

### ‏ISP — Interface Segregation Principle / اصل تفکیک واسط

یک StorageRepository بزرگ و مشترک ساخته نشده است. UserRepository فقط سه عملیات حساب (findByUsername، nextId، insert) و TodoListRepository فقط عملیات مرتبط با فهرست و کارها (findById، findByOwnerId، nextListId، nextTaskId، insert، update، deleteById) دارد. سرویس حساب مجبور به پیاده‌سازی یا وابستگی به حذف فهرست نیست و سرویس فهرست به واسط حساب وابسته نمی‌شود. همچنین عملیات غیرضروری مانند تغییر رمز، حذف حساب یا انتقال کار به این واسط‌ها اضافه نشده‌اند.

### ‏DIP — Dependency Inversion Principle / اصل وارونگی وابستگی

پیش از بازطراحی، سرویس‌ها به جزئیات ذخیره‌سازی (Map) وابسته بودند. بعد از بازطراحی، هر سرویس به قرارداد متعلق به نیازش وابسته است و پیاده‌سازی حافظه‌ای نیز همان قرارداد را اجرا می‌کند. Main پیاده‌سازی ملموس را تزریق می‌کند؛ هیچ new InMemoryRepository در Service وجود ندارد.

```java
public AccountService(UserRepository users, PasswordHasher passwordHasher)

public TodoService(AccountService accounts, TodoListRepository lists, Clock clock)
```

```java
UserRepository users = new InMemoryUserRepository();
TodoListRepository lists = new InMemoryTodoListRepository();
AccountService accounts = new AccountService(users, new PasswordHasher());
TodoService todos = new TodoService(accounts, lists, Clock.systemDefaultZone());
```

تفاوت DIP و Dependency Injection: DIP جهت وابستگی به abstraction را تعیین می‌کند؛ Constructor Injection شیوه عملی تحویل آن وابستگی‌هاست.

## ۴. مسئولیت CLI، Service و Repository برای هر ۱۲ داستان

| داستان | ‏CLI | ‏Service | ‏Repository و دسترسی داده |
|---|---|---|---|
| ‏US01 ثبت‌نام | دریافت نام و رمز؛ نمایش نتیجه | ‏AccountService.register؛ استانداردسازی نام، بررسی یکتایی و طول رمز، هش کردن، ساخت User؛ عدم آغاز نشست | ‏UserRepository.findByUsername، nextId، insert؛ ثبت فقط موفقیت |
| ‏US02 ورود | دریافت نام و رمز؛ نمایش پیام ورود یا رد | ‏AccountService.login؛ یافتن حساب، بررسی هش، آغاز نشست فقط در موفقیت | ‏UserRepository.findByUsername؛ فقط خواندن |
| ‏US03 خروج | گزینه خروج و بازگشت به منوی مهمان | ‏AccountService.logout؛ پاک کردن شناسه نشست | بدون فراخوانی مخزن؛ داده حساب و فهرست ثابت |
| ‏US04 ساخت فهرست | دریافت نام؛ نمایش شناسه | ‏TodoService.createList؛ احراز هویت، ساخت نام معتبر در Model و یکتایی نام برای مالک | ‏TodoListRepository.nextListId، findByOwnerId، insert |
| ‏US05 مشاهده فهرست‌ها | نمایش شناسه، نام، شمار باقی‌مانده یا پیام خالی | ‏TodoService.getLists؛ فهرست‌های مالک؛ محاسبه remainingCount و ListView | ‏findByOwnerId؛ فقط خواندن |
| ‏US06 حذف فهرست | دریافت شناسه؛ نمایش حذف یا دلیل رد | ‏TodoService.deleteList؛ مالکیت و بررسی isEmpty (همه وضعیت‌ها) | ‏findById، deleteById فقط در موفقیت |
| ‏US07 افزودن کار | دریافت شناسه فهرست، عنوان، اولویت، مهلت؛ تبدیل قالب تاریخ | ‏TodoService.addTask؛ کنترل مالکیت، ساخت TaskDetails، تولید کار PENDING در مدل | ‏findById، nextTaskId، update؛ ثبت کپی فهرست |
| ‏US08 مشاهده کارها | دریافت شناسه فهرست و نمایش همه فیلدها/No deadline/نتیجه خالی | ‏TodoService.getTasks؛ مالکیت و ساخت TaskView | ‏findById؛ فقط خواندن |
| ‏US09 ویرایش کار | دریافت شناسه و انتخاب تغییر/حفظ/حذف مهلت؛ نمایش پیام ویرایش | ‏getTask/editTask؛ مالکیت، PENDING، اعتبارسنجی کامل مقادیر جدید و جایگزینی اتمی در مدل | ‏findByOwnerId برای یافتن فهرست حاوی کار؛ update فقط پس از موفقیت |
| ‏US10 تغییر وضعیت | نمایش وضعیت فعلی؛ دریافت وضعیت جدید و نمایش نتیجه | ‏getTask/changeTaskStatus؛ مالکیت، کنترل مقدار برابر و تغییر وضعیت در مدل، محاسبه باقی‌مانده در US05 | ‏findByOwnerId، update فقط پس از موفقیت |
| ‏US11 حذف کار | ‏getTask برای نمایش کار مجاز؛ دریافت تأیید صریح | ‏TodoService.deleteTask؛ مالکیت، بررسی تأیید؛ حذف در هر دو وضعیت فقط با true | ‏findByOwnerId، update فقط در حذف تأییدشده؛ انصراف بدون نوشتن |
| ‏US12 عقب‌افتاده‌ها | نمایش نام فهرست و اطلاعات کامل کار یا پیام خالی | ‏TodoService.getOverdueTasks؛ تعیین امروز با Clock؛ فیلتر Task.isOverdue و مرتب‌سازی مهلت سپس شناسه | ‏findByOwnerId؛ فقط خواندن |

### محدودیت مشترک US04 تا US12

‏CLI در منوی مهمان تلاش برای عملیات محافظت‌شده را رد می‌کند، ولی امنیت به CLI متکی نیست: همه متدهای عمومی مرتبط در TodoService ابتدا AccountService.requireCurrentUserId را اجرا می‌کنند و سپس داده را در محدوده مالک پیدا می‌کنند. شناسه غایب و شناسه متعلق به دیگری هر دو NOT_FOUND و پیام یکسان `Item not found (مورد یافت نشد)` دارند. در هیچ‌کدام نوشتن رخ نمی‌دهد.

## ۵. کیفیت و محدوده بررسی

- ‏Modifiability: محل تغییر ذخیره‌سازی از سرویس جدا شده است.
- ‏Cohesion: مسئولیت ذخیره در Repository، مسئولیت رفتار در Model و هماهنگی در Service.
- ‏Coupling: Service به interface وابسته است، نه کلاس ملموس حافظه‌ای؛ CLI برای داده تنها با Service کار می‌کند.
- ‏Testability: تعویض مخزن، اشکال مصنوعی دسترسی و کنترل تاریخ با Clock امکان‌پذیر است.
- رفتار عادی نسخه اولیه مطابق تست‌های تکرارشده حفظ شده است. خطای جدید دسترسی به مخزن در حالات مصنوعی جدید پیام جداگانه دارد، اما شرایط داستان‌های کاربری نسخه اولیه را عوض نمی‌کند.
- پیچیدگی غیرضروری کاهش داده شده است؛ کارها داخل Aggregate باقی مانده‌اند و نیازی به لایه شبکه، چارچوب DI یا مخزن جدا برای هر Value Object نیست.
- آزمون‌ها ذخیره‌سازی چندنخی، بازیابی از خرابی سیستم یا کارایی تحت حجم بسیار بزرگ را پوشش نمی‌دهند، زیرا خارج از صورت آزمون هستند.


