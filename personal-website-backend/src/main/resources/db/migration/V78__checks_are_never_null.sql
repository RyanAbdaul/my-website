-- A check with nothing filled in is a real one: the program just runs. But Hibernate takes a row of only NULLs for no row at all.
UPDATE assignment_checks SET before_code = coalesce(before_code, ''), typed = coalesce(typed, ''), after_code = coalesce(after_code, '');

ALTER TABLE assignment_checks
    ALTER COLUMN before_code SET DEFAULT '', ALTER COLUMN before_code SET NOT NULL,
    ALTER COLUMN typed SET DEFAULT '', ALTER COLUMN typed SET NOT NULL,
    ALTER COLUMN after_code SET DEFAULT '', ALTER COLUMN after_code SET NOT NULL;
