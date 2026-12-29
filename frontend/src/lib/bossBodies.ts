import type { Clay, Joint, Point, Ramp } from './bossClay'

/**
 * The shapes the bosses are made of. Each looks left, stands on row 58, and is about three times as tall as the hero.
 * `up` is 0 or 1: the two frames of its breathing. `roar`: its mouth is open and it is about to strike.
 */
export type Look = { main: Ramp; second: Ramp; eye: string; /** Something only this one has. */ extra?: string }
export type Pose = { up: 0 | 1; roar: boolean }
export type Body = (c: Clay, look: Look, pose: Pose) => void

export const K = '#000000'
export const BONE: Ramp = ['#ffffff', '#f2ecff', '#c9b8ea', '#7f6fae']
export const GOLD: Ramp = ['#fff0b8', '#ffc540', '#c07a12', '#6b3a1f']
export const STEEL: Ramp = ['#ffffff', '#aab2c8', '#565d73', '#2c3042']

/** An angry eye: `w` wide, the brow falls towards the nose. `lean` 1: the nose is on its right. */
export function eye(c: Clay, x: number, y: number, w: number, color: string, lean: 1 | -1 = -1) {
  for (let n = 0; n < w; n++) {
    const drop = Math.round(((lean < 0 ? w - 1 - n : n) * 2) / Math.max(1, w - 1))
    c.rect(x + n, y - 1 + drop, 1, 5 - drop, K)
    c.rect(x + n, y + drop, 1, 3 - drop, color)
  }
  c.put(lean < 0 ? x + 1 : x + w - 2, y + 2, '#ffffff')
}
/** A row of teeth, hanging or standing. */
export function teeth(c: Clay, x: number, y: number, count: number, down: boolean, long = 3, gap = 3) {
  for (let n = 0; n < count; n++) for (let row = 0; row < long; row++) c.rect(x + n * gap, down ? y + row : y - row, row > 1 ? 1 : 2, 1, row ? '#ffffff' : '#f2ecff')
}
export const horn = (c: Clay, joints: readonly Joint[], ramp: Ramp = BONE) => c.limb(joints, ramp)
export function crown(c: Clay, x: number, y: number, w = 14) {
  c.plate([[x, y], [x, y - 7], [x + w * 0.25, y - 3], [x + w / 2, y - 9], [x + w * 0.75, y - 3], [x + w, y - 7], [x + w, y]], GOLD)
  c.rect(x + w / 2 - 1, y - 4, 2, 2, '#e5484d')
}
export const both = (draw: (side: 1 | -1) => void) => {
  draw(1)
  draw(-1)
}
/** Skin between the fingers of a wing. */
export function wing(c: Clay, root: Point, tips: readonly Point[], skin: Ramp, bone: Ramp) {
  const edge: Point[] = [root]
  tips.forEach((tip, n) => {
    if (n) {
      const before = tips[n - 1]!
      const [mx, my] = [(before[0] + tip[0]) / 2, (before[1] + tip[1]) / 2]
      edge.push([mx + (root[0] - mx) * 0.28, my + (root[1] - my) * 0.28])
    }
    edge.push(tip)
  })
  c.plate(edge, skin)
  for (const tip of tips) c.limb([[root[0], root[1], 1.8], [tip[0], tip[1], 0.8]], bone, false)
}
