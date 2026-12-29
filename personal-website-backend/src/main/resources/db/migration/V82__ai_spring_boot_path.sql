-- The path of the AI Spring Boot backend developer, in the order of the roadmap video. Its first course exists already
-- (the roadmap video is in it); the others are empty and come soon. No table changes: a status is a word in courses.status.

-- 1. The Spring course on the site becomes the introduction of the path. A server without it leaves it out.
UPDATE courses SET title = 'Introduction to Spring (Arabic)'
WHERE title = 'Spring Boot Path (Arabic)' AND deleted_at IS NULL;

-- 2. The courses that come soon. "place" is also their place on the path.
CREATE TEMPORARY TABLE roadmap ON COMMIT DROP AS
SELECT gen_random_uuid() AS id, place, title, description, cover, title_ar, description_ar FROM (VALUES
    (2, 'Introduction to Java', 'The part of Java that Spring Boot needs, from the start: what happens when you press Run, classes, objects, interfaces, and working fast in IntelliJ.',
        'pixel:java/sunset', 'مقدمة في Java', 'الجزء اللي هتحتاجه من Java في Spring Boot، من البداية: إيه اللي بيحصل لما تدوس Run، والـ classes والـ objects والـ interfaces، وإزاي تشتغل بسرعة على IntelliJ.'),
    (3, 'Spring Boot Fundamentals', 'Spring Boot from the inside: starters, auto-configuration, the container with its beans and dependency injection, and the embedded server.',
        'pixel:spring/ocean', 'أساسيات Spring Boot', 'Spring Boot من جوه: الـ starters، والـ auto-configuration، والـ container والـ beans والـ dependency injection، والسيرفر اللي جوه التطبيق.'),
    (4, 'Web Applications with Spring MVC', 'Build REST APIs with Spring Web and Spring MVC, and put your first projects online.',
        'pixel:web/desert', 'تطبيقات الويب بـ Spring MVC', 'ابني REST API بـ Spring Web و Spring MVC، وارفع أول مشاريعك على الإنترنت.'),
    (5, 'Spring Security', 'Protect your application: signing in, roles and permissions, and JWT.',
        'pixel:shield/rose', 'Spring Security', 'احمي التطبيق بتاعك: تسجيل الدخول، وصلاحيات كل مستخدم، والـ JWT.'),
    (6, 'Databases with Spring Boot', 'Connect your application to a database: drivers, loose coupling, transactions, and why @Transactional matters.',
        'pixel:database/lagoon', 'الـ databases مع Spring Boot', 'وصّل التطبيق بتاعك بالـ database: يعني إيه driver، وإزاي تغير الـ database من غير ما تغير الكود، وليه @Transactional مهمة.'),
    (7, 'Real-Time Apps with Spring WebSocket', 'Messages that arrive the moment they are sent: build a chat application.',
        'pixel:phone/sunset', 'تطبيقات لحظية بـ Spring WebSocket', 'رسايل بتوصل في نفس اللحظة: ابني chat app زي WhatsApp.'),
    (8, 'Spring AI', 'Put artificial intelligence inside your own application, such as a chatbot that answers your users.',
        'pixel:robot/violet', 'Spring AI', 'حط الذكاء الاصطناعي جوه التطبيق بتاعك، زي chatbot بيرد على أسئلة المستخدمين.'),
    (9, 'Networking for Backend Engineers', 'What happens when somebody opens your site: DNS, HTTPS, requests and responses, status codes, and the network tab.',
        'pixel:cloud/steel', 'الـ network لمهندس الـ backend', 'إيه اللي بيحصل لما حد يفتح الموقع بتاعك: DNS و HTTPS والـ requests والـ responses والـ status codes، وإزاي تستخدم الـ network tab.'),
    (10, 'Working with AI like an Engineer', 'Explore, plan, code, commit, and review: use AI in your work while you stay responsible for every line. With CI/CD and skills we write ourselves.',
        'pixel:laptop/forest', 'اشتغل بالـ AI زي المهندسين', 'Explore و Plan و Code و Commit وبعدهم review: استخدم الـ AI في شغلك وانت فاهم كل سطر ومسؤول عنه. ومعاهم CI/CD و skills هنعملها بنفسنا.')
) AS course (place, title, description, cover, title_ar, description_ar);

-- A second apart, so that the admin's list, newest first, has them in the order of the path.
INSERT INTO courses (id, title, description, price, thumbnail_link, status, created_time)
SELECT id, title, description, 0, cover, 'COMING_SOON', LOCALTIMESTAMP - place * INTERVAL '1 second' FROM roadmap;

-- 3. The path, after the ones that are there.
CREATE TEMPORARY TABLE road ON COMMIT DROP AS
SELECT gen_random_uuid() AS id, 'AI Spring Boot Backend Developer' AS title,
       'From your first line of Java to secure backends with AI inside. You learn how Spring Boot works, not only what to type, and every stage has its projects.' AS description,
       'مسار مطور Spring Boot Backend مع الـ AI' AS title_ar,
       'من أول سطر Java لحد backend آمن وجواه AI. هتفهم Spring Boot شغال إزاي مش بس تكتب إيه، ومع كل مرحلة مشاريعها.' AS description_ar;

INSERT INTO paths (id, title, description, draft, order_index)
SELECT id, title, description, FALSE, (SELECT COALESCE(MAX(order_index), 0) + 1 FROM paths) FROM road;

INSERT INTO path_courses (path_id, course_id, order_index)
SELECT road.id, step.id, ROW_NUMBER() OVER (ORDER BY step.place) - 1
FROM road, (SELECT id, 1 AS place FROM courses WHERE title = 'Introduction to Spring (Arabic)' AND deleted_at IS NULL
            UNION ALL
            SELECT id, place FROM roadmap) AS step;

-- 4. The same texts in Arabic.
INSERT INTO content_translations (hash, language, source, text)
SELECT encode(sha256(convert_to(source, 'UTF8')), 'hex'), 'ar', source, text FROM (
    SELECT title, title_ar FROM roadmap UNION SELECT description, description_ar FROM roadmap
    UNION SELECT title, title_ar FROM road UNION SELECT description, description_ar FROM road
    UNION SELECT 'Introduction to Spring (Arabic)', 'مقدمة في Spring (الشرح بالعربي)'
) AS texts (source, text)
WHERE source <> text
ON CONFLICT (hash, language) DO NOTHING;
