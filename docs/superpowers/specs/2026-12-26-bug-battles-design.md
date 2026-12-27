# Assignments tab, split page and bug fights

Asked for on 2026-12-26, to try out on its own branch (`feat/bug-battles`). It is meant to be fun: icing on the cake.

## What it does
- **Assignments tab** (`/assignments`): the student's unlocked courses. Each opens a page with every class (video) that has assignments, so someone who already knows a topic can go straight to its tasks.
- **Split page** (`/assignments/class/:lessonId/:assignmentId`), like LeetCode: question on the left, code and note on the right, in both languages. On a phone they stack. The course player links to it instead of showing the editor under the video.
- **One fight per class.** The character fights a monster, shown on the course's assignments page, in the player and on the split page.

## Rules of the fight
| What happens | Effect |
|---|---|
| An assignment is approved | The monster loses 1 of its N health, N being the number of assignments in the class. All approved: it dies, in a short film on the whole screen. |
| An answer comes back as "needs work" | The monster hits the character. Each assignment can hurt him once. |
| It is fixed and approved later | The monster is hit. The character does not heal by itself. |
| He clicks the potion | He is back to full health. A new "needs work" on another assignment hurts him again. |
| Every assignment came back at least once | He is on his knees with 10% left. He never dies. |

Everything is worked out from the stored reviews, so nothing new is saved on the server and a changed review changes the fight.
The blow is played the next time the student sees the class after a review; what they saw last, and the blows a potion healed, are kept in the browser.

## Monsters
108: 27 drawings, each in four looks (colours, hat, name). A class has one monster, the same on all of its assignments. Which one looks random but never changes. The levels don't choose it, because nearly every class has an easy, a medium and a hard assignment, so almost all would get a hard one. The level of an assignment is the `[Easy]`, `[Medium]` or `[Hard]` at the start of the English title (no tag counts as easy).

## The last blow
One of 30 films (`src/lib/finishers.ts`), then a close-up of him saying one of 50 lines (`src/lib/victoryLines.ts`). They take turns, so none comes back before the others were seen. It can be skipped (click, Escape), and "Another finish" plays the next one.

## Approaches
- **Work it out from reviews (chosen).** No migration, so the branch can be thrown away safely.
- Store fights in tables: could drift from the reviews, and needs a migration for something experimental.
- A level column on assignments: cleaner than a title tag, worth it if this stays. All 207 titles already have the tag.
