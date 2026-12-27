import { MONSTERS } from './monsters'
import type { SubmissionStatus } from './types'

/**
 * The fight of one class (video): the student's character against one monster. Nothing about it is saved on the server;
 * it all follows from the reviews of the assignments.
 */
export type Level = 'EASY' | 'MEDIUM' | 'HARD'
/** `statuses`: of every attempt, newest first. */
export type Task = { id: string; level: Level; statuses: SubmissionStatus[] }

/**
 * The one boss of a class: its number in MONSTERS. It looks random, but a class always gets the same one. The levels
 * don't choose it: nearly every class has an easy, a medium and a hard assignment.
 */
export function monsterFor(lessonId: string): number {
  let hash = 2166136261
  for (const letter of lessonId) hash = Math.imul(hash ^ letter.charCodeAt(0), 16777619)
  return (hash >>> 8) % MONSTERS.length
}

export const isSolved = (task: Task) => task.statuses.includes('APPROVED')
/** The newest attempt; null before the first. */
export const statusOf = (task: Task): SubmissionStatus | null => (isSolved(task) ? 'APPROVED' : task.statuses[0] ?? null)

/** `hits` the monster took, `hurts` the character took. */
export type Score = { hits: number; hurts: number }
/** Fixing an answer later hits the monster, but doesn't take the earlier blow back. */
export const scoreOf = (tasks: Task[]): Score => ({
  hits: tasks.filter(isSolved).length,
  hurts: tasks.filter((task) => task.statuses.includes('NEEDS_WORK')).length,
})
/** In percent. The monster is dead at 0; the character is left with 10 when every assignment came back. */
export const monsterHealth = (score: Score, total: number) => (total ? Math.round((100 * (total - score.hits)) / total) : 0)
/** `healed`: how many of the blows he drank a potion for. */
export const heroHealth = (score: Score, total: number, healed = 0) => (total ? Math.round(100 - (90 * Math.max(0, score.hurts - healed)) / total) : 100)

/** Where the student is in the class: the first assignment that isn't approved, or the last one when all are. */
export const currentTask = <T extends Task>(tasks: T[]) => tasks.find((task) => !isSolved(task)) ?? tasks.at(-1)

export type Blow = 'hurt' | 'hit' | 'kill'
/** What happened since the student last looked, one blow for each review. */
export function blowsSince(seen: Score, now: Score, total: number): Blow[] {
  const hurts = Array<Blow>(Math.max(0, now.hurts - seen.hurts)).fill('hurt')
  const hits = Array<Blow>(Math.max(0, now.hits - seen.hits)).fill('hit')
  if (hits.length && now.hits === total) hits[hits.length - 1] = 'kill'
  return [...hurts, ...hits]
}

/** "[Hard] Design a Todo API": the level has its own label on the page. */
export const plainTitle = (title: string) => title.replace(/^\s*\[[^\]]*]\s*/, '') || title
