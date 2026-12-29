import { BONE, both, crown, eye, horn, K, STEEL, teeth, type Body } from './bossBodies'

/** Hooded, floating, with a scythe. */
export const reaper: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  const swing = roar ? 8 : 0
  c.limb([[14 - swing / 2, 6, 1.4], [20, 56, 1.4]], ['#8f5530', '#6b3a1f', '#45230f', '#2a1408'])
  c.plate([[14 - swing / 2, 3], [30 - swing / 2, 1], [44 - swing, 8], [46 - swing, 16], [36 - swing, 10], [15 - swing / 2, 10]], STEEL)
  c.plate([[36, 14 - up], [50, 24 - up], [58, 44], [62, 58], [54, 53], [48, 58], [42, 53], [36, 58], [30, 53], [23, 58], [26, 40], [27, 24 - up]], main)
  for (const x of [34, 42, 50]) c.line(x, 34, x + 2, 52, main[3])
  c.limb([[47, 28 - up, 5], [40, 36 - up, 4.5], [24, 34 - up, 4]], main)
  c.ball(19, 34 - up, 3, 3, BONE)
  c.limb([[31, 26 - up, 4], [23, 27 - up, 3.5]], main)
  c.ball(17, 26 - up, 3, 3, BONE)
  c.ball(38, 18 - up, 12, 13, main)
  c.ball(34, 20 - up, 8.5, 9, [K, '#120a28', '#0a0418', K])
  c.ball(34, 20 - up, 6.5, 7, BONE)
  c.rect(31, 26 - up, 7, 3, '#c9b8ea')
  eye(c, 28, 17 - up, 5, glow, 1)
  eye(c, 35, 17 - up, 5, glow)
  c.rect(33, 23 - up, 2, 2, K)
  c.rect(30, 27 - up, 8, roar ? 4 : 1, K)
  for (let n = 0; n < 3; n++) c.rect(31 + n * 3, 26 - up, 1, 3, K)
  c.plate([[28, 31 - up], [48, 31 - up], [44, 37 - up], [32, 37 - up]], second)
  c.ball(38, 34 - up, 2.5, 2.5, [glow, glow, glow, K])
  if (extra === 'crown') crown(c, 31, 9 - up, 14)
  if (extra === 'horns') both((s) => horn(c, [[38 + s * 9, 11 - up, 2.8], [38 + s * 16, 7 - up, 2], [38 + s * 15, 1, 0.8]]))
}

/** One huge burning skull with two bone hands. */
export const skull: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  for (let n = 0; n < 9; n++) {
    const x = 11 + n * 6.5
    const tall = 13 + ((n * 7 + up * 5) % 8)
    c.plate([[x - 6, 30], [x + (n % 2 ? 3 : -3), Math.max(1, 15 - tall + Math.abs(n - 4) * 3)], [x + 7, 30]], second)
  }
  c.ball(37, 27 - up, 22, 18, main)
  c.plate([[23, 38 - up], [51, 38 - up], [48, 48 - up], [26, 48 - up]], main)
  both((s) => {
    c.ball(37 + s * 10, 26 - up, 7.5, 7, [K, '#120a28', '#0a0418', K])
    c.ball(37 + s * 9, 27 - up, 3.5, 3.5, [glow, glow, glow, second[2]])
    c.rect(37 + s * 9 - 1, 26 - up, 2, 2, '#ffffff')
    c.limb([[37 + s * 3, 21 - up, 1.8], [37 + s * 18, 15 - up, 2.6]], main)
  })
  c.plate([[37, 31 - up], [40, 37 - up], [34, 37 - up]], [K, K, K, K])
  const open = roar ? 7 : 1
  c.rect(27, 42 - up, 21, 3 + open, K)
  c.plate([[26, 46 - up + open], [49, 46 - up + open], [45, 52 + open / 2], [30, 52 + open / 2]], main)
  for (let n = 0; n < 6; n++) {
    c.rect(28 + n * 3.5, 41 - up, 3, 4, '#ffffff')
    c.rect(28 + n * 3.5, 45 - up + open, 3, 3, '#f2ecff')
  }
  c.line(45, 11 - up, 42, 15 - up, K)
  c.line(42, 15 - up, 45, 19 - up, K)
  both((s) => {
    const y = roar ? 40 : 50
    c.ball(37 + s * 29, y, 5.5, 4.5, main)
    for (let n = 0; n < 4; n++) c.limb([[37 + s * 29 - 4 + n * 2.8, y - 2, 1.4], [37 + s * 29 - 5 + n * 3.4, y - 8, 1.1]], main)
  })
  if (extra === 'crown') crown(c, 26, 12 - up, 22)
  if (extra === 'horns') both((s) => horn(c, [[37 + s * 17, 14 - up, 4], [37 + s * 27, 10 - up, 3], [37 + s * 30, 1, 1]], STEEL))
  if (extra === 'fangs') teeth(c, 29, 44 - up, 2, true, 7, 14)
}
