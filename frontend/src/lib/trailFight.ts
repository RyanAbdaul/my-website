import { BUG, HEAD, LEGS, SHELLS, TORSO } from './bugFight'
import { ICONS, PALETTE } from './sprites'

/**
 * The small boy walking down a dotted line while bugs climb up it towards him. Everything is in art pixels;
 * `TrailTime` says how the scene moves on, `drawTrail` paints it.
 */
export const TRAIL_W = 30
export const TRAIL_FPS = 24
const MIDDLE = TRAIL_W / 2
/** How far below his feet the sword reaches. */
const REACH = 9
const BUG_LENGTH = 15
const CLIMB = 1.1
const SWING = 11
/** The frame of a swing on which it lands. */
const LANDS = 3
const SPAWN_EVERY = 52
const MOST_BUGS = 5

type Shell = keyof typeof SHELLS
/** `y` is its head while it climbs. After the hit, `hit` counts the frames. */
type Climber = { y: number; shell: Shell; hit: number }
export type Trail = { feet: number; moving: boolean; swing: number; frame: number; bugs: Climber[]; next: number; count: number }
export const newTrail = (feet: number): Trail => ({ feet, moving: false, swing: -1, frame: 0, bugs: [], next: 12, count: 0 })

/**
 * One frame further. `target` is where the page wants him to stand, `end` the hole at the end of the line,
 * `source` where new bugs start: the hole, or below the part of the page that can be seen.
 */
export function stepTrail(trail: Trail, target: number, end: number, source: number) {
  trail.frame++
  const way = target - trail.feet
  trail.moving = Math.abs(way) > 0.5
  trail.feet = trail.moving ? trail.feet + Math.sign(way) * Math.min(Math.abs(way), Math.max(0.5, Math.abs(way) * 0.16)) : target

  const arrived = end - trail.feet < REACH + 4
  if (--trail.next <= 0 && !arrived && trail.bugs.filter((bug) => bug.hit < 0).length < MOST_BUGS && source - trail.feet > 24) {
    trail.bugs.push({ y: source, shell: (['red', 'violet', 'green'] as const)[trail.count++ % 3]!, hit: -1 })
    trail.next = SPAWN_EVERY
  }

  if (trail.swing >= 0 && ++trail.swing > SWING) trail.swing = -1
  const line = trail.feet + REACH
  const climbing = trail.bugs.filter((bug) => bug.hit < 0).sort((a, b) => a.y - b.y)
  let above = line - BUG_LENGTH - 2
  for (const bug of climbing) {
    bug.y = Math.max(bug.y - CLIMB, line, above + BUG_LENGTH + 2)
    above = bug.y
    if (bug.y - line > 5) continue
    if (trail.swing < 0) trail.swing = 0
    if (trail.swing >= LANDS && trail.swing <= LANDS + 2) bug.hit = 0
  }
  for (const bug of trail.bugs) if (bug.hit >= 0) bug.hit++
  // Gone after its check mark, or when the page has jumped far away from it.
  trail.bugs = trail.bugs.filter((bug) => bug.hit < 26 && bug.y - trail.feet < 700)
}

const RGB = new Map(Object.entries(PALETTE).map(([key, hex]) => [key, [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)) as [number, number, number]]))
/** Bugs are drawn looking left; on the line they look up. */
const UP = BUG.map((art) => Array.from({ length: Math.max(...art.map((row) => row.length)) }, (_, x) => art.map((_, y) => art[art.length - 1 - y]![x] ?? '.').join('')))
const DOWN = UP.map((art) => [...art].reverse())
const radians = (degrees: number) => (degrees * Math.PI) / 180

export function drawTrail(image: ImageData, trail: Trail, end: number) {
  const { data, width, height } = image
  data.fill(0)
  const put = (x: number, y: number, key: string, bottom = height) => {
    x = Math.round(x)
    y = Math.round(y)
    const rgb = RGB.get(key)
    if (!rgb || x < 0 || y < 0 || x >= width || y >= Math.min(bottom, height)) return
    const i = (y * width + x) * 4
    data[i] = rgb[0]
    data[i + 1] = rgb[1]
    data[i + 2] = rgb[2]
    data[i + 3] = 255
  }
  const sprite = (art: string[], left: number, top: number, swap?: Record<string, string>, bottom?: number) =>
    art.forEach((row, y) => [...row].forEach((key, x) => key !== '.' && put(left + x, top + y, swap?.[key] ?? key, bottom)))

  // ------------------------------------------------------------ the hole the bugs come out of
  const hole = Math.round(end)
  for (const [y, half] of [[-3, 6], [-2, 9], [-1, 10], [0, 10], [1, 9], [2, 6]] as const)
    for (let x = -half; x < half; x++) put(MIDDLE + x, hole + y, y === -3 || x <= -half + 1 || x >= half - 2 ? 'H' : 'K')

  // ------------------------------------------------------------ bugs
  const step = Math.floor(trail.frame / 4) % 2
  for (const bug of trail.bugs) {
    const [light, dark] = SHELLS[bug.shell]
    const left = MIDDLE - 5
    if (bug.hit < 0) sprite(UP[step]!, left, bug.y, { 1: light, 2: dark }, hole)
    else if (bug.hit <= 2) sprite(UP[0]!, left, bug.y, { 1: 'W', 2: 'W', K: 'W' })
    else if (bug.hit <= 11) {
      // Knocked off the line, on its back.
      const t = bug.hit - 2
      sprite(DOWN[step]!, left - t * 1.5, bug.y - 1.6 * t + 0.3 * t * t, { 1: light, 2: dark })
    }
    if (bug.hit >= 4) {
      const t = bug.hit - 4
      if (t < 8)
        for (let n = 0; n < 6; n++) {
          const angle = radians(20 + n * 28)
          put(MIDDLE + Math.cos(angle) * (3 + t * 1.6), bug.y + 4 + Math.sin(angle) * (2 + t) , n % 2 ? light : dark)
        }
      if (t < 17 || t % 2) {
        const check = ICONS.check
        const top = bug.y + 12 - Math.min(t, 6)
        for (const [dx, dy] of [[-1, 0], [1, 0], [0, -1], [0, 1]] as const)
          check.forEach((row, y) => [...row].forEach((pixel, x) => pixel === '#' && put(MIDDLE - 5 + x + dx, top + y + dy, 'K')))
        check.forEach((row, y) => [...row].forEach((pixel, x) => pixel === '#' && put(MIDDLE - 5 + x, top + y, 'L')))
      }
    }
  }

  // ------------------------------------------------------------ the boy
  const feet = Math.round(trail.feet)
  const top = feet - 21
  const won = end - trail.feet < REACH + 4 && !trail.moving && trail.swing < 0
  const bob = Math.floor(trail.frame / (trail.moving ? 4 : 12)) % 2
  const swing = trail.swing
  // Hand from the shoulder, and where the blade points: 0 is right, 90 down.
  const [hx, hy, angle] = swing < 0 ? (won ? [4, -9, -80] : [6, 2, -78]) : swing < LANDS ? [5, -6, -110] : swing <= LANDS + 1 ? [4, 5, 60] : swing <= LANDS + 4 ? [-2, 6, 115] : [4, 4, 20]
  const shoulderX = MIDDLE + 1
  const shoulderY = top + 15 + bob
  const [handX, handY] = [shoulderX + hx, shoulderY + hy]
  const [ux, uy] = [Math.cos(radians(angle)), Math.sin(radians(angle))]
  const sword = new Map<string, string>()
  const add = (x: number, y: number, key: string) => sword.set(`${Math.round(x)},${Math.round(y)}`, key)
  for (let s = 0; s <= 1; s += 0.1) for (const [dx, dy] of [[0, 0], [1, 0], [0, 1]] as const) add(shoulderX + hx * s + dx, shoulderY + hy * s + dy, 'O')
  for (let s = 3; s <= 14; s += 0.4) {
    add(handX + ux * s, handY + uy * s, 'I')
    if (s < 13) add(handX + ux * s - uy, handY + uy * s + ux, 'C')
  }
  for (let s = -2.5; s <= 2.5; s += 0.5) add(handX + ux * 2.5 - uy * s, handY + uy * 2.5 + ux * s, 'G')
  for (const [dx, dy] of [[0, 0], [1, 0], [0, 1], [1, 1]] as const) add(handX + dx, handY + dy, 'S')

  sprite(trail.moving ? (bob ? LEGS.jump : LEGS.stand) : swing >= LANDS ? LEGS.lunge : LEGS.stand, MIDDLE - 9, top + 18)
  sprite(TORSO, MIDDLE - 9, top + 13 + bob)
  sprite(HEAD, MIDDLE - 9, top + bob)

  // The sweep below him: a white crescent that thins to blue.
  if (swing >= LANDS && swing <= LANDS + 4) {
    const tail = (swing - LANDS) / 5
    for (let s = tail; s <= 1; s += 0.015) {
      const at = radians(15 + 150 * s)
      const thick = 5 * Math.sin(Math.PI * ((s - tail) / (1 - tail)) * 0.85)
      for (let w = 0; w < thick; w += 0.5) put(MIDDLE + Math.cos(at) * (17 - w), feet - 7 + Math.sin(at) * (17 - w), w < 1.5 ? 'W' : w < 3 ? 'I' : 'C')
    }
  }
  const cells = [...sword].map(([at, key]) => [...at.split(',').map(Number), key] as [number, number, string])
  for (const [x, y] of cells) for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]] as const) if (!sword.has(`${x + dx},${y + dy}`)) put(x + dx, y + dy, 'K')
  for (const [x, y, key] of cells) put(x, y, key)
}
