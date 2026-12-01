# آزمایش چهارم: بازآرایی و الگوهای طراحی

امیرمحمد شاهرضایی — ۴۰۱۱۱۰۵۶۷

شاخهٔ `experiment/refactoring-patterns` مستقیماً از `main` در `8fadadd` ساخته شده و با هیچ شاخهٔ آزمایش دیگری ادغام نشده است. بخش تشخیص زیر پیش از تغییر کد ثبت شده است. ابزار هوش مصنوعی در تحلیل، پیاده‌سازی و اجرای آزمون‌ها کمک کرده است. ویدئوی توضیح و اجرای زنده باید با صدای دانشجو ضبط شود.

## ۱. دسته‌بندی و تشخیص پیش از بازآرایی

بر اساس [فهرست Code Smells در Refactoring Guru](https://refactoring.guru/refactoring/smells)، پنج گروه اصلی عبارت‌اند از: Bloaters (بزرگ‌شدن روش‌ها و ساختار داده)، Object-Orientation Abusers (کاربرد نامناسب سازوکارهای شیءگرایی)، Change Preventers (ساختاری که تغییر را دشوار می‌کند)، Dispensables (اجزای زائد) و Couplers (وابستگی نامناسب اجزا). این دسته‌بندی ابزار تشخیص است؛ لازم نیست به‌زور از هر گروه در هر پروژه نمونه پیدا شود.

| محل دقیق در نسخهٔ مبنا | بوی کد و گروه | شاهد و آسیب |
|---|---|---|
| `SubmissionService.submit` | Long Method — Bloaters | بررسی نقش، انتشار، ثبت‌نام، رشته‌ها، مهلت و ذخیره در یک جریان طولانی؛ تشخیص ترتیب قواعد و بازبینی تغییر دشوار است. |
| `SubmissionService.submit` | Primitive Obsession — Bloaters | دو String خام با دو پرچم، طول‌های ۵۰۰۰ و ۲۰۰۰، پیشوندها و trim تکراری نمایندهٔ مفهوم واحد پاسخ‌اند؛ اعتبارسنجی و نرمال‌سازی پراکنده است. |
| `AssignmentService.visible` | Long Parameter List — Bloaters | پنج پارامتر شامل user، course و دو flag دارد که برخی از بقیه قابل استنتاج‌اند؛ ارسال ترکیب ناسازگار آسان است. |
| `AssignmentService.visible` و `get` | Duplicate Code — Dispensables | شرط انتشار هم‌زمان درس و تکلیف در دو مسیر تکرار شده؛ تغییر یک مسیر می‌تواند list و get را ناسازگار کند. |
| `AssignmentService.visible` | Dead Code — Dispensables | رد استاد غیرمالک در visible قابل دسترسی نیست؛ listForCourse پیش از stream همان مورد را exception می‌کند. |
| `AnnouncementService.publish` | Long Method — Bloaters | مجوز، اعتبارسنجی، استخراج و مرتب‌سازی مخاطب، جمله‌سازی فارسی و ذخیره در یک متد جمع شده است. |
| `AnnouncementService.publish` | Divergent Change — Change Preventers | تغییر قواعد انتشار، روش انتخاب مخاطب یا قالب خلاصه، همگی همین سرویس را تغییر می‌دهند؛ مسئولیت‌ها دلایل تغییر مستقلی دارند. |
| `AnnouncementService.list` و `publish` | Duplicate Code — Dispensables | ساخت همان AnnouncementDto در دو محل تکرار شده؛ افزودن یا اصلاح نگاشت به دو ویرایش نیاز دارد. |
| `GradeScale.letterFor` | Switch Statements — Object-Orientation Abusers | زنجیرهٔ if/else از آستانه‌های مقیاس خاص تشکیل شده است؛ تغییر مقیاس، کد ثابت مصرف‌کننده را به سیاست مشخص وابسته می‌کند. |

## ۲. قراردادهایی که باید حفظ شوند

تست‌های `backend/src/test/java`، کنترلرها، DTOها و `pom.xml` ثابت می‌مانند. ترتیب خطاهای submit حفظ می‌شود: نقش و وجود تکلیف، انتشار تکلیف، انتشار درس، ثبت‌نام، نوع/طول محتوا، مهلت، سپس ممنوعیت ویرایش پاسخ نمره‌دار. متن خطاها و کلاس exception تغییر نمی‌کند. URL همچنان فقط با startsWith بررسی می‌شود؛ افزودن اعتبارسنجی سخت‌گیرانهٔ URI تغییر رفتار محسوب می‌شد.

در فهرست تکالیف، استاد مالک پیش‌نویس خود را می‌بیند و استاد دیگر forbidden می‌گیرد. دانشجوی ثبت‌نام‌نشده فهرست خالی می‌بیند؛ دریافت مستقیم تکلیف منتشرشده برای او forbidden است. تکلیف یا درس منتشرنشده در دریافت مستقیم دانشجو not-found می‌دهد، حتی اگر ثبت‌نام نکرده باشد. ترتیب موعدها و نگاشت DTO حفظ می‌شود.

در اعلان، مرتب‌سازی طبیعی String، حذف فقط مخاطب null یا نام null، حفظ نام تکراری و رشتهٔ خالی، فاصله‌ها و جداکنندهٔ فارسی «، » باید ثابت بمانند. خلاصهٔ ذخیره‌شده snapshot زمان انتشار است و هنگام list دوباره محاسبه نمی‌شود.

## ۳. بازآرایی‌های برنامه‌ریزی‌شده

- `SubmissionService`: Extract Method برای قواعد انتشار، ثبت‌نام، مهلت و ثبت/ویرایش؛ Introduce Value Object به نام `AnswerContent` برای محتوای معتبر و نرمال‌شده؛ Replace Magic Number with Symbolic Constant برای طول‌ها و پیشوندها. value object تغییرناپذیر است و تنها سازندهٔ معتبر آن factory اعتبارسنجی است.
- `AssignmentService`: Separate Query from Authorization؛ کنترل مالکیت استاد در `requireInstructorAccess`، منطق انتشار در `isPublishedForStudents` و منطق دریافت دانشجو در `requireStudentAccess` متمرکز می‌شود. پارامترهای پرچمی و visible قدیمی حذف می‌شوند.
- `AnnouncementService`: Extract Method برای اعتبارسنجی و نگاشت DTO؛ استخراج انتخاب مخاطب به `EnrolledAudience` و قالب خلاصه به Strategy مستقل `AudienceSummaryFormatter`. مسیر اصلی مسئول مجوز، هماهنگی و ذخیره می‌ماند.
- `GradeScale`: Strategy مستقل `GradingStrategy` و پیاده‌سازی داده‌محور `PersianTwentyPointScale`، با جدول immutable آستانه‌ها. هیچ مقیاس فرضی یا انتخاب‌گر بی‌مصرفی اضافه نمی‌شود.

نتیجهٔ نهایی، آزمون‌ها و جزئیات الگوها پس از پیاده‌سازی در ادامه ثبت می‌شوند.
