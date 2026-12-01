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

## ۴. پیاده‌سازی نهایی و عناصر الگوها

بازآرایی‌های بخش قبل در همان چهار ناحیه و helperهای مرتبط اعمال شده‌اند. factory نوع `AnswerContent` پیش از بررسی مهلت فراخوانی می‌شود؛ در نتیجه تقدم خطای محتوا نسبت به موعد گذشته ثابت است. سازندهٔ private مانع ساخت پاسخ نامعتبر می‌شود. در ویرایش، همان موجودیت managed تغییر می‌کند و مانند قبل به dirty checking تراکنش متکی است؛ ارسال جدید save می‌شود. `AssignmentService` مالکیت استاد را جداگانه بررسی می‌کند؛ شرط مشترک انتشار در یک predicate است. تعداد پارامترهای visible و مسیر مرده حذف شده‌اند.

در [Strategy](https://refactoring.guru/design-patterns/strategy)، context به قرارداد رفتار وابسته است و پیاده‌سازی قابل جایگزینی رفتار را انجام می‌دهد. در این پیاده‌سازی، انتخاب concrete strategy با تزریق سازنده توسط Spring انجام می‌شود؛ در سرویس‌ها instanceof یا if بر اساس نوع strategy وجود ندارد.

| ناحیه | Context | Strategy | Concrete Strategy | Client / انتخاب |
|---|---|---|---|---|
| نمره | `GradeScale` | `GradingStrategy` | `PersianTwentyPointScale` | پیکربندی مؤلفه‌های Spring، تزریق تنها bean مقیاس |
| قالب خلاصهٔ اعلان | `AnnouncementService` | `AudienceSummaryFormatter` | `PersianAudienceSummaryFormatter` | Spring، تزریق formatter به سازندهٔ سرویس |

در نمره، API مصرف‌کننده `letterFor(Integer)` و امکان null ثابت است؛ سیاست تبدیل عدد به حرف متغیر است. جدول `Band`ها نزولی و immutable است: ۱۸→الف، ۱۶→ب، ۱۴→ج، ۱۲→د، ۱۰→ه و ۰→و. قبل از جست‌وجو، null و بازهٔ نامعتبر کنترل می‌شود؛ پس Integer.MIN_VALUE و Integer.MAX_VALUE هم مثل قبل «نامعتبر» می‌گیرند. افزودن مقیاس دیگر به تغییر مصرف‌کننده نیاز ندارد، اما برای انتخاب آن باید پیکربندی bean روشن باشد؛ این نسخه عمداً selector یا چند مقیاس مصنوعی ندارد. این Strategy است، نه State: گذار حالت داخلی وجود ندارد.

در اعلان، مجوز، اعتبارسنجی عنوان/متن و ذخیره ثابت‌اند؛ جمله‌بندی خلاصه متغیر است. `EnrolledAudience.namesFor` فقط استخراج و مرتب‌سازی اسامی ثبت‌نام‌شدگان را انجام می‌دهد. این helper ادعای الگوی GoF جداگانه ندارد؛ چون فعلاً فقط یک سیاست انتخاب مخاطب لازم است. formatter جای StringBuilder را گرفته و جزئیات زبان را از publish جدا می‌کند. Mapper مشترک `toDto` برای list و publish استفاده می‌شود. انتخاب Strategy به‌جای Template Method از وراثت سرویس برای تغییر یک جزئیات جلوگیری می‌کند؛ Observer هم لازم نیست، چون این کد پیام به کانال‌های بیرونی پخش نمی‌کند و فقط خلاصه را ذخیره می‌کند.

این انتزاع‌ها هزینه دارند: تعداد فایل‌ها بیشتر شده و برای فهم جریان باید یک interface را دنبال کرد. در برابر آن، قواعد پاسخ در یک محل و قالب فارسی و مقیاس نمره جدا از هماهنگی سرویس قرار گرفته‌اند. هیچ تغییر فرضی در احراز هویت یا قابلیت‌های آینده وارد کد نشده است.

## ۵. پرسش‌های تحلیلی

### Divergent Change و Shotgun Surgery

در Divergent Change، یک کلاس به علت چند نیاز مستقل عوض می‌شود؛ مسئولیت‌های نامرتبط در یک محل جمع‌اند. در Shotgun Surgery، یک نیاز واحد مستلزم تغییر چند کلاس پراکنده است؛ مسئولیت واحد پخش شده است. هر دو مرز مسئولیت واحد را نامناسب نشان می‌دهند، اما جهت پراکندگی برعکس است. اولی معمولاً با Extract Class و جداسازی سیاست‌ها و دومی با Move Method/Field و متمرکز کردن مسئولیت درمان می‌شود.

در نسخهٔ اولیهٔ این پروژه، نمونهٔ روشن اولی `AnnouncementService.publish` است: عوض شدن زبان خلاصه، مخاطبان و قاعدهٔ انتشار یک کلاس را درگیر می‌کرد. استخراج EnrolledAudience و Strategy قالب این دلایل تغییر را جدا کرده است. `SubmissionService.submit` نیز اعتبارسنجی رشته و چرخهٔ ذخیره را مخلوط می‌کرد؛ AnswerContent این دو را جدا می‌کند. تکرار DTO داخل دو متد یک کلاس و تکرار predicate در AssignmentService، Duplicate Code محلی‌اند؛ بدون شواهد تغییر گسترده در چند کلاس، آن‌ها را Shotgun Surgery قطعی نمی‌نامیم. در این چهار هدف نمونهٔ روشن و مستقل Shotgun Surgery مشاهده نشد.

### طراحی سه توسعهٔ آینده — فقط تحلیل

۱. **احراز هویت چندروش:** یک resolver با if/else طولانی به جزئیات password، SSO و OAuth وابسته می‌شود. Strategy مناسب است: `AuthenticationService` context، `AuthenticationStrategy` قرارداد، و `PasswordAuthentication`، `UniversitySsoAuthentication` و `OAuthAuthentication` پیاده‌سازی‌های مستقل‌اند؛ هر کدام هویت تأییدشدهٔ AppUser را برمی‌گردانند. لایهٔ ورودی روش را انتخاب می‌کند. Adapter می‌تواند داخل راهبرد SSO/OAuth پروتکل خارجی را تبدیل کند، ولی به‌تنهایی جای انتخاب رفتار احراز هویت را نمی‌گیرد. Factory فقط ساخت اشیا را حل می‌کند و مسئلهٔ تنوع الگوریتم را کامل پاسخ نمی‌دهد.

۲. **قابلیت‌های ترکیبی پاسخ:** زیرکلاس برای هر ترکیب سرقت ادبی، فشرده‌سازی، واترمارک و audit تعداد حالت‌ها را نمایی می‌کند. Decorator مناسب است: `SubmissionProcessor` component، `BasicSubmissionProcessor` concrete component، `SubmissionProcessorDecorator` نگهدارندهٔ component بعدی، و چهار concrete decorator برای قابلیت‌ها. ترتیب wrapping صریح است؛ مثلاً بررسی سرقت ادبی روی متن پیش از فشرده‌سازی و watermark روی قالب سازگار اعمال می‌شود. هر decorator قرارداد خروجی را حفظ و کار را به wrapped component واگذار می‌کند. Strategy معمولاً انتخاب یک الگوریتم جایگزین است؛ Decorator ترکیب چند قابلیت را در یک اجرا فراهم می‌کند. آثار جانبی و تکرار audit باید در طراحی تراکنش روشن باشند.

۳. **ساخت تکلیف پیچیده:** سازنده‌ای با پارامترهای فراوان و flagهای اختیاری خوانایی ندارد و اشیای نیمه‌معتبر تولید می‌کند. Builder مناسب است: محصول `AssignmentDefinition`، builder به نام `AssignmentBuilder` با مراحل deadline، latePenalty، questions، groupSubmission و rubric؛ `build()` قیود بین بخش‌ها را بررسی و شیء نهایی immutable می‌سازد. `ExamDirector` فقط در صورت نیاز به دستور ساخت تکراری آزمون‌ها مفید است و اجباری نیست. Factory Method برای انتخاب نوع محصول مناسب‌تر است و مشکل تنظیم مرحله‌ای گزینه‌های متعدد را به‌اندازهٔ Builder حل نمی‌کند.

## ۶. اعتبارسنجی و تحویل

آزمون‌های پایه پیش از ویرایش: ۳۱ آزمون، بدون failure، error یا skip. گزارش اجرای نهایی و شکست عمدی سپس بازگشت به حالت سبز در `refactoring-verification.md` قرار دارد. هیچ فایل آزمون موجود یا وابستگی پروژه تغییر نکرده است. راهنمای ضبط در `refactoring-video-guide.md` است؛ این فایل جایگزین ویدئوی صدای دانشجو نیست.
