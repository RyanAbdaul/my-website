import { GUARD } from './bugFight'
import { ICONS, rows } from './sprites'
import { along, GROUND, outAndBack, radians, random, type BoyLook, type Pose, type Stage } from './stage'

/**
 * The last blow of a class: thirty short films. Each is worked out from its own frame number `f` (12 a second).
 * `lands` is the frame on which the monster is done for, `end` the first frame after the film; the close-up follows.
 */
export type Finisher = { name: string; lands: number; end: number; draw: (s: Stage, f: number) => void }

const UP: Pose = { hx: 8, hy: -8, angle: -86 }
const BACK: Pose = { hx: -9, hy: -4, angle: -155 }
const LOW: Pose = { hx: -5, hy: 4, angle: 150 }
const OUT: Pose = { hx: 9, hy: 0, angle: 4 }
const DOWN: Pose = { hx: 8, hy: 3, angle: 24 }
const SHEATHED: Pose = { hx: 3, hy: 3, angle: 158 }
const POINT: Pose = { hx: 10, hy: -1, angle: 0 }
/** The sword behind his back, for walking. */
const AWAY: Pose = { hx: 1, hy: 2, angle: 168, behind: true }
/** Done: the sword stands on the ground beside him. */
const REST: Pose = { hx: 9, hy: -5, angle: 90 }

const mix = (a: number, b: number, t: number) => a + (b - a) * t
/** Fast first, then slow; and the other way round. */
const out = (t: number) => 1 - (1 - t) ** 3
const into = (t: number) => t * t * t
const alternate = (f: number, every = 2) => Math.floor(f / every) % 2 === 1
const run = (f: number): Pick<BoyLook, 'legs' | 'lean'> => ({ legs: alternate(f) ? 'jump' : 'lunge', lean: 1 })

const DUCK = rows(`
  ......KKKKK.......
  .....KYYGGGK......
  ....KYGGGGGGK.....
  .KKKKGGKKGGGK.....
  KRRRRGGKWGGGK.....
  KMMMMGGGGGGGK...KK
  .KKKKGGGGGGK...KGK
  ....KKGGGGK...KGGK
  ...KYYGGGGKKKKGGGK
  ..KYGGGGGGGGGGGGAK
  .KYGGGGKKKKKKGGGAK
  .KGGGGGGYYYYGKGGAK
  .KGGGGGGGGGGKGGAAK
  .KAGGGGGKKKKGGAAK.
  ..KAAGGGGGGGGAAK..
  ...KKAAAAAAAAKK...
  .....KKKKKKKK.....
`)
const KEYCAP = rows(`
  .KKKKKKKKKKKKKKKKKKKKKKKKK.
  KWWWWWWWWWWWWWWWWWWWWWWWWBK
  KWBBBBBBBBBBBBBBBBBBBBBBBZK
  KWBBKKKKBBBKKKKKBBKKBBBBBZK
  KWBBKKBKKBBKKBBBBBKKBBBBBZK
  KWBBKKBBKKBKKKKBBBKKBBBBBZK
  KWBBKKBBKKBKKKKBBBKKBBBBBZK
  KWBBKKBKKBBKKBBBBBKKBBBBBZK
  KWBBKKKKBBBKKKKKBBKKKKKBBZK
  KWBBBBBBBBBBBBBBBBBBBBBBBZK
  KBZZZZZZZZZZZZZZZZZZZZZZZZK
  K1111111111111111111111111K
  K2222222222222222222222222K
  .KKKKKKKKKKKKKKKKKKKKKKKKK.
`)
const ROCKET = rows(`
  ....KK....
  ...KRRK...
  ..KRRMMK..
  ..KWWWBK..
  .KWWWWBZK.
  .KWWCCBZK.
  .KWWCCBZK.
  .KWWWWBZK.
  .KWWWWBZK.
  KRKWWBZKMK
  KRKWWBZKMK
  KRKKKKKKMK
  .KK2222KK.
`)
const BOMB = rows(`
  ....KKKK..
  ..KK2222K.
  .K2W22222K
  .K2W22222K
  .K2222222K
  .K222222KK
  ..KK222KK.
  ....KKK...
`)
const EGG = rows(`
  ..KKKK..
  .KWWWBK.
  KWWPWWBK
  KWWWWWBK
  KWPWWPBK
  KBWWWBZK
  .KBBZZK.
  ..KKKK..
`)

/** Flames that lick upwards from a line. */
function flames(s: Stage, left: number, width: number, bottom: number, height: number, f: number) {
  for (let x = 0; x < width; x++) {
    const tall = height * (0.45 + 0.55 * Math.abs(Math.sin(x * 0.9 + f * 0.8) * Math.sin(x * 0.37 - f * 0.5))) * Math.sin((Math.PI * (x + 1)) / (width + 1)) ** 0.5
    for (let y = 0; y < tall; y++) s.put(left + x, bottom - y, y < tall * 0.35 ? 'Y' : y < tall * 0.7 ? 'G' : 'R')
  }
}
function lightning(s: Stage, x: number, bottom: number, seed: number) {
  let from = x + (random(seed) - 0.5) * 30
  for (let y = 0; y < bottom; y += 7) {
    const to = y + 7 >= bottom ? x : mix(from, x, 0.45) + (random(seed, y) - 0.5) * 16
    s.line(from, y, to, Math.min(bottom, y + 7), 'C', 5)
    s.line(from, y, to, Math.min(bottom, y + 7), 'W', 2)
    from = to
  }
}
/** The two halves slide apart along a cut that rises to the right. */
function halves(s: Stage, t: number, x: number, slope = -0.5) {
  const above = (px: number, py: number) => py - s.h / 2 < (px - s.w / 2) * slope
  const slide = Math.min(9, t * t * 0.18)
  if (t > 13 && alternate(t, 1)) return
  s.foe({ x: x + slide * 0.9, y: -Math.min(slide * 0.5, 4), only: (px, py, _x, y) => above(px, py) && y < GROUND, shadow: false })
  s.foe({ x: x - slide * 0.2, only: (px, py) => !above(px, py) })
}
const crescents = (s: Stage, x: number, y: number, f: number) => {
  for (let n = 0; n < 3; n++) s.sweep(x, y - 2 + n * 3, f * 95 + n * 120, f * 95 + n * 120 + 130, 1, 15 + n * 3)
}

export const FINISHERS: Finisher[] = [
  {
    name: 'Skyfall', lands: 22, end: 42,
    draw(s, f) {
      const flat = f >= 22
      if (flat) {
        if (f < 34 || alternate(f, 1)) s.foe({ sx: 1.35, sy: 0.22, feet: true, ink: f < 24 ? 'W' : undefined })
      } else s.foe({ x: s.itsHome + (f > 13 && alternate(f, 1) ? 1 : 0) })
      if (f < 7) s.boy({ x: s.home, kneel: f > 1, pose: LOW, legs: 'lunge' })
      else if (f < 11) {
        const t = along(f, 6, 11)
        s.line(s.home, GROUND, mix(s.home, s.cx, t * 0.4), GROUND - t * 60, 'Z', 3)
        s.boy({ x: mix(s.home, s.cx, t * 0.4), y: t * 60, pose: UP, legs: 'jump' })
        s.dust(s.home, f - 7)
      } else if (f < 20) s.shade(s.cx, 3 + (f - 11) * 1.3)
      else {
        const y = f < 22 ? mix(56, s.h, (f - 19) / 3) : f < 27 ? s.h * 0.22 : Math.max(0, s.h * 0.22 + 7 * Math.sin(Math.PI * along(f, 27, 33)) - along(f, 27, 33) * 4)
        const x = s.cx - 4 - along(f, 27, 33) * (s.w / 2 + 6)
        if (f < 22) for (const dx of [-6, 0, 6]) s.line(x + dx, 0, x + dx, GROUND - y - 18, 'Z')
        s.boy({ x, y, pose: f < 34 ? { hx: 5, hy: 5, angle: 80 } : GUARD, reach: f < 27 ? 9 : 15, legs: f < 33 ? 'lunge' : 'stand' })
      }
      s.dust(s.cx, f - 22, 1.7)
      s.burst(s.cx, GROUND - 3, f - 22, ['F', 'O', ...s.crumbs], 18, 3.4)
      if (f === 22) s.impact()
      s.quake(f - 22, 4)
    },
  },
  {
    name: 'One cut', lands: 27, end: 45,
    draw(s, f) {
      // The camera follows him past it.
      const x = f < 12 ? s.itsHome : Math.round(s.W / 2 - s.w / 2 - 9)
      const past = f < 12 ? s.W + 20 : x + s.w + 17
      if (f >= 11) s.dim(0.55)
      if (f < 27) s.foe({ x })
      else halves(s, f - 27, x)
      if (f < 11) s.boy({ x: s.home, pose: SHEATHED, legs: 'lunge', lean: 1, behind: true })
      else if (f < 13) {
        s.rect(f === 11 ? s.home : 0, GROUND - 12, past, f === 11 ? 5 : 2, 'W')
        s.rect(f === 11 ? s.home + 6 : 0, GROUND - 13, past - 12, 1, 'C')
      }
      if (f >= 12) s.boy({ x: past, pose: f < 24 ? OUT : SHEATHED, legs: 'lunge', behind: f >= 24 })
      if (f >= 27) s.stroke(x - 8, s.cy + s.w * 0.25 + 4, x + s.w + 8, s.cy - s.w * 0.25 - 4, f - 27, 'C')
      if (f === 27) s.impact()
    },
  },
  {
    name: 'Three dashes', lands: 22, end: 38,
    draw(s, f) {
      const cuts = [[6, -1, 0.8], [11, 1, 0.8], [16, -1, 0]] as const
      if (f < 22) s.foe({ x: s.itsHome + (f > 6 && f % 5 === 1 ? 2 : 0), ink: [6, 11, 16].includes(f) ? 'W' : undefined })
      else s.crumble(f - 22)
      if (f > 3 && f < 19) s.rush(f, '#4a2c93')
      for (const [at, way, lift] of cuts) {
        const r = s.w / 2 + 14
        s.stroke(s.cx - r * way, s.cy + r * 0.55 * lift, s.cx + r * way, s.cy - r * 0.55 * lift, f - at)
      }
      if (f < 5) s.boy({ x: s.home, pose: BACK, legs: 'lunge', lean: -1 })
      else if (f >= 18) s.boy({ x: s.home + 4, pose: f < 22 ? OUT : REST, legs: f < 22 ? 'lunge' : 'stand' })
      else {
        const at = ((f - 6) % 5) / 5
        const left = f < 11 || f >= 16
        if (at > 0.3) s.boy({ x: left ? s.W - 8 : s.itsHome - 12, y: 4, pose: OUT, legs: 'jump', flip: left, ink: at < 0.5 ? 'P' : undefined })
      }
      s.burst(s.cx, s.cy, f - 22, ['W', ...s.crumbs])
      s.quake(f - 22, 2)
    },
  },
  {
    name: 'Meteor', lands: 21, end: 43,
    draw(s, f) {
      if (f >= 5 && f < 21) s.dim(0.7)
      if (f < 21) s.foe({ x: s.itsHome + (f > 11 && alternate(f, 1) ? 1 : 0) })
      else if (f < 25) s.foe({ ink: 'K', sy: 0.7, feet: true })
      s.boy({ x: s.home, pose: f < 4 ? GUARD : f < 19 ? { ...UP, angle: -86 + (alternate(f, 1) ? 4 : 0) } : DOWN, legs: f > 18 && f < 27 ? 'lunge' : 'stand', lean: f >= 21 && f < 25 ? -1 : 0 })
      if (f >= 4 && f < 9) s.spark(s.home + 4, GROUND - 32, (f - 4) % 3)
      if (f >= 10 && f < 21) {
        const t = along(f, 10, 21) ** 1.6
        const [x, y] = [mix(s.cx - 46, s.cx, t), mix(-22, GROUND - 7, t)]
        for (let n = 9; n > 0; n--) s.disc(x - n * 3.4, y - n * 4 + Math.sin(f + n), 9 - n * 0.8, n > 6 ? 'M' : n > 3 ? 'R' : 'G')
        s.disc(x, y, 9, 'K')
        s.disc(x, y, 8, 'T')
        s.disc(x - 2, y - 2, 5, 'X')
        s.disc(x + 3, y + 1, 2, 'K')
        s.disc(x - 3, y + 3, 1.5, 'K')
      }
      s.boom(s.cx, GROUND - 8, f - 21, 19)
      s.dust(s.cx, f - 23, 2)
      s.burst(s.cx, GROUND - 6, f - 22, ['T', 'X', 'G'], 20, 4)
      s.quake(f - 21, 5)
    },
  },
  {
    name: 'Lightning', lands: 20, end: 41,
    draw(s, f) {
      const hit = (f >= 14 && f < 17) || (f >= 20 && f < 24)
      s.dim(hit ? 0.8 : f > 3 && f < 28 ? 0.45 : 1)
      if (f > 3 && f < 28) for (let n = 0; n < 9; n++) s.disc((n * s.W) / 8, 1 + (n % 3) * 2, 8, n % 2 ? '#2d2745' : '#3b3459')
      if (f < 26) s.foe({ ink: hit ? (alternate(f, 1) ? 'W' : 'N') : f > 16 ? '2' : undefined })
      else s.crumble(f - 26, { ink: '#3b3f52' })
      s.boy({ x: s.home, pose: f < 4 ? GUARD : f < 24 ? UP : GUARD, blade: hit || (f > 9 && alternate(f, 1)) ? ['W', 'Y'] : ['I', 'C'] })
      if (hit) {
        lightning(s, s.cx, GROUND, f)
        if (f >= 20) lightning(s, s.cx + 5, GROUND, f + 40)
        s.spark(s.cx, GROUND - 6, f % 3)
      }
      if (f >= 24 && f < 38) for (let n = 0; n < 4; n++) s.disc(s.cx - 6 + n * 4, GROUND - 6 - ((f * 1.5 + n * 5) % 20), 1.5, '2')
      if (f === 14 || f === 20) s.impact()
      s.quake(f - 20, 3)
    },
  },
  {
    name: 'Boomerang sword', lands: 13, end: 36,
    draw(s, f) {
      if (f < 13) s.foe()
      else {
        const t = f - 13
        // The top half spins away, the lower half hasn't noticed yet.
        s.foe({ only: (_px, py) => py >= s.h / 2, x: s.itsHome + (t > 6 && alternate(t, 1) ? 1 : 0), y: t > 14 ? -((t - 14) ** 2) : 0 })
        s.foe({ only: (_px, py, _x, y) => py < s.h / 2 && y < GROUND, x: s.itsHome + t * 1.6, y: t * 3.2 - 0.17 * t * t, turn: t * 24, shadow: false })
      }
      const away = f >= 7 && f < 26
      s.boy({ x: s.home, pose: f < 5 ? GUARD : f < 7 ? BACK : f < 12 ? OUT : f < 26 ? { hx: 8, hy: -7, angle: 0 } : UP, sword: !away, legs: f >= 5 && f < 12 ? 'lunge' : 'stand', lean: f >= 5 && f < 7 ? -1 : 0 })
      if (away) {
        const t = along(f, 7, 26)
        const x = s.home + 10 + (s.W - s.home + 6) * Math.sin(Math.PI * t)
        const y = t < 0.5 ? s.cy : mix(s.cy, GROUND - 22, (t - 0.5) * 2) - 12 * Math.sin(Math.PI * (t - 0.5) * 2)
        const a = f * 100
        const [dx, dy] = [Math.cos(radians(a)) * 8, Math.sin(radians(a)) * 8]
        s.sweep(x, y, a - 130, a, 1, 10)
        s.line(x - dx, y - dy, x + dx, y + dy, 'K', 4)
        s.line(x - dx, y - dy, x + dx, y + dy, 'I', 2)
        s.disc(x - dx, y - dy, 1.5, 'G')
      }
      s.spark(s.cx, s.cy, f - 13)
      s.spark(s.home + 8, GROUND - 24, f - 26)
      s.burst(s.cx, s.cy, f - 13, s.crumbs, 10)
    },
  },
  {
    name: 'Whirlwind', lands: 22, end: 38,
    draw(s, f) {
      const x = f < 6 ? s.home : mix(s.home, s.cx, out(along(f, 6, 13)))
      const t = f - 13
      if (t < 0) s.foe()
      else if (f < 32) s.foe({ y: t * 1.1 + Math.max(0, f - 22) ** 2, turn: t * 40, x: s.itsHome + Math.sin(t * 1.4) * 7, shadow: false })
      if (f < 6) s.boy({ x, pose: BACK, legs: 'lunge', lean: -1 })
      else if (f < 29) {
        if (f < 27) crescents(s, x, GROUND - 14, f)
        s.boy({ x, pose: OUT, flip: alternate(f, 1), legs: 'stand' })
        if (f < 27) {
          s.sweep(x, GROUND - 8, f * 95, f * 95 + 150, 1, 17)
          for (let n = 0; n < 10; n++) {
            const up = (n * 5 + f * 3) % 44
            s.rect(x + Math.sin(f * 1.3 + n) * (8 + up * 0.35) - 3, GROUND - up, 6, 1, n % 2 ? 'I' : 'Z')
          }
        }
        s.dust(x, f % 6)
      } else s.boy({ x, pose: f < 32 ? OUT : REST, sad: f < 32, bob: alternate(f) ? 1 : 0 })
      if (f >= 32) s.spark(s.cx + 6, 6, f - 32)
    },
  },
  {
    name: 'Giant sword', lands: 24, end: 42,
    draw(s, f) {
      const grow = along(f, 5, 15)
      const fall = into(along(f, 18, 24))
      const angle = f < 18 ? -96 - along(f, 15, 18) * 12 : mix(-108, 4, fall)
      if (f < 24) s.foe({ x: s.itsHome + (f > 9 && alternate(f, 1) ? 1 : 0) })
      else if (f < 38) s.foe({ sy: Math.max(0.12, 1 - (f - 23) * 0.4), sx: 1.4, feet: true, ink: f < 26 ? 'W' : undefined })
      const pose = { hx: 8, hy: -8 + fall * 10, angle }
      const giant = f >= 5 && f < 35
      const { shoulderX, shoulderY } = s.boy({ x: s.home, pose, sword: !giant, legs: f > 9 && f < 34 ? 'lunge' : 'stand', lean: f > 17 && f < 34 ? 1 : 0 })
      if (giant) {
        const length = mix(15, 92, f < 30 ? grow : 1 - along(f, 30, 35))
        const thick = mix(2, 13, f < 30 ? grow : 1 - along(f, 30, 35))
        const [ux, uy] = [Math.cos(radians(angle)), Math.sin(radians(angle))]
        const [x, y] = [shoulderX + pose.hx, shoulderY + pose.hy]
        for (const [grown, key] of [[2, 'K'], [0, 'C']] as const) s.line(x + ux * 4, y + uy * 4, x + ux * length, y + uy * length, key, Math.round(thick + grown))
        s.line(x + ux * 4 + uy * thick * 0.25, y + uy * 4 - ux * thick * 0.25, x + ux * length + uy * thick * 0.25, y + uy * length - ux * thick * 0.25, 'I', Math.max(1, Math.round(thick / 2)))
        s.line(x - uy * thick * 0.7 + ux * 3, y + ux * thick * 0.7 + uy * 3, x + uy * thick * 0.7 + ux * 3, y - ux * thick * 0.7 + uy * 3, 'G', 3)
        if (f >= 20 && f < 25) s.sweep(x, y, -108, angle, 0, 84)
      }
      s.dust(s.cx, f - 24, 2)
      s.burst(s.cx, GROUND - 3, f - 24, ['F', 'O', 'W'], 20, 4)
      if (f === 24) s.impact()
      s.quake(f - 24, 5)
    },
  },
  {
    name: 'To the stars', lands: 13, end: 37,
    draw(s, f) {
      const t = along(f, 13, 26)
      if (f < 13) s.foe()
      else if (f < 26) s.foe({ x: s.itsHome - t * (s.cx - s.W * 0.62), y: out(t) * (GROUND - 10) - 2, sx: 1 - t * 0.92, sy: 1 - t * 0.92, turn: f * 50, ink: f < 15 ? 'W' : undefined, shadow: false })
      const near = s.near
      const x = f < 9 ? mix(s.home, near, along(f, 2, 8)) : near
      s.boy({ x, y: f >= 13 && f < 21 ? 9 * Math.sin((Math.PI * (f - 13)) / 8) : 0, pose: f < 8 ? GUARD : f < 12 ? LOW : f < 21 ? UP : f < 28 ? GUARD : REST, kneel: f >= 9 && f < 12, ...(f > 2 && f < 8 ? run(f) : { legs: f >= 12 && f < 21 ? 'jump' : 'stand' }) })
      s.sweep(near + 1, GROUND - 14, 100, -80, f - 12, 25)
      s.spark(s.cx, s.cy, f - 13)
      const [sx, sy] = [s.W * 0.62, 9]
      if (f >= 26 && f < 35) {
        const r = f < 29 ? (f - 25) * 2.6 : 35 - f
        s.line(sx - r, sy, sx + r, sy, 'W')
        s.line(sx, sy - r, sx, sy + r, 'W')
        s.disc(sx, sy, r / 3, 'Y')
      }
      s.quake(f - 13, 3)
    },
  },
  {
    name: 'Fire sword', lands: 18, end: 42,
    draw(s, f) {
      if (f > 3) s.dim(0.7)
      const t = f - 18
      const gone = along(t, 5, 19)
      if (t < 0) s.foe()
      else if (gone < 1) {
        s.foe({ ink: t < 2 ? 'W' : 'K', only: (px, py) => py / s.h > gone + random(px, py) * 0.18 - 0.1 })
        flames(s, s.itsHome - 3, s.w + 6, GROUND - 1, (s.h + 9) * (1 - gone * 0.7), f)
      }
      const x = f < 13 ? s.home : mix(s.home, s.near, out(along(f, 13, 17)))
      const hot = f > 4 && f < 34
      const pose = f < 13 ? UP : f < 17 ? BACK : f < 24 ? DOWN : GUARD
      const { shoulderX, shoulderY } = s.boy({ x, pose, blade: hot ? ['Y', 'G'] : undefined, legs: f >= 13 && f < 25 ? 'lunge' : 'stand' })
      if (hot) {
        const [ux, uy] = [Math.cos(radians(pose.angle)), Math.sin(radians(pose.angle))]
        for (let n = 4; n < 17; n += 1.5) s.disc(shoulderX + pose.hx + ux * n + Math.sin(f + n) * 1.2 + 1, shoulderY + pose.hy + uy * n - 1 - random(n, f) * 3, 1, random(f, n) > 0.5 ? 'R' : 'G')
      }
      s.sweep(shoulderX, shoulderY, -140, 30, t + 1, 25, ['Y', 'G', 'R'])
      for (let n = 0; n < 8; n++) if (t > 2 && t < 21) s.put(s.itsHome + random(n, 1) * s.w, GROUND - s.h - ((t * 2 + n * 6) % 22) + 6, n % 2 ? 'G' : 'R')
      s.quake(t, 2)
    },
  },
  {
    name: 'Ice', lands: 28, end: 43,
    draw(s, f) {
      const ice = along(f, 8, 16)
      if (f < 28) {
        const [left, right, tall] = [s.itsHome - 3, s.itsHome + s.w + 2, (s.h + s.float + 5) * ice]
        if (ice > 0) s.rect(left, GROUND - tall, right - left + 1, tall, '#2f7fe0')
        s.foe({ cold: ice > 0.6 })
        for (let y = 0; y < tall; y++) for (let x = left; x <= right; x++) {
          const edge = x === left || x === right || y > tall - 1
          if (edge || (x + y * 2) % 19 < 2) s.put(x, GROUND - 1 - y, edge ? 'I' : 'W')
        }
      } else {
        const t = f - 28
        if (t < 13) for (let n = 0; n < 30; n++) {
          const [x, y] = [s.itsHome + random(n, 1) * s.w, GROUND - random(n, 2) * (s.h + 4)]
          const [X, Y] = [x + (x - s.cx) * 0.22 * t + t * 0.8, Math.min(GROUND - 1, y - (2 + random(n, 3) * 2) * t + 0.3 * t * t)]
          s.line(X, Y, X + 2 - (n % 3), Y - 3, n % 3 ? 'I' : 'W', n % 4 ? 1 : 2)
        }
      }
      if (f >= 5 && f < 17) for (let n = 0; n < 22; n++) {
        const t = ((n * 7 + f * 9) % 60) / 60
        s.put(mix(s.home + 12, s.itsHome + s.w, t), GROUND - 14 + (random(n) - 0.5) * (6 + t * 26), n % 3 ? 'I' : 'W')
      }
      // A small tap is enough.
      const x = f < 18 ? s.home : f < 25 ? mix(s.home, s.near, along(f, 18, 24)) : s.near
      s.boy({ x, pose: f < 5 ? GUARD : f < 17 ? POINT : f < 26 ? GUARD : f < 31 ? { hx: 7, hy: 0, angle: 0 } : REST, blade: ['W', 'I'], legs: f >= 18 && f < 24 && alternate(f) ? 'jump' : 'stand' })
      s.spark(s.itsHome - 2, GROUND - 9, f - 28)
      s.quake(f - 28, 2)
    },
  },
  {
    name: 'Beam', lands: 19, end: 41,
    draw(s, f) {
      if (f > 3 && f < 36) s.dim(0.55)
      const t = f - 17
      if (t < 1) s.foe()
      else if (f < 32) s.eachPixel((px, py, key, chance) => {
        const gone = f - 19 - px / 4 - chance * 7
        return gone > 0 ? [s.itsHome + px + gone * gone * 1.5, s.itsTop + py + (chance - 0.5) * gone, 'W'] : [s.itsHome + px, s.itsTop + py, alternate(f, 1) ? 'N' : key]
      })
      const firing = f >= 17 && f < 33
      const { shoulderX, shoulderY } = s.boy({ x: s.home - (firing ? 1 + (f % 2) : 0), pose: f < 4 ? GUARD : f < 17 ? { hx: -7, hy: 3, angle: 0 } : f < 34 ? POINT : REST, sword: f < 4 || f >= 34, legs: f > 3 && f < 34 ? 'lunge' : 'stand', lean: firing ? 1 : 0 })
      if (f >= 4 && f < 17) {
        const [x, y] = [shoulderX - 8, shoulderY + 4]
        for (let n = 0; n < 8; n++) {
          const away = 18 - ((f * 2 + n * 5) % 18)
          s.put(x + Math.cos(n * 2.4) * away, y + Math.sin(n * 2.4) * away, 'I')
        }
        s.disc(x, y, 1 + (f - 4) * 0.4, 'C')
        s.disc(x, y, (f - 4) * 0.28, 'W')
      }
      if (firing) {
        const thick = f < 19 ? 4 : f < 29 ? 8 + (f % 2) : (33 - f) * 1.8
        const y = Math.min(shoulderY, GROUND - 10)
        const reach = f === 17 ? 40 : s.W
        s.rect(shoulderX + 13, y - thick, reach, thick * 2, 'U')
        s.rect(shoulderX + 12, y - thick * 0.72, reach, thick * 1.44, 'C')
        s.rect(shoulderX + 11, y - thick * 0.45, reach, thick * 0.9, 'W')
        s.disc(shoulderX + 13, y, thick, 'C')
        s.disc(shoulderX + 13, y, thick * 0.7, 'W')
        for (let n = 0; n < 8; n++) s.rect(shoulderX + 14 + ((n * 23 + f * 17) % s.W), y - thick - 2 + (n % 5) * (thick / 2), 5, 1, 'I')
      }
      if (f >= 17 && f < 30) s.shake(f % 2 ? 1 : -1, 0)
    },
  },
  {
    name: 'Black hole', lands: 28, end: 42,
    draw(s, f) {
      if (f > 4 && f < 36) s.dim(0.7)
      const [x, y] = [s.cx, 17]
      const open = f < 28 ? out(along(f, 6, 13)) : 1 - along(f, 30, 35)
      const t = into(along(f, 13, 28))
      if (open > 0) {
        for (let n = 0; n < 46; n++) {
          const away = ((n * 3.7 - f * 2) % 32 + 32) % 32
          const angle = n * 2.4 + f * 0.25 + (32 - away) * 0.12
          s.put(x + Math.cos(angle) * away * open * 1.3, y + Math.sin(angle) * away * open * 0.75, n % 3 ? 'P' : 'F')
        }
        s.disc(x, y, 11 * open + 2, 'O')
        s.disc(x, y, 11 * open + 1, 'G')
        s.disc(x, y, 11 * open, 'K')
      }
      if (f < 28) s.foe({ y: mix(0, GROUND - 17 - s.h / 2, t) + (f > 9 ? Math.abs(Math.sin(f)) * 2 : 0), turn: t * 540, sx: 1 - t, sy: 1 + t * 0.6 - t * t * 1.5, shadow: f < 20, x: s.itsHome + (f > 9 && alternate(f, 1) ? 1 : 0) })
      s.boy({ x: s.home + (f > 12 && f < 28 ? 1 : 0), pose: f < 4 ? GUARD : f < 29 ? { hx: 8, hy: -7, angle: -50 } : REST, blade: f > 4 && f < 29 ? ['F', 'P'] : undefined, lean: f > 12 && f < 28 ? 1 : 0 })
      if (f >= 35) s.spark(x, y, f - 35)
    },
  },
  {
    name: 'Backspace', lands: 32, end: 41,
    draw(s, f) {
      // Piece by piece, from the right.
      const presses = Math.min(11, Math.max(0, Math.floor((f - 9) / 2)))
      const left = f >= 32 ? 0 : Math.round(s.w * (1 - presses / 11))
      s.foe({ only: (px) => px < left, x: s.itsHome + (presses && alternate(f, 1) ? 1 : 0) })
      if (f > 4 && f < 38 && (f < 9 || f % 4 < 3)) s.rect(s.itsHome + left + 1, GROUND - 20, 2, 20, 'G')
      const press = f >= 9 && f < 33 && !alternate(f, 1)
      // The key he is hammering on.
      if (f > 3) {
        const top = GROUND - 7 + (press ? 2 : 0)
        s.rect(s.home + 9, top - 1, 17, GROUND - top + 1, 'K')
        s.rect(s.home + 10, top, 15, GROUND - top, '1')
        s.rect(s.home + 10, top, 15, 4, 'W')
        s.line(s.home + 13, top + 2, s.home + 21, top + 2, 'R')
        s.line(s.home + 13, top + 2, s.home + 15, top, 'R')
        s.line(s.home + 13, top + 2, s.home + 15, top + 4, 'R')
      }
      s.boy({ x: s.home, pose: f < 4 || f > 35 ? GUARD : { hx: 9, hy: press ? 2 : -3, angle: 0 }, sword: f < 4 || f > 35, lean: press ? 1 : 0 })
      if (f >= 11 && f < 33 && press) for (let n = 0; n < 4; n++) s.put(s.itsHome + left + 5 + n * 2, GROUND - 4 - random(n, f) * s.h, s.crumbs[n % 2]!)
    },
  },
  {
    name: 'Delete key', lands: 20, end: 41,
    draw(s, f) {
      const under = f >= 20
      const top = f < 13 ? -20 : under ? GROUND - 14 - Math.round(3 * Math.sin(Math.PI * along(f, 22, 26))) : mix(-14, GROUND - 14, into(along(f, 12, 20)))
      if (!under) {
        if (f > 6) s.shade(s.cx, (f - 6) * 1.1)
        s.foe({ sy: f > 17 ? 0.85 : 1, feet: true })
      } else s.burst(s.cx, GROUND - 2, f - 20, s.crumbs, 16, 3.6)
      if (f >= 12) s.sprite(KEYCAP, s.cx - 13, Math.round(top))
      if (f >= 12 && !under) for (const dx of [-10, 0, 10]) s.line(s.cx + dx, 0, s.cx + dx, top - 3, 'Z')
      s.boy({ x: s.home, pose: f < 4 ? GUARD : f < 18 ? { hx: 8, hy: -7, angle: -60 } : f < 27 ? { hx: 8, hy: 3, angle: 40 } : REST, legs: f >= 18 && f < 27 ? 'lunge' : 'stand' })
      s.dust(s.cx, f - 20, 1.8)
      s.quake(f - 20, 4)
    },
  },
  {
    name: 'Four of him', lands: 24, end: 42,
    draw(s, f) {
      const t = f - 24
      if (t < 0) s.foe({ x: s.itsHome + (f > 13 && alternate(f, 1) ? 1 : 0), ink: f > 13 && f % 3 === 0 ? 'W' : undefined })
      else s.crumble(t)
      const spread = out(along(f, 4, 9))
      const back = along(f, 26, 31)
      const jumps = [0, 14, 17, 20]
      for (let n = 3; n >= 0; n--) {
        if (n && (f < 4 || f >= 31)) continue
        const x0 = s.home + (n ? [0, -9, 9, 18][n]! * spread * (1 - back) : 0)
        const jump = n ? along(f, jumps[n]! - 4, jumps[n]!) - along(f, jumps[n]! + 2, jumps[n]! + 6) : along(f, 20, 24) - along(f, 28, 34)
        const at = n ? jumps[n]! : 24
        const x = mix(x0, s.near + (n === 2 ? s.w + 24 : 0), jump)
        const y = 14 * Math.sin(Math.PI * Math.min(1, jump)) + (n === 3 ? jump * 12 : 0)
        s.boy({ x, y, flip: n === 2 && jump > 0.5, pose: f >= at - 3 && f < at ? BACK : f >= at && f < at + 4 ? DOWN : GUARD, legs: jump > 0 ? 'jump' : 'stand', ink: n && (f + n) % 3 === 0 ? 'F' : undefined, blade: n ? ['Z', 'P'] : undefined })
        if (f >= at) s.stroke(s.cx - 20, s.cy + [-12, 10, -12, 0][n]!, s.cx + 20, s.cy + [12, -10, -2, 2][n]!, f - at, n ? 'F' : 'I')
      }
      if (f === 24) s.impact()
      s.quake(t, 3)
    },
  },
  {
    name: 'On the glass', lands: 21, end: 47,
    draw(s, f) {
      // Out of the picture, and against the screen of whoever is watching.
      const x = f < 9 ? mix(s.home, s.near, along(f, 1, 7)) : s.near
      if (f < 13) s.foe()
      s.boy({ x, pose: f < 7 ? GUARD : f < 12 ? { hx: -8, hy: 2, angle: 165 } : f < 18 ? { hx: 8, hy: -5, angle: -50 } : REST, ...(f < 7 ? run(f) : { legs: f < 18 ? 'lunge' : 'stand' }), lean: f >= 9 && f < 12 ? -1 : 0 })
      s.sweep(x + 1, GROUND - 14, 150, -50, f - 12, 25)
      if (f >= 13 && f < 21) {
        const t = along(f, 13, 21)
        s.foe({ x: mix(s.itsHome, s.W / 2 - s.w / 2, t), y: mix(0, GROUND - 30 - s.h / 2, t) + 18 * Math.sin(Math.PI * t), sx: 0.7 + t * 2, sy: 0.7 + t * 2, turn: t * 700, shadow: false })
      } else if (f >= 21) {
        const slip = Math.max(0, f - 27) ** 1.6 * 0.55
        s.foe({ x: s.W / 2 - s.w / 2, y: GROUND - 30 - s.h / 2 - slip, sx: 3.1, sy: 2.5, turn: 12, shadow: false })
        if (f < 34) for (let n = 0; n < 7; n++) {
          const a = n * 0.9 + 0.3
          const [mx, my] = [s.W / 2, 30]
          s.line(mx + Math.cos(a) * 22, my + Math.sin(a) * 16, mx + Math.cos(a + 0.12) * 50, my + Math.sin(a + 0.12) * 34, 'W')
          s.line(mx + Math.cos(a) * 34, my + Math.sin(a) * 25, mx + Math.cos(a + 0.9) * 34, my + Math.sin(a + 0.9) * 25, 'I')
        }
      }
      s.spark(s.cx, s.cy, f - 13)
      s.quake(f - 21, 5)
    },
  },
  {
    name: 'Rain of swords', lands: 27, end: 43,
    draw(s, f) {
      if (f > 3) s.dim(0.65)
      if (f < 31) s.foe({ x: s.itsHome + (f > 13 && f < 28 && alternate(f, 1) ? 1 : 0), ink: f === 27 ? 'W' : undefined })
      else s.crumble(f - 31)
      const count = 11
      for (let n = 0; n < count; n++) {
        const at = n === count - 1 ? 27 : 12 + n * 1.3
        const x = n === count - 1 ? s.cx : s.itsHome - 6 + ((n * 7) % 11) * ((s.w + 12) / 10)
        const big = n === count - 1 ? 2 : 1
        const wait = f < at - 3
        if (f < 5 + n * 0.5 || (f > 33 && (f + n) % 2) || f > 39) continue
        const tip = wait ? 13 + (n % 3) * 3 : mix(12, GROUND + 1 - (n % 3), into(along(f, at - 3, at)))
        s.rect(x - big, tip - 14 * big, big * 2 + 1, 14 * big, 'K')
        s.rect(x - big + 1, tip - 13 * big, big, 12 * big, 'I')
        if (big > 1) s.rect(x, tip - 26, 1, 24, 'C')
        s.rect(x - 2 * big, tip - 14 * big, 4 * big + 1, big, 'G')
        s.rect(x - big + 1, tip - 17 * big, big, 3 * big, 'A')
        if (f >= at) s.spark(x, GROUND - 2, Math.floor(f - at))
      }
      s.boy({ x: s.home, pose: f < 4 ? GUARD : f < 11 ? { hx: 8, hy: -8, angle: 0 } : f < 31 ? { hx: 9, hy: 2, angle: 0 } : REST, sword: f < 4 || f >= 31 })
      s.quake(f - 27, 4)
      if (f > 12 && f < 27 && f % 3 === 0) s.shake(1)
    },
  },
  {
    name: 'Spikes', lands: 19, end: 40,
    draw(s, f) {
      const t = f - 19
      const lift = t < 0 ? 0 : 13 * out(along(t, 0, 3))
      if (f < 32) s.foe({ y: lift, ink: t === 0 || t === 1 ? 'W' : undefined, turn: t > 0 ? -12 : 0, shadow: t < 0 })
      else s.crumble(f - 32, { y: lift })
      const stab = f >= 8 && f < 30
      s.boy({ x: s.home, y: f >= 4 && f < 8 ? 7 * Math.sin(((f - 3) / 5) * Math.PI) : 0, pose: f < 4 ? GUARD : f < 8 ? { hx: 5, hy: -8, angle: 80 } : stab ? { hx: 7, hy: 0, angle: 85 } : GUARD, reach: stab ? 7 : 15, kneel: stab, legs: f >= 4 && f < 8 ? 'jump' : undefined })
      const last = 7
      for (let n = 0; n <= last; n++) {
        const at = 9 + n * 1.45
        if (f < at) continue
        const big = n === last
        const x = mix(s.home + 18, s.cx, n / last)
        const full = big ? 17 : 5 + n
        const tall = full * out(along(f, at, at + 2)) * (1 - along(f, 31 + n * 0.5, 36))
        const half = big ? 6 : 2.5
        for (let y = 0; y < tall; y++) {
          const wide = half * (1 - y / full)
          for (let dx = -Math.ceil(wide) - 1; dx <= wide + 1; dx++) s.put(x + dx + y * 0.15, GROUND - 1 - y, Math.abs(dx) > wide ? 'K' : dx < -wide / 3 ? 'Z' : dx < wide / 3 ? 'P' : 'O')
        }
      }
      s.dust(s.home + 10, f - 8, 0.8)
      s.burst(s.cx, GROUND - 6, t, ['F', 'P', 'W'], 12)
      s.quake(t, 3)
    },
  },
  {
    name: 'A flick', lands: 23, end: 41,
    draw(s, f) {
      const x = mix(s.home, s.itsHome - 12, along(f, 2, 12))
      if (f < 23) s.foe()
      else if (f < 26) {
        s.rect(s.itsHome, s.itsTop + 2, s.W, s.h - 3, s.crumbs[0])
        s.rect(s.itsHome - 6, s.itsTop + s.h / 2 - 1, s.W, 3, 'W')
        s.foe({ x: s.itsHome + (f - 22) * 18, sx: 2, sy: 0.6, shadow: false })
      }
      s.boy({ x, sword: false, pose: f < 13 ? { hx: 2, hy: 6, angle: 0 } : f < 23 ? { hx: 9, hy: -2, angle: 0 } : f < 30 ? { hx: 11, hy: -2, angle: 0 } : { hx: 3, hy: 5, angle: 0 }, legs: f < 12 && alternate(f, 3) ? 'jump' : 'stand', bob: f > 13 && f < 22 ? 0 : alternate(f, 5) ? 1 : 0 })
      // Everything holds its breath.
      if (f >= 15 && f < 23) {
        s.dim(0.6)
        s.boy({ x, sword: false, pose: { hx: 9, hy: -2, angle: 0 } })
        s.foe()
        s.zoom(1 + along(f, 15, 20) * 0.8, s.itsHome, GROUND - 14)
      }
      if (f >= 23 && f < 30) {
        s.rush(f, 'Z', 1)
        s.dust(s.itsHome + 4, f - 23, 1.6)
      }
      s.spark(s.itsHome - 1, GROUND - 9, f - 23)
      if (f >= 27 && f < 34) s.boom(s.W - 2, 26, f - 27, 9)
      s.quake(f - 23, 5)
    },
  },
  {
    name: 'He doesn\'t look back', lands: 26, end: 50,
    draw(s, f) {
      const t = f - 26
      if (t < 0) {
        s.foe({ x: s.itsHome + (f > 20 && alternate(f, 1) ? 1 : 0) })
        if (f > 9) s.line(s.itsHome - 1, s.cy + 4, s.itsHome + (s.w + 1) * along(f, 9, 11), s.cy + 4 - 7 * along(f, 9, 11), f > 20 && alternate(f, 1) ? 'Y' : 'W')
      } else {
        s.recolor((r, g, b) => [Math.min(255, r * 1.5 + 50), g * 1.15 + 14, b * 0.8])
        s.boom(s.cx, GROUND - 10, t, 22)
        s.boom(s.cx - 12, GROUND - 7, t - 3, 13)
        s.boom(s.cx + 10, GROUND - 16, t - 5, 14)
        s.burst(s.cx, GROUND - 8, t, [...s.crumbs, 'G', '2'], 22, 4.4)
      }
      s.sweep(s.near + 1, GROUND - 14, -130, 20, f - 7, 23)
      const walk = f >= 14
      const x = f < 7 ? mix(s.home, s.near, along(f, 1, 6)) : f < 14 ? s.near : mix(s.near, s.home - 4, along(f, 14, 44))
      s.boy({ x, flip: walk, pose: f < 5 ? BACK : f < 11 ? DOWN : walk ? AWAY : GUARD, legs: walk ? (alternate(f, 3) ? 'jump' : 'stand') : f < 11 ? 'lunge' : 'stand', bob: walk && alternate(f, 3) ? 1 : 0, ink: t >= 0 && t < 2 ? 'K' : undefined })
      s.quake(t, 4)
    },
  },
  {
    name: 'Rubber duck', lands: 21, end: 43,
    draw(s, f) {
      const under = f >= 21
      if (!under) {
        s.shade(s.cx, Math.max(0, f - 5) * 1.3)
        s.foe({ sy: f > 18 ? 0.8 : 1, feet: true })
      }
      const bounce = under ? 5 * Math.abs(Math.sin(Math.PI * along(f, 24, 34) * 2)) * (1 - along(f, 24, 34)) : 0
      const bottom = under ? GROUND - bounce : mix(-6, GROUND, into(along(f, 11, 21)))
      const squash = f >= 21 && f < 24 ? 5 : 0
      if (f > 10) {
        const size = 2
        const art = squash ? DUCK.filter((_, y) => y % 4 !== 1) : DUCK
        s.sprite(art, Math.round(Math.min(s.W - 37, s.cx - 18)), Math.round(bottom - art.length * size), size)
      }
      s.boy({ x: s.home, pose: f < 4 ? GUARD : f < 19 ? { hx: 8, hy: -8, angle: 0 } : f < 30 ? { hx: 5, hy: -4, angle: 0 } : REST, sword: f < 4 || f >= 30, bob: f > 24 && alternate(f, 3) ? 1 : 0 })
      // Quack.
      if (f >= 25 && f < 33) for (let n = 0; n < 3; n++) s.line(s.cx - 23 - (f - 25), 24 + n * 4 + (n - 1) * (f - 25) * 0.6, s.cx - 27 - (f - 25), 24 + n * 4 + (n - 1) * (f - 23) * 0.8, 'W')
      s.dust(s.cx, f - 21, 2)
      s.burst(s.cx, GROUND - 2, f - 21, s.crumbs, 16, 4)
      s.quake(f - 21, 4)
    },
  },
  {
    name: 'Rocket', lands: 35, end: 50,
    draw(s, f) {
      const up = into(along(f, 18, 31)) * 72
      const [x, y] = [s.cx - 5, GROUND - 13 - up]
      if (f < 9) s.foe()
      else if (f < 32) {
        const shaking = f > 13 && alternate(f, 1) ? 1 : 0
        s.sprite(ROCKET, Math.round(x - 5 + shaking), Math.round(y - 15), 2)
        s.foe({ x: s.itsHome + shaking, y: up + 3 - s.float, shadow: f < 20 })
        // Tied up well.
        for (const dy of [2, 7]) s.rect(s.itsHome - 1 + shaking, y + dy, s.w + 2, 1, 'Y')
        if (f > 13) {
          for (let n = 0; n < 8; n++) s.disc(x + 5 + (random(n, f) - 0.5) * 6, y + 11 + n * 2, 5 - n * 0.5, n < 2 ? 'W' : n < 5 ? 'G' : 'R')
        }
        s.dust(s.cx, f > 14 ? (f - 14) % 6 : -1, 1.6)
      }
      s.boy({ x: s.home, pose: f < 3 ? GUARD : f < 9 ? { hx: 8, hy: 2, angle: 0 } : f < 13 ? { hx: 8, hy: -2, angle: 0 } : f < 35 ? { hx: 8, hy: -7, angle: 0 } : REST, sword: f < 3 || f >= 35, lean: f > 18 && f < 35 ? -1 : 0 })
      if (f >= 9 && f < 14) for (let n = 0; n < 5; n++) s.put(mix(s.home + 14, s.cx, along(f, 9, 14)) + random(n, f) * 5 - 2, GROUND - 3 - random(f, n) * 4, n % 2 ? 'Y' : 'G')
      if (f >= 35) {
        const t = f - 35
        const colors = ['G', 'L', 'C', 'R']
        for (const [n, [dx, dy, late]] of ([[0, 15, 0], [-24, 21, 3], [17, 25, 5]] as const).entries()) {
          const own = t - late
          if (own < 0 || own > 9) continue
          for (let ray = 0; ray < 14; ray++) {
            const a = (ray * Math.PI) / 7
            for (let r = Math.max(0, own - 4); r <= own; r++) s.put(s.cx - 8 + dx + Math.cos(a) * out(r / 9) * 15, dy + Math.sin(a) * out(r / 9) * 13 + r * 0.3, r > own - 2 ? 'W' : colors[(n + ray) % 4]!)
          }
        }
        if (t === 0) s.disc(s.cx - 8, 15, 8, 'W')
      }
      if (f >= 14 && f < 28) s.shake(f % 2 ? 1 : 0, 0)
    },
  },
  {
    name: 'Bomb', lands: 25, end: 44,
    draw(s, f) {
      const t = f - 25
      const x = mix(s.home + 10, s.itsHome - 9, out(along(f, 7, 15)))
      if (t < 0) s.foe({ x: s.itsHome + (f > 20 ? (alternate(f, 1) ? 2 : 0) : 0) })
      else if (t < 6) s.foe({ y: t * 12, turn: t * 70, x: s.itsHome + t * 4, ink: 'K', shadow: false })
      if (f > 3 && t < 0) {
        const y = f < 7 ? GROUND - 18 : GROUND - 8
        const big = f > 19 && alternate(f, 1)
        s.sprite(BOMB, Math.round(x), y)
        if (big) s.disc(x + 5, y + 4, 4, 'R')
        s.line(x + 6, y - 1, x + 8, y - 4 + along(f, 7, 25) * 3, 'A')
        s.disc(x + 8, y - 4 + along(f, 7, 25) * 3, f % 2 ? 1.5 : 1, f % 2 ? 'Y' : 'R')
      }
      s.boy({ x: s.home - along(f, 17, 22) * 4, pose: f < 4 ? GUARD : f < 7 ? { hx: 9, hy: -1, angle: 0 } : f < 12 ? { hx: 9, hy: 5, angle: 0 } : t < 14 ? { hx: 8, hy: -6, angle: 0 } : REST, sword: f < 4 || t >= 14, kneel: t >= -3 && t < 9, lean: t >= 0 && t < 4 ? -1 : 0 })
      s.boom(s.cx - 6, GROUND - 10, t, 24)
      s.boom(s.cx + 8, GROUND - 18, t - 3, 13)
      s.burst(s.cx - 4, GROUND - 6, t, ['2', 'K', 'G', ...s.crumbs], 20, 4.6)
      if (t === 0) s.impact()
      s.quake(t, 6)
    },
  },
  {
    name: 'Time stops', lands: 32, end: 48,
    draw(s, f) {
      const stopped = f >= 6 && f < 32
      const cuts = [[14, -1, 0.7], [16, 1, 0.7], [18, -1, 0.1], [20, 1, 1.4], [22, -1, 1.4]] as const
      if (f < 32) s.foe()
      else s.crumble(f - 32)
      const line = ([, way, lift]: readonly [number, number, number], key: string, thick: number) => {
        const r = s.w / 2 + 9
        const flat = lift > 1 ? 0.35 : 1
        s.line(s.cx - r * way * flat, s.cy + r * 0.6 * lift, s.cx + r * way * flat, s.cy - r * 0.6 * lift, key, thick)
      }
      if (stopped) {
        s.gray()
        if (f < 9) s.disc(s.home, GROUND - 12, (f - 5) * 38, '#d5daea', (f - 5) * 38 - 3)
      }
      for (const cut of cuts) if (f >= cut[0] && f < 32) line(cut, 'I', f < cut[0] + 2 ? 3 : 1)
      if (f >= 32) for (const cut of cuts) if (f < 34) line(cut, 'W', 4)
      const x = f < 7 ? s.home : f < 13 ? mix(s.home, s.near, along(f, 7, 13)) : f < 24 ? s.near : mix(s.near, s.home, along(f, 24, 30))
      const back = f >= 24 && f < 31
      s.boy({ x, flip: back, pose: f < 5 ? GUARD : f < 7 ? POINT : f < 13 ? GUARD : f < 24 ? (f % 2 ? BACK : DOWN) : f < 31 ? AWAY : SHEATHED, sword: f < 5 || f >= 7, behind: f >= 31, legs: (f >= 7 && f < 13) || back ? (alternate(f) ? 'jump' : 'stand') : 'stand' })
      s.burst(s.cx, s.cy, f - 32, ['W', 'I', ...s.crumbs], 22, 3.6)
      if (f === 6 || f === 32) s.impact()
      s.quake(f - 32, 4)
    },
  },
  {
    name: 'Before the moon', lands: 25, end: 44,
    draw(s, f) {
      const moon = f >= 7 && f < 36
      if (moon) {
        s.fill('#33206b')
        s.disc(s.W / 2, 29, 27, 'A')
        s.disc(s.W / 2, 29, 26, 'Y')
        s.disc(s.W / 2 - 9, 20, 4, '#f3d98a')
        s.disc(s.W / 2 + 10, 34, 6, '#f3d98a')
        s.disc(s.W / 2 - 4, 44, 3, '#f3d98a')
        const middle = s.W / 2
        const t = along(f, 7, 16)
        const slow = along(f, 16, 25)
        // They fly towards each other, pass in the middle, and hang there.
        const his = f < 16 ? mix(-10, middle - 14, out(t)) : f < 18 ? mix(middle - 14, middle + 16, (f - 15) / 3) : middle + 16 + slow * 4
        const its = f < 16 ? mix(s.W + 4, middle + 4, out(t)) : f < 18 ? middle : middle - s.w / 2 - 12
        const y = 14 + 6 * Math.sin(Math.PI * along(f, 7, 30))
        const cut = f - 25
        const slide = cut > 0 ? Math.min(12, cut * cut * 0.35) : 0
        s.foe({ x: its + slide * 0.5, y: y + slide * 0.3, ink: '#0b0518', keep: 'WICG', only: (px, py) => cut < 0 || py < s.h / 2 - (px - s.w / 2) * 0.4, shadow: false })
        if (cut >= 0) s.foe({ x: its - slide * 0.4, y: y - slide, ink: '#0b0518', keep: 'WICG', only: (px, py) => py >= s.h / 2 - (px - s.w / 2) * 0.4, shadow: false })
        s.boy({ x: his, y, pose: f < 16 ? BACK : OUT, legs: 'jump', ink: '#0b0518', keep: 'WICG', shadow: false })
        if (f >= 16 && f < 19) s.rect(0, 30 - (f === 16 ? 2 : 0), s.W, f === 16 ? 4 : 1, f === 16 ? '#0b0518' : 'W')
        if (cut >= 0) s.stroke(its - 6, 31 - y + 24, its + s.w + 6, 31 - y + 6, cut, 'R')
      } else if (f < 7) {
        const t = along(f, 3, 7)
        s.foe({ y: t * 40, x: s.itsHome - t * 6 })
        s.boy({ x: s.home + t * 6, y: t * 44, pose: f < 3 ? LOW : BACK, kneel: f < 3, legs: f < 3 ? 'lunge' : 'jump' })
        s.dust(s.home, f - 3)
      } else {
        const y = Math.max(0, (40 - f) * 9)
        s.boy({ x: s.home, y, pose: f < 41 ? DOWN : SHEATHED, legs: y ? 'jump' : f < 42 ? 'lunge' : 'stand' })
        s.burst(s.cx, 4, f - 36, s.crumbs, 14, 1.5)
      }
      if (f === 25) s.impact()
    },
  },
  {
    name: 'Red and black', lands: 18, end: 38,
    draw(s, f) {
      const t = f - 18
      const x = f < 10 ? s.home : f < 18 ? mix(s.home, s.near, into(along(f, 10, 17))) : s.near
      const stark = f >= 8 && f < 32
      if (stark) {
        s.fill('#c4232b')
        s.rect(0, GROUND, s.W, 8, 'K')
        for (let n = 0; n < 9; n++) s.rect(((n * 31 - f * 5) % (s.W + 30) + s.W + 30) % (s.W + 30) - 30, 6 + n * 5, 14 + (n % 3) * 8, 1, '#8c1f2b')
        s.disc(s.W * 0.6, 24, 17, 'W')
      }
      const ink = stark ? 'K' : undefined
      if (t < 0) s.foe({ ink, shadow: !stark })
      else if (t < 14) s.eachPixel((px, py, key, chance) => {
        const up = py < s.h / 2
        const go = Math.max(0, t - 3)
        return go > 6 + chance * 5 ? undefined : [s.itsHome + px + (up ? 1 : -0.6) * go * (1 + chance), Math.min(GROUND - 1, s.itsTop + py + (up ? -0.5 : 0.4) * go), ink ?? key]
      })
      s.boy({ x, ink, keep: 'W', shadow: !stark, blade: stark ? ['W', 'W'] : undefined, pose: f < 10 ? { hx: 5, hy: 3, angle: -20 } : f < 17 ? BACK : f < 32 ? DOWN : GUARD, legs: f >= 8 && f < 32 ? 'lunge' : 'stand', lean: 1 })
      s.stroke(s.itsHome - 14, 6, s.itsHome + s.w + 8, GROUND - 2, t, 'W')
      s.stroke(s.itsHome - 12, GROUND - 4, s.itsHome + s.w + 8, 8, t - 3, 'W')
      // Ink on the paper.
      if (t >= 1 && t < 14) for (let n = 0; n < 22; n++) {
        const far = Math.min(1, t / 3) * (10 + random(n, 1) * 34)
        const a = n * 2.4
        s.disc(s.cx + Math.cos(a) * far, s.cy + Math.sin(a) * far * 0.6, random(n, 2) * 2.4, 'K')
      }
      if (t === 0) s.impact()
      s.quake(t, 3)
    },
  },
  {
    name: 'Glitch', lands: 26, end: 43,
    draw(s, f) {
      const bad = along(f, 8, 26)
      const t = f - 26
      if (f < 8) s.foe()
      else if (t < 0) {
        const jump = (py: number, by: number) => (random(Math.floor(py / 3), Math.floor(f / 2) + by) > 1 - bad * 0.9 ? (random(py >> 2, f) - 0.5) * 22 * bad : 0)
        s.eachPixel((px, py) => [s.itsHome + px + jump(py, 0) - 2, s.itsTop + py, 'R'])
        s.eachPixel((px, py) => [s.itsHome + px + jump(py, 0) + 2, s.itsTop + py, 'C'])
        s.eachPixel((px, py, key, chance) => (chance < bad * 0.35 && alternate(f, 1) ? undefined : [s.itsHome + px + jump(py, 0), s.itsTop + py, key]))
      } else if (t < 13) for (let n = 0; n < 34; n++) {
        // Ones and zeros are all that is left.
        const x = s.itsHome + random(n, 1) * s.w
        const y = GROUND - s.h * random(n, 2) - t * (0.8 + random(n, 3) * 2.4)
        if (t > 6 + random(n, 4) * 7) continue
        if (n % 2) s.rect(x, y, 1, 4, 'L')
        else {
          s.rect(x, y, 3, 4, 'L')
          s.rect(x + 1, y + 1, 1, 2, 'V')
        }
      }
      if (f >= 9 && t < 2) for (let n = 0; n < 7; n++) if (random(n, f) < bad) s.rect(s.cx + (random(n, f + 1) - 0.5) * 50, random(f, n) * GROUND, 4 + random(n, 2) * 12, 1 + (n % 3), ['R', 'C', 'L', 'W'][n % 4]!)
      s.boy({ x: s.home, pose: f < 4 ? GUARD : t < 4 ? { hx: 8, hy: alternate(f, 1) ? 0 : 1, angle: 0 } : REST, sword: f < 4 || t >= 4 })
      if (f >= 4 && t < 4) {
        // His laptop.
        s.rect(s.home + 8, GROUND - 6, 14, 2, 'K')
        s.rect(s.home + 9, GROUND - 6, 12, 1, '1')
        s.line(s.home + 20, GROUND - 7, s.home + 24, GROUND - 15, 'K', 3)
        s.line(s.home + 19, GROUND - 7, s.home + 23, GROUND - 15, alternate(f, 1) ? 'L' : 'V')
        s.rect(s.home + 10, GROUND - 4, 2, 4, 'T')
        s.rect(s.home + 18, GROUND - 4, 2, 4, 'T')
      }
      if (f > 14 && t < 0 && f % 4 === 0) s.shake(3)
      if (t === 0) s.impact()
    },
  },
  {
    name: 'Trapdoor', lands: 28, end: 43,
    draw(s, f) {
      const open = out(along(f, 11, 13)) - along(f, 33, 36)
      const half = (s.w / 2 + 3) * open
      if (open > 0) {
        s.rect(s.cx - half, GROUND, half * 2, 8, 'K')
        s.rect(s.cx - half - 2, GROUND, 2, 6, 'T')
        s.rect(s.cx + half, GROUND, 2, 6, 'T')
      }
      // It hangs in the air until it looks down.
      const fall = Math.max(0, f - 21) ** 2 * 1.3
      if (f < 29) s.foe({ x: s.itsHome + (f > 17 && f < 22 && alternate(f, 1) ? 1 : 0), y: f > 12 ? -fall : 0, sy: f > 21 ? 1.25 : 1, sx: f > 21 ? 0.85 : 1, shadow: f < 11, only: (_px, _py, _x, y) => y < GROUND + (f > 12 ? 8 : 0) })
      if (f > 14 && f < 22) {
        s.rect(s.cx - 1, s.itsTop - 11, 3, 6, 'G')
        s.rect(s.cx - 1, s.itsTop - 4, 3, 2, 'G')
      }
      s.dust(s.cx, f - 29, 0.9)
      // The lever.
      const pulled = f >= 10
      const [x, y] = [s.home + 15, GROUND - 1]
      if (f > 2 && f < 39) {
        s.rect(x - 3, y - 2, 7, 3, 'K')
        s.rect(x - 2, y - 1, 5, 1, '1')
        s.line(x, y - 3, x + (pulled ? 5 : -5), y - 11, 'K', 3)
        s.line(x, y - 3, x + (pulled ? 5 : -5), y - 11, '1')
        s.disc(x + (pulled ? 5 : -5), y - 12, 2, 'R')
      }
      s.boy({ x: s.home, pose: f < 3 ? GUARD : f < 10 ? { hx: 8, hy: 1, angle: 0 } : f < 16 ? { hx: 12, hy: 1, angle: 0 } : f < 32 ? { hx: 4, hy: 5, angle: 0 } : REST, sword: f < 3 || f >= 32, lean: f >= 10 && f < 16 ? 1 : 0, bob: f > 16 && alternate(f, 4) ? 1 : 0 })
      if (f === 11) s.shake(1)
    },
  },
  {
    name: 'Undo', lands: 31, end: 44,
    draw(s, f) {
      // Smaller at every step back, until it hasn't hatched yet.
      const step = f < 8 ? 0 : Math.min(4, 1 + Math.floor((f - 8) / 4))
      const flash = f >= 8 && f < 24 && (f - 8) % 4 === 0
      const egg = f >= 24
      if (!egg) s.foe({ sx: 1 - step * 0.2, sy: 1 - step * 0.2, feet: true, ink: flash ? 'W' : undefined })
      else if (f < 31) s.sprite(EGG, Math.round(s.cx - 4 + (f > 26 && alternate(f, 1) ? 1 : 0)), GROUND - 8)
      if (f >= 6 && f < 25) {
        const turn = -f * 32
        for (let a = 0; a < 290; a += 4) {
          const at = radians(turn + a)
          s.block(s.cx - 4 + Math.cos(at) * 17, 27 + Math.sin(at) * 17, 2, a < 60 ? 'P' : a < 200 ? 'F' : 'W')
        }
        const tip = radians(turn)
        s.disc(s.cx - 4 + Math.cos(tip) * 17, 27 + Math.sin(tip) * 17, 3.5, 'P')
        for (let y = 0; y < GROUND; y += 4) if ((y + f) % 3 === 0) s.rect(0, y, s.W, 1, '#3b2470')
      }
      const x = f < 24 ? s.home : f < 30 ? mix(s.home, s.cx - 18, along(f, 24, 29)) : s.cx - 18
      s.boy({ x, pose: f < 5 ? GUARD : f < 24 ? { hx: 7, hy: alternate(f) ? -5 : -4, angle: 0 } : f < 34 ? { hx: 10, hy: 3, angle: 0 } : REST, sword: f < 5 || f >= 34, legs: f >= 24 && f < 29 && alternate(f) ? 'jump' : 'stand' })
      s.burst(s.cx, GROUND - 4, f - 31, ['W', 'P', 'Y'], 10, 2.2)
      s.spark(s.cx, GROUND - 4, f - 31)
    },
  },
]

/** The last picture: a close-up of him while he says something. */
export const CLOSE_UP = 48
export function drawCloseUp(s: Stage, f: number, shot: number) {
  const warm = [['#3a1580', '#5a1aa8', 'O'], ['#0f3fa8', '#1c6be8', 'C'], ['#6d1f33', '#8c1f2b', 'R'], ['#17543a', '#25855a', 'L'], ['#7a4a08', '#c07a12', 'G']][shot % 5]!
  const [x, y] = [s.W * 0.27, 30]
  s.fill(warm[0]!)
  // Rays behind him that turn slowly.
  for (let Y = 0; Y < s.H; Y++) for (let X = 0; X < s.W; X++) {
    const a = (Math.atan2(Y - y, X - x) / Math.PI) * 9 + f * 0.06
    if (((a % 2) + 2) % 2 < 1) s.put(X, Y, warm[1]!)
  }
  const slide = f < 4 ? (4 - f) ** 2 * 3 : 0
  const pose = [REST, UP, GUARD][shot % 3]!
  const breath = f > 6 && alternate(f, 7) ? 1 : 0
  const { tipX, tipY } = s.boy({ x: Math.round(x - slide), size: 2, floor: 62, pose, bob: breath, shadow: false })
  // The blade catches the light, or his smile does.
  const [gx, gy] = shot % 3 ? [Math.round(x + (tipX - x) * 1.8), Math.round(62 + (tipY - 62) * 1.9)] : [Math.round(x) + 9, 44]
  if (f >= 10 && f < 17) {
    const r = outAndBack(f, 9, 12, 13, 17) * 7
    s.line(gx - r, Math.max(3, gy), gx + r, Math.max(3, gy), 'W')
    s.line(gx, Math.max(3, gy) - r, gx, Math.max(3, gy) + r, 'W')
  }
  if (f < 1) s.fill('Z')
}

/** The check that is left where a monster stood. */
export function drawCheck(s: Stage, up: number) {
  const check = ICONS.check
  const left = Math.round(s.cx - 5)
  const top = GROUND - 15 - up
  s.shade(s.cx, 5)
  for (const [dx, dy] of [[-1, 0], [1, 0], [0, -1], [0, 1], [0, 0]] as const)
    check.forEach((row, y) => [...row].forEach((pixel, x) => pixel === '#' && s.put(left + x + dx, top + y + dy, dx || dy ? 'K' : 'L')))
}
