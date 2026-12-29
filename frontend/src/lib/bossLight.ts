import { radians, random, type Stage } from './stage'

/** Light and power for the boss fights. Times are in twelfths of a second and may lie between two. */
export const mix = (a: number, b: number, t: number) => a + (b - a) * t
export const fast = (t: number) => 1 - (1 - t) ** 3
export const slow = (t: number) => t * t * t
export const flicker = (f: number, every = 1) => Math.floor(f / every) % 2 === 1
export type Colors = { core: string; main: string; rim: string }

export function bolt(s: Stage, x: number, top: number, bottom: number, seed: number, colors: Colors, thick = 4) {
  let from = x + (random(seed) - 0.5) * 34
  for (let y = top; y < bottom; y += 8) {
    const to = y + 8 >= bottom ? x : mix(from, x, 0.4) + (random(seed, y) - 0.5) * 18
    s.line(from, y, to, Math.min(bottom, y + 8), colors.rim, thick)
    s.line(from, y, to, Math.min(bottom, y + 8), colors.core, Math.max(1, thick - 2))
    from = to
  }
}
/** Power that gathers before a blow: sparks fly in from all sides. */
export function gather(s: Stage, x: number, y: number, t: number, colors: Colors, r = 9) {
  if (t <= 0) return
  for (let n = 0; n < 16; n++) {
    const part = (t * 1.6 + random(n, 8)) % 1
    const angle = random(n, 2) * Math.PI * 2
    const away = (1 - part) * r * 4
    s.block(x + Math.cos(angle) * away, y + Math.sin(angle) * away, part > 0.5 ? 1 : 2, n % 3 ? colors.main : colors.core)
  }
  s.disc(x, y, r * t + 1.5, colors.rim)
  s.disc(x, y, r * t, colors.main)
  s.disc(x, y, r * t * 0.6, colors.core)
}
/** A thick ray between two places, that trembles. */
export function ray(s: Stage, x1: number, y1: number, x2: number, y2: number, wide: number, f: number, colors: Colors) {
  const w = Math.max(1, wide + (flicker(f) ? 1 : 0))
  s.line(x1, y1, x2, y2, colors.rim, w + 4)
  s.line(x1, y1, x2, y2, colors.main, w + 1)
  s.line(x1, y1, x2, y2, colors.core, Math.max(1, w - 2))
}
/** His sword when the light is in it: as long as it wants to be. */
export function greatSword(s: Stage, x: number, y: number, angle: number, long: number, wide = 5, f = 0) {
  const [ux, uy] = [Math.cos(radians(angle)), Math.sin(radians(angle))]
  const line = (from: number, to: number, key: string, thick: number) => s.line(x + ux * from, y + uy * from, x + ux * to, y + uy * to, key, thick)
  for (let d = 0; d < long + 8; d += 2) {
    const side = Math.sin(d * 0.6 + f * 1.3) * (wide + 4)
    s.put(x + ux * d - uy * side, y + uy * d + ux * side, d % 4 ? '#ffc540' : '#fff0b8')
  }
  line(0, long, '#000000', wide + 2)
  line(1, long - 1, '#ffc540', wide)
  line(1, long - 2, '#fff0b8', Math.max(1, wide - 2))
  line(2, long - 4, '#ffffff', Math.max(1, wide - 4))
  const guard = (side: number, key: string, thick: number) => s.line(x + ux + uy * side, y + uy - ux * side, x + ux - uy * side, y + uy + ux * side, key, thick)
  guard(wide + 1, '#000000', 4)
  guard(wide, '#ffc540', 2)
}
/** Beams of light in a circle, that turn. `strong` from 0 to 1. */
export function rays(s: Stage, cx: number, cy: number, strong: number, f: number, key: string, count = 9, bottom = s.H) {
  if (strong <= 0) return
  const far = Math.hypot(s.W, s.H) * strong
  for (let y = 0; y < bottom; y++)
    for (let x = 0; x < s.W; x++) {
      const away = Math.hypot(x - cx, y - cy)
      if (away > far || (away > far * 0.55 && (x + y) % 2)) continue
      const turn = (Math.atan2(y - cy, x - cx) / Math.PI / 2) * count + f * 0.02
      if (turn - Math.floor(turn) < 0.42) s.put(x, y, key)
    }
}
export function ring(s: Stage, x: number, y: number, r: number, thick: number, key: string, flat = 1) {
  if (r <= 0) return
  const steps = Math.ceil(r * 7)
  for (let n = 0; n < steps; n++) {
    const angle = (n / steps) * Math.PI * 2
    s.block(x + Math.cos(angle) * r, y + Math.sin(angle) * r * flat, thick, key)
  }
}
