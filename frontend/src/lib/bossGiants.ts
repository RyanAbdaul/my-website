import { both, crown, eye, horn, K, teeth, wing, type Body } from './bossBodies'

export const dragon: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  wing(c, [44, 28 - up], [[34, 3 + up * 3], [50, 1 + up * 3], [64, 7 + up * 2], [70, 22 + up]], second, main)
  c.limb([[52, 48, 7], [63, 52, 4.5], [69, 46, 2.5], [68, 39, 1]], main)
  c.plate([[65, 40], [68, 32], [71, 40]], second)
  c.limb([[52, 46, 6], [54, 53, 4], [50, 56, 3]], main)
  c.ball(42, 42 - up, 14, 13, main)
  c.limb([[36, 40 - up, 8], [32, 45 - up, 6], [33, 50, 5]], second)
  c.limb([[37, 36 - up, 8], [32, 25 - up, 6.5], [25, 18 - up, 6]], main)
  for (let n = 0; n < 4; n++) c.plate([[33 + n * 4, 17 - up + n * 5], [40 + n * 4, 14 - up + n * 5], [38 + n * 4, 22 - up + n * 5]], second)
  c.limb([[34, 48, 6], [31, 54, 4], [27, 56, 3]], main)
  horn(c, [[27, 11 - up, 2.6], [34, 6 - up, 2], [40, 6 - up, 0.8]])
  if (roar) {
    c.limb([[21, 22 - up, 4], [10, 27 - up, 2.6]], main)
    c.flat([[20, 15 - up], [6, 18 - up], [9, 25 - up], [20, 22 - up]], '#8c1f2b')
  } else c.limb([[21, 20 - up, 4], [9, 21 - up, 2.6]], main)
  c.limb([[25, 14 - up, 7], [16, 14 - up, 5], [7, 16 - up, 3.6]], main)
  teeth(c, 6, 20 - up, 5, true, 3)
  c.put(6, 14 - up, K)
  eye(c, 18, 10 - up, 5, glow)
  if (extra === 'crown') crown(c, 19, 9 - up, 12)
  if (extra === 'spikes') for (let n = 0; n < 3; n++) horn(c, [[15 + n * 6, 9 - up, 1.8], [18 + n * 6, 2 - up, 0.6]])
  for (const x of [24, 28, 46, 50]) c.rect(x, 57, 2, 2, '#ffffff')
}

export const titan: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  const lift = roar ? 12 : 0
  c.plate([[24, 44], [35, 44], [35, 58], [20, 58]], main)
  c.plate([[39, 44], [50, 44], [54, 58], [39, 58]], main)
  both((s) => {
    c.limb([[37 + s * 19, 22 - up, 7], [37 + s * 27, 33 - up - lift, 6]], main)
    c.ball(37 + s * 28, 42 - up - lift * 2, 7.5, 7.5, main)
    c.rect(37 + s * 28 - 4, 42 - up - lift * 2, 8, 1, main[3])
  })
  c.plate([[18, 18 - up], [56, 18 - up], [60, 30 - up], [50, 46], [24, 46], [14, 30 - up]], main)
  both((s) => c.ball(37 + s * 19, 19 - up, 8, 6.5, second))
  c.plate([[28, 5 - up], [46, 5 - up], [49, 19 - up], [44, 24 - up], [30, 24 - up], [25, 19 - up]], main)
  eye(c, 28, 12 - up, 6, glow, 1)
  eye(c, 39, 12 - up, 6, glow)
  c.rect(31, roar ? 18 - up : 20 - up, 12, roar ? 5 : 2, K)
  for (let n = 0; n < 4; n++) c.rect(32 + n * 3, 19 - up, 2, 2, second[0])
  // Its heart, and the cracks that lead to it.
  c.ball(37, 34 - up, 5, 5, [glow, glow, second[1], second[2]])
  for (const [x, y, dx, dy] of [[31, 32, -1, -1], [43, 32, 1, -1], [32, 39, -1, 1], [42, 39, 1, 1]] as const)
    for (let n = 0; n < 8; n++) c.mark(x + dx * n, y - up + dy * Math.floor(n / 2) + (n % 2), glow)
  if (extra === 'horns') both((s) => horn(c, [[37 + s * 9, 8 - up, 3], [37 + s * 16, 5 - up, 2.4], [37 + s * 18, 1, 0.8]], second))
  if (extra === 'crown') crown(c, 29, 9 - up, 16)
  if (extra === 'towers')
    both((s) => {
      const x = 37 + s * 19
      c.plate([[x - 5, 14 - up], [x - 5, 5 - up], [x - 2, 5 - up], [x - 2, 8 - up], [x + 2, 8 - up], [x + 2, 5 - up], [x + 5, 5 - up], [x + 5, 14 - up]], main)
    })
}
