import type { Joint } from './bossClay'
import { both, crown, eye, GOLD, horn, K, STEEL, teeth, type Body } from './bossBodies'

/** A floating eye with smaller eyes on stalks. */
export const watcher: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  const stalks: readonly (readonly Joint[])[] = [
    [[24, 18, 3], [14, 12, 2.4], [9, 5 + up, 2]], [[31, 13, 3], [27, 6, 2.4], [24, 3 + up, 2]],
    [[43, 13, 3], [47, 6, 2.4], [51, 3 + up, 2]], [[50, 18, 3], [60, 12, 2.4], [65, 5 + up, 2]],
  ]
  for (const stalk of stalks) {
    const [x, y] = stalk.at(-1)!
    c.limb(stalk.map(([a, b, r]) => [a, b - up, r] as const), main)
    c.ball(x, y - up + 1, 4, 4, ['#ffffff', '#f2ecff', '#c9b8ea', '#7f6fae'])
    c.rect(x - 2, y - up, 2, 3, K)
  }
  both((s) => c.limb([[37 + s * 14, 44, 4], [37 + s * 20, 50, 3], [37 + s * 17, 56 - up, 1.4]], second))
  c.limb([[37, 46, 4], [38, 53, 2.6], [35, 57 - up, 1.2]], second)
  c.ball(37, 32 - up, 22, 19, main)
  for (const [x, y, r] of [[54, 24, 2.5], [55, 37, 2], [21, 42, 2]] as const) c.ball(x, y - up, r, r, second, false)
  c.ball(34, 28 - up, 13, 11, ['#ffffff', '#f2ecff', '#c9b8ea', '#7f6fae'])
  for (const [x, y, dx] of [[44, 24, -3], [45, 31, -4], [25, 34, 3]] as const) c.line(x, y - up, x + dx, y - up + 1, '#e5484d')
  c.ball(31, 28 - up, 7.5, 7.5, ['#ffffff', glow, second[1], second[2]])
  c.rect(29, 23 - up, 3, 11, K)
  c.rect(28, 25 - up, 5, 7, K)
  c.rect(27, 24 - up, 2, 2, '#ffffff')
  c.plate([[17, 20 - up], [37, 15 - up], [51, 19 - up], [47, 23 - up], [33, 20 - up], [20, 26 - up]], main)
  const open = roar ? 8 : 3
  c.rect(24, 42 - up, 24, open, K)
  teeth(c, 25, 42 - up, 8, true, roar ? 4 : 3)
  if (roar) teeth(c, 26, 41 - up + open, 7, false, 3)
  if (extra === 'crown') crown(c, 28, 15 - up, 18)
  if (extra === 'horns') both((s) => horn(c, [[37 + s * 17, 20 - up, 3.6], [37 + s * 27, 22 - up, 2.6], [37 + s * 32, 15 - up, 0.9]]))
}

/** A war machine on two legs, with a cannon for an arm. */
export const mech: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  both((s) => {
    c.limb([[37 + s * 9, 42, 4], [37 + s * 14, 48, 3.4]], STEEL)
    c.plate([[37 + s * 14 - 6, 47], [37 + s * 14 + 6, 47], [37 + s * 14 + 8, 58], [37 + s * 14 - 8, 58]], main)
    c.rect(37 + s * 14 - 4, 51, 8, 1, main[3])
  })
  both((s) => c.plate([[37 + s * 16, 4 - up], [37 + s * 24, 2 - up], [37 + s * 25, 18 - up], [37 + s * 16, 18 - up]], second))
  c.limb([[55, 26 - up, 4], [63, 34 - up, 3.5]], STEEL)
  c.plate([[57, 32 - up], [70, 32 - up], [69, 46 - up], [58, 46 - up]], main)
  for (const x of [58, 63, 67]) c.rect(x, 46 - up, 2, 4, '#aab2c8')
  c.plate([[21, 16 - up], [53, 16 - up], [58, 30 - up], [50, 44 - up], [24, 44 - up], [16, 30 - up]], main)
  c.plate([[27, 26 - up], [47, 26 - up], [43, 38 - up], [31, 38 - up]], ['#33265a', '#1f1640', '#120a28', K])
  c.ball(37, 31 - up, 4, 4, [glow, glow, second[1], second[2]])
  for (const [x, y] of [[23, 20], [51, 20], [27, 40], [47, 40]] as const) c.rect(x, y - up, 2, 2, main[0])
  c.plate([[28, 5 - up], [46, 5 - up], [49, 17 - up], [25, 17 - up]], main)
  c.rect(27, 9 - up, 20, 5, K)
  c.rect(28, 10 - up, 18, 3, second[3])
  c.rect(29 + up * 2, 10 - up, 7, 3, glow)
  c.rect(31 + up * 2, 10 - up, 2, 3, '#ffffff')
  const recoil = roar ? 3 : 0
  c.limb([[20, 26 - up, 6], [12 + recoil, 30 - up, 5.5]], STEEL)
  c.plate([[2 + recoil, 24 - up], [17 + recoil, 22 - up], [17 + recoil, 40 - up], [2 + recoil, 38 - up]], main)
  c.rect(0 + recoil, 23 - up, 4, 17, K)
  c.rect(1 + recoil, 24 - up, 2, 15, '#aab2c8')
  c.rect(1 + recoil, 28 - up, 2, 7, roar ? '#ffffff' : glow)
  c.rect(8 + recoil, 29 - up, 6, 2, main[3])
  if (extra === 'crown') crown(c, 29, 7 - up, 16)
  if (extra === 'horns') both((s) => c.limb([[37 + s * 6, 6 - up, 1.6], [37 + s * 11, 2, 1]], GOLD))
  if (extra === 'antenna') {
    c.line(37, 5 - up, 37, 1, K, 2)
    c.ball(37, 2, 2, 2, [glow, glow, glow, glow])
  }
}

/** An enormous spider on eight legs. */
export const spider: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  const legs = (s: 1 | -1, front: boolean) => {
    for (const [n, knee, foot, high] of [[0, 26, 33, 14], [1, 22, 28, 20], [2, 18, 20, 27], [3, 14, 13, 33]] as const) {
      if (front !== n > 1) continue
      const lift = roar && s < 0 && n < 2 ? 12 : 0
      c.limb([[37 + s * 6, 36 - up, 3], [37 + s * knee, high - up - lift / 2, 2.4], [37 + s * foot, 57 - lift * 2, 1]], main)
      c.ball(37 + s * knee, high - up - lift / 2, 2.6, 2.6, second)
    }
  }
  legs(1, false)
  legs(-1, false)
  c.ball(41, 22 - up, 19, 17, main)
  c.plate([[41, 9 - up], [47, 15 - up], [43, 21 - up], [48, 29 - up], [34, 29 - up], [39, 21 - up], [35, 15 - up]], second)
  legs(1, true)
  legs(-1, true)
  c.ball(33, 40 - up, 13, 10, main)
  eye(c, 23, 36 - up, 7, glow, 1)
  eye(c, 34, 36 - up, 7, glow)
  for (const [x, y] of [[22, 32], [27, 31], [36, 31], [41, 32]] as const) {
    c.rect(x, y - up, 3, 3, K)
    c.rect(x, y - up, 2, 2, glow)
  }
  both((s) => c.limb([[33 + s * 5, 47 - up, 2.6], [33 + s * (roar ? 9 : 6), 52, 2], [33 + s * (roar ? 6 : 2), 57, 0.8]], ['#ffffff', '#f2ecff', '#c9b8ea', '#7f6fae']))
  if (extra === 'crown') crown(c, 25, 32 - up, 16)
  if (extra === 'horns') both((s) => horn(c, [[33 + s * 9, 33 - up, 2.4], [33 + s * 13, 27 - up, 1.8], [33 + s * 10, 22 - up, 0.8]]))
}
