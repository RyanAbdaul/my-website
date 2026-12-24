# Why `NOT IN` Can Silently Return an Empty Table

Sometimes learning the inner details isn't a waste of time. In some situations, it can save you a lot.

Look at this query:

```sql
SELECT s.name
FROM students s
WHERE s.name <> NULL;
```

What do you think it returns?

**An empty table. Every time.**

## Why?

SQL can't compare values to `NULL` with `=` or `<>`. Any comparison with `NULL` returns **`UNKNOWN`**, not `TRUE` or `FALSE`, and `WHERE` only keeps rows where the condition is `TRUE`.

The same trap silently breaks `NOT IN` queries. Here's how.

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

We're asking for the names of students who aren't enrolled in any course.

### So... what gives?

The subquery returns a list of student IDs. Let's say it returns:

```
(101E, 102E, 403E, NULL)
```

`WHERE s.id NOT IN (...)` then expands to:

```sql
s.id != 101E AND s.id != 102E AND s.id != 403E AND s.id != NULL
```

And here's the biggie: **`s.id != NULL` is always `UNKNOWN`**.

Remember in Python, when we check for a missing value we write `value is not None`, not `value != None`. SQL is stricter: it has `IS NULL` / `IS NOT NULL` for exactly this reason.

Since one part of the `AND` chain is `UNKNOWN`, the whole condition can never be `TRUE`. So `WHERE` rejects every row, and the result is an empty table, even if some students really aren't enrolled.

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

Thanks for reading. Happy querying!