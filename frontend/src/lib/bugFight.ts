import { ICONS, PALETTE } from './sprites'

/**
 * The small boy fighting bugs, drawn one low-resolution frame at a time. The scene is a loop of three hits;
 * everything is worked out from the frame number, so it never drifts and any frame can be shown on its own.
 */
/** Wider than any page, so the bugs walk in from the page's edge and never appear in the middle of it. */
export const FIGHT_W = 640
export const FIGHT_H = 46
export const FIGHT_FPS = 12
/** A good still, for visitors who prefer no motion: the moment a slash lands. */
export const FIGHT_STILL = 32

const rows = (art: string) => art.trim().split('\n').map((line) => line.trim())
export const HEAD = rows(`
  .....K..K.K.......
  ..K.KKKKKKK.K.....
  ..KKKKKKKKKKKK.K..
  .KKKHHKKKKHHKKKK..
  KKKHKKKKKKKKHKKK..
  .KKKKKKKKKKKKKKKK.
  KKKKKKSKKKSSKKSKK.
  .KKKSSSSKSSSSSSKK.
  .KDSSSSWESSSWESSK.
  .KDSSSSWESSSWESSK.
  ..KSSSSSSSSSSSSK..
  ..KKSSSSSWWWWSKK..
  ...KKDSSSSSSDKK...
`)
export const TORSO = rows(`
  ...KQODDDDDDOQK...
  ....KOPQZZQPOK....
  ....KOOOZZOOOK....
  ....KQOOZZOOQK....
  ....KKKKKKKKKK....
`)
export const LEGS = {
  stand: rows(`
    ...KJJJJKKJJJJK...
    ...KBBBBKKBBBBK...
    ...KKKKKKKKKKKK...
  `),
  lunge: rows(`
    ..KJJJJKKKKJJJJK..
    .KBBBBK....KBBBBK.
    .KKKKKK....KKKKKK.
  `),
  jump: rows(`
    ....KJJJKKJJJK....
    ....KBBBKKBBBK....
    ....KKKKKKKKKK....
  `),
}
// Bugs look left, towards the boy. '1' and '2' are the shell's light and dark colour.
const SHELL = `
  .K..K..........
  ..KK.KKKKKK....
  .KKKK111111KK..
  KWKK11K111K11K.
  KKKK111111111K.
  .KKK11K111K112K
  ..KKK22222222K.
`
export const BUG = [
  rows(SHELL + '  ..KKKKKKKKKKK..\n  .K..K...K..K...\n'),
  rows(SHELL + '  ..KKKKKKKKKKK..\n  ...K..K...K..K.\n'),
]
const WINGS = [
  rows(`
    ....KKK.KKK
    ...KIIKKIIK
    ....KIIKIIK
    .....KKKKK.
  `),
  rows(`
    ...........
    ...........
    .KKKKKKKK..
    KIIIIIIIIK.
  `),
]
export const SHELLS = { red: ['R', 'M'], green: ['L', 'V'], violet: ['F', 'O'] } as const

export type Move = 'slash' | 'leap' | 'slam'
/** `at` is the frame each blow lands. */
const HITS: { at: number; move: Move; shell: keyof typeof SHELLS }[] = [
  { at: 31, move: 'slash', shell: 'red' },
  { at: 74, move: 'leap', shell: 'violet' },
  { at: 117, move: 'slam', shell: 'green' },
]
const LOOP = 130
const GROUND = FIGHT_H
const BOY_X = 30
const HIT_X = 48
const BUG_SPEED = 2.1

/** Sword arm keys: frame relative to the hit, hand offset from the shoulder, blade angle (0 right, -90 up). */
export type Key = { f: number; hx: number; hy: number; angle: number }
export const GUARD: Omit<Key, 'f'> = { hx: 6, hy: 2, angle: -62 }
export const SWINGS: Record<Move, Key[]> = {
  slash: [
    { f: -8, ...GUARD }, { f: -6, hx: -6, hy: -5, angle: -140 }, { f: -2, hx: -9, hy: -4, angle: -155 },
    { f: -1, hx: 5, hy: -4, angle: -60 }, { f: 0, hx: 9, hy: 1, angle: 8 }, { f: 3, hx: 9, hy: 1, angle: 12 },
    { f: 5, hx: 8, hy: 2, angle: 24 }, { f: 8, hx: 8, hy: 2, angle: 20 }, { f: 12, ...GUARD },
  ],
  leap: [
    { f: -8, ...GUARD }, { f: -6, hx: -4, hy: 4, angle: 150 }, { f: -2, hx: -5, hy: 4, angle: 140 },
    { f: -1, hx: 5, hy: 4, angle: 40 }, { f: 0, hx: 9, hy: -1, angle: -18 }, { f: 3, hx: 9, hy: -2, angle: -24 },
    { f: 5, hx: 4, hy: -6, angle: -95 }, { f: 8, hx: 3, hy: -5, angle: -100 }, { f: 12, ...GUARD },
  ],
  slam: [
    { f: -9, ...GUARD }, { f: -7, hx: -1, hy: -10, angle: -95 }, { f: -2, hx: -5, hy: -10, angle: -125 },
    { f: -1, hx: 5, hy: -5, angle: -50 }, { f: 0, hx: 8, hy: 3, angle: 22 }, { f: 4, hx: 8, hy: 3, angle: 22 },
    { f: 8, hx: 7, hy: 3, angle: 10 }, { f: 13, ...GUARD },
  ],
}
/** The sweep the blade draws, from and to, and which way it curves. */
export const ARCS: Record<Move, [number, number]> = { slash: [-130, 20], leap: [115, -40], slam: [-125, 30] }
/** How high the boy is off the ground, by frame from the hit. */
const JUMPS: Partial<Record<Move, Record<number, number>>> = {
  leap: { [-5]: 3, [-4]: 6, [-3]: 8, [-2]: 9, [-1]: 10, 0: 10, 1: 10, 2: 10, 3: 9, 4: 7, 5: 4, 6: 1 },
  slam: { [-7]: 4, [-6]: 7, [-5]: 9, [-4]: 10, [-3]: 10, [-2]: 8, [-1]: 4 },
}

const RGB = new Map(Object.entries(PALETTE).map(([key, hex]) => [key, [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)) as [number, number, number]]))
const wrap = (n: number) => ((((n + LOOP / 2) % LOOP) + LOOP) % LOOP) - LOOP / 2
const radians = (degrees: number) => (degrees * Math.PI) / 180

export function drawFight(image: ImageData, frame: number) {
  const data = image.data
  data.fill(0)
  const put = (x: number, y: number, color: string) => {
    x = Math.round(x)
    y = Math.round(y)
    const rgb = RGB.get(color)
    if (!rgb || x < 0 || y < 0 || x >= FIGHT_W || y >= FIGHT_H) return
    const i = (y * FIGHT_W + x) * 4
    data[i] = rgb[0]
    data[i + 1] = rgb[1]
    data[i + 2] = rgb[2]
    data[i + 3] = 255
  }
  const block = (x: number, y: number, size: number, color: string) => {
    for (let dy = 0; dy < size; dy++) for (let dx = 0; dx < size; dx++) put(x + dx, y + dy, color)
  }
  const sprite = (art: string[], left: number, top: number, swap?: Record<string, string>, upsideDown = false) =>
    art.forEach((line, y) => {
      const row = upsideDown ? art.length - 1 - y : y
      for (let x = 0; x < line.length; x++) if (line[x] !== '.') put(left + x, top + row, swap?.[line[x]!] ?? line[x]!)
    })

  // ------------------------------------------------------------ bugs
  for (const hit of HITS) {
    const f = wrap(frame - hit.at)
    const flying = hit.move === 'leap'
    const [light, dark] = SHELLS[hit.shell]
    const flash = f >= 0 && f <= 1
    const colors: Record<string, string> = flash ? { 1: 'W', 2: 'W', K: 'W' } : { 1: light, 2: dark }
    const step = Math.floor(frame / 2) % 2
    const floor = GROUND - 9
    // Those on their way: the next one, and behind it the ones of later rounds.
    for (let away = f < 0 ? -f : LOOP - f; HIT_X + away * BUG_SPEED < FIGHT_W; away += LOOP) {
      const x = HIT_X + away * BUG_SPEED
      const y = flying ? floor - 13 - Math.round(Math.sin(away * 0.6) * 1.5) : floor
      if (flying) sprite(WINGS[step]!, x + 3, y - 3)
      sprite(BUG[step]!, x, y, flash ? { 1: light, 2: dark } : colors)
    }
    if (f < 0) {
      // Not here yet.
    } else if (hit.move === 'slam') {
      // Flattened, then gone.
      if (f <= 6) sprite([BUG[0]![2]!, BUG[0]![5]!, BUG[0]![6]!], HIT_X, GROUND - 3, colors)
    } else if (f <= 3) {
      sprite(BUG[0]!, HIT_X + (f > 1 ? 1 : 0), flying ? floor - 13 : floor, colors)
    } else if (f <= 11) {
      // Knocked away on its back.
      const t = f - 3
      sprite(BUG[step]!, HIT_X + t * 2.8, (flying ? floor - 13 : floor) - (flying ? 1.2 : 4.2) * t + 0.42 * t * t, colors, true)
    }
    // A fixed bug leaves a green check and a few crumbs.
    const gone = hit.move === 'slam' ? 7 : 12
    if (f >= gone && f <= gone + 11) {
      const t = f - gone
      const cx = hit.move === 'slam' ? HIT_X + 7 : HIT_X + 32
      const cy = GROUND - 8
      if (t < 6)
        for (let n = 0; n < 7; n++) {
          const a = radians(-15 - n * 25)
          const reach = 3 + t * 2.2
          block(cx + Math.cos(a) * reach, cy + Math.sin(a) * reach + 0.25 * t * t, t < 3 ? 2 : 1, n % 2 ? light : dark)
        }
      if (t < 8 || t % 2) {
        const top = cy - 7 - Math.min(t, 7)
        const check = ICONS.check
        for (const [dx, dy] of [[-1, 0], [1, 0], [0, -1], [0, 1]] as const)
          check.forEach((line, y) => [...line].forEach((pixel, x) => pixel === '#' && put(cx - 4 + x + dx, top + y + dy, 'K')))
        check.forEach((line, y) => [...line].forEach((pixel, x) => pixel === '#' && put(cx - 4 + x, top + y, 'L')))
      }
    }
  }

  // ------------------------------------------------------------ the boy
  const next = HITS.map((hit) => ({ hit, f: wrap(frame - hit.at) })).sort((a, b) => Math.abs(a.f) - Math.abs(b.f))[0]!
  const { move } = next.hit
  const f = next.f
  const keys = SWINGS[move]
  const active = f >= keys[0]!.f && f <= keys.at(-1)!.f
  const lift = JUMPS[move]?.[f] ?? 0
  const winding = active && f >= -7 && f <= -2
  const striking = active && f >= -1 && f <= 5
  const bob = !active && Math.floor(frame / 5) % 2 ? 1 : 0
  const x = BOY_X + (striking ? 3 : winding ? -1 : 0)
  const top = GROUND - 21 - lift
  const shoulderX = x + 1
  const shoulderY = top + 15 + bob

  // Arm and sword, posed between keys and outlined as one piece.
  let pose: Omit<Key, 'f'> = GUARD
  if (active) {
    const i = Math.max(0, keys.filter((key) => key.f <= f).length - 1)
    const a = keys[i]!
    const b = keys[i + 1] ?? a
    const t = b.f === a.f ? 0 : (f - a.f) / (b.f - a.f)
    pose = { hx: a.hx + (b.hx - a.hx) * t, hy: a.hy + (b.hy - a.hy) * t, angle: a.angle + (b.angle - a.angle) * t }
  }
  const handX = shoulderX + pose.hx
  const handY = shoulderY + pose.hy
  const [ux, uy] = [Math.cos(radians(pose.angle)), Math.sin(radians(pose.angle))]
  const piece = new Map<number, string>()
  const add = (px: number, py: number, color: string) => piece.set(Math.round(py) * 1000 + Math.round(px), color)
  for (let s = 0; s <= 1; s += 0.1) for (const [dx, dy] of [[0, 0], [1, 0], [0, 1]] as const) add(shoulderX + pose.hx * s + dx, shoulderY + pose.hy * s + dy, 'O')
  for (let s = 3; s <= 15; s += 0.4) {
    add(handX + ux * s, handY + uy * s, 'I')
    if (s < 14) add(handX + ux * s - uy, handY + uy * s + ux, 'C')
  }
  for (let s = -2.5; s <= 2.5; s += 0.5) add(handX + ux * 2.5 - uy * s, handY + uy * 2.5 + ux * s, 'G')
  add(handX - ux * 2, handY - uy * 2, 'G')
  for (const [dx, dy] of [[0, 0], [1, 0], [0, 1], [1, 1]] as const) add(handX + dx, handY + dy, 'S')
  const drawSword = () => {
    for (const key of piece.keys())
      for (const step of [1, -1, 1000, -1000])
        if (!piece.has(key + step)) put((key + step) % 1000, Math.floor((key + step) / 1000), 'K')
    for (const [key, color] of piece) put(key % 1000, Math.floor(key / 1000), color)
  }

  // While he winds up, the blade is behind his back.
  if (winding) drawSword()
  sprite(lift > 1 ? LEGS.jump : striking || winding ? LEGS.lunge : LEGS.stand, x - 9, top + 18)
  sprite(TORSO, x - 9, top + 13 + bob)
  sprite(HEAD, x - 9 + (striking ? 1 : winding ? -1 : 0), top + bob)

  // The sweep: a white crescent that thins to blue.
  if (f >= -1 && f <= 4) {
    const [from, to] = ARCS[move]
    const tail = Math.min(1, Math.max(0, (f - 0.5) / 4))
    const head = f === -1 ? 0.55 : 1
    for (let s = tail; s <= head; s += 0.012) {
      const a = radians(from + (to - from) * s)
      const width = 6 * Math.sin(Math.PI * Math.min(1, (s - tail) / Math.max(head - tail, 0.01)) * 0.85) * (1 - tail * 0.6)
      for (let w = 0; w < width; w += 0.5) {
        const r = 23 - w
        put(shoulderX + Math.cos(a) * r, shoulderY + Math.sin(a) * r, w < 1.5 ? 'W' : w < 3.5 ? 'I' : 'C')
      }
    }
  }
  if (!winding) drawSword()

  // ------------------------------------------------------------ contact
  if (f >= 0 && f <= 2) {
    const sx = HIT_X + 3
    const sy = move === 'leap' ? GROUND - 18 : GROUND - 5
    for (const [dx, dy] of [[0, -1], [1, 0], [0, 1], [-1, 0]] as const)
      for (let r = f * 2; r < 5 + f * 2; r++) put(sx + dx * r, sy + dy * r, 'W')
    for (const [dx, dy] of [[1, -1], [1, 1], [-1, -1], [-1, 1]] as const)
      for (let r = 1 + f * 2; r < 4 + f * 2; r++) put(sx + dx * r, sy + dy * r, 'G')
  }
  // Dust where the slam lands.
  if (move === 'slam' && f >= 0 && f <= 6)
    for (const side of [-1, 1]) for (let n = 0; n < 3; n++) block(HIT_X + 7 + side * (8 + f * 2 + n * 4), GROUND - 2 - n * (f > 2 ? 1 : 0), f < 4 && n < 2 ? 2 : 1, 'H')
}
