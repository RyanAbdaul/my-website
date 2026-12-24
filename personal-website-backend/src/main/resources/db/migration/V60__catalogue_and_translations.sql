-- The catalogue in both languages, edited in the admin panel: plain names and advice for the extras, and ready-made services.
ALTER TABLE service_extras
    ADD COLUMN group_code       VARCHAR(16)  NOT NULL DEFAULT 'FEATURES' CHECK (group_code IN ('CARE', 'DATABASE', 'SAFETY', 'VISITORS', 'FEATURES')),
    ADD COLUMN tech_name        VARCHAR(80),
    ADD COLUMN name_en          VARCHAR(160) NOT NULL DEFAULT '',
    ADD COLUMN name_ar          VARCHAR(160) NOT NULL DEFAULT '',
    ADD COLUMN text_en          TEXT,
    ADD COLUMN text_ar          TEXT,
    ADD COLUMN advice_en        TEXT,
    ADD COLUMN advice_ar        TEXT,
    -- The smallest server it is recommended for; null for none.
    ADD COLUMN recommended_from VARCHAR(32) REFERENCES service_plans (code),
    -- Added in the admin panel. The others have rules in the code.
    ADD COLUMN custom           BOOLEAN      NOT NULL DEFAULT FALSE,
    -- Makes sense for a website that somebody else built, too.
    ADD COLUMN for_hosting      BOOLEAN      NOT NULL DEFAULT FALSE;

UPDATE service_extras SET group_code = 'CARE', tech_name = 'Managed hosting', position = 0, recommended_from = NULL,
    name_en = 'I run the website for you', name_ar = 'أدير الموقع بدلًا منك',
    text_en = 'I keep the website working, update it, and fix it when it stops. You only use it.', text_ar = 'أتابع الموقع وأحدّثه وأصلحه إذا توقف. أنت تستخدمه فقط.',
    advice_en = 'Take it if nobody around you knows how servers work. If you can look after one yourself, save this money.', advice_ar = 'خذها إذا لم يكن حولك من يفهم في السيرفرات. أما إذا كنت تستطيع متابعته بنفسك، فوفّر هذا المبلغ.' WHERE code = 'MANAGED';
UPDATE service_extras SET group_code = 'SAFETY', tech_name = 'Backups', position = 1, recommended_from = 'MEDIUM',
    name_en = 'A spare copy every day', name_ar = 'نسخة احتياطية كل يوم',
    text_en = 'If something is deleted by mistake or breaks, we go back to an earlier copy. The last 10 are kept.', text_ar = 'إذا حُذف شيء بالخطأ أو تعطل الموقع، نرجع إلى نسخة سابقة. نحتفظ بآخر 10 نسخ.',
    advice_en = 'Worth it as soon as the website holds things you can''t write again, like orders or customers. A simple page that rarely changes can do without it.', advice_ar = 'مهمة عندما يكون في الموقع ما لا يمكن تعويضه، مثل الطلبات وبيانات العملاء. أما الصفحة البسيطة التي نادرًا ما تتغير فلا تحتاجها.' WHERE code = 'BACKUPS';
UPDATE service_extras SET group_code = 'SAFETY', tech_name = 'Firewall', position = 2, recommended_from = 'SMALL',
    name_en = 'A guard for the server', name_ar = 'حارس على باب السيرفر',
    text_en = 'It closes every door except the ones your website needs, so strangers can''t get in easily.', text_ar = 'يغلق كل الأبواب ما عدا التي يحتاجها موقعك، فيصعب على الغرباء الدخول.',
    advice_en = 'It''s free. Always take it.', advice_ar = 'مجاني، فخذه دائمًا.' WHERE code = 'FIREWALL';
UPDATE service_extras SET group_code = 'SAFETY', tech_name = 'DDoS protection, CDN', position = 3, recommended_from = 'SMALL',
    name_en = 'Protection from attacks, and faster pages', name_ar = 'حماية من الهجمات وصفحات أسرع',
    text_en = 'Some people send a website thousands of fake visits until it stops. This blocks them, and opens your pages from a place near the visitor.', text_ar = 'هناك من يرسل إلى الموقع آلاف الزيارات الوهمية حتى يتوقف. هذه الخدمة تمنعهم، وتفتح صفحاتك من مكان قريب من الزائر.',
    advice_en = 'It''s free. Always take it.', advice_ar = 'مجانية، فخذها دائمًا.' WHERE code = 'DDOS_CDN';
UPDATE service_extras SET group_code = 'SAFETY', tech_name = 'Monitoring', position = 4, recommended_from = 'XLARGE',
    name_en = 'A message when the website stops', name_ar = 'رسالة فور توقف الموقع',
    text_en = 'A program checks the website all the time, and sends an email or SMS when it stops.', text_ar = 'برنامج يراقب الموقع طوال الوقت، ويرسل بريدًا أو رسالة قصيرة إذا توقف.',
    advice_en = 'Useful when every hour offline costs you money, like a busy shop. Don''t pay for it on a personal website.', advice_ar = 'مفيدة إذا كانت كل ساعة توقف تخسّرك مالًا، مثل متجر عليه إقبال. لا تدفع فيها لموقع شخصي.' WHERE code = 'MONITORING';
UPDATE service_extras SET group_code = 'DATABASE', tech_name = 'Self-hosted database', position = 5, recommended_from = NULL,
    name_en = 'Database on your server', name_ar = 'قاعدة البيانات على سيرفرك',
    text_en = 'I look after it: updates, tuning, and a restore when something goes wrong.', text_ar = 'أتابعها بنفسي: التحديث، والتحسين، واسترجاع البيانات عند حدوث مشكلة.',
    advice_en = 'Take it if nobody on your side knows databases.', advice_ar = 'خذها إذا لم يكن لديك من يفهم في قواعد البيانات.' WHERE code = 'DATABASE';
UPDATE service_extras SET group_code = 'VISITORS', tech_name = 'Load balancer', position = 6, recommended_from = 'LARGE',
    name_en = 'Two servers instead of one', name_ar = 'سيرفران بدلًا من واحد',
    text_en = 'Visitors are shared between two servers. If one stops, the other keeps the website open. You pay for the second server.', text_ar = 'يتوزع الزوار على سيرفرين. إذا توقف أحدهما، يبقى الموقع مفتوحًا من الآخر. تدفع ثمن السيرفر الثاني.',
    advice_en = 'You don''t need it for a CV, a one-page website, or a website with few visitors. If it''s fine that the website stops for a short while and comes back, skip it. Take it when your work stops if the website stops.', advice_ar = 'لا تحتاجه لسيرة ذاتية أو موقع من صفحة واحدة أو موقع زواره قليلون. إذا كان توقف الموقع لوقت قصير ثم عودته لا يضرك، فاتركه. خذه عندما يتوقف عملك إذا توقف الموقع.' WHERE code = 'LOAD_BALANCER';
UPDATE service_extras SET group_code = 'VISITORS', tech_name = 'Speed tuning, caching', position = 7, recommended_from = 'LARGE',
    name_en = 'Pages that open faster', name_ar = 'صفحات تفتح أسرع',
    text_en = 'The website keeps ready copies of its pages and shows them at once, instead of preparing them again for every visitor.', text_ar = 'يحتفظ الموقع بنسخ جاهزة من صفحاته ويعرضها فورًا، بدلًا من تجهيزها من جديد لكل زائر.',
    advice_en = 'You feel it when many people visit at the same time. A small website is fast without it.', advice_ar = 'تشعر بالفرق عندما يدخل عدد كبير في نفس الوقت. الموقع الصغير سريع بدونها.' WHERE code = 'CACHING';
UPDATE service_extras SET group_code = 'FEATURES', tech_name = 'Domain', position = 8, recommended_from = 'SMALL',
    name_en = 'Your own address', name_ar = 'عنوان خاص باسمك',
    text_en = 'People write yourname.com, instead of a long address they can''t remember.', text_ar = 'يكتب الناس yourname.com، بدلًا من عنوان طويل لا يتذكره أحد.',
    advice_en = 'Take it for anything you show to customers. If you already have one, skip it and tell me its name.', advice_ar = 'خذه لأي موقع ستعرضه على عملاء. إذا كان لديك عنوان بالفعل، فاتركه واكتب لي اسمه.' WHERE code = 'DOMAIN';
UPDATE service_extras SET group_code = 'FEATURES', tech_name = 'Business email', position = 9, recommended_from = NULL,
    name_en = 'Email with the name of your business', name_ar = 'بريد إلكتروني باسم نشاطك',
    text_en = 'Addresses like info@yourname.com, so people trust your messages more. It needs your own address.', text_ar = 'عناوين مثل info@yourname.com، فيثق الناس في رسائلك أكثر. يحتاج إلى عنوان خاص باسمك.',
    advice_en = 'Good for a shop or a company. For a personal website, the email you have is enough.', advice_ar = 'مناسب لمتجر أو شركة. أما الموقع الشخصي فيكفيه بريدك الحالي.' WHERE code = 'EMAIL';
UPDATE service_extras SET group_code = 'FEATURES', tech_name = 'Admin panel', position = 10, recommended_from = 'MEDIUM',
    name_en = 'Change the website yourself', name_ar = 'عدّل الموقع بنفسك',
    text_en = 'A private page where you change texts, pictures and products, without writing code.', text_ar = 'صفحة خاصة بك تغيّر منها النصوص والصور والمنتجات، بدون كتابة كود.',
    advice_en = 'Take it if things change often, like products or articles. If the website stays the same for months, just ask me when you need a change.', advice_ar = 'خذها إذا كان المحتوى يتغير كثيرًا، مثل المنتجات والمقالات. وإذا كان الموقع يبقى كما هو لشهور، فاطلب مني التعديل عند الحاجة.' WHERE code = 'ADMIN_PANEL';
UPDATE service_extras SET group_code = 'FEATURES', tech_name = 'Online payments', position = 11, recommended_from = NULL,
    name_en = 'Customers pay on the website', name_ar = 'الدفع من داخل الموقع',
    text_en = 'With a bank card or a mobile wallet. The payment company takes its own fee from each payment.', text_ar = 'بالبطاقة البنكية أو محفظة الموبايل. تأخذ شركة الدفع رسومها من كل عملية.',
    advice_en = 'You need it to sell online. If your customers pay when the order arrives, it can wait.', advice_ar = 'تحتاجه إذا كنت تبيع عبر الموقع. وإذا كان عملاؤك يدفعون عند الاستلام، فيمكن تأجيله.' WHERE code = 'PAYMENTS';
UPDATE service_extras SET group_code = 'FEATURES', tech_name = 'Two languages', position = 12, recommended_from = NULL,
    name_en = 'Arabic and English', name_ar = 'عربي وإنجليزي',
    text_en = 'Visitors switch the whole website from one language to the other.', text_ar = 'ينتقل الزائر بالموقع كله من لغة إلى الأخرى.',
    advice_en = 'Take it if some of your customers don''t read Arabic.', advice_ar = 'خذه إذا كان بعض عملائك لا يقرؤون العربية.' WHERE code = 'LANGUAGES';
UPDATE service_extras SET group_code = 'FEATURES', tech_name = 'SEO, analytics', position = 13, recommended_from = NULL,
    name_en = 'Show up on Google', name_ar = 'الظهور في نتائج جوجل',
    text_en = 'I introduce the website to Google, and you see how many people visit and what they open.', text_ar = 'أعرّف جوجل بموقعك، وترى أنت عدد الزوار وما الذي يفتحونه.',
    advice_en = 'Good for every website that looks for new customers. It takes weeks to show, and nobody can promise you the first place.', advice_ar = 'مفيد لكل موقع يبحث عن عملاء جدد. تظهر النتيجة بعد أسابيع، ولا يستطيع أحد أن يضمن لك المركز الأول.' WHERE code = 'SEO';
UPDATE service_extras SET group_code = 'DATABASE', tech_name = 'Managed database', position = 5, recommended_from = 'SMALL',
    name_en = 'External database, 1 GB', name_ar = 'قاعدة بيانات خارجية، 1 جيجابايت',
    text_en = NULL, text_ar = NULL,
    advice_en = NULL, advice_ar = NULL WHERE code = 'NEON_1';
UPDATE service_extras SET group_code = 'DATABASE', tech_name = 'Managed database', position = 5, recommended_from = NULL,
    name_en = 'External database, 5 GB', name_ar = 'قاعدة بيانات خارجية، 5 جيجابايت',
    text_en = NULL, text_ar = NULL,
    advice_en = NULL, advice_ar = NULL WHERE code = 'NEON_5';
UPDATE service_extras SET group_code = 'DATABASE', tech_name = 'Managed database', position = 5, recommended_from = NULL,
    name_en = 'External database, 10 GB', name_ar = 'قاعدة بيانات خارجية، 10 جيجابايت',
    text_en = NULL, text_ar = NULL,
    advice_en = NULL, advice_ar = NULL WHERE code = 'NEON_10';
UPDATE service_extras SET group_code = 'DATABASE', tech_name = 'Managed database', position = 5, recommended_from = NULL,
    name_en = 'External database, 50 GB', name_ar = 'قاعدة بيانات خارجية، 50 جيجابايت',
    text_en = NULL, text_ar = NULL,
    advice_en = NULL, advice_ar = NULL WHERE code = 'NEON_50';
UPDATE service_extras SET group_code = 'DATABASE', tech_name = 'Managed database', position = 5, recommended_from = NULL,
    name_en = 'External database, 100 GB', name_ar = 'قاعدة بيانات خارجية، 100 جيجابايت',
    text_en = NULL, text_ar = NULL,
    advice_en = NULL, advice_ar = NULL WHERE code = 'NEON_100';

-- Ready-made services. `hosted` ones are websites with a server to choose; the others get a price after a look.
CREATE TABLE service_packages (
    id          UUID PRIMARY KEY,
    position    INTEGER      NOT NULL,
    area        VARCHAR(16)  NOT NULL CHECK (area IN ('WEBSITE', 'BUSINESS', 'CODE')),
    icon        VARCHAR(32)  NOT NULL,
    title_en    VARCHAR(160) NOT NULL,
    title_ar    VARCHAR(160) NOT NULL,
    tech_name   VARCHAR(80),
    text_en     VARCHAR(500) NOT NULL,
    text_ar     VARCHAR(500) NOT NULL,
    explain_en  TEXT,
    explain_ar  TEXT,
    features_en TEXT,
    features_ar TEXT,
    hosted      BOOLEAN      NOT NULL,
    plan        VARCHAR(32) REFERENCES service_plans (code),
    selected    VARCHAR(1000) NOT NULL DEFAULT '',
    recommended VARCHAR(1000) NOT NULL DEFAULT '',
    free        VARCHAR(1000) NOT NULL DEFAULT '',
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    deleted_at  TIMESTAMPTZ
);
INSERT INTO service_packages (id, position, area, icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar, hosted, plan, selected, recommended, free) VALUES
    (gen_random_uuid(), 1, 'WEBSITE', 'laptop', 'Personal website and blog', 'موقع شخصي ومدونة', NULL,
     'Show who you are and what you do, and write your own articles.', 'عرّف الناس بنفسك وبعملك، واكتب مقالاتك بنفسك.',
     NULL, NULL,
     'Your story, your work and your CV
Articles you write and publish yourself
Links to all your accounts
It looks good on a phone', 'قصتك وأعمالك وسيرتك الذاتية
مقالات تكتبها وتنشرها بنفسك
روابط كل حساباتك
شكل جميل على الموبايل',
     TRUE, 'SMALL', 'NEON_1,FIREWALL,DDOS_CDN,ADMIN_PANEL', 'DOMAIN', '');
INSERT INTO service_packages (id, position, area, icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar, hosted, plan, selected, recommended, free) VALUES
    (gen_random_uuid(), 2, 'WEBSITE', 'chest', 'A store for your brand', 'متجر لعلامتك التجارية', 'E-commerce',
     'Show your products and sell them, with your name and your colours.', 'اعرض منتجاتك وبعها باسمك وألوانك.',
     NULL, NULL,
     'Products with pictures, sizes and prices
A cart, and orders you can follow
Discount codes for your customers
You add and change products yourself, for free', 'منتجات بالصور والمقاسات والأسعار
سلة مشتريات، وطلبات تتابعها خطوة بخطوة
أكواد خصم لعملائك
تضيف المنتجات وتعدّلها بنفسك، مجانًا',
     TRUE, 'MEDIUM', 'NEON_1,FIREWALL,DDOS_CDN,ADMIN_PANEL,DOMAIN', 'PAYMENTS,EMAIL,SEO,BACKUPS', 'ADMIN_PANEL');
INSERT INTO service_packages (id, position, area, icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar, hosted, plan, selected, recommended, free) VALUES
    (gen_random_uuid(), 3, 'WEBSITE', 'book', 'A website for an educational centre', 'موقع لمركز تعليمي', NULL,
     'Students book, study and hand in their work in one place.', 'يحجز الطلاب ويذاكرون ويسلّمون واجباتهم من مكان واحد.',
     NULL, NULL,
     'Courses and groups, with their times
Events with a date and a number of places
Homework that students send and you correct
Students pick their seat on a 3D map of the hall. A booked seat closes for everyone else', 'الكورسات والمجموعات ومواعيدها
فعاليات لها موعد وعدد محدد من الأماكن
واجبات يرسلها الطلاب وتصححها أنت
يختار الطالب مقعده على خريطة ثلاثية الأبعاد للقاعة، والمقعد المحجوز يُغلق أمام غيره',
     TRUE, 'MEDIUM', 'NEON_1,FIREWALL,DDOS_CDN,ADMIN_PANEL', 'LOAD_BALANCER,BACKUPS,PAYMENTS,EMAIL', '');
INSERT INTO service_packages (id, position, area, icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar, hosted, plan, selected, recommended, free) VALUES
    (gen_random_uuid(), 4, 'BUSINESS', 'database', 'A hiring system for your company', 'نظام توظيف لشركتك', 'CRM, ATS',
     'Follow every applicant, from the first form to the first day at work.', 'تابع كل متقدم، من أول استمارة إلى أول يوم عمل.',
     'A CRM is a program that remembers everyone you deal with: who they are, what you agreed on, and what comes next. In hiring, those people are your applicants. Instead of papers, Excel sheets and WhatsApp messages, everything is in one place.', 'الـ CRM برنامج يتذكر كل من تتعامل معهم: من هم، وعلى ماذا اتفقتم، وما الخطوة القادمة. في التوظيف، هؤلاء هم المتقدمون للعمل. فبدلًا من الأوراق وملفات Excel ورسائل واتساب، تجد كل شيء في مكان واحد.',
     'A page where people apply and send their CV
Every applicant has a step: new, interview, offer, hired
Interviews with a date and a reminder
Notes the whole team can see
Reports: where good applicants come from, and how long hiring takes', 'صفحة يتقدم منها الناس ويرسلون سيرتهم الذاتية
لكل متقدم مرحلة: جديد، مقابلة، عرض، تم التوظيف
مواعيد المقابلات مع تذكير قبلها
ملاحظات يراها الفريق كله
تقارير: من أين يأتي أفضل المتقدمين، وكم يستغرق التوظيف',
     TRUE, 'MEDIUM', 'NEON_1,FIREWALL,DDOS_CDN,ADMIN_PANEL,BACKUPS,LOAD_BALANCER', 'LOAD_BALANCER,BACKUPS,EMAIL', '');
INSERT INTO service_packages (id, position, area, icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar, hosted, plan, selected, recommended, free) VALUES
    (gen_random_uuid(), 5, 'BUSINESS', 'gear', 'Zoho or JazzHR, set up for you', 'تجهيز Zoho أو JazzHR لشركتك', 'CRM, HR software',
     'You use one of them, or want to start? I arrange it around the way you work.', 'تستخدم أحدهما أو تريد أن تبدأ؟ أرتّبه على طريقة عملك.',
     'Zoho and JazzHR are ready programs that companies rent by the month to follow customers and job applicants. You pay their subscription to them. I set the program up and teach you to use it.', 'Zoho وJazzHR برنامجان جاهزان تشترك فيهما الشركات شهريًا لمتابعة العملاء والمتقدمين للوظائف. تدفع الاشتراك لهم مباشرة، وأنا أجهّز لك البرنامج وأعلّمك استخدامه.',
     'Your steps for hiring or selling, inside the program
Forms, ready messages and reports
Your old data moved in, from Excel or another program
I teach your team how to use it', 'خطوات التوظيف أو البيع عندك، داخل البرنامج
استمارات ورسائل جاهزة وتقارير
نقل بياناتك القديمة من Excel أو من برنامج آخر
أعلّم فريقك طريقة الاستخدام',
     FALSE, NULL, '', '', '');
INSERT INTO service_packages (id, position, area, icon, title_en, title_ar, tech_name, text_en, text_ar, explain_en, explain_ar, features_en, features_ar, hosted, plan, selected, recommended, free) VALUES
    (gen_random_uuid(), 6, 'BUSINESS', 'robot', 'Work that does itself', 'أعمال تتم وحدها', 'Automation',
     'The things you repeat every day happen on their own.', 'ما تكرره كل يوم يحدث تلقائيًا.',
     'Automation means a program does the boring steps for you. For example, someone applies for a job, and the program checks your conditions, sorts the application, and sends them a message. You only decide.', 'الأتمتة (Automation) تعني أن برنامجًا يقوم بالخطوات المملة بدلًا منك. مثلًا: يتقدم شخص لوظيفة، فيراجع البرنامج شروطك، ويرتب الطلب، ويرسل له رسالة. ويبقى القرار لك.',
     'Job applications sorted by your conditions
Interview invitations and reminders
Sheets and reports that fill themselves
Your programs connected, so you write things once', 'ترتيب طلبات التوظيف حسب شروطك
دعوات المقابلات والتذكير بها
جداول وتقارير تُملأ وحدها
ربط برامجك ببعضها، فتكتب المعلومة مرة واحدة',
     FALSE, NULL, '', '', '');

-- What was chosen, kept as it was that day even if the service changes or goes away.
ALTER TABLE service_requests
    ADD COLUMN package_en  VARCHAR(160),
    ADD COLUMN package_ar  VARCHAR(160),
    ADD COLUMN free_extras VARCHAR(1000) NOT NULL DEFAULT '';

-- Content in the other language. The key is the text itself, so a text that is edited later simply counts as untranslated again.
CREATE TABLE content_translations (
    hash       CHAR(64)    NOT NULL,
    language   VARCHAR(2)  NOT NULL CHECK (language IN ('ar', 'en')),
    source     TEXT        NOT NULL,
    text       TEXT        NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (hash, language)
);
