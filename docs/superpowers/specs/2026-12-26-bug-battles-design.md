# Assignments tab, split page and bug fights

Asked for on 2026-12-26, to try out on its own branch (`feat/bug-battles`). It is meant to be fun: icing on the cake.

## What it does
- **Assignments tab** (`/assignments`): the student's unlocked courses. Each opens a page with every class (video) that has assignments, so someone who already knows a topic can go straight to its tasks.
- **Split page** (`/assignments/class/:lessonId/:assignmentId`), like LeetCode: question on the left, code and note on the right, in both languages. On a phone they stack. The course player links to it instead of showing the editor under the video.
- **One fight per class.** The character fights a monster, shown on the course's assignments page, in the player and on the split page.

## Rules of the fight
| What happens | Effect |
|---|---|
| An assignment is approved | The monster loses 1 of its N health, N being the number of assignments in the class. All approved: it dies. |
| An answer comes back as "needs work" | The monster hits the character. Each assignment can hurt him once. |
| It is fixed and approved later | The monster is hit. The character does not heal. |
| Every assignment came back at least once | He is on his knees with 10% left. He never dies. |

Everything is worked out from the stored reviews, so nothing new is saved and a changed review changes the fight.
The blow is played the next time the student sees the class after a review; what they saw last is kept in the browser.

## Monsters
Eight: three easy, two medium, three hard. The level is the `[Easy]`, `[Medium]` or `[Hard]` at the start of the English title (no tag counts as easy). Which one of its level an assignment gets looks random but never changes. A class keeps one health bar while its monster takes the shape of the assignment being fought.

## Approaches
- **Work it out from reviews (chosen).** No migration, so the branch can be thrown away safely.
- Store fights in tables: could drift from the reviews, and needs a migration for something experimental.
- A level column on assignments: cleaner than a title tag, worth it if this stays. All 207 titles already have the tag.
