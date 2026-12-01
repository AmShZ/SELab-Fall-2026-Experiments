# راهنمای ضبط ارائهٔ آزمایش چهارم

فیلم باید حداکثر ۱۵ دقیقه، با صدای خود دانشجو و اشتراک صفحهٔ اجرای واقعی باشد. این سند راهنمای تمرین است و جای فیلم را نمی‌گیرد. هیچ فیلم یا صدای مصنوعی ساخته نشده است.

## معرفی و اجرای پایه — حدود ۲ دقیقه

نام امیرمحمد شاهرضایی، شمارهٔ دانشجویی خود و موضوع آزمایش را معرفی کنید. کمک ابزار هوش مصنوعی را بیان کنید و سپس طراحی و کد را با بیان خودتان توضیح دهید.

```powershell
git branch --show-current
git status --short
git log --oneline main..experiment/refactoring-patterns
git diff main -- backend/src/test backend/pom.xml
cd backend
.\mvnw.cmd test
```

شاخهٔ مستقل، diff خالی آزمون‌ها و ۳۱ تست موفق را نشان دهید. کامیت تشخیص اولیه پیش از کامیت تغییر کد قرار دارد.

## بازآرایی دو سرویس — حدود ۴ دقیقه

```powershell
git diff main -- src/main/java/ir/ac/sharif/selab/service/SubmissionService.java
git diff main -- src/main/java/ir/ac/sharif/selab/service/AssignmentService.java
```

در SubmissionService، جریان انتشار، ثبت‌نام، AnswerContent، مهلت و ذخیره را دنبال کنید. اهمیت ترتیب خطاها را توضیح دهید. `AnswerContent` از یک factory اعتبارسنجی‌شده ساخته می‌شود؛ دو رشتهٔ خام و flagهای پراکنده به یک مفهوم معتبر تبدیل شده‌اند. مثال بزنید که متن و URL با هم رد می‌شوند، URL معتبر trim می‌شود و طول‌ها ثابت‌های نام‌دار دارند.

در AssignmentService، تفاوت مجوز استاد و مشاهدهٔ دانشجو را توضیح دهید. استاد مالک پیش‌نویس خود را می‌بیند؛ دانشجوی ثبت‌نام‌نشده list خالی می‌گیرد ولی get تکلیف منتشرشده برایش forbidden است. نسخهٔ جدید باید همان رفتار را نگه دارد. predicate انتشار مشترک است و visible پنج‌پارامتری و شرط مرده حذف شده‌اند.

## دو Strategy — حدود ۴ دقیقه

در `GradeScale`، context، رابط `GradingStrategy` و concrete strategy یعنی `PersianTwentyPointScale` را نشان دهید. جدول نزولی Band و حالت null/نامعتبر را توضیح دهید. Spring پیاده‌سازی را تزریق می‌کند؛ سرویس مصرف‌کننده به مقیاس خاص وابسته نیست.

در `AnnouncementService.publish`، مجوز و ذخیره را از استخراج مخاطبان و قالب جمله جدا کنید. `EnrolledAudience` یک helper مشخص است؛ `AudienceSummaryFormatter` قرارداد Strategy و `PersianAudienceSummaryFormatter` پیاده‌سازی فارسی است. sorted نام‌های تکراری را حذف نمی‌کند و summary ذخیره‌شده snapshot زمان انتشار است. `toDto` تکرار دو نگاشت را حذف کرده است. توضیح دهید چرا Observer برای این کد لازم نیست: اعلان خارجی ارسال نمی‌شود.

## شکست و اصلاح زنده — حدود ۳ دقیقه

در `PersianTwentyPointScale`، `new Band(18, "الف")` را موقتاً به `new Band(19, "الف")` تغییر دهید. اجرا کنید:

```powershell
.\mvnw.cmd test
```

تست `GradeScaleRegressionTest.boundariesMapToTheSamePersianLetters` باید در مرز ۱۸ شکست بخورد. تست را تغییر ندهید؛ توضیح دهید که تغییر تولیدی قرارداد قبلی را شکسته است. آستانه را به ۱۸ برگردانید، کل تست‌ها را دوباره اجرا کنید و سبز شدن را نشان دهید.

## پرسش‌های طراحی — حدود ۱ دقیقه

Divergent Change: چند دلیل تغییر در یک کلاس؛ نمونهٔ publish اعلان. Shotgun Surgery: یک تغییر در چند کلاس پراکنده؛ در چهار هدف شواهد قطعی آن را ادعا نکرده‌ایم. انتخاب‌های توسعهٔ آینده: Strategy برای روش‌های احراز هویت، Decorator برای قابلیت‌های ترکیبی پاسخ و Builder برای تکلیف پیچیده. این‌ها تحلیل‌اند و کد اضافی برایشان ساخته نشده است.

در پایان، branch و status تمیز را نشان دهید و مطمئن شوید آستانهٔ غلط باقی نمانده است. فیلم را طبق قالب مجاز صفحهٔ کوئرا تحویل دهید؛ این متن را به‌جای فیلم ارسال نکنید.
