-- The site's own content, rewritten in Egyptian Arabic like the rest of the site.
-- Each translation changes only where it is still the one from V61, so whatever was edited in the admin panel stays.
UPDATE content_translations SET text = 'يعني إيه Set؟', updated_at = now()
WHERE language = 'ar' AND source = 'What is a set?' AND text = 'ما هي الـ Set؟';
UPDATE content_translations SET text = 'يعني إيه loop؟', updated_at = now()
WHERE language = 'ar' AND source = 'What is a loop?' AND text = 'ما هو الـ loop؟';
UPDATE content_translations SET text = 'يعني إيه قاعدة بيانات؟', updated_at = now()
WHERE language = 'ar' AND source = 'What is a database?' AND text = 'ما هي قاعدة البيانات؟';
UPDATE content_translations SET text = 'يعني إيه دوال (Functions)؟', updated_at = now()
WHERE language = 'ar' AND source = 'What are functions?' AND text = 'ما هي الدوال؟';
UPDATE content_translations SET text = 'مقدمة: يعني إيه بايثون؟', updated_at = now()
WHERE language = 'ar' AND source = 'Intro: what is Python?' AND text = 'مقدمة: ما هي بايثون؟';
UPDATE content_translations SET text = 'جملة if دي إيه بالظبط؟', updated_at = now()
WHERE language = 'ar' AND source = 'What an if condition really is' AND text = 'ما هي جملة if فعلًا؟';
UPDATE content_translations SET text = 'دالة بتنادي نفسها (Recursion)', updated_at = now()
WHERE language = 'ar' AND source = 'Recursion' AND text = 'دالة تستدعي نفسها (Recursion)';
UPDATE content_translations SET text = 'استعلام جوه استعلام (Subqueries)', updated_at = now()
WHERE language = 'ar' AND source = 'Subqueries' AND text = 'استعلام داخل استعلام (Subqueries)';
UPDATE content_translations SET text = 'جملة if جوه if', updated_at = now()
WHERE language = 'ar' AND source = 'Nested if' AND text = 'جملة if داخل if';
UPDATE content_translations SET text = 'قايمة جوه قايمة (Nested lists)', updated_at = now()
WHERE language = 'ar' AND source = 'Nested lists' AND text = 'قائمة داخل قائمة (Nested lists)';
UPDATE content_translations SET text = 'تكرار جوه تكرار (Nested loops)', updated_at = now()
WHERE language = 'ar' AND source = 'Nested loops' AND text = 'تكرار داخل تكرار (Nested loops)';
UPDATE content_translations SET text = 'القوايم (Lists)', updated_at = now()
WHERE language = 'ar' AND source = 'Lists' AND text = 'القوائم (Lists)';
UPDATE content_translations SET text = 'الدوال والقوايم', updated_at = now()
WHERE language = 'ar' AND source = 'Functions & lists' AND text = 'الدوال والقوائم';
UPDATE content_translations SET text = 'أهم أوامر القوايم: الجزء 1', updated_at = now()
WHERE language = 'ar' AND source = 'Core list methods — part 1' AND text = 'أهم أوامر القوائم: الجزء 1';
UPDATE content_translations SET text = 'أهم أوامر القوايم: الجزء 2', updated_at = now()
WHERE language = 'ar' AND source = 'Core list methods — part 2' AND text = 'أهم أوامر القوائم: الجزء 2';
UPDATE content_translations SET text = 'تاخد جزء من القايمة (Slicing): الجزء 1', updated_at = now()
WHERE language = 'ar' AND source = 'Slicing — part 1' AND text = 'أخذ جزء من القائمة (Slicing): الجزء 1';
UPDATE content_translations SET text = 'تاخد جزء من القايمة (Slicing): الجزء 2', updated_at = now()
WHERE language = 'ar' AND source = 'Slicing — part 2' AND text = 'أخذ جزء من القائمة (Slicing): الجزء 2';
UPDATE content_translations SET text = 'أول خطوات', updated_at = now()
WHERE language = 'ar' AND source = 'First steps' AND text = 'الخطوات الأولى';
UPDATE content_translations SET text = 'إزاي تعمل جدول', updated_at = now()
WHERE language = 'ar' AND source = 'Creating tables' AND text = 'إنشاء الجداول';
UPDATE content_translations SET text = 'المشروع الأول والتاني', updated_at = now()
WHERE language = 'ar' AND source = 'Projects 1 & 2' AND text = 'المشروعان الأول والثاني';
UPDATE content_translations SET text = 'المشروع التاني', updated_at = now()
WHERE language = 'ar' AND source = 'Project 2' AND text = 'المشروع الثاني';
UPDATE content_translations SET text = 'تستخدم SELECT مع قيم بتتغير', updated_at = now()
WHERE language = 'ar' AND source = 'Dynamic SELECT' AND text = 'استخدام SELECT مع قيم متغيرة';
UPDATE content_translations SET text = 'بطل تكتب = NULL', updated_at = now()
WHERE language = 'ar' AND source = 'Stop writing = NULL' AND text = 'توقف عن كتابة = NULL';
UPDATE content_translations SET text = 'ماتستخدمش NOT IN', updated_at = now()
WHERE language = 'ar' AND source = 'DON''T USE NOT IN' AND text = 'لا تستخدم NOT IN';
UPDATE content_translations SET text = 'الرموز الخاصة جوه النص (Escape characters)', updated_at = now()
WHERE language = 'ar' AND source = 'Escape characters' AND text = 'الرموز الخاصة داخل النص (Escape characters)';
UPDATE content_translations SET text = 'بايثون بيحفظ القيم في الذاكرة إزاي (Binding)', updated_at = now()
WHERE language = 'ar' AND source = 'Binding & memory' AND text = 'كيف يحفظ بايثون القيم في الذاكرة (Binding)';
UPDATE content_translations SET text = 'العمليات، وإزاي تاخد قيمة من المستخدم', updated_at = now()
WHERE language = 'ar' AND source = 'Operators & input' AND text = 'العمليات واستقبال المدخلات';
UPDATE content_translations SET text = 'الفرق بين AND وOR بمثال عرض شغل', updated_at = now()
WHERE language = 'ar' AND source = 'AND vs OR (job offer)' AND text = 'الفرق بين AND وOR من خلال عرض عمل';
UPDATE content_translations SET text = 'تجهز جهازك للشغل', updated_at = now()
WHERE language = 'ar' AND source = 'Set up the environment' AND text = 'تجهيز بيئة العمل';
UPDATE content_translations SET text = 'الفرق بين علامة التنصيص الواحدة والاتنين', updated_at = now()
WHERE language = 'ar' AND source = 'Single vs double quotes' AND text = 'الفرق بين علامة التنصيص المفردة والمزدوجة';
UPDATE content_translations SET text = 'التعليقات وأحسن العادات في كتابة الكود', updated_at = now()
WHERE language = 'ar' AND source = 'Comments & best practices' AND text = 'التعليقات وأفضل العادات في كتابة الكود';
UPDATE content_translations SET text = 'تدور وتمسح وتضيف في dict', updated_at = now()
WHERE language = 'ar' AND source = 'Search, delete & add in dict' AND text = 'البحث والحذف والإضافة في dict';
UPDATE content_translations SET text = 'تستخدم موقع الكورس إزاي', updated_at = now()
WHERE language = 'ar' AND source = 'How to use the course website' AND text = 'كيف تستخدم موقع الكورس';
UPDATE content_translations SET text = 'تدور زي المبرمجين إزاي', updated_at = now()
WHERE language = 'ar' AND source = 'How to search like a programmer' AND text = 'كيف تبحث مثل المبرمجين';
UPDATE content_translations SET text = 'تبعت إيميلات أوتوماتيك وتقرا ملفات CSV', updated_at = now()
WHERE language = 'ar' AND source = 'Email automation & CSV reading' AND text = 'إرسال الإيميلات تلقائيًا وقراءة ملفات CSV';
UPDATE content_translations SET text = 'الدوال ببساطة، ومبدأ DRY', updated_at = now()
WHERE language = 'ar' AND source = 'Functions explained simply (DRY)' AND text = 'الدوال ببساطة ومبدأ DRY';
UPDATE content_translations SET text = 'سؤال إنترفيو: هات العناصر اللي جنب بعض', updated_at = now()
WHERE language = 'ar' AND source = 'Interview problem: get neighbors' AND text = 'سؤال مقابلات عمل: إيجاد العناصر المجاورة';
UPDATE content_translations SET text = 'لغة Cython: هو بايثون أبطأ من C بـ 25 مرة؟', updated_at = now()
WHERE language = 'ar' AND source = 'Cython: Python 25x slower than C?' AND text = 'لغة Cython: هل بايثون أبطأ من C بـ 25 مرة؟';
UPDATE content_translations SET text = 'اتعلم قواعد البيانات مع PostgreSQL من الصفر: تجهّز جهازك، وبعدين تطلّع البيانات بلغة SQL باستخدام SELECT.', updated_at = now()
WHERE language = 'ar' AND source = 'Learn relational databases with PostgreSQL from scratch: setup and SQL querying with SELECT.' AND text = 'تعلّم قواعد البيانات مع PostgreSQL من الصفر: التجهيز، ثم استخراج البيانات بلغة SQL باستخدام SELECT.';
UPDATE content_translations SET text = 'اتعلم بايثون من الصفر وبالعربي: الأساسيات، والشروط، والتكرار (loops)، والدوال (functions)، والقوايم (lists)، وهياكل البيانات، وOOP، والتعامل مع الملفات، ومعاها مشاريع تعملها بإيدك.', updated_at = now()
WHERE language = 'ar' AND source = 'Learn Python from zero (in Arabic): basics, conditions, loops, functions, lists, data structures, OOP and files — with hands-on projects.' AND text = 'تعلّم بايثون من الصفر وبالعربي: الأساسيات، والشروط، والتكرار (loops)، والدوال (functions)، والقوائم (lists)، وهياكل البيانات، وOOP، والتعامل مع الملفات، مع مشاريع تبنيها بيدك.';
UPDATE content_translations SET text = 'طلعت التالت على الشركة كلها في التقييم السنوي لسنة 2025.', updated_at = now()
WHERE language = 'ar' AND source = 'Ranked 3rd top performer companywide in the 2025 annual performance evaluation.' AND text = 'حصلت على المركز الثالث على مستوى الشركة كلها في التقييم السنوي لعام 2025.';
UPDATE content_translations SET text = 'جهّزت نماذج للمقابلات وجداول للأجور على Notion، عشان التقييم يبقى أسرع', updated_at = now()
WHERE language = 'ar' AND source = 'Built structured interview templates and rate tables in Notion to speed up screening' AND text = 'جهّزت نماذج للمقابلات وجداول للأجور على Notion لتسريع التقييم';
UPDATE content_translations SET text = 'بتفاوض مع المتقدمين على الأجر بالدقيقة أو بالساعة، في وظايف بلغات كتير', updated_at = now()
WHERE language = 'ar' AND source = 'Negotiate per-minute and per-hour rates with candidates across multiple language vacancies' AND text = 'أتفاوض مع المتقدمين على الأجر بالدقيقة أو بالساعة، في وظائف للغات متعددة';
UPDATE content_translations SET text = 'حافظت على نفس معايير التقييم مع أعداد كبيرة من المتقدمين من بلاد مختلفة.', updated_at = now()
WHERE language = 'ar' AND source = 'Maintained consistent evaluation standards across high-volume, geographically diverse talent pools.' AND text = 'حافظت على معايير تقييم ثابتة مع أعداد كبيرة من المتقدمين من بلاد مختلفة.';
UPDATE content_translations SET text = 'اشتغلت في توظيف أعداد كبيرة من المترجمين الطبيين من بلاد كتير حوالين العالم.', updated_at = now()
WHERE language = 'ar' AND source = 'Talent acquisition professional supporting high-volume, international recruitment for medical interpreter roles.' AND text = 'عملت في توظيف أعداد كبيرة من المترجمين الطبيين من دول كثيرة حول العالم.';
UPDATE content_translations SET text = 'بقيّم المترجمين من الأول للآخر على JazzHR: مراجعة الـ CV، والمقابلات، ومراجعة الأوراق، والجلسات التجريبية', updated_at = now()
WHERE language = 'ar' AND source = 'Screen interpreter candidates end-to-end via JazzHR: resume review, interviews, document checks, and mock sessions' AND text = 'أقيّم المترجمين من البداية إلى النهاية على JazzHR: مراجعة السيرة الذاتية، والمقابلات، وفحص المستندات، والجلسات التجريبية';
UPDATE content_translations SET text = 'بقيّم خبرة المتقدم في الترجمة الطبية، ومعرفته بقواعد HIPAA وFWA، وشهادة الإنجليزي بتاعته (EFSET أو IELTS أو TOEFL)', updated_at = now()
WHERE language = 'ar' AND source = 'Assess candidates on medical interpretation experience, HIPAA/FWA knowledge, and English certification (EFSET/IELTS/TOEFL)' AND text = 'أقيّم خبرة المتقدم في الترجمة الطبية، ومعرفته بقواعد HIPAA وFWA، وشهادة اللغة الإنجليزية (EFSET أو IELTS أو TOEFL)';
UPDATE content_translations SET text = 'أدرت أكتر من 7,000 طلب توظيف على Zoho Recruit، من التصفية والمتابعة لحد تحديد مواعيد المقابلات.', updated_at = now()
WHERE language = 'ar' AND source = 'Managed a pipeline of 7,000+ leads and applications in Zoho Recruit, including filtering, progression, and interview scheduling end-to-end.' AND text = 'أدرت أكثر من 7,000 طلب توظيف على Zoho Recruit، من التصفية والمتابعة حتى تحديد مواعيد المقابلات.';
UPDATE content_translations SET text = 'نسّقت المقابلات والتواصل مع المتقدمين على Zoom في بلاد توقيتها مختلف، واتعاملت مع الإدارة لحد مؤسسي الشركة.', updated_at = now()
WHERE language = 'ar' AND source = 'Coordinated interview scheduling and candidate communications through Zoom across multiple time zones, liaising with stakeholders up to founder level.' AND text = 'نسّقت المقابلات والتواصل مع المتقدمين عبر Zoom في مناطق زمنية مختلفة، وتعاملت مع مستويات الإدارة حتى مؤسسي الشركة.';
UPDATE content_translations SET text = 'قيّمت أكتر من 1,400 مترجم طبي لوظايف عن بُعد، من أفريقيا وآسيا والهند وأوروبا والأمريكتين وأمريكا اللاتينية.', updated_at = now()
WHERE language = 'ar' AND source = 'Screened and qualified 1,400+ medical interpreter candidates for remote positions across Africa, Latin America, Asia, India, the Americas, and Europe.' AND text = 'قيّمت أكثر من 1,400 مترجم طبي لوظائف عن بُعد، من أفريقيا وآسيا والهند وأوروبا والأمريكتين وأمريكا اللاتينية.';
UPDATE content_translations SET text = 'درّبت حد جديد في الفريق على Zoho Recruit وتحديد المقابلات ومكالمات التقييم، وبقى شغال بكامل كفاءته في 3 لـ 4 أيام.', updated_at = now()
WHERE language = 'ar' AND source = 'Onboarded and trained a new team member on Zoho Recruit, interview scheduling, and screening calls, bringing them to full performance within 3-4 days.' AND text = 'درّبت زميلًا جديدًا على Zoho Recruit وتحديد المقابلات ومكالمات التقييم، حتى عمل بكامل كفاءته خلال 3 إلى 4 أيام.';
UPDATE content_translations SET text = 'بوظّف مترجمين طبيين وعامين يشتغلوا عن بُعد، وبتابع العملية كلها من مراجعة الـ CV لحد المقابلة التجريبية.', updated_at = now()
WHERE language = 'ar' AND source = 'Recruit and screen medical and general interpreter candidates for remote language-services clients, running the full process from resume screening to mock interview.' AND text = 'أوظّف مترجمين طبيين وعامّين للعمل عن بُعد، وأتولى العملية كاملة من مراجعة السيرة الذاتية حتى المقابلة التجريبية.';
UPDATE content_translations SET text = '# ليه `NOT IN` ممكن يرجّع جدول فاضي من غير أي خطأ؟

إنك تعرف التفاصيل من جوه مش دايمًا تضييع وقت. ساعات بيوفّر عليك كتير.

بص على الاستعلام ده:

```sql
SELECT s.name
FROM students s
WHERE s.name <> NULL;
```

تفتكر هيرجّع إيه؟

**جدول فاضي. كل مرة.**

## ليه؟

لغة SQL مش بتقدر تقارن أي قيمة بـ `NULL` باستخدام `=` أو `<>`. نتيجة أي مقارنة مع `NULL` هي **`UNKNOWN`**، مش `TRUE` ولا `FALSE`. و`WHERE` مش بيسيب غير الصفوف اللي شرطها `TRUE`.

نفس الفخ ده بيبوّظ استعلامات `NOT IN` من غير ما تحس. تعالى نشوف إزاي.

## فخ `NOT IN`

لو تعرف برمجة، فكّر فيها كده:

- `IN` عبارة عن شوية `=` بينهم `OR`
- `NOT IN` عبارة عن شوية `!=` بينهم `AND`

خلّينا نقول إن عندنا الجدولين دول:

![جدول الطلبة](https://dev-to-uploads.s3.us-east-2.amazonaws.com/uploads/articles/bzu81wylw5gvh1dn89qi.png)

![جدول التسجيل](https://dev-to-uploads.s3.us-east-2.amazonaws.com/uploads/articles/fkgksfweu0b3j45z3dq5.png)

وشغّلنا الاستعلام ده:

```sql
SELECT s.name
FROM students s
WHERE s.id NOT IN (
    SELECT e.student_id
    FROM enrollments e
);
```

إحنا بنطلب أسامي الطلبة اللي مش مسجلين في أي كورس.

### طب فين المشكلة؟

الاستعلام اللي جوه بيرجّع قايمة بأرقام الطلبة. خلّينا نقول إنها:

```
(101E, 102E, 403E, NULL)
```

ساعتها `WHERE s.id NOT IN (...)` بيتحول لـ:

```sql
s.id != 101E AND s.id != 102E AND s.id != 403E AND s.id != NULL
```

وهنا أهم نقطة: **نتيجة `s.id != NULL` دايمًا `UNKNOWN`**.

في بايثون، لما بنتأكد إن في قيمة بنكتب `value is not None`، مش `value != None`. لغة SQL أشد شوية: عندها `IS NULL` و`IS NOT NULL` عشان السبب ده بالظبط.

وطالما جزء واحد من سلسلة `AND` نتيجته `UNKNOWN`، الشرط كله عمره ما هيبقى `TRUE`. عشان كده `WHERE` بيرفض كل الصفوف، والنتيجة جدول فاضي، حتى لو في طلبة مش مسجلين فعلًا.

## الحل

### الحل الأول: استخدم `NOT EXISTS` (الأحسن)

```sql
SELECT s.name
FROM students s
WHERE NOT EXISTS (
    SELECT 1
    FROM enrollments e
    WHERE e.student_id = s.id
);
```

`NOT EXISTS` بيشتغل صف بصف. كل اللي بيسأله: «في تسجيل للطالب ده؟». والصف اللي فيه `student_id` بـ `NULL` مش بيطابق حد، فبيتجاهله بدل ما يبوّظ الشرط كله.

### الحل التاني: شيل قيم `NULL` لو مصمم على `NOT IN`

```sql
SELECT s.name
FROM students s
WHERE s.id NOT IN (
    SELECT e.student_id
    FROM enrollments e
    WHERE e.student_id IS NOT NULL
);
```

## الخلاصة

- أي مقارنة مع `NULL` نتيجتها `UNKNOWN`، و`WHERE` مش بيسيب غير الصفوف اللي نتيجتها `TRUE`.
- قيمة `NULL` واحدة جوه قايمة `NOT IN` بتخلّي الاستعلام كله مايرجّعش حاجة.
- الأحسن تستخدم `NOT EXISTS`، أو تشيل القيم الفاضية بـ `IS NOT NULL`.

شكرًا إنك قريت لحد هنا، وبالتوفيق!', updated_at = now()
WHERE language = 'ar' AND source = '# Why `NOT IN` Can Silently Return an Empty Table

Sometimes learning the inner details isn''t a waste of time. In some situations, it can save you a lot.

Look at this query:

```sql
SELECT s.name
FROM students s
WHERE s.name <> NULL;
```

What do you think it returns?

**An empty table. Every time.**

## Why?

SQL can''t compare values to `NULL` with `=` or `<>`. Any comparison with `NULL` returns **`UNKNOWN`**, not `TRUE` or `FALSE`, and `WHERE` only keeps rows where the condition is `TRUE`.

The same trap silently breaks `NOT IN` queries. Here''s how.

## The `NOT IN` trap

If you have a programming background, think of it like this:

- `IN` → a chain of `=` joined by `OR`
- `NOT IN` → a chain of `!=` joined by `AND`

Say we have these tables:

![Students table](https://dev-to-uploads.s3.us-east-2.amazonaws.com/uploads/articles/bzu81wylw5gvh1dn89qi.png)

![Enrollments table](https://dev-to-uploads.s3.us-east-2.amazonaws.com/uploads/articles/fkgksfweu0b3j45z3dq5.png)

And we run this query:

```sql
SELECT s.name
FROM students s
WHERE s.id NOT IN (
    SELECT e.student_id
    FROM enrollments e
);
```

We''re asking for the names of students who aren''t enrolled in any course.

### So... what gives?

The subquery returns a list of student IDs. Let''s say it returns:

```
(101E, 102E, 403E, NULL)
```

`WHERE s.id NOT IN (...)` then expands to:

```sql
s.id != 101E AND s.id != 102E AND s.id != 403E AND s.id != NULL
```

And here''s the biggie: **`s.id != NULL` is always `UNKNOWN`**.

Remember in Python, when we check for a missing value we write `value is not None`, not `value != None`. SQL is stricter: it has `IS NULL` / `IS NOT NULL` for exactly this reason.

Since one part of the `AND` chain is `UNKNOWN`, the whole condition can never be `TRUE`. So `WHERE` rejects every row, and the result is an empty table, even if some students really aren''t enrolled.

## The fix

### Option 1: Use `NOT EXISTS` (recommended)

```sql
SELECT s.name
FROM students s
WHERE NOT EXISTS (
    SELECT 1
    FROM enrollments e
    WHERE e.student_id = s.id
);
```

`NOT EXISTS` works row by row. It only asks "is there a matching enrollment for this student?" A row with a `NULL` `student_id` never matches, so it just gets ignored instead of poisoning the whole condition.

### Option 2: Filter out `NULL`s if you insist on `NOT IN`

```sql
SELECT s.name
FROM students s
WHERE s.id NOT IN (
    SELECT e.student_id
    FROM enrollments e
    WHERE e.student_id IS NOT NULL
);
```

## Recap

- Any comparison with `NULL` gives `UNKNOWN`, and `WHERE` only keeps `TRUE` rows.
- A single `NULL` in a `NOT IN` list makes the whole query return nothing.
- Prefer `NOT EXISTS`, or filter with `IS NOT NULL`.

Thanks for reading. Happy querying!' AND text = '# لماذا قد يعيد `NOT IN` جدولًا فارغًا بدون أي خطأ؟

معرفة التفاصيل الداخلية ليست دائمًا مضيعة للوقت. أحيانًا توفر عليك الكثير.

انظر إلى هذا الاستعلام:

```sql
SELECT s.name
FROM students s
WHERE s.name <> NULL;
```

ماذا تتوقع أن يعيد؟

**جدولًا فارغًا. في كل مرة.**

## لماذا؟

لا تستطيع SQL أن تقارن أي قيمة بـ `NULL` باستخدام `=` أو `<>`. نتيجة أي مقارنة مع `NULL` هي **`UNKNOWN`**، وليست `TRUE` ولا `FALSE`. و`WHERE` لا يُبقي إلا الصفوف التي يكون شرطها `TRUE`.

نفس هذا الفخ يُفسد استعلامات `NOT IN` بصمت. وإليك ما يحدث.

## فخ `NOT IN`

إذا كنت تعرف البرمجة، ففكر فيها هكذا:

- `IN` هي مجموعة من `=` بينها `OR`
- `NOT IN` هي مجموعة من `!=` بينها `AND`

لنفترض أن لدينا هذين الجدولين:

![جدول الطلاب](https://dev-to-uploads.s3.us-east-2.amazonaws.com/uploads/articles/bzu81wylw5gvh1dn89qi.png)

![جدول التسجيل](https://dev-to-uploads.s3.us-east-2.amazonaws.com/uploads/articles/fkgksfweu0b3j45z3dq5.png)

ثم نفّذنا هذا الاستعلام:

```sql
SELECT s.name
FROM students s
WHERE s.id NOT IN (
    SELECT e.student_id
    FROM enrollments e
);
```

نحن نطلب أسماء الطلاب غير المسجلين في أي كورس.

### فأين المشكلة؟

الاستعلام الداخلي يعيد قائمة بأرقام الطلاب. لنفترض أنها:

```
(101E, 102E, 403E, NULL)
```

عندها يتحول `WHERE s.id NOT IN (...)` إلى:

```sql
s.id != 101E AND s.id != 102E AND s.id != 403E AND s.id != NULL
```

وهنا بيت القصيد: **نتيجة `s.id != NULL` هي دائمًا `UNKNOWN`**.

في بايثون، عندما نتأكد من وجود قيمة نكتب `value is not None`، ولا نكتب `value != None`. لغة SQL أشد صرامة: لديها `IS NULL` و`IS NOT NULL` لهذا السبب بالتحديد.

وبما أن جزءًا واحدًا من سلسلة `AND` نتيجته `UNKNOWN`، فلن يكون الشرط كله `TRUE` أبدًا. لذلك يرفض `WHERE` كل الصفوف، وتكون النتيجة جدولًا فارغًا، حتى لو كان هناك طلاب غير مسجلين فعلًا.

## الحل

### الحل الأول: استخدم `NOT EXISTS` (الأفضل)

```sql
SELECT s.name
FROM students s
WHERE NOT EXISTS (
    SELECT 1
    FROM enrollments e
    WHERE e.student_id = s.id
);
```

يعمل `NOT EXISTS` صفًا بعد صف. كل ما يسأله هو: «هل يوجد تسجيل لهذا الطالب؟». والصف الذي تكون فيه قيمة `student_id` هي `NULL` لا يطابق أحدًا، فيتجاهله بدلًا من أن يُفسد الشرط كله.

### الحل الثاني: استبعد قيم `NULL` إذا كنت مصرًّا على `NOT IN`

```sql
SELECT s.name
FROM students s
WHERE s.id NOT IN (
    SELECT e.student_id
    FROM enrollments e
    WHERE e.student_id IS NOT NULL
);
```

## الخلاصة

- أي مقارنة مع `NULL` نتيجتها `UNKNOWN`، و`WHERE` لا يُبقي إلا الصفوف التي نتيجتها `TRUE`.
- قيمة `NULL` واحدة داخل قائمة `NOT IN` تجعل الاستعلام كله لا يعيد شيئًا.
- الأفضل أن تستخدم `NOT EXISTS`، أو أن تستبعد القيم الفارغة بـ `IS NOT NULL`.

شكرًا لقراءتك، وبالتوفيق في استعلاماتك!';
