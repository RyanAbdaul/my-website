# Checking submitted code by running it

Approved by Ryan on 2026-12-27.

## Why
Ryan reviews every answer by hand. Running the code first tells him what works before he reads it.

## Rules
- Submit looks the same to the student. The result is **never** sent to them, not even hidden in a response.
- A pass changes nothing by itself: every answer still waits for Ryan.
- Results: **Passed**, **Passed, small differences** (says which), **Failed**, **Couldn't check** (says why).
- The admin list filters by result, together with the existing status tabs.
- The expected result is whatever the model solution gives on the same inputs, so there is no second answer to maintain.
- A correct answer must not fail for its spacing, blank lines, capitals, quotes, `3` and `3.0`, tiny decimals,
  the words inside `input("...")`, extra debug prints in a function task, a missing LeetCode import, or row order nobody asked for.

## Approaches
1. **A locked container on the current server (chosen).** Free and always on. The server also runs Velox, so the box has no
   network at all, no secrets, a read-only disk, and limits on time, memory and processes.
2. A separate small server. Safest, but a monthly cost and one more machine to look after.
3. In the student's browser. Costs nothing, but the student could see and change the result.

## How it works
- `code-runner/` is a small Python service with Python and PostgreSQL inside. It listens on a Unix socket in a volume shared
  with the backend, because a network would also be open to the student's code. On a Mac a small
  second container (`relay.py`) passes a local port on to that socket, so the runner has no network there either.
- One request holds the model solution, the answer and the cases. Each runs in its own process, as a user with no rights.
  The expected result never enters the process that runs the student's code.
- A case has up to three parts: `before` (runs first: sample files, tables), `typed` (what the user types) and `after`
  (calls to the student's functions, or a query that looks at the result). With `after`, only what it gives is compared.
- An assignment without cases is "Couldn't check". Written answers have none.
- The submission is saved as `WAITING`; one background thread takes the oldest. A restart loses nothing.
  If the runner is down it keeps trying for 10 minutes, then says so.
- "Run again" on a submission, and "Try the model solution" in the assignment form.

## Left out
Showing anything to students, approving by itself, languages other than Python and SQL.

## Plan
1. `code-runner/compare.py` + tests: forgiving comparison of text, values and tables.
2. `code-runner/runner.py`, `harness.py`, `Dockerfile` + tests inside the container, including harmful answers.
3. Backend: `V76__code_checks.sql`, `AssignmentCheck`, `CodeRunner` (socket client), `SubmissionChecker` (background thread),
   filter and "run again". Integration tests, including that no student response mentions the check.
4. Admin: badge, filter, details in Review code; cases in the assignment form.
5. `V77__checks_for_every_assignment.sql`: cases for each Python and SQL assignment. Every model solution must pass its own.
6. `deploy/docker-compose.yml`: the runner service.
