-- The site's own content in the other language. Texts that don't exist on a server simply wait there unused.
INSERT INTO content_translations (hash, language, source, text)
SELECT encode(sha256(convert_to(source, 'UTF8')), 'hex'), language, source, text FROM (VALUES
    ('ar', 'Python for Beginners', 'بايثون للمبتدئين'),
    ('ar', 'Learn Python from zero (in Arabic): basics, conditions, loops, functions, lists, data structures, OOP and files — with hands-on projects.', 'تعلّم بايثون من الصفر وبالعربي: الأساسيات، والشروط، والتكرار (loops)، والدوال (functions)، والقوائم (lists)، وهياكل البيانات، وOOP، والتعامل مع الملفات، مع مشاريع تبنيها بيدك.'),
    ('ar', 'Relational Databases with PostgreSQL (Arabic)', 'قواعد البيانات مع PostgreSQL (الشرح بالعربي)'),
    ('ar', 'Relational Databases with PostgreSQL (English)', 'قواعد البيانات مع PostgreSQL (الشرح بالإنجليزي)'),
    ('ar', 'Learn relational databases with PostgreSQL from scratch: setup and SQL querying with SELECT.', 'تعلّم قواعد البيانات مع PostgreSQL من الصفر: التجهيز، ثم استخراج البيانات بلغة SQL باستخدام SELECT.'),
    ('ar', 'Getting started', 'البداية'),
    ('ar', 'Setup', 'التجهيز'),
    ('ar', 'PostgreSQL setup', 'تجهيز PostgreSQL'),
    ('ar', 'Querying data', 'استخراج البيانات'),
    ('ar', 'SELECT explained', 'شرح SELECT'),
    ('ar', 'Dynamic SELECT', 'استخدام SELECT مع قيم متغيرة'),
    ('ar', 'Fundamentals', 'الأساسيات'),
    ('ar', 'Backend & database intro', 'مقدمة عن الـ Backend وقواعد البيانات'),
    ('ar', 'Fundamentals of backend development', 'أساسيات الـ Backend'),
    ('ar', 'What is a database?', 'ما هي قاعدة البيانات؟'),
    ('ar', 'Creating tables', 'إنشاء الجداول'),
    ('ar', 'Filtering', 'تصفية البيانات'),
    ('ar', 'Subqueries', 'استعلام داخل استعلام (Subqueries)'),
    ('ar', 'WHERE practical', 'تطبيق عملي على WHERE'),
    ('ar', 'Python basics', 'أساسيات بايثون'),
    ('ar', 'Intro: what is Python?', 'مقدمة: ما هي بايثون؟'),
    ('ar', 'Set up the environment', 'تجهيز بيئة العمل'),
    ('ar', 'How to use the course website', 'كيف تستخدم موقع الكورس'),
    ('ar', 'First steps', 'الخطوات الأولى'),
    ('ar', 'Variables', 'المتغيرات (Variables)'),
    ('ar', 'Comments & best practices', 'التعليقات وأفضل العادات في كتابة الكود'),
    ('ar', 'How to search like a programmer', 'كيف تبحث مثل المبرمجين'),
    ('ar', 'Data types & strings', 'أنواع البيانات والنصوص'),
    ('ar', 'Data types — part 1', 'أنواع البيانات: الجزء 1'),
    ('ar', 'Data types — part 2 & type conversion', 'أنواع البيانات: الجزء 2، والتحويل بينها'),
    ('ar', 'Escape characters', 'الرموز الخاصة داخل النص (Escape characters)'),
    ('ar', 'Concatenation', 'دمج النصوص (Concatenation)'),
    ('ar', 'Projects', 'المشاريع'),
    ('ar', 'Project 1', 'المشروع الأول'),
    ('ar', 'Project 2', 'المشروع الثاني'),
    ('ar', 'Operators & conditions', 'العمليات والشروط'),
    ('ar', 'Operators & input', 'العمليات واستقبال المدخلات'),
    ('ar', 'Intro to the unit', 'مقدمة الوحدة'),
    ('ar', 'Math in programming', 'الحساب في البرمجة'),
    ('ar', 'Comparison operators — part 1', 'المقارنة بين القيم: الجزء 1'),
    ('ar', 'Comparison operators — part 2', 'المقارنة بين القيم: الجزء 2'),
    ('ar', 'Variable naming rules', 'قواعد تسمية المتغيرات'),
    ('ar', 'If conditions', 'جملة الشرط if'),
    ('ar', 'If conditions unit intro', 'مقدمة وحدة الشرط if'),
    ('ar', 'What an if condition really is', 'ما هي جملة if فعلًا؟'),
    ('ar', 'Nested if', 'جملة if داخل if'),
    ('ar', 'Loops', 'التكرار (Loops)'),
    ('ar', 'What is a loop?', 'ما هو الـ loop؟'),
    ('ar', 'break & continue', 'استخدام break وcontinue'),
    ('ar', 'for loops', 'التكرار باستخدام for'),
    ('ar', 'Nested loops', 'تكرار داخل تكرار (Nested loops)'),
    ('ar', 'Projects unit intro', 'مقدمة وحدة المشاريع'),
    ('ar', 'Projects 1 & 2', 'المشروعان الأول والثاني'),
    ('ar', 'Functions & lists', 'الدوال والقوائم'),
    ('ar', 'Functions', 'الدوال (Functions)'),
    ('ar', 'Functions explained simply (DRY)', 'الدوال ببساطة ومبدأ DRY'),
    ('ar', 'What are functions?', 'ما هي الدوال؟'),
    ('ar', 'enumerate — part 1', 'شرح enumerate: الجزء 1'),
    ('ar', 'enumerate — part 2', 'شرح enumerate: الجزء 2'),
    ('ar', 'Binding & memory', 'كيف يحفظ بايثون القيم في الذاكرة (Binding)'),
    ('ar', 'Time complexity explained simply', 'سرعة الكود ببساطة (Time complexity)'),
    ('ar', 'Lists', 'القوائم (Lists)'),
    ('ar', 'Core list methods — part 1', 'أهم أوامر القوائم: الجزء 1'),
    ('ar', 'Core list methods — part 2', 'أهم أوامر القوائم: الجزء 2'),
    ('ar', 'Slicing — part 1', 'أخذ جزء من القائمة (Slicing): الجزء 1'),
    ('ar', 'Slicing — part 2', 'أخذ جزء من القائمة (Slicing): الجزء 2'),
    ('ar', 'Nested lists', 'قائمة داخل قائمة (Nested lists)'),
    ('ar', 'Interview problem: get neighbors', 'سؤال مقابلات عمل: إيجاد العناصر المجاورة'),
    ('ar', 'Data structures', 'هياكل البيانات (Data structures)'),
    ('ar', 'Classes & data structures', 'الـ Classes وهياكل البيانات'),
    ('ar', 'Classes, simply', 'الـ Classes ببساطة'),
    ('ar', 'Dictionaries & sets', 'الـ Dictionaries والـ Sets'),
    ('ar', 'Dictionaries & sets — part 1', 'الـ Dictionaries والـ Sets: الجزء 1'),
    ('ar', 'Search, delete & add in dict', 'البحث والحذف والإضافة في dict'),
    ('ar', 'items(), values(), keys()', 'شرح items() وvalues() وkeys()'),
    ('ar', 'What is a set?', 'ما هي الـ Set؟'),
    ('ar', 'Set functions', 'أوامر الـ Set'),
    ('ar', 'Walrus operator', 'علامة := أو Walrus operator'),
    ('ar', 'Advanced Python', 'بايثون للمستوى المتقدم'),
    ('ar', 'Modules, errors & recursion', 'الـ Modules والأخطاء والـ Recursion'),
    ('ar', 'Modules vs packages', 'الفرق بين Module وPackage'),
    ('ar', 'Error handling', 'التعامل مع الأخطاء'),
    ('ar', 'try & except (hands-on)', 'تطبيق عملي على try وexcept'),
    ('ar', 'Recursion', 'دالة تستدعي نفسها (Recursion)'),
    ('ar', 'OOP intro (hands-on)', 'مقدمة عملية في OOP'),
    ('ar', 'OOP inheritance', 'الوراثة في OOP (Inheritance)'),
    ('ar', 'OOP relationships', 'العلاقات بين الـ Classes في OOP'),
    ('ar', 'Files & automation', 'الملفات والأتمتة'),
    ('ar', 'Reading files', 'قراءة الملفات'),
    ('ar', 'Writing files', 'الكتابة في الملفات'),
    ('ar', 'Email automation & CSV reading', 'إرسال الإيميلات تلقائيًا وقراءة ملفات CSV'),
    ('ar', 'Cython: Python 25x slower than C?', 'لغة Cython: هل بايثون أبطأ من C بـ 25 مرة؟'),
    ('ar', 'Single vs double quotes', 'الفرق بين علامة التنصيص المفردة والمزدوجة'),
    ('ar', 'Stop writing = NULL', 'توقف عن كتابة = NULL'),
    ('ar', 'AND vs OR (job offer)', 'الفرق بين AND وOR من خلال عرض عمل'),
    ('ar', 'Ryan Mohammed', 'ريان محمد'),
    ('ar', 'Backend Engineer | Spring Boot instructor  | TA Specialist', 'مهندس Backend، ومدرّس Spring Boot، ومتخصص في التوظيف'),
    ('ar', 'Talent Acquisition Specialist', 'أخصائي توظيف'),
    ('ar', 'Talent acquisition professional supporting high-volume, international recruitment for medical interpreter roles.', 'عملت في توظيف أعداد كبيرة من المترجمين الطبيين من دول كثيرة حول العالم.'),
    ('ar', 'Ranked 3rd top performer companywide in the 2025 annual performance evaluation.', 'حصلت على المركز الثالث على مستوى الشركة كلها في التقييم السنوي لعام 2025.'),
    ('ar', 'Screened and qualified 1,400+ medical interpreter candidates for remote positions across Africa, Latin America, Asia, India, the Americas, and Europe.', 'قيّمت أكثر من 1,400 مترجم طبي لوظائف عن بُعد، من أفريقيا وآسيا والهند وأوروبا والأمريكتين وأمريكا اللاتينية.'),
    ('ar', 'Managed a pipeline of 7,000+ leads and applications in Zoho Recruit, including filtering, progression, and interview scheduling end-to-end.', 'أدرت أكثر من 7,000 طلب توظيف على Zoho Recruit، من التصفية والمتابعة حتى تحديد مواعيد المقابلات.'),
    ('ar', 'Coordinated interview scheduling and candidate communications through Zoom across multiple time zones, liaising with stakeholders up to founder level.', 'نسّقت المقابلات والتواصل مع المتقدمين عبر Zoom في مناطق زمنية مختلفة، وتعاملت مع مستويات الإدارة حتى مؤسسي الشركة.'),
    ('ar', 'Maintained consistent evaluation standards across high-volume, geographically diverse talent pools.', 'حافظت على معايير تقييم ثابتة مع أعداد كبيرة من المتقدمين من بلاد مختلفة.'),
    ('ar', 'Onboarded and trained a new team member on Zoho Recruit, interview scheduling, and screening calls, bringing them to full performance within 3-4 days.', 'درّبت زميلًا جديدًا على Zoho Recruit وتحديد المقابلات ومكالمات التقييم، حتى عمل بكامل كفاءته خلال 3 إلى 4 أيام.'),
    ('ar', 'Recruit and screen medical and general interpreter candidates for remote language-services clients, running the full process from resume screening to mock interview.', 'أوظّف مترجمين طبيين وعامّين للعمل عن بُعد، وأتولى العملية كاملة من مراجعة السيرة الذاتية حتى المقابلة التجريبية.'),
    ('ar', 'Screen interpreter candidates end-to-end via JazzHR: resume review, interviews, document checks, and mock sessions', 'أقيّم المترجمين من البداية إلى النهاية على JazzHR: مراجعة السيرة الذاتية، والمقابلات، وفحص المستندات، والجلسات التجريبية'),
    ('ar', 'Assess candidates on medical interpretation experience, HIPAA/FWA knowledge, and English certification (EFSET/IELTS/TOEFL)', 'أقيّم خبرة المتقدم في الترجمة الطبية، ومعرفته بقواعد HIPAA وFWA، وشهادة اللغة الإنجليزية (EFSET أو IELTS أو TOEFL)'),
    ('ar', 'Negotiate per-minute and per-hour rates with candidates across multiple language vacancies', 'أتفاوض مع المتقدمين على الأجر بالدقيقة أو بالساعة، في وظائف للغات متعددة'),
    ('ar', 'Built structured interview templates and rate tables in Notion to speed up screening', 'جهّزت نماذج للمقابلات وجداول للأجور على Notion لتسريع التقييم'),
    ('ar', 'DON''T USE NOT IN', 'لا تستخدم NOT IN'),
    ('en', 'يعني إيه API؟', 'What is an API?'),
    ('en', 'أنا لما أقرر أخيرًا إني أصوّر', 'Me when I finally decide to record'),
    ('en', 'ليه بنعد من صفر في البرمجة مش من واحد؟', 'Why do programmers count from zero, not one?'),
    ('en', 'إزاي تتغلب على خوف البرمجة وتبدأ بثقة مع بايثون', 'Get past the fear of programming and start Python with confidence'),
    ('en', 'إزاي تتعلم البرمجة بفعالية؟', 'How to really learn programming'),
    ('en', 'أنواع لغات البرمجة', 'The types of programming languages'),
    ('en', 'تعلم قواعد البيانات العلائقية مع PostgreSQL من الصفر: الإعداد، إنشاء الجداول، و SQL (SELECT, WHERE, Subqueries).', 'Learn relational databases with PostgreSQL from scratch, explained in Arabic: setup, creating tables, and SQL (SELECT, WHERE, subqueries).'),
    ('en', 'أبدأ بلغة برمجة إيه؟ 🤔', 'Which programming language should I start with? 🤔'),
    ('en', 'يعني إيه أساسيات البرمجة؟', 'What are the basics of programming?'),
    ('en', 'أبدأ بلغة إيه برضو؟', 'So which language should I start with?'),
    ('ar', '# Why `NOT IN` Can Silently Return an Empty Table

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

Thanks for reading. Happy querying!', '# لماذا قد يعيد `NOT IN` جدولًا فارغًا بدون أي خطأ؟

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

شكرًا لقراءتك، وبالتوفيق في استعلاماتك!')
) AS seed (language, source, text);
