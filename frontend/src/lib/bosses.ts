import { CATALOG, COLORS, type Element } from './bossCatalog'
import { bake, createClay } from './bossClay'
import type { Monster } from './monsters'
import type { SceneName } from './sprites'

/** The bosses of bossCatalog.ts, ready to use. One stands at the end of a course and falls when the course's project is approved. */
export type Boss = { id: string; name: string; taunt: string; element: Element; scene: SceneName }

export const BOSSES: Boss[] = CATALOG.map(([id, name, taunt, , , , , element, scene]) => ({ id, name, taunt, element, scene }))
const numbers = new Map(CATALOG.map(([id], n) => [id, n]))

const hashOf = (text: string) => {
  let hash = 2166136261
  for (const letter of text) hash = Math.imul(hash ^ letter.charCodeAt(0), 16777619)
  return hash >>> 8
}
/** The boss with this id. A course without one (or with one that isn't in the catalog any more) always gets the same one. */
export function bossOf(id: string | null | undefined, courseId = ''): Boss {
  const chosen = id ? numbers.get(id) : undefined
  return BOSSES[chosen ?? hashOf(courseId) % BOSSES.length]!
}
/** Which of `count` last blows beats it: always the same one for a boss. */
export const blowOf = (boss: Boss, count: number) => numbers.get(boss.id)! % count

/** A boss as the fights and the pictures want it. `roar`: with its mouth open, as large as the other two frames. `eyes`: their letter. */
export type BossArt = Monster & { roar: string[]; eyes: string }
const drawn = new Map<string, BossArt>()
/** Modelled when it is needed for the first time. */
export function artOf(id: string): BossArt {
  let art = drawn.get(id)
  if (art) return art
  const [, name, , body, main, second, eye, , , extra] = CATALOG[numbers.get(id)!]!
  const look = { main: COLORS[main], second: COLORS[second], eye, extra }
  const { frames, swap } = bake(([[0, false], [1, false], [0, true]] as const).map(([up, roar]) => {
    const clay = createClay()
    body(clay, look, { up, roar })
    return clay
  }))
  art = { label: name, frames: [frames[0]!, frames[1]!], roar: frames[2]!, eyes: Object.keys(swap).find((letter) => swap[letter] === eye) ?? '', hover: 0, swap, crumbs: [look.main[1], look.second[1]] }
  drawn.set(id, art)
  return art
}
