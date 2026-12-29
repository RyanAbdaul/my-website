import { attack, ELEMENTS } from './bossAttacks'
import type { Element } from './bossCatalog'
import { fast, flicker, greatSword, mix, ray, ring, slow, type Colors } from './bossLight'
import { along, random, type BoyLook, type Pose, type Stage } from './stage'

/**
 * The five ways a boss is beaten. Each lasts BLOW frames (12 a second), and its last frame is the moment it lands. The
 * boss and he are drawn here; what happens after that is the same for all of them.
 */
export const BLOW = 40
export type Blow = { name: string; draw: (s: Stage, f: number, boss: { element: Element; roar: string[] }) => void }
const GOLDEN: Colors = { core: '#ffffff', main: '#fff0b8', rim: '#ffc540' }

export const UP: Pose = { hx: 8, hy: -8, angle: -86 }
export const OUT: Pose = { hx: 9, hy: 0, angle: 4 }
export const DOWN: Pose = { hx: 8, hy: 3, angle: 24 }
export const LOW: Pose = { hx: -5, hy: 4, angle: 150 }
export const running = (f: number): Pick<BoyLook, 'legs' | 'lean' | 'bob'> => ({ legs: flicker(f, 1.5) ? 'jump' : 'lunge', lean: 1, bob: flicker(f, 3) ? 1 : 0 })
const glowing: Pick<BoyLook, 'blade'> = { blade: ['#ffffff', '#ffc540'] }
/** It is afraid, and shows it. */
const scared = (s: Stage, f: number) => ({ x: s.itsHome + (flicker(f) ? 1 : 0) })

/** He leaps higher than the boss, and the sword comes down through all of it. */
const greatBlade: Blow = {
  name: 'The great blade',
  draw(s, f) {
    if (f > 17 && f < 31) s.dim(0.45)
    s.foe(scared(s, f))
    if (f < 6) return void s.boy({ x: s.home, pose: LOW, kneel: f > 2, ...glowing })
    const rise = fast(along(f, 6, 18))
    const x = mix(s.home, s.itsHome - 8, rise)
    const y = rise * Math.min(s.h + 6, s.ground - 33)
    const angle = f < 30 ? mix(-70, -128, along(f, 6, 26)) : mix(-128, 40, slow(along(f, 30, BLOW)))
    const [hx, hy] = [x + 9, s.ground - y - 12]
    if (f >= 30)
      for (let n = 1; n < 7; n++) {
        const behind = ((angle - n * 12) * Math.PI) / 180
        s.line(hx, hy, hx + Math.cos(behind) * (s.h + 12), hy + Math.sin(behind) * (s.h + 12), n < 3 ? '#fff0b8' : '#ffc540', 2)
      }
    s.boy({ x, y, pose: { hx: 8, hy: -4, angle }, sword: false, legs: 'jump', lean: f > 30 ? 1 : -1 })
    greatSword(s, hx, hy, angle, mix(18, s.h + 14, along(f, 8, 26)), 7, f)
  },
}
/** He leaves the picture, and comes back as a comet. */
const comet: Blow = {
  name: 'The comet',
  draw(s, f) {
    if (f > 10 && f < 30) s.dim(0.5)
    s.foe(scared(s, f))
    if (f < 5) return void s.boy({ x: s.home, pose: LOW, kneel: true, ...glowing })
    if (f < 12) {
      const y = slow(along(f, 4, 12)) * s.H * 1.3
      for (let n = 0; n < 5; n++) s.line(s.home - 6 + n * 3, s.ground, s.home - 6 + n * 3, s.ground - y, n % 2 ? '#fff0b8' : '#ffc540')
      s.dust(s.home, Math.floor(f - 5), 1.8)
      return void s.boy({ x: s.home, y, pose: UP, legs: 'jump', ...glowing })
    }
    const [starX, starY] = [s.home + 6, 14]
    if (f < 24) {
      // A new star in the sky.
      const r = 1 + 5 * along(f, 13, 22)
      s.line(starX - r * 3, starY, starX + r * 3, starY, '#fff0b8')
      s.line(starX, starY - r * 3, starX, starY + r * 3, '#fff0b8')
      return s.disc(starX, starY, r, '#ffffff')
    }
    const t = slow(along(f, 23, BLOW))
    const [x, y] = [mix(starX, s.cx, t), mix(starY, s.cy, t)]
    for (let n = 14; n > 0; n--) s.disc(x - n * 3.2, y - n * 2.6 + Math.sin(f * 2 + n), 13 - n * 0.8, n > 10 ? '#8c1f2b' : n > 6 ? '#e5484d' : n > 3 ? '#ffc540' : '#fff0b8')
    s.disc(x, y, 10, '#ffffff')
    s.boy({ x, y: s.ground - y - 10, pose: OUT, legs: 'jump', lean: 1, ink: '#ffc540', keep: 'K', shadow: false })
  },
}
/** Nobody sees him move. */
const thousandCuts: Blow = {
  name: 'A thousand cuts',
  draw(s, f) {
    if (f > 5) s.dim(0.4)
    const hits = Math.max(0, f - 7)
    const struck = hits > 0 && f < 31
    s.foe({ x: s.itsHome + (struck ? Math.round((random(Math.floor(f)) - 0.5) * 5) : 0), ink: struck && Math.floor(f) % 3 === 0 ? '#ffffff' : undefined })
    if (!hits) return void s.boy({ x: s.home, pose: { hx: 3, hy: 3, angle: 158 }, legs: 'lunge', lean: 1, ...glowing })
    if (!struck) {
      // He puts the sword away. Only then it lands.
      s.boy({ x: s.home + 4, flip: true, pose: { hx: 3, hy: 3, angle: mix(20, 158, along(f, 33, 38)) } })
      return
    }
    for (let n = Math.floor(hits * 1.6), k = 0; n >= 0 && k < 7; n--, k++) {
      const angle = random(n, 3) * Math.PI
      const [dx, dy] = [Math.cos(angle) * s.h * 0.85, Math.sin(angle) * s.h * 0.85]
      const [x, y] = [s.cx + (random(n, 5) - 0.5) * s.w * 0.6, s.cy + (random(n, 6) - 0.5) * s.h * 0.6]
      s.stroke(x - dx, y - dy, x + dx, y + dy, k * 0.8, n % 2 ? '#ffc540' : '#c4e8ff')
    }
    const n = Math.floor(f * 0.8)
    const left = n % 2 === 0
    s.boy({ x: left ? s.itsHome + 4 : s.itsHome + s.w - 6, y: random(n, 4) * s.h * 0.8, pose: OUT, legs: 'jump', flip: !left, ink: flicker(f) ? '#fff0b8' : undefined, shadow: false })
  },
}
/** Its worst against his best. */
const clash: Blow = {
  name: 'The clash',
  draw(s, f, { element, roar }) {
    s.dim(0.6)
    const [mouthX, mouthY] = [s.itsHome + 10, s.itsTop + s.h * 0.38]
    const [swordX, swordY] = [s.home + 24, s.ground - 13]
    const won = Math.max(0, f - 25)
    const slip = won ? 0 : -Math.round(4 * along(f, 8, 20))
    s.foe({ x: s.itsHome + (won > 3 ? 2 : 0) + (flicker(f) ? 1 : 0), art: roar })
    if (f > 4) {
      const pushed = f < 14 ? mix(0.5, 0.24, along(f, 6, 14)) : won ? mix(0.24, 1, slow(along(f, 25, BLOW))) : 0.24 + Math.sin(f * 2) * 0.015
      const [x, y] = [mix(swordX, mouthX, pushed), mix(swordY, mouthY, pushed)]
      ray(s, mouthX, mouthY, x, y, 8, f, ELEMENTS[element])
      ray(s, swordX + slip, swordY, x, y, 6 + won * 0.9, f, GOLDEN)
      const r = 9 + (flicker(f) ? 3 : 0) + won * 0.6
      s.disc(x, y, r + 2, '#ffc540')
      s.disc(x, y, r, '#ffffff')
      s.burst(x, y, f % 9, ['#ffffff', '#ffc540', ELEMENTS[element].main], 12, 4)
      s.dust(s.home + slip - 4, f % 8, 1)
    } else attack(s, element, [mouthX, mouthY], [swordX, swordY], f / 12, f)
    s.boy({ x: s.home + slip, pose: OUT, legs: 'lunge', lean: won ? 1 : -1, ...glowing })
    s.quake(f > 4 ? Math.floor(f) % 3 : -1, 1)
  },
}
/** One sword was never the plan. */
const swordRain: Blow = {
  name: 'Rain of swords',
  draw(s, f) {
    if (f > 6) s.dim(0.5)
    s.foe({ ...scared(s, f), ink: f > 27 && Math.floor(f) % 3 === 0 ? '#ffffff' : undefined })
    if (f > 6) ring(s, s.cx, 12, 34 * fast(along(f, 6, 12)), 1, '#ffc540', 0.25)
    for (let n = 0; n < 22; n++) {
      const appears = 8 + n * 0.6
      if (f < appears) continue
      const falls = 23 + random(n, 3) * 12
      const angle = (n / 22) * Math.PI * 2 + f * 0.03
      const [x0, y0] = [s.cx + Math.cos(angle) * 34, 12 + Math.sin(angle) * 8]
      const t = slow(along(f, falls, falls + 5))
      const [x, y] = [mix(x0, s.itsHome + 6 + random(n, 9) * (s.w - 12), t), mix(y0, s.itsTop + 8 + random(n, 7) * (s.h - 14), t)]
      const lean = (x - x0) * 0.1
      if (f < appears + 1.5) s.disc(x, y, 3, '#ffffff')
      s.line(x, y - 9, x + lean, y + 7, '#000000', 4)
      s.line(x, y - 8, x + lean, y + 6, '#fff0b8', 2)
      s.rect(x - 3, y - 7, 7, 2, '#ffc540')
      if (t === 1) s.spark(x, y + 7, Math.floor(f - falls - 5))
    }
    const { tipX, tipY } = s.boy({ x: s.home, pose: f < 34 ? UP : DOWN, legs: f < 34 ? 'stand' : 'lunge', ...glowing })
    if (f < 34) for (let n = 0; n < 3; n++) s.line(tipX, tipY, mix(tipX, s.cx, n / 3), 12 + n * 2, '#ffc540')
  },
}
export const BLOWS = [greatBlade, comet, thousandCuts, clash, swordRain]
