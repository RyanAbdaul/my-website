import type { Element } from './bossCatalog'
import { bolt, flicker, mix, ray, type Colors } from './bossLight'
import { along, type Stage } from './stage'

/** What the bosses throw at him: one kind of attack for each element. */
export const ELEMENTS: Record<Element, Colors> = {
  fire: { core: '#fff0b8', main: '#ffc540', rim: '#e5484d' }, ice: { core: '#ffffff', main: '#c4e8ff', rim: '#4db5ff' },
  storm: { core: '#ffffff', main: '#fff0b8', rim: '#ffc540' }, venom: { core: '#f0ffb0', main: '#9dff5c', rim: '#25855a' },
  void: { core: '#ffffff', main: '#a45cf5', rim: '#2f0d5c' }, stone: { core: '#d5daea', main: '#8b93a7', rim: '#2c3042' },
  laser: { core: '#ffffff', main: '#7df3ff', rim: '#1c6be8' }, water: { core: '#ffffff', main: '#4db5ff', rim: '#0f3fa8' },
}
type Spot = readonly [x: number, y: number]
type Throw = (s: Stage, from: Spot, to: Spot, t: number, f: number, colors: Colors) => void

/** Fire, and water under pressure. */
const stream = (wild: number): Throw => (s, [x1, y1], [x2, y2], t, f, colors) => {
  const reach = Math.min(1, t * 2.4)
  const fade = along(t, 0.8, 1)
  for (let n = 0; n < 26; n++) {
    const part = (n / 26 + f * 0.09) % 1
    if (part > reach || part < fade) continue
    const wave = Math.sin(f * 0.9 + n * 1.7) * (2 + part * 6) * wild
    const key = part < 0.3 ? colors.core : part < 0.7 ? colors.main : colors.rim
    s.disc(mix(x1, x2, part), mix(y1, y2, part) + wave, (2.5 + part * 7) * (1 - fade * 0.6), n % 4 ? key : colors.rim)
  }
  if (reach === 1) for (let n = 0; n < 7; n++) s.disc(x2 - 8 + n * 3 - fade * 8, s.ground - 3 - Math.abs(Math.sin(f + n * 2)) * 13 * (1 - fade), 3, n % 2 ? colors.main : colors.rim)
}
const laser: Throw = (s, [x1, y1], [x2, y2], t, f, colors) => {
  const reach = Math.min(1, t * 3)
  const left = 1 - along(t, 0.8, 1)
  ray(s, x1, y1, mix(x1, x2, reach), mix(y1, y2, reach), 7 * left, f, colors)
  s.disc(x1, y1, 8 * left, colors.main)
  s.disc(x1, y1, 5 * left, colors.core)
  if (reach === 1) s.spark(x2, y2, Math.floor(f) % 3)
}
const storm: Throw = (s, _from, [x2], t, f, colors) => {
  for (let n = 0; n < 4; n++) {
    const own = t * 4 - n
    if (own < 0 || own > 1.1) continue
    const x = mix(x2 + 44, x2, n / 3)
    if (!flicker(f * 2)) bolt(s, x, 0, s.ground, Math.floor(f) + n * 9, colors, 5)
    s.disc(x, s.ground - 1, 6 * (1 - own * 0.6), colors.core)
  }
}
/** Seven or so things on their way, one after the other. */
const volley = (count: number, draw: (s: Stage, n: number, own: number, x: number, y: number, f: number, colors: Colors) => void): Throw =>
  (s, [x1, y1], [x2, y2], t, f, colors) => {
    for (let n = 0; n < count; n++) {
      const own = along(t, n * 0.08, n * 0.08 + 0.48)
      if (own > 0 && own < 1) draw(s, n, own, mix(x1, x2 - 6 + (n % 4) * 4, own), mix(y1 - 8 + n * 3, y2 - 5 + (n % 3) * 5, own), f, colors)
    }
  }
const orb = (s: Stage, x: number, y: number, r: number, f: number, edge: string, inside: string, tail: string, core: string) => {
  for (let k = 3; k > 0; k--) s.disc(x + k * 4, y + Math.sin(f + k), r - k * 0.9, tail)
  s.disc(x, y, r + 1, edge)
  s.disc(x, y, r, inside)
  s.disc(x - 1, y - 1, r * 0.35, core)
}

const THROWS: Record<Element, Throw> = {
  fire: stream(1), water: stream(0.5), laser, storm,
  ice: volley(7, (s, _n, _own, x, y, _f, colors) => {
    s.line(x + 11, y - 3, x - 3, y + 1, '#000000', 5)
    s.line(x + 10, y - 3, x - 2, y + 1, colors.main, 3)
    s.line(x + 8, y - 3, x - 2, y + 1, colors.core)
  }),
  venom: volley(7, (s, n, own, x, y, f, colors) => orb(s, x, y - Math.sin(Math.PI * own) * (14 + (n % 3) * 7), 3.5 + (n % 2), f, '#000000', colors.main, colors.rim, colors.core)),
  void: volley(7, (s, n, own, x, y, f, colors) => orb(s, x, y - Math.sin(own * 7 + n) * 7, 5, f, colors.main, '#05020e', colors.main, colors.core)),
  stone: volley(6, (s, n, own, x, y, _f, colors) => {
    const high = y - Math.sin(Math.PI * own) * (26 + n * 4)
    s.disc(x, high, 6 - (n % 3), '#000000')
    s.disc(x, high, 5 - (n % 3), colors.main)
    s.disc(x - 1, high - 1, 2.5, colors.core)
  }),
}
/** One attack from the mouth of the boss at a place. `t` runs from 0 to 1 while it lasts. */
export function attack(s: Stage, element: Element, from: Spot, to: Spot, t: number, f: number) {
  if (t >= 0 && t <= 1) THROWS[element](s, from, to, t, f, ELEMENTS[element])
}
