import type { Joint } from './bossClay'
import { BONE, both, crown, eye, horn, K, teeth, type Body } from './bossBodies'

/** Three heads on one body. */
export const hydra: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  const head = (x: number, y: number, open: boolean) => {
    if (open) {
      c.limb([[x + 2, y + 5, 3.2], [x - 9, y + 9, 2]], main)
      c.flat([[x, y], [x - 11, y + 2], [x - 8, y + 8], [x + 1, y + 6]], '#8c1f2b')
    } else c.limb([[x + 2, y + 4, 3.2], [x - 9, y + 4, 2]], main)
    horn(c, [[x + 4, y - 3, 1.8], [x + 10, y - 7, 0.7]])
    c.limb([[x + 2, y, 5], [x - 5, y, 3.8], [x - 11, y + 1, 2.8]], main)
    teeth(c, x - 12, y + 3, 4, true, 3)
    eye(c, x - 3, y - 3, 4, glow)
  }
  const neck = (joints: readonly Joint[]) => {
    c.limb(joints, main)
    for (const [x, y, r] of joints.slice(1, -1)) c.plate([[x + r - 1, y - 4], [x + r + 5, y - 2], [x + r - 1, y + 3]], second)
  }
  c.limb([[50, 48, 7], [62, 53, 4.5], [70, 47, 2.4], [68, 40, 1]], main)
  neck([[44, 38, 7], [55, 26 - up, 5.5], [51, 14 - up, 5], [45, 9 - up, 4.5]])
  head(45, 8 - up, roar)
  neck([[34, 40, 7], [27, 36 - up, 5.5], [24, 38 - up, 5]])
  c.ball(43, 44, 16, 12, main)
  c.limb([[52, 50, 5], [55, 56, 3.4], [50, 57, 2.6]], main)
  c.limb([[34, 50, 5], [32, 56, 3.4], [27, 57, 2.6]], main)
  c.limb([[38, 40, 6], [35, 47, 6], [37, 53, 4]], second)
  neck([[39, 38, 7], [41, 28 - up, 6], [32, 22 - up, 5.4], [27, 19 - up, 5]])
  head(26, 18 - up, roar)
  head(19, 37 - up, roar)
  if (extra === 'crown') crown(c, 22, 14 - up, 11)
  if (extra === 'spikes') for (let n = 0; n < 4; n++) c.plate([[42 + n * 4, 34 + n * 2], [47 + n * 4, 26 + n * 3], [48 + n * 4, 37 + n * 2]], second)
}

/** A cobra that has risen from its coils. */
export const serpent: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  c.limb([[56, 50, 4], [66, 46, 3], [70, 38 - up, 2], [67, 31 - up, 1]], main)
  c.ball(40, 52, 25, 6, main)
  c.ball(41, 45, 20, 6, main)
  c.ball(42, 39, 15, 5.5, main)
  for (let n = 0; n < 5; n++) c.ball(24 + n * 8, 53, 2.4, 1.6, second, false)
  for (let n = 0; n < 4; n++) c.ball(29 + n * 8, 46, 2.2, 1.4, second, false)
  c.limb([[42, 38, 8], [44, 28 - up, 7.5], [38, 16 - up, 8]], main)
  c.plate([[30, 5 - up], [48, 3 - up], [61, 12 - up], [58, 26 - up], [46, 36 - up], [32, 34 - up], [22, 24 - up], [21, 13 - up]], main)
  c.plate([[31, 12 - up], [46, 11 - up], [50, 20 - up], [44, 33 - up], [34, 32 - up], [28, 21 - up]], second)
  for (const y of [22, 26, 30]) c.line(31, y - up, 46, y - up, second[3])
  c.ball(54, 17 - up, 3, 4, [glow, glow, second[2], K])
  if (roar) {
    c.limb([[32, 20 - up, 4.5], [18, 26 - up, 2.8]], main)
    c.flat([[32, 13 - up], [15, 15 - up], [18, 24 - up], [32, 20 - up]], '#8c1f2b')
  } else c.limb([[32, 17 - up, 4.5], [18, 18 - up, 3]], main)
  c.limb([[36, 11 - up, 7], [26, 11 - up, 5.4], [16, 13 - up, 4]], main)
  c.limb([[17, 17 - up, 1.2], [18, roar ? 24 - up : 22 - up, 0.6]], BONE)
  c.limb([[23, 17 - up, 1.2], [24, roar ? 24 - up : 22 - up, 0.6]], BONE)
  c.line(12, 19 - up, 5, 20 - up, '#ff7ac0')
  c.line(5, 20 - up, 2, 18 - up, '#ff7ac0')
  c.line(5, 20 - up, 2, 22 - up, '#ff7ac0')
  eye(c, 25, 7 - up, 6, glow)
  if (extra === 'crown') crown(c, 30, 7 - up, 14)
  if (extra === 'horns') for (const x of [32, 39]) horn(c, [[x, 7 - up, 2], [x + 8, 2 - up, 0.8]])
}

/** A bird of prey with its wings wide open. */
export const roc: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  both((s) => {
    for (const [x, y] of [[34, 6], [35, 15], [33, 24], [28, 32]] as const) c.limb([[37 + s * 10, 26 - up, 4], [37 + s * (x - 9), y + 4 + up * 3, 3.6], [37 + s * x, y + up * 4, 1.4]], second)
    c.limb([[37 + s * 8, 26 - up, 6], [37 + s * 18, 16 + up * 2, 5], [37 + s * 27, 9 + up * 3, 3.4]], main)
  })
  for (const [x, y] of [[29, 57], [37, 59], [45, 57]] as const) c.plate([[34, 42], [41, 42], [x + 3, y - 3], [x, y], [x - 3, y - 3]], second)
  c.ball(37, 32 - up, 12, 15, main)
  for (let row = 0; row < 3; row++) for (let n = 0; n < 4 - (row % 2); n++) c.ball(31 + (row % 2) * 2 + n * 4, 32 - up + row * 4, 2, 1.6, second, false)
  both((s) => {
    c.limb([[37 + s * 6, 45 - up, 3], [37 + s * 8, 51, 2]], main)
    for (const dx of [-3, 0, 3]) c.limb([[37 + s * 8, 51, 1.4], [37 + s * 8 + dx, 57, 0.8]], ['#fff0b8', '#ffc540', '#c07a12', '#6b3a1f'])
  })
  c.ball(36, 15 - up, 9, 9, main)
  for (let n = 0; n < 4; n++) c.plate([[36 + n * 3, 9 - up + n * 2], [44 + n * 3, 1 + n * 4], [41 + n * 2, 13 - up + n * 2]], second)
  const beak = ['#fff0b8', '#ffc540', '#c07a12', '#6b3a1f'] as const
  if (roar) c.plate([[30, 19 - up], [20, 25 - up], [32, 23 - up]], beak)
  c.plate([[30, 11 - up], [20, 14 - up], [15, 21 - up], [21, 19 - up], [31, 19 - up]], beak)
  eye(c, 30, 11 - up, 6, glow)
  if (extra === 'crown') crown(c, 28, 8 - up, 13)
  if (extra === 'horns') both((s) => horn(c, [[36 + s * 5, 8 - up, 2.2], [36 + s * 11, 2, 0.8]]))
}

/** A rotten old tree that walks on its roots. */
export const treant: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  for (const [x, w] of [[14, 3], [25, 4], [37, 4], [49, 4], [60, 3]] as const) c.limb([[37 + (x - 37) * 0.35, 44, w + 2], [37 + (x - 37) * 0.8, 53, w], [x, 57, 1]], main)
  both((s) => {
    const hand = roar ? 6 : 40
    c.limb([[37 + s * 10, 30 - up, 5], [37 + s * 24, 27 - up, 4], [37 + s * 29, hand + (roar ? 8 : -4), 3.4]], main)
    for (const dx of [-5, 0, 4]) c.limb([[37 + s * 29, hand + (roar ? 8 : -4), 2], [37 + s * 29 + dx, hand + (roar ? 0 : 6), 0.8]], main)
  })
  c.plate([[25, 14 - up], [49, 14 - up], [48, 32 - up], [53, 50], [21, 50], [26, 32 - up]], main)
  for (const [x, y, h] of [[29, 38, 8], [45, 36, 10], [37, 42, 7]] as const) c.line(x, y, x + 1, y + h, main[3])
  for (const [x, y, r] of [[18, 14, 9], [56, 14, 9], [28, 8, 9], [46, 8, 9], [37, 7, 9]] as const) c.ball(x, y - up + 1, r, r * 0.8, second)
  for (const [x, y] of [[17, 11], [30, 5], [44, 10], [57, 12]] as const) c.ball(x, y - up, 1.6, 1.6, [glow, glow, glow, K], false)
  eye(c, 28, 22 - up, 7, glow, 1)
  eye(c, 39, 22 - up, 7, glow)
  const open = roar ? 9 : 4
  c.plate([[28, 31 - up], [33, 33 - up], [37, 31 - up], [41, 33 - up], [46, 31 - up], [43, 32 - up + open], [31, 32 - up + open]], [K, K, K, K])
  for (const x of [32, 37, 41]) c.rect(x, 33 - up, 2, 2, main[0])
  if (extra === 'crown') crown(c, 29, 5 - up + 2, 16)
  if (extra === 'horns') both((s) => c.limb([[37 + s * 8, 8, 2], [37 + s * 15, 3, 1.4], [37 + s * 22, 1, 0.8]], BONE))
}
