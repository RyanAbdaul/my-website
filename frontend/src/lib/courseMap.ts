import type { Lesson, Section } from './types'
import { SCENES, type SceneName } from './sprites'

/**
 * Where everything stands on the map of a course. `along` is the way the road runs (to the side on a computer, down on
 * a phone) and `across` the other one, both in screen pixels, so the drawing only has to turn them into left and top.
 */
export type Place = { along: number; across: number }
export type Stop = Place & { lesson: Lesson; number: number; /** Where the monster of this class stands. */ guard: Place | null }
export type World = { id: string; title: string; from: number; size: number; glow: string }
export type CourseMap = { stops: Stop[]; worlds: World[]; start: Place; gate: Place | null; end: Place; size: number }

type Shape = { road: number[]; step: number; guard: Place; /** Where he waits before the first video. */ start: number; head: number; gate: number; tail: number }
const WIDE: Shape = { road: [116, 98, 116, 132], step: 72, guard: { along: 62, across: -12 }, start: 29, head: 74, gate: 96, tail: 150 }
const TALL: Shape = { road: [64, 88, 112, 88], step: 82, guard: { along: 66, across: 48 }, start: 92, head: 144, gate: 104, tail: 170 }
/** One colour for each section, in turn. */
const LANDS: SceneName[] = ['forest', 'ocean', 'desert', 'rose', 'lagoon', 'sunset', 'violet', 'steel']

export function layOut(sections: Section[], tall: boolean): CourseMap {
  const { road, step, guard, start, head, gate: gateRoom, tail } = tall ? TALL : WIDE
  const stops: Stop[] = []
  const worlds: World[] = []
  let gate: Place | null = null
  let at = 0
  for (const section of sections) {
    const lessons = section.units.flatMap((unit) => unit.lessons)
    if (!lessons.length) continue
    const from = at
    at += head
    for (const lesson of lessons) {
      const across = road[stops.length % road.length]!
      // Everything behind the first locked video is behind the gate.
      if (lesson.locked && !gate) {
        gate = { along: at + gateRoom / 2 - step / 2, across }
        at += gateRoom
      }
      const guarded = !!lesson.assignmentCount
      stops.push({ lesson, number: stops.length + 1, along: at, across, guard: guarded ? { along: at + guard.along, across: across + guard.across } : null })
      at += step + (guarded ? step * 0.75 : 0)
    }
    worlds.push({ id: section.id, title: section.title, from, size: at - from, glow: SCENES[LANDS[worlds.length % LANDS.length]!].glow })
  }
  const across = road[stops.length % road.length]!
  const end = { along: at + tail / 2 - step / 3, across }
  const last = worlds.at(-1)
  if (last) last.size += tail
  return { stops, worlds, start: { along: start, across: road[0]! }, gate, end, size: at + tail }
}

/** The way from one place to another, along the road. `null` is the start of the map. */
export function route(map: CourseMap, from: number | null, to: number | null): Place[] {
  const all = [map.start, ...map.stops]
  const [a, b] = [(from ?? -1) + 1, (to ?? -1) + 1]
  const way = all.slice(Math.min(a, b), Math.max(a, b) + 1)
  return a <= b ? way : way.reverse()
}
const distance = (a: Place, b: Place) => Math.hypot(b.along - a.along, b.across - a.across)
export const lengthOfWay = (way: Place[]) => way.slice(1).reduce((sum, place, i) => sum + distance(way[i]!, place), 0)
/** The place after `gone` pixels of the way. */
export function placeOn(way: Place[], gone: number): Place {
  for (let i = 1; i < way.length; i++) {
    const [a, b] = [way[i - 1]!, way[i]!]
    const part = distance(a, b)
    if (gone <= part && part) return { along: a.along + ((b.along - a.along) * gone) / part, across: a.across + ((b.across - a.across) * gone) / part }
    gone -= part
  }
  return way.at(-1)!
}
/** The dots of the road, every `gap` pixels, and how far along the stops each one is. */
export function dots(map: CourseMap, gap = 14): (Place & { after: number })[] {
  const all: Place[] = [map.start, ...map.stops, map.end]
  return all.slice(1).flatMap((to, i) => {
    const from = all[i]!
    const count = Math.max(1, Math.round(distance(from, to) / gap))
    return Array.from({ length: count - 1 }, (_, n) => ({ ...placeOn([from, to], (distance(from, to) * (n + 1)) / count), after: i }))
  })
}
