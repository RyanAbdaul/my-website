# Prices of paths, and packages

Asked for by Ryan on 2026-12-29. Branch: `feat/path-pricing`. This explains the rules and how to read the backend.

## What it is

- A **path** is free (price 0) or has a price for all of it.
- When a path has a price, its courses are paid by default. A course can have a price of its own too, for buying it outside
  the path.
- A **package** is a few courses sold together: "350 instead of 500". It has no map.
- A student pays for a path or a package like for a course: a transfer, a screenshot, and Ryan's approval.

Nothing changes until a price is set. Every path that exists is a free one, and no course gets a price.

A package is a path with another `kind`, not a table of its own. Both are a list of courses with a title, a status, an
order, a trash and translations, so all of that works for packages without new code.

## What a course costs

| The course | Alone | In a paid path |
| --- | --- | --- |
| Has a price | That price | Comes with the path |
| Has no price | Free | Sold only with the path |
| Has no price, and is marked "keep it free" | Free | Free |

A package never changes what its courses cost alone. Only a path that visitors can open does: not a draft, and not one that
comes soon, because nobody could buy those yet.

## Rules Claude chose that Ryan can change

| Case | Rule |
| --- | --- |
| A student joined a course while it was free | They keep it |
| A course is in a free path and in a paid one | It is paid, unless it is marked "keep it free" |
| A student already has some of the courses | The price stays the same. The page says so, and warns when the rest is cheaper one by one |
| A student already has every course | The site doesn't let them pay |
| A course of the path comes soon | It opens for the buyers by itself on the day it is ready |
| A course joins the path or package later | Everybody who bought it gets it |
| A course leaves it | Those who bought it keep the course |
| A refund | Takes back what came with the path. Courses the student got in another way, or has in another path, stay |
| The path is on hold | Nobody new can buy it. Its courses don't become free |
| A package stops being cheaper than its courses | It is not sold until Ryan looks at it, and the admin list says so |
| Somebody bought it | It can't be deleted, only put on hold |

## Reading the backend

1. `V85__path_prices_and_packages.sql`: two columns on `paths`, one on `courses`, the table `path_owners`, and
   `payment_requests.path_id`.
2. `CoursePrices`: the table above in code. The only place that decides whether a course is free.
3. `PathOwners`: who bought which path, and the courses that open because of it.
4. `PathService`: "what it costs" and "PathSales API". `PathSales` is what the payment module sees of it.
5. `PaymentService`: `submit` splits into `forCourse` and `forPath`; `approve` and `markRefunded` know paths too.
6. `PathPricingIntegrationTest`: the rules, as stories.

### Four places worth understanding

1. **Why `path_owners` exists next to `enrollments`.** What a student can watch is still only in `enrollments`, so nothing
   that checks access had to change. But an enrollment can't remember a course that isn't ready yet. The owner row does.
2. **Opening a course is one SQL statement.** `PathOwners.open` inserts the missing enrollments for every owner at once.
   `ON CONFLICT DO NOTHING` keeps an enrollment that is there already, with its own source, and that is what a refund needs
   later: it only deletes those with the source `PATH`. It runs after a payment is approved, when a course gets ready, and
   when a course joins a path.
3. **`entities.flush()` before plain SQL.** JPA writes its changes at the end of the transaction. Without the flush the
   statement wouldn't see a course that was added to the path a moment ago.
4. **"Instead of" is worked out, never saved.** The price of a course can change, and a saved sum would become a lie.

### Endpoints that changed

| Request | What |
| --- | --- |
| `GET /paths`, `GET /paths/{id}` | also `kind`, `price`, `regularPrice` ("instead of", or null), `restPrice`, `forSale`, `owned` |
| `GET /courses...` | also `free`. A price of 0 with `free: false` means: only with its path |
| `POST /payments` | `courseId` or `pathId`, not both |
| `POST, PUT /admin/paths` | also `kind` and `price`; when they are missing they stay as they are |
| `POST, PUT /admin/courses` | also `alwaysFree` |
