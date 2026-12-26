import { ARCS, GUARD, HEAD, LEGS, SWINGS, TORSO, type Key, type Move } from './bugFight'
import type { Blow, MonsterName } from './duel'
import { MONSTER_ART } from './monsters'
import { ICONS, PALETTE } from './sprites'

/**
 * Draws the fight of one class: the small boy on the left, the monster on the right. Everything is worked out from
 * the act and its frame number, so any frame can be shown on its own.
 */
export const DUEL_W = 104
export const DUEL_H = 44
export const DUEL_FPS = 12
/** `spar`: nobody gets hurt. The blows are played once each, when a review came in. `won`: the monster is gone. */
export type Act = 'spar' | Blow | 'won'
/** `weak`: he can hardly stand. */
export type Scene = { act: Act; frame: number; monster: MonsterName; weak: boolean }

export const LENGTHS: Record<Act, number> = { spar: 104, hurt: 32, hit: 32, kill: 50, won: 72 }
/** Without the smile. */
const SAD = HEAD.map((line) => line.replace('WWWW', 'DDDD'))
const HOME = 17
const GROUND = DUEL_H - 1
const RIGHT = DUEL_W - 5
/** The frame of an attack on which it lands. */
const LANDS = 14
/** Where the two attacks of a round of sparring start. */
const HIS_TURN = 12
const ITS_TURN = 62

const RGB = new Map(Object.entries(PALETTE).map(([key, hex]) => [key, [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)) as [number, number, number]]))
const radians = (degrees: number) => (degrees * Math.PI) / 180
/** 0 before `from`, 1 after `to`, evenly in between. */
const along = (frame: number, from: number, to: number) => Math.min(1, Math.max(0, (frame - from) / (to - from)))
/** Out at `from`..`there`, back again at `leave`..`home`. */
const outAndBack = (frame: number, from: number, there: number, leave: number, home: number) => along(frame, from, there) - along(frame, leave, home)

function swingAt(move: Move, f: number): Omit<Key, 'f'> {
  const keys = SWINGS[move]
  if (f < keys[0]!.f || f > keys.at(-1)!.f) return GUARD
  const i = Math.max(0, keys.filter((key) => key.f <= f).length - 1)
  const a = keys[i]!
  const b = keys[i + 1] ?? a
  const t = b.f === a.f ? 0 : (f - a.f) / (b.f - a.f)
  return { hx: a.hx + (b.hx - a.hx) * t, hy: a.hy + (b.hy - a.hy) * t, angle: a.angle + (b.angle - a.angle) * t }
}

export function drawDuel(image: { data: Uint8ClampedArray }, { act, frame, monster, weak }: Scene) {
  const data = image.data
  data.fill(0)
  const put = (x: number, y: number, key: string) => {
    x = Math.round(x)
    y = Math.round(y)
    const rgb = RGB.get(key)
    if (!rgb || x < 0 || y < 0 || x >= DUEL_W || y >= DUEL_H) return
    const i = (y * DUEL_W + x) * 4
    data[i] = rgb[0]
    data[i + 1] = rgb[1]
    data[i + 2] = rgb[2]
    data[i + 3] = 255
  }
  const block = (x: number, y: number, size: number, key: string) => {
    for (let dy = 0; dy < size; dy++) for (let dx = 0; dx < size; dx++) put(x + dx, y + dy, key)
  }
  /** `white`: the flash of a blow. */
  const sprite = (art: string[], left: number, top: number, white = false, swap?: Record<string, string>) =>
    art.forEach((line, y) => {
      for (let x = 0; x < line.length; x++) if (line[x] !== '.') put(left + x, top + y, white ? 'W' : swap?.[line[x]!] ?? line[x]!)
    })
  const spark = (x: number, y: number, f: number) => {
    if (f < 0 || f > 2) return
    for (const [dx, dy] of [[0, -1], [1, 0], [0, 1], [-1, 0]] as const) for (let r = f * 2; r < 5 + f * 2; r++) put(x + dx * r, y + dy * r, 'W')
    for (const [dx, dy] of [[1, -1], [1, 1], [-1, -1], [-1, 1]] as const) for (let r = 1 + f * 2; r < 4 + f * 2; r++) put(x + dx * r, y + dy * r, 'G')
  }

  const { frames, hover, swap, crumbs } = MONSTER_ART[monster]
  const width = frames[0][0]!.length
  const height = frames[0].length
  const itsHome = RIGHT - width

  // ------------------------------------------------------------ who does what in this frame
  const his = act === 'hit' || act === 'kill' ? frame : act === 'spar' ? frame - HIS_TURN : -1
  const its = act === 'hurt' ? frame : act === 'spar' ? frame - ITS_TURN : -1
  const attacking = his >= 0 && his < 32
  const attacked = its >= 0 && its < 32
  const struck = act === 'hit' || act === 'kill'
  const move: Move = act === 'kill' ? 'slam' : 'slash'
  /** Frames since the blow landed. */
  const f = attacking || struck ? his - LANDS : attacked ? its - LANDS : -99

  // ------------------------------------------------------------ the monster
  let itsX = itsHome
  let itsY = GROUND - height - hover - (hover ? Math.round(Math.sin(frame / 5) * 1.5) : 0)
  if (attacking && struck && f >= 0) itsX += Math.round(5 * outAndBack(f, 0, 2, 8, 14))
  if (attacking && !struck) {
    // It hops out of the sword's way.
    const away = outAndBack(his, LANDS - 4, LANDS - 1, LANDS + 5, LANDS + 11)
    itsX += Math.round(4 * away)
    itsY -= Math.round(7 * Math.sin(Math.PI * along(his, LANDS - 4, LANDS + 6)))
  }
  if (attacked) {
    const reach = itsHome - HOME - 13
    itsX += Math.round(3 * outAndBack(its, 1, 6, 8, 10) - reach * outAndBack(its, 9, LANDS, LANDS + 3, LANDS + 12))
    itsY -= Math.round(5 * Math.sin(Math.PI * along(its, 9, LANDS)))
  }
  const itsArt = frames[Math.floor(frame / (hover ? 2 : 5)) % 2]!
  const dying = act === 'kill' ? f - 4 : -1
  if (act !== 'won' && dying < 0) sprite(itsArt, itsX, itsY, struck && f >= 0 && f <= 1, swap)
  else if (act === 'kill' && dying < 20) {
    // It falls apart, from the top down.
    itsArt.forEach((line, y) => [...line].forEach((key, x) => {
      const random = Math.abs(Math.sin(x * 12.9898 + y * 78.233) * 43758.5453) % 1
      const t = dying - (y / height) * 7 - random * 3
      if (key === '.' || t > 9) return
      if (t <= 0) put(itsX + x, itsY + y, swap?.[key] ?? key)
      else put(itsX + x + (random - 0.3) * t * 2, itsY + y - random * t * 1.6 + 0.16 * t * t, t < 2 ? 'W' : swap?.[key] ?? key)
    }))
  }
  if (struck && f >= 1 && f <= 8)
    for (let n = 0; n < 8; n++) {
      const angle = radians(-10 - n * 23)
      block(itsX + width / 2 + Math.cos(angle) * (4 + f * 2.4), itsY + height / 2 + Math.sin(angle) * (4 + f * 2) + 0.25 * f * f, f < 4 ? 2 : 1, crumbs[n % 2]!)
    }
  // Where it stood: a green check, like the bugs on the home page leave.
  if (act === 'won' || dying >= 18) {
    const check = ICONS.check
    const left = RIGHT - 22
    const top = GROUND - 16 - (act === 'won' ? Math.floor(frame / 12) % 2 : Math.min(3, dying - 18))
    for (const [dx, dy] of [[-1, 0], [1, 0], [0, -1], [0, 1]] as const)
      check.forEach((line, y) => [...line].forEach((pixel, x) => pixel === '#' && put(left + x + dx, top + y + dy, 'K')))
    check.forEach((line, y) => [...line].forEach((pixel, x) => pixel === '#' && put(left + x, top + y, 'L')))
  }

  // ------------------------------------------------------------ the boy
  const cheering = act === 'won' || dying >= 18
  const hurt = act === 'hurt' && f >= 0
  const parry = act === 'spar' && attacked && f >= -5 && f <= 5
  const kneeling = weak && !attacking && !cheering && !parry && !(act === 'hurt' && f < 0)
  let x = HOME
  if (attacking) x += Math.round((itsHome - HOME - 14) * outAndBack(his, 4, LANDS - 1, LANDS + 6, LANDS + 15))
  if (hurt) x -= Math.round(6 * outAndBack(f, 0, 2, 8, 15))
  if (parry && f >= 0) x -= 1
  const winding = attacking && f >= -7 && f <= -2
  const striking = attacking && f >= -1 && f <= 5
  const jump = cheering && Math.floor(frame / 6) % 4 === 0 ? 3 : attacking && move === 'slam' ? Math.round(9 * Math.sin(Math.PI * along(his, LANDS - 8, LANDS))) : 0
  const running = attacking && !winding && !striking && his > 3 && his < LANDS + 15
  const bob = !attacking && !hurt && Math.floor(frame / (weak ? 4 : 7)) % 2 ? 1 : 0
  const drop = kneeling ? 3 : 0
  const top = GROUND - 21 - jump + drop
  const pose: Omit<Key, 'f'> = attacking ? swingAt(move, f)
    : cheering ? { hx: 4, hy: -9, angle: -80 }
      : parry ? { hx: 8, hy: 0, angle: -75 }
        : hurt ? { hx: 6, hy: 1, angle: -20 }
          : kneeling ? { hx: 10, hy: -9, angle: 84 }
            : GUARD
  const shoulderX = x + 1
  const shoulderY = top + 15 + bob
  const handX = shoulderX + pose.hx
  const handY = shoulderY + pose.hy
  const [ux, uy] = [Math.cos(radians(pose.angle)), Math.sin(radians(pose.angle))]
  // Arm and sword, outlined as one piece.
  const piece = new Map<number, string>()
  const add = (px: number, py: number, key: string) => piece.set(Math.round(py) * 1000 + Math.round(px), key)
  for (let s = 0; s <= 1; s += 0.1) for (const [dx, dy] of [[0, 0], [1, 0], [0, 1]] as const) add(shoulderX + pose.hx * s + dx, shoulderY + pose.hy * s + dy, 'O')
  for (let s = 3; s <= 15; s += 0.4) {
    if (handY + uy * s >= GROUND) break
    add(handX + ux * s, handY + uy * s, 'I')
    if (s < 14) add(handX + ux * s - uy, handY + uy * s + ux, 'C')
  }
  for (let s = -2.5; s <= 2.5; s += 0.5) add(handX + ux * 2.5 - uy * s, handY + uy * 2.5 + ux * s, 'G')
  add(handX - ux * 2, handY - uy * 2, 'G')
  for (const [dx, dy] of [[0, 0], [1, 0], [0, 1], [1, 1]] as const) add(handX + dx, handY + dy, 'S')
  const drawSword = () => {
    for (const at of piece.keys()) for (const step of [1, -1, 1000, -1000]) if (!piece.has(at + step)) put((at + step) % 1000, Math.floor((at + step) / 1000), 'K')
    for (const [at, key] of piece) put(at % 1000, Math.floor(at / 1000), key)
  }
  const flash = hurt && f <= 1
  const lean = striking ? 1 : winding || hurt ? -1 : 0
  if (winding) drawSword()
  const legs = jump > 1 ? LEGS.jump : striking || winding || kneeling || hurt ? LEGS.lunge : running && Math.floor(frame / 2) % 2 ? LEGS.jump : LEGS.stand
  sprite(kneeling ? legs.slice(0, 1).concat(legs.slice(2)) : legs, x - 9, kneeling ? GROUND - 2 : top + 18, flash)
  sprite(TORSO, x - 9, top + 13 + bob, flash)
  sprite(hurt || (weak && !cheering) ? SAD : HEAD, x - 9 + lean, top + bob, flash)

  // The sweep of the sword: a white crescent that thins to blue.
  if (attacking && f >= -1 && f <= 4) {
    const [from, to] = ARCS[move]
    const tail = Math.min(1, Math.max(0, (f - 0.5) / 4))
    const head = f === -1 ? 0.55 : 1
    for (let s = tail; s <= head; s += 0.012) {
      const angle = radians(from + (to - from) * s)
      const thick = 6 * Math.sin(Math.PI * Math.min(1, (s - tail) / Math.max(head - tail, 0.01)) * 0.85) * (1 - tail * 0.6)
      for (let w = 0; w < thick; w += 0.5) put(shoulderX + Math.cos(angle) * (23 - w), shoulderY + Math.sin(angle) * (23 - w), w < 1.5 ? 'W' : w < 3.5 ? 'I' : 'C')
    }
  }
  if (!winding) drawSword()

  // ------------------------------------------------------------ contact
  if (struck) spark(itsX + 4, GROUND - 10, f)
  if (act === 'hurt') spark(HOME + 4, GROUND - 12, f)
  if (parry) spark(HOME + 13, GROUND - 14, f)
  if (hurt && f > 2 && f < 17)
    // Stars around his head.
    for (let n = 0; n < 3; n++) {
      const angle = f / 2.2 + (n * Math.PI * 2) / 3
      block(x + Math.cos(angle) * 10, top - 1 + Math.sin(angle) * 2.5, 2, 'G')
    }
  else if (kneeling && frame % 16 < 9) block(x + 9, top + 2 + (frame % 16) / 3, 1 + (frame % 16 > 2 ? 1 : 0), 'C')
}
