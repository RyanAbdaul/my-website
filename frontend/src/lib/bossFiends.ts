import type { Joint, Point } from './bossClay'
import { BONE, both, crown, eye, GOLD, horn, K, STEEL, teeth, wing, type Body } from './bossBodies'

export const kraken: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  const reach = roar ? 10 : 0
  const arm = (joints: readonly Joint[]) => {
    c.limb(joints, main)
    for (const [x, y, r] of joints.slice(1, -1)) c.ball(x - 0.5, y + r * 0.35, r * 0.4, r * 0.4, second, false)
  }
  arm([[46, 40, 5], [60, 36 + up, 4], [67, 24 - reach / 2, 3], [61, 15 - reach / 2, 1.5]])
  arm([[28, 40, 5], [14, 34 - up, 4], [6, 22 - reach, 3], [12, 13 - reach / 2, 1.5]])
  c.ball(37, 20 - up, 17, 18, main)
  c.ball(37, 34 - up, 14, 10, main, false)
  for (const [x, y, r] of [[45, 8, 2.5], [50, 15, 2], [40, 5, 1.5]] as const) c.ball(x, y - up, r, r, second, false)
  arm([[45, 42, 5], [56, 48, 4.5], [66, 52 - up, 3], [68, 44, 1.5]])
  arm([[29, 42, 5], [18, 48, 4.5], [8, 53 - up, 3], [4, 45, 1.5]])
  arm([[41, 44, 5], [46, 53, 4], [55, 56, 2.5]])
  arm([[33, 44, 5], [29, 53, 4], [19, 56, 2.5]])
  eye(c, 25, 24 - up, 8, glow, 1)
  eye(c, 40, 24 - up, 8, glow)
  if (roar) {
    c.ball(37, 37 - up, 6, 5, [K, '#8c1f2b', '#4a0f1a', K])
    teeth(c, 33, 33 - up, 3, true)
  } else c.plate([[33, 34 - up], [41, 34 - up], [37, 41 - up]], GOLD)
  if (extra === 'crown') crown(c, 29, 10 - up, 16)
  if (extra === 'horns') both((s) => horn(c, [[37 + s * 12, 8 - up, 3], [37 + s * 20, 5 - up, 2], [37 + s * 21, 1, 0.8]]))
}

export const demon: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  both((s) => {
    const tip = (x: number, y: number): Point => [37 + s * x, y]
    wing(c, tip(8, 28 - up), [tip(15, 5 + up * 3), tip(29, 6 + up * 3), tip(34, 20 + up * 2), tip(29, 34)], second, main)
  })
  both((s) => c.limb([[37 + s * 7, 42, 6], [37 + s * 11, 50, 4.5], [37 + s * 9, 56, 3.5]], main))
  c.ball(37, 34 - up, 13, 13, main)
  both((s) => c.ball(37 + s * 5.5, 30 - up, 6, 4.5, main, false))
  for (let n = 0; n < 3; n++) c.rect(33, 37 - up + n * 3, 8, 1, main[3])
  both((s) => {
    const y = roar ? 14 : 44
    c.limb([[37 + s * 13, 27 - up, 5.5], [37 + s * 20, roar ? 22 : 35, 4.5], [37 + s * 21, y, 4.5]], main)
    for (let n = 0; n < 3; n++) c.rect(37 + s * 21 - 4 + n * 3, roar ? y - 7 : y + 3, 2, 4, '#ffffff')
  })
  both((s) => horn(c, [[37 + s * 6, 13 - up, 3.4], [37 + s * 14, 10 - up, 2.8], [37 + s * 16, 2, 1]], extra === 'gold' ? GOLD : BONE))
  if (extra === 'fire') for (let n = 0; n < 4; n++) c.plate([[30 + n * 4, 12 - up], [32 + n * 4, 1 + (n % 2) * 3], [35 + n * 4, 12 - up]], ['#fff0b8', '#ffc540', '#e5484d', '#8c1f2b'])
  c.ball(37, 18 - up, 9, 9, main)
  c.plate([[30, 22 - up], [44, 22 - up], [40, 29 - up], [34, 29 - up]], main, false)
  eye(c, 30, 15 - up, 5, glow, 1)
  eye(c, 39, 15 - up, 5, glow)
  c.rect(32, 22 - up, 10, roar ? 5 : 2, K)
  teeth(c, 32, 22 - up, 4, true, roar ? 3 : 2)
  if (extra === 'chains') for (let n = 0; n < 9; n++) c.ball(27 + n * 2.6, 32 - up + Math.sin(n / 2.6) * 6, 1.6, 1.3, STEEL)
}
