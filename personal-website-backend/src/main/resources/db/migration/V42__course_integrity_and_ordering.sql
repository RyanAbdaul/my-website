-- V42: make deletes work, give lessons a real order, and record how a student got access to a course.

-- 1. Replace every foreign key that points at students / courses / lessons from the learning tables
--    with ON DELETE CASCADE versions, so deleting a student or a course no longer fails.
DO $$
DECLARE r record;
BEGIN
    FOR r IN
        SELECT con.conname, rel.relname
        FROM pg_constraint con
        JOIN pg_class rel ON rel.oid = con.conrelid
        JOIN pg_attribute att ON att.attrelid = con.conrelid AND att.attnum = ANY (con.conkey)
        WHERE con.contype = 'f'
          AND (
                (rel.relname = 'enrollments' AND att.attname IN ('student_id', 'course_id'))
             OR (rel.relname = 'progress'    AND att.attname IN ('student_id', 'lesson_id'))
             OR (rel.relname = 'reviews'     AND att.attname IN ('student_id', 'course_id'))
             OR (rel.relname = 'lessons'     AND att.attname = 'course_id')
          )
    LOOP
        EXECUTE format('ALTER TABLE %I DROP CONSTRAINT %I', r.relname, r.conname);
    END LOOP;
END $$;

ALTER TABLE enrollments
    ADD CONSTRAINT fk_enrollments_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_enrollments_course  FOREIGN KEY (course_id)  REFERENCES courses (id)  ON DELETE CASCADE;
ALTER TABLE progress
    ADD CONSTRAINT fk_progress_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_progress_lesson  FOREIGN KEY (lesson_id)  REFERENCES lessons (id)  ON DELETE CASCADE;
ALTER TABLE reviews
    ADD CONSTRAINT fk_reviews_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_reviews_course  FOREIGN KEY (course_id)  REFERENCES courses (id)  ON DELETE CASCADE;
ALTER TABLE lessons
    ADD CONSTRAINT fk_lessons_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE;

-- 2. Enrollments: "payment_status" was always PENDING and meant nothing. Replace it with the access source.
ALTER TABLE enrollments ADD COLUMN IF NOT EXISTS source VARCHAR(32);
UPDATE enrollments SET source = 'FREE' WHERE source IS NULL;
ALTER TABLE enrollments ALTER COLUMN source SET NOT NULL;
ALTER TABLE enrollments DROP COLUMN IF EXISTS payment_status;

-- 3. Lessons get an explicit position inside their unit, an optional duration and a free-preview flag.
--    (Some databases already have lessons.order_index from before migrations managed it; keep its order.)
ALTER TABLE lessons
    ADD COLUMN IF NOT EXISTS order_index      INTEGER,
    ADD COLUMN IF NOT EXISTS duration_minutes INTEGER,
    ADD COLUMN IF NOT EXISTS free_preview     BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE lessons l
SET order_index = ordered.position
FROM (
    SELECT id, ROW_NUMBER() OVER (PARTITION BY COALESCE(unit_id, course_id) ORDER BY order_index NULLS LAST, created_time, id) AS position
    FROM lessons
) ordered
WHERE ordered.id = l.id;

-- 4. Fill any missing positions on sections and units the same way.
UPDATE sections s
SET order_index = ordered.position
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY course_id ORDER BY order_index NULLS LAST, created_time, id) AS position
      FROM sections) ordered
WHERE ordered.id = s.id;

UPDATE units u
SET order_index = ordered.position
FROM (SELECT id, ROW_NUMBER() OVER (PARTITION BY section_id ORDER BY order_index NULLS LAST, created_time, id) AS position
      FROM units) ordered
WHERE ordered.id = u.id;

CREATE INDEX IF NOT EXISTS idx_lessons_course_id ON lessons (course_id);
CREATE INDEX IF NOT EXISTS idx_enrollments_student_id ON enrollments (student_id);
CREATE INDEX IF NOT EXISTS idx_enrollments_course_id ON enrollments (course_id);
