# مدیریت کارهای روزانه | To-Do List

پروژهٔ میان‌ترم عملی فردی درس اصول طراحی نرم‌افزار، دانشگاه صنعتی امیرکبیر، پاییز ۱۴۰۵.

**دانشجو:** نگار کاظمی — 40223064  
**استاد:** دکتر هانیه فلاح  
**مخزن:** [negarkazemi/todo-list](https://github.com/negarkazemi/todo-list)

## معرفی

برنامهٔ مدیریت فهرست‌ها و کارهای شخصی با Java، رابط خط فرمان (CLI) و ذخیره‌سازی درون‌حافظه‌ای. برنامه ۱۲ داستان کاربری صورت آزمون را پیاده می‌کند: ثبت‌نام، ورود، خروج، ساخت/مشاهده/حذف فهرست، افزودن/مشاهده/ویرایش/تغییر وضعیت/حذف کار و مشاهده کارهای عقب‌افتاده. منوی برنامه انگلیسی است. رمز عبور به صورت هش نمک‌دار ذخیره می‌شود و عملیات کارها و فهرست‌ها فقط برای مالک مجاز است.

داده‌ها فقط در طول اجرای برنامه در حافظه نگهداری می‌شوند و پس از خروج کامل از برنامه از بین می‌روند. برنامه به پایگاه داده، اتصال شبکه یا کتابخانهٔ خارجی نیاز ندارد.

## پیش‌نیاز

- ‏JDK 21 (نسخه‌ای که برای کامپایل و بررسی استفاده شده است)
- ‏IntelliJ IDEA یا ترمینال/PowerShell
- ‏Git برای دریافت مخزن (برای اجرای فایل‌های موجود ضروری نیست)

## دریافت و اجرا

از PowerShell:

```powershell
git clone https://github.com/negarkazemi/todo-list.git
cd todo-list
javac -encoding UTF-8 -d out/app (Get-ChildItem src -Recurse -Filter *.java).FullName
java -cp out/app Main
```

در IntelliJ IDEA پوشهٔ اصلی پروژه را باز کنید، در Project Structure یک JDK 21 تنظیم کنید و پوشهٔ `src` را به عنوان Sources Root مشخص کنید (تنظیمات محلی IDE عمداً در Git ثبت نشده‌اند). فایل `src/Main.java` را باز و متد `main` را اجرا کنید.

منوی مهمان: 1 ثبت‌نام، 2 ورود، 0 خروج از برنامه. بعد از ورود، گزینه‌های 3 تا 12 به ترتیب خروج از حساب، ایجاد فهرست، مشاهده فهرست‌ها، حذف فهرست، افزودن کار، مشاهده کارها، ویرایش کار، تغییر وضعیت، حذف کار و مشاهده عقب‌افتاده‌ها در دسترس هستند. برای افزودن کار اولویت 1/2/3 و تاریخ میلادی با قالب `yyyy-MM-dd` وارد کنید (مهلت خالی مجاز است).

## ساختار پروژه

```text
todo-list/
├── src/
│   ├── Main.java
│   ├── cli/                 # منو، پردازش ورودی و نمایش خروجی
│   ├── model/               # موجودیت‌ها، اشیای مقداری و قواعد دامنه
│   ├── service/             # هماهنگی سناریوها، نشست، DTO و هش
│   └── repository/
│       └── memory/          # پیاده‌سازی مخازن درون‌حافظه‌ای
├── tests/                   # آزمون‌های مستقل Java
├── docs/
│   ├── domain-stories/      # 32 سناریو، EGN و SVG
│   ├── domain-model/        # مدل دامنه، DOT، SVG، PDF و توضیحات
│   ├── architecture/        # قراردادها، SOLID و شواهد مقایسه
│   ├── uml/                 # 11 نمودار و فایل‌های منبع
│   └── final-report.pdf     # گزارش نهایی فارسی
├── .gitignore
├── LICENSE
└── README.md
```

## معماری

‏`Main` نقطهٔ راه‌اندازی و تزریق وابستگی‌هاست. CLI عملیات داده را فقط از طریق `AccountService` و `TodoService` انجام می‌دهد. سرویس‌ها به واسط‌های `UserRepository` و `TodoListRepository` وابسته‌اند، نه پیاده‌سازی حافظه‌ای. قوانین داخلی کار و فهرست در مدل قرار دارند. ذخیره و خواندن فهرست با کپی مستقل انجام می‌شود تا عملیات ردشده دادهٔ ذخیره‌شده را تغییر ندهد. نبود داده در جست‌وجو با خطای دسترسی متفاوت است.

## اجرای بررسی‌ها

```powershell
javac -encoding UTF-8 -d out/test (Get-ChildItem src -Recurse -Filter *.java).FullName (Get-ChildItem tests -Filter *.java).FullName
java -cp out/test tests.ModelTest
java -cp out/test tests.AccountServiceTest
java -cp out/test tests.TodoServiceTest
java -cp out/test tests.CliTest
java -cp out/test tests.RepositoryTest
java -cp out/test tests.DependencyInjectionTest
```

| کلاس آزمون | تعداد بررسی موفق نسخه نهایی |
|---|---:|
| ‏ModelTest | 42 |
| ‏AccountServiceTest | 31 |
| ‏TodoServiceTest | 107 |
| ‏CliTest | 52 |
| ‏RepositoryTest | 39 |
| ‏DependencyInjectionTest | 36 |
| **مجموع** | **307** |

چهار مجموعهٔ آزمون اولیه با مجموع 232 بررسی در هر دو نسخه موفق بودند. خروجی CLI ثبت‌شده در سناریوهای مورد آزمون (849 خط) قبل و بعد از بازطراحی یکسان است. 75 بررسی جدید مربوط به قرارداد مخزن و تزریق وابستگی در نسخه بازطراحی‌شده افزوده شدند. این نتایج پوشش سناریوهای آزموده‌شده را نشان می‌دهند، نه اثبات صحت تمام ورودی‌های ممکن.

## مستندات و نمودارها

- [گزارش نهایی فارسی PDF](docs/final-report.pdf)
- [داستان‌های دامنه (فایل‌های EGN و SVG)](docs/domain-stories/)
- [مدل دامنه](docs/domain-model/domain-model.svg) | [توضیحات و امضای متدها](docs/domain-model/domain-model.md)
- [معماری و SOLID](docs/architecture/architecture-and-solid.md) | [قرارداد مخزن](docs/architecture/repository-contracts.md)
- [مقایسه رفتار ۱۲ داستان](docs/architecture/behavior-comparison.md) | [شواهد اجرا](docs/architecture/evidence/)
- [راهنمای نمودارهای UML و فایل‌های اصلی](docs/uml/README.md)
- [نمودار کلاس کلی](docs/uml/class-overview.svg) | [شیء](docs/uml/object.svg) | [فعالیت](docs/uml/activity-main.svg) | [کامپوننت](docs/uml/component.svg) | [استقرار](docs/uml/deployment.svg) | [توالی امتیازی](docs/uml/sequence-add-task.svg)

برای مشاهده تصاویر SVG نیازی به نصب ابزار رسم نیست. فایل‌های `.egn`، `.dot` و منبع Python نمودار توالی برای ویرایش و بازتولید کنار تصاویر نگهداری شده‌اند.

## مدیریت نسخه

شاخه‌های مرحله‌ای از `develop` ایجاد می‌شوند و از طریق Pull Request در آن ادغام می‌شوند. نسخه اولیه در `feature/initial-implementation` و نسخه بازطراحی در `feature/solid-refactoring` قابل مقایسه‌اند. شاخه `main` مقصد نسخه نهایی تحویل است.
