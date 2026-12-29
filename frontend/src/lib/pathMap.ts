import type { Lesson, Section } from './types'

/**
 * The land of one course on the map of a path. The road comes in at the top in the middle, winds from side to side past
 * every video, and ends in front of the boss. Everything is in pixels from the start side and the top of the land.
 */
export type Spot = { x: number; y: number }
export type Stop = Spot & { lesson: Lesson; number: number; /** Where the monster of this class stands: on the way to the next stop. */ guard: Spot | null }
/** The fire at the start of every section. */
export type Camp = Spot & { id: string; title: string }
export type Land = { stops: Stop[]; camps: Camp[]; /** Every place the road goes through; `stop` is the number of the stop there. */ road: (Spot & { stop?: number })[]; boss: Spot; height: number }

/** Room for the name of the course with the boy standing under it, and for the boss. */
const HEAD = 250
const ROW = 124
export const ARENA = 440

export function layOutLand(sections: Section[], width: number): Land {
  const columns = Math.min(9, Math.max(3, Math.floor((width - 32) / 116)))
  const cell = Math.min(132, (width - 32) / columns)
  const left = (width - cell * columns) / 2
  const middle = width / 2
  const stops: Stop[] = []
  const camps: Camp[] = []
  const road: Land['road'] = [{ x: middle, y: 0 }, { x: middle, y: HEAD - 66 }]
  let place = 0
  const next = (): Spot => {
    const row = Math.floor(place / columns)
    const column = place % columns
    place++
    // Every second row goes back. The road is never quite straight.
    return { x: left + cell * ((row % 2 ? columns - 1 - column : column) + 0.5), y: HEAD + ROW * row + [0, 13, 4, -9][column % 4]! }
  }
  for (const section of sections) {
    const lessons = section.units.flatMap((unit) => unit.lessons)
    if (!lessons.length) continue
    const camp = next()
    camps.push({ ...camp, id: section.id, title: section.title })
    road.push(camp)
    for (const lesson of lessons) {
      const spot = next()
      stops.push({ ...spot, lesson, number: stops.length + 1, guard: null })
      road.push({ ...spot, stop: stops.length - 1 })
    }
  }
  const rows = Math.max(1, Math.ceil(place / columns))
  const height = HEAD + ROW * (rows - 1) + 60 + ARENA
  const boss = { x: middle, y: height - 92 }
  road.push({ x: middle, y: height - ARENA + 74 }, { x: middle, y: height })
  road.forEach((from, n) => {
    const stop = from.stop === undefined ? undefined : stops[from.stop]
    const to = road[n + 1]
    if (stop?.lesson.assignmentCount && to) {
      const last = n === road.length - 3
      stop.guard = last ? { x: stop.x + (stop.x < middle ? 1 : -1) * cell * 0.5, y: stop.y + 16 } : { x: (stop.x + to.x) / 2, y: (stop.y + to.y) / 2 + (Math.abs(to.y - stop.y) > 40 ? 20 : 14) }
    }
  })
  return { stops, camps, road, boss, height }
}

const distance = (a: Spot, b: Spot) => Math.hypot(b.x - a.x, b.y - a.y)
/** The stones of the road, every `gap` pixels, each with the number of the stop it leads to (or how many there are, after the last one). */
export function stones(land: Land, gap = 15): (Spot & { to: number })[] {
  let reached = 0
  return land.road.slice(1).flatMap((to, n) => {
    const from = land.road[n]!
    if (from.stop !== undefined) reached = from.stop + 1
    const count = Math.max(1, Math.round(distance(from, to) / gap))
    return Array.from({ length: count }, (_, k) => ({ x: from.x + ((to.x - from.x) * (k + 0.5)) / count, y: from.y + ((to.y - from.y) * (k + 0.5)) / count, to: reached }))
  })
}
/** The way from one stop to another along the road. null: from where the road comes in. The number after the last stop: the boss. */
export function wayTo(land: Land, from: number | null, to: number): Spot[] {
  const index = (stop: number | null) => (stop === null ? 1 : stop >= land.stops.length ? land.road.length - 2 : land.road.findIndex((place) => place.stop === stop))
  const [a, b] = [index(from), index(to)]
  const way = land.road.slice(Math.min(a, b), Math.max(a, b) + 1)
  return a <= b ? way : way.reverse()
}
export const lengthOf = (way: Spot[]) => way.slice(1).reduce((sum, spot, n) => sum + distance(way[n]!, spot), 0)
export function spotOn(way: Spot[], gone: number): Spot {
  for (let n = 1; n < way.length; n++) {
    const [a, b] = [way[n - 1]!, way[n]!]
    const part = distance(a, b)
    if (part && gone <= part) return { x: a.x + ((b.x - a.x) * gone) / part, y: a.y + ((b.y - a.y) * gone) / part }
    gone -= part
  }
  return way.at(-1)!
}

/** Where the student is on the whole path. `stop` as in `wayTo`. */
export type Progress = { lessons: Lesson[]; done: Set<string>; lastLessonId: string | null; mine: boolean; beaten: boolean; hasBoss: boolean }
export function whereNow(courses: Progress[]): { course: number; stop: number | null } {
  let after = 0
  for (const [course, { lessons, done, lastLessonId, mine, beaten, hasBoss }] of courses.entries()) {
    if (!mine) continue
    const open = lessons.findIndex((lesson) => !done.has(lesson.id))
    if (open >= 0) {
      const last = lessons.findIndex((lesson) => lesson.id === lastLessonId)
      return { course, stop: last >= 0 && !done.has(lastLessonId!) ? last : open === 0 && last < 0 ? null : open }
    }
    if (hasBoss && !beaten) return { course, stop: lessons.length }
    after = Math.min(course + 1, courses.length - 1)
    if (after === course) return { course, stop: lessons.length }
  }
  return { course: after, stop: null }
}
