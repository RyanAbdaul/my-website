-- A fixed price for a ready-made service without a server. 0 is free; empty means the price comes after a look.
ALTER TABLE service_packages ADD COLUMN price NUMERIC(10, 2) CHECK (price >= 0);

-- Zoho and JazzHR aren't set up any more. The hiring system takes their place: the same idea, but built for the client.
UPDATE service_packages SET deleted_at = now() WHERE title_en = 'Zoho or JazzHR, set up for you' AND deleted_at IS NULL;
UPDATE service_packages SET
    icon = 'applicant', title_en = 'An ATS system for hiring', title_ar = 'سيستم ATS للتوظيف', tech_name = 'Applicant tracking system',
    text_en = 'Like Zoho Recruit or JazzHR, but your own. Follow every applicant, from the first form to the first day at work.',
    text_ar = 'زي Zoho Recruit وJazzHR، بس ملكك انت. تابع كل متقدم، من أول ما يملا الاستمارة لحد أول يوم شغل.',
    explain_en = 'An ATS is a program that remembers everyone who applied to you: who they are, which step they reached, and what comes next. Companies rent programs like this by the month. Yours is built around your own steps, and you only pay for the server it runs on.
Example: a clothes brand wants 5 salespeople, and 200 people apply. Instead of searching through WhatsApp, they open the system and see who they talked to, who has an interview tomorrow, and who got the job.',
    explain_ar = 'الـ ATS برنامج بيفتكر كل اللي قدّموا عندك: مين هم، ووصلوا لأنهي مرحلة، وإيه الخطوة الجاية. الشركات بتأجر برامج زي دي بالشهر. بتاعك انت بيتعمل على خطواتك، وبتدفع تمن السيرفر اللي شغال عليه بس.
مثال: براند هدوم عايز يعيّن 5 بياعين، واتقدم له 200 واحد. بدل ما يدوّر في واتساب، يفتح السيستم ويعرف مين اتكلم معاه، ومين ميعاده بكرة، ومين اتقبل.'
WHERE title_en = 'A hiring system for your company' AND deleted_at IS NULL;

-- New websites.
INSERT INTO service_packages (id, position, area, icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar, hosted, plan, selected, recommended, free)
SELECT gen_random_uuid(), (SELECT COALESCE(MAX(position), 0) FROM service_packages) + n, 'WEBSITE', icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar, TRUE, 'SMALL', selected, recommended, free
FROM (VALUES
    (1, 'attendance', 'An attendance system', 'سيستم حضور وانصراف', 'Attendance web app',
     'Know who came, who was late and who was away, without paper.', 'اعرف مين حضر ومين اتأخر ومين غاب، من غير ورق.',
     'Everyone checks in and out from their phone, and the system does the counting. It works for employees, students, or any group that meets.
Example: a clothes brand has two shops and 8 salespeople. The owner opens the page from home, sees that both shops opened on time, and at the end of the month the hours are ready for the salaries.',
     'كل واحد يسجل حضوره وانصرافه من موبايله، والسيستم هو اللي بيحسب. ينفع للموظفين أو الطلبة أو أي مجموعة بتتجمع.
مثال: براند هدوم عنده محلين و8 بياعين. صاحبه يفتح الصفحة من البيت، يشوف إن المحلين فتحوا في ميعادهم، وآخر الشهر يلاقي الساعات جاهزة للمرتبات.',
     'Check in and out from any phone
You choose how: a QR code at the door, the place on the map, or you tick the names
Late arrivals, holidays and days off are counted
A report for every month, ready for Excel
Everyone sees their own days, and you see everybody''s',
     'تسجيل حضور وانصراف من أي موبايل
تختار الطريقة: QR code على الباب، أو المكان على الخريطة، أو تعلّم على الأسامي بنفسك
التأخير والإجازات وأيام الراحة بتتحسب
تقرير كل شهر، جاهز لـ Excel
كل واحد يشوف أيامه هو، وانت تشوف الكل',
     'NEON_1,FIREWALL,DDOS_CDN,ADMIN_PANEL', 'BACKUPS', 'ADMIN_PANEL'),
    (2, 'quran', 'A Quran app with tasmi''', 'تطبيق قرآن بالتسميع', 'Speech recognition',
     'Read and memorise, then recite from memory while the app listens.', 'اقرا واحفظ، وبعدها سمّع والتطبيق بيسمعك.',
     'Tasmi'' is reciting from memory to someone who corrects you. Here the app is that someone: it listens, turns your voice into words, and compares them with the ayah. The text of the Quran comes from a checked source and is never typed by hand. It checks the words, not the tajweed, so it helps you revise and doesn''t replace a teacher.
Example: a student revises Surat Al-Mulk at home before the lesson. The app stops at the ayah they get wrong, so they know exactly what to go over again.',
     'التسميع إنك تقول اللي حافظه قدام حد يصلّح لك. هنا التطبيق هو الحد ده: بيسمعك، ويحول صوتك لكلمات، ويقارنها بالآية. نص القرآن بييجي من مصدر متراجع، ومش بيتكتب بالإيد أبدًا. هو بيراجع الكلمات مش التجويد، فبيساعدك تراجع، ومش بديل عن الشيخ.
مثال: طالب بيراجع سورة الملك في البيت قبل الدرس. التطبيق يقف عند الآية اللي غلط فيها، فيعرف يراجع إيه بالظبط.',
     'Press the microphone, and the ayahs are hidden
Recite, and every correct word appears in its place, one after the other
When you make a mistake it stops there, so you try again or see the word
All the surahs, and it remembers where you stopped
It opens like an app on the phone',
     'دوس على الميكروفون، والآيات تستخبى
سمّع، وكل كلمة صح تظهر في مكانها، واحدة ورا التانية
لو غلطت يقف عندها، فتجرب تاني أو تشوف الكلمة
كل السور، وبيفتكر وقفت فين
بيفتح زي التطبيق على الموبايل',
     'NEON_1,FIREWALL,DDOS_CDN', 'DOMAIN', '')
) AS new (n, icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar, selected, recommended, free);

-- Things to add to a project that already exists. Free for now; the price is edited in the admin panel.
INSERT INTO service_packages (id, position, area, icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar, hosted, price)
SELECT gen_random_uuid(), (SELECT COALESCE(MAX(position), 0) FROM service_packages) + n, 'CODE', icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar, FALSE, 0
FROM (VALUES
    (1, 'wallet', 'A wallet inside your project', 'محفظة جوه مشروعك', 'E-wallet',
     'Your customers keep a balance with you, pay from it, and get refunds into it.', 'عملاؤك يبقى ليهم رصيد عندك، يدفعوا منه، والمرتجع يرجع عليه.',
     'An e-wallet is a number next to each customer''s name: how much they have with you. The number must never be wrong, even if the internet cuts off in the middle of a payment. So every movement is written down, and the balance comes from them. To fill it with real money, you need an account with a payment company, and they take their own fee.
Example: a customer returns a dress to a clothes brand. Instead of sending the money back, they put 500 pounds in her wallet, and she uses them in the next order.',
     'المحفظة رقم جنب اسم كل عميل: ليه كام عندك. الرقم ده لازم مايغلطش أبدًا، حتى لو النت قطع في نص الدفع. عشان كده كل حركة بتتسجل، والرصيد بيتحسب منها. ولو عايز العميل يشحنها بفلوس حقيقية، هتحتاج حساب عند شركة دفع، وهي بتاخد رسومها.
مثال: زبونة رجّعت فستان لبراند هدوم. بدل ما يبعتوا لها الفلوس، حطوا 500 جنيه في محفظتها، فتستخدمهم في الأوردر الجاي.',
     'A balance for every customer, with everything that came in and went out
Paying from the balance, refunds and gifts
The same payment is never counted twice
You see every movement from your side
I explain how it works and why, until it''s clear to you',
     'رصيد لكل عميل، وكل اللي دخل وخرج منه
الدفع من الرصيد، والمرتجع، والهدايا
نفس الدفعة ماتتحسبش مرتين أبدًا
تشوف كل حركة من عندك
أشرح لك شغالة إزاي وليه، لحد ما تبقى واضحة ليك'),
    (2, 'shield', 'Accounts and permissions', 'حسابات وصلاحيات', 'JWT, authorization',
     'People sign in safely, and everyone sees only what they should.', 'الناس تدخل بأمان، وكل واحد يشوف اللي يخصه بس.',
     'It answers two questions: who are you, and what are you allowed to do? After you sign in, the project gives you a signed card, called a JWT. You show it with every step, and nobody can fake it. I design it around the people who use your project, then explain every part of it.
Example: at a clothes brand, the customer sees her own orders, the employee sees all the orders, and only the owner sees the profit.',
     'بيجاوب على سؤالين: انت مين، ومسموح لك بإيه؟ بعد ما تدخل، المشروع بيديك كارت عليه توقيع، اسمه JWT. بتوريه مع كل خطوة، ومحدش يقدر يزوّره. بصممه على الناس اللي بتستخدم مشروعك، وبعدها أشرح لك كل حتة فيه.
مثال: في براند هدوم، الزبونة تشوف طلباتها هي، والموظف يشوف كل الطلبات، وصاحب البراند بس هو اللي يشوف المكسب.',
     'Sign up, sign in, and “I forgot my password”
Roles, like owner, employee and customer, each with their own pages
Passwords are never saved the way people type them
It fits the project you already have
I explain how it works and what it is based on, until it''s clear to you',
     'تسجيل، ودخول، و«نسيت الباسورد»
أدوار، زي صاحب المشروع والموظف والعميل، وكل واحد ليه صفحاته
الباسوردات مابتتحفظش زي ما الناس كتبتها أبدًا
يركب على مشروعك الموجود
أشرح لك شغال إزاي وعلى أساس إيه، لحد ما يبقى واضح ليك'),
    (3, 'database', 'A database designed for your business', 'قاعدة بيانات متصممة على شغلك', 'Database schema',
     'I plan how your information is kept and connected, so it fits your business and grows with it.', 'أخطط بياناتك تتحفظ وتترابط إزاي، عشان تناسب شغلك وتكبر معاه.',
     'A database is like sheets that know each other: customers, orders, products. The schema is the plan: which sheets there are, what each one holds, and how they connect. A good plan at the start saves you from doing everything again later.
Example: in a clothes shop, the size isn''t written in the product''s name. It has its own place, so you know exactly how many pieces of the black dress in large are left.',
     'قاعدة البيانات زي شيتات عارفة بعض: عملاء، وطلبات، ومنتجات. الـ schema هو الخطة: فيه أنهي شيتات، وكل واحد فيه إيه، ومتوصلين ببعض إزاي. الخطة الكويسة من الأول بتوفر عليك تعيد كل حاجة بعدين.
مثال: في محل هدوم، المقاس مش بيتكتب في اسم المنتج. ليه مكان لوحده، فتعرف بالظبط فاضل كام حتة من الفستان الأسود اللارج.',
     'A drawing of all your tables and how they connect
A ready file that creates the database
Rules that stop wrong and repeated data
Room for what you want to add later
I explain why every part is there, until it''s clear to you',
     'رسمة لكل الجداول ومتوصلة ببعض إزاي
ملف جاهز بيعمل قاعدة البيانات
قواعد بتمنع البيانات الغلط والمتكررة
مكان للي عايز تضيفه بعدين
أشرح لك كل حتة موجودة ليه، لحد ما تبقى واضحة ليك')
) AS new (n, icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar);
