# Paths, course projects and bosses

Asked for by Ryan on 2026-12-28. Branch: `feat/course-paths`. This explains the design and how to read the backend.

## What it is

- A **path** is several courses in an order. A course can be in many paths, or in none.
- A path opens as one long map on the whole page. Every course is a land in its own colour, every section starts at a
  campfire (the checkpoint), and the monster of a class stands on the road until its assignments are approved.
- A course can end with a **project**. Its **boss** falls when Ryan approves the student's project. The student sees a film
  of half a minute, and the boss joins **My bosses**.
- There are 48 bosses. Ryan chooses one for each course in the admin panel.

## Choices Claude made that Ryan can change

| Choice | Why |
| --- | --- |
| A student can send the project before watching every video | Nobody is held up who can already do it |
| What to build is only shown to those who have the course | The same rule as for assignments |
| A student sends links (code, and the running project if there is one), no files | Easy to open from a phone |
| A course without a project shows its boss asleep | The map stays complete while projects are still being written |
| A beaten boss stays in the collection when the course gets another boss later | What was won stays won |
| A project that somebody has sent can be edited but not removed | Removing it would take beaten bosses away |

## Reading the backend

Everything is in the `course` module. Read it in this order:

1. `V81__paths_projects_and_bosses.sql`: the tables.
2. `CoursePath`, `CourseProject`, `ProjectSubmission`: the entities. `Course` got two columns.
3. `PathController`: every endpoint in one place.
4. `CourseProjectService`: send, review, and the list of bosses. `PathService`: paths.
5. `PathsAndBossesIntegrationTest`: what must stay true, as four stories.

### Tables

| Table | Holds |
| --- | --- |
| `paths` | title, description, status, order, trash |
| `path_courses` | which courses, in which order |
| `course_projects` | title and instructions, at most one for a course |
| `project_submissions` | one row for each attempt |
| `courses.boss`, `courses.map_scene` | the id of the boss, and the colour on the map; null: the site picks |

### Five places worth understanding

1. **The server doesn't know the bosses.** It saves an id such as `outage-dragon`. The pictures, names and words are in
   `frontend/src/lib/bossCatalog.ts`, so a new boss needs no migration.
2. **Two answers can't wait at the same time.** The service checks first and gives a clear message. Two clicks in the same
   moment could both pass that check, so the partial unique index `uq_project_submissions_waiting` is the real guard.
3. **`beaten_boss` is a copy on purpose.** It is written when the project is approved. Without it, changing the boss of a
   course would change what students have already won.
4. **`CoursePath` keeps course ids, not courses.** `Course` hides deleted rows (`@SQLRestriction`), and an ordered list of
   entities would have a hole where such a course was. The service looks the ids up and skips what is missing.
5. **The unique constraint on `path_courses` is deferred.** While two courses change places, one of them is in the table
   twice for a moment. The database checks at the end of the transaction instead of after every row.

### Endpoints

| Who | Request | What |
| --- | --- | --- |
| Everybody | `GET /paths`, `GET /paths/{id}` | published paths; `beatenAt` is filled in for a signed-in student |
| Everybody | `GET /courses/{id}/project` | the boss and project; 204 without one; `instructions` only with the course |
| Student | `POST /course-projects/{id}/submissions` | `{repoUrl, liveUrl, note}`; 409 while one waits or after a win |
| Student | `GET /bosses/me` | beaten ones first, then those that stand in a course |
| Admin | `GET, POST /admin/paths`, `PUT, DELETE /admin/paths/{id}`, `PUT /admin/paths/order` | paths |
| Admin | `GET, PUT /admin/courses/{id}/boss` | `{boss, scene, project}`; `project: null` means none |
| Admin | `GET /admin/project-submissions`, `GET .../{id}`, `POST .../{id}/review` | reviewing |

A new project raises the admin's bell and phone alert, and waits under Today. A review reaches the student like a review of
an assignment: on the site, and by email if they don't see it there. Links must start with `http://` or `https://`, so a
`javascript:` link can't get into the admin panel.

## Adding a boss

Add one line to `CATALOG` in `bossCatalog.ts`: id, name, what it says, a body, two colours, the colour of its eyes, its
attack, its land, and what it wears. Add the name and the words to `ar.ts`. `npm test` says when something is missing. Never
change or delete an id that a course uses or a student has beaten. The 16 bodies are in `bossGiants.ts`, `bossFiends.ts`,
`bossUndead.ts`, `bossWarriors.ts`, `bossWatchers.ts` and `bossWilds.ts`.

## Courses that come soon

A course with the status `COMING_SOON` stands on its paths with a lock, and is nowhere else: not in the list of courses, and
its page, videos and project answer 404 to everybody but the admin. Nobody can join or buy it, and its boss sleeps. So it can
be filled in peace, and opens when its status becomes On sale (Admin, Courses, the course, Details & price).

- The rules are two methods of `CourseStatus`: `hasPage()`, used by `CatalogService.require`, and `onPaths()`, used by
  `PathService`. It isn't `listed()`, so it stays out of the catalog, and nobody can enroll or pay.
- `aCourseThatComesSoonIsOnThePathButClosed` in `PathsAndBossesIntegrationTest` tells the whole story.
- `V82__ai_spring_boot_path.sql` adds no column. It creates the path AI Spring Boot Backend Developer from the roadmap video:
  the Spring course that exists, renamed to Introduction to Spring (Arabic), and nine courses that come soon.
- An older backend can't read the words `COMING_SOON`, `PAUSED` and `ON_HOLD`. Before going back to one, set those courses to `DRAFT` or `ACTIVE`.

## Every status of a course

| Status | In the catalog | New students | Students who have it |
| --- | --- | --- | --- |
| Draft | no | no | no page |
| Coming soon | only on its paths, locked | no | no page |
| On sale (`ACTIVE`) | yes | yes | go on |
| Paused | yes, with a note that new videos take a break | yes | go on |
| On hold | yes, with a note that it is closed for now | no | go on |
| Completed | yes, with a note that all videos are there | yes | go on |
| Archived | no | no | go on |

`CourseStatus` answers three questions: `listed()`, `joinable()` and `hasPage()`. Other modules get the first two in
`CourseSummary`, as `listed` and `purchasable`. What students read is in `frontend/src/lib/courseStatus.ts`.
An access code from the admin, or a payment that was already waiting, still opens a course on hold.

A path has a status too (`PathStatus`, V83): Draft, Coming soon, Open, Paused, On hold or Completed. Coming soon shows its
card with a lock while its map answers 404. The last three only tell visitors how it is going, because nobody enrolls in a
path: whether a course can be joined is up to the course.

## Before it goes live

- V81 runs by itself when the backend starts. It only adds tables and two empty columns.
- Update the backend before the frontend. With an older backend, the paths page says there are none yet.
- Nothing shows until a path is published: Admin, Teaching, Paths. Bosses and projects are in each course, under Boss & project.
