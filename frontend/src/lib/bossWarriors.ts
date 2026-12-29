import { BONE, both, crown, eye, GOLD, horn, K, STEEL, teeth, type Body } from './bossBodies'

/** Black armour, a cape and a sword as long as he is. */
export const knight: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  c.plate([[30, 18 - up], [52, 18 - up], [66, 56], [58, 53], [52, 58], [45, 54], [38, 58]], second)
  both((s) => {
    c.plate([[37 + s * 3, 40], [37 + s * 12, 40], [37 + s * 13, 53], [37 + s * 4, 53]], main)
    c.plate([[37 + s * 8 - 7, 52], [37 + s * 8 + 5, 52], [37 + s * 8 + 5, 58], [37 + s * 8 - 9, 58]], main)
    c.ball(37 + s * 8, 46, 3.6, 3.6, second)
  })
  c.limb([[51, 25 - up, 5.5], [56, 34 - up, 4.5], [53, 41 - up, 4.5]], main)
  c.plate([[24, 19 - up], [50, 19 - up], [49, 34 - up], [45, 44], [29, 44], [25, 34 - up]], main)
  c.plate([[33, 23 - up], [41, 23 - up], [39, 37 - up], [37, 40 - up], [35, 37 - up]], second)
  c.rect(28, 41, 18, 3, GOLD[1])
  c.rect(35, 40, 4, 5, GOLD[0])
  c.plate([[26, 4 - up], [47, 4 - up], [49, 16 - up], [43, 22 - up], [31, 22 - up], [25, 16 - up]], main)
  c.rect(26, 11 - up, 19, 5, K)
  eye(c, 27, 12 - up, 5, glow, 1)
  eye(c, 37, 12 - up, 5, glow)
  c.line(34, 16 - up, 34, 21 - up, K)
  for (const x of [30, 38]) c.line(x, 18 - up, x, 20 - up, K)
  // The sword: over his shoulder, or swung down in front of him.
  const tip = roar ? [2, 40] as const : [7, 1] as const
  const hand = roar ? [19, 31] as const : [17, 35] as const
  c.limb([[hand[0], hand[1], 2.6], [tip[0], tip[1], 2.2]], extra === 'fire' ? ['#fff0b8', '#ffc540', '#e5484d', '#8c1f2b'] : STEEL)
  c.line(hand[0] - 1, hand[1] - 2, tip[0], tip[1] + 3, glow)
  c.limb([[hand[0] - 4, hand[1] - (roar ? 5 : 1), 1.4], [hand[0] + 4, hand[1] + (roar ? 3 : -2), 1.4]], GOLD)
  c.limb([[25, 25 - up, 5.5], [20, 33 - up, 4.5], [hand[0], hand[1] + 2, 4]], main)
  both((s) => c.ball(37 + s * 14, 21 - up, 7, 6, main))
  both((s) => horn(c, [[37 + s * 15, 17 - up, 2.4], [37 + s * 20, 11 - up, 0.8]], second))
  if (extra === 'crown') crown(c, 28, 7 - up, 17)
  if (extra === 'horns') both((s) => horn(c, [[37 + s * 9, 8 - up, 3], [37 + s * 17, 6 - up, 2.4], [37 + s * 18, 0, 0.8]]))
  if (extra === 'fire') c.plate([[33, 6 - up], [36, 0], [46, 1], [55, 8 - up], [46, 7 - up]], second)
}

/** A gorilla twice as wide as a door. */
export const beast: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  both((s) => c.limb([[37 + s * 9, 42, 7], [37 + s * 12, 52, 5.5], [37 + s * 9, 56, 4]], main))
  c.ball(37, 32 - up, 21, 18, main)
  c.ball(37, 36 - up, 11, 11, second)
  c.line(37, 28 - up, 37, 44 - up, second[3])
  for (const y of [35, 40]) c.line(29, y - up, 45, y - up, second[3])
  both((s) => {
    const y = roar ? 6 : 51
    c.limb([[37 + s * 18, 24 - up, 8], [37 + s * 28, roar ? 20 : 36, 6.5], [37 + s * 27, y, 6]], main)
    c.ball(37 + s * 27, roar ? 7 : 52, 7, 6, second)
    for (let n = 0; n < 3; n++) c.rect(37 + s * 27 - 4 + n * 3, roar ? 4 : 53, 1, 4, second[3])
  })
  c.ball(37, 16 - up, 11, 12, main)
  c.ball(36, 21 - up, 9.5, 7, second)
  c.limb([[27, 13 - up, 2.6], [37, 14 - up, 2.6], [47, 13 - up, 2.6]], main)
  eye(c, 28, 16 - up, 6, glow, 1)
  eye(c, 38, 16 - up, 6, glow)
  c.rect(33, 21 - up, 2, 1, K)
  c.rect(37, 21 - up, 2, 1, K)
  c.rect(29, 23 - up, 14, roar ? 6 : 2, K)
  teeth(c, 29, 23 - up, 5, true, roar ? 3 : 2)
  both((s) => c.limb([[36 + s * 6, 28 - up, 1.6], [36 + s * 7, 21 - up, 0.8]], BONE))
  if (extra === 'crown') crown(c, 29, 7 - up, 16)
  if (extra === 'horns') both((s) => horn(c, [[37 + s * 9, 9 - up, 3.4], [37 + s * 18, 9 - up, 2.8], [37 + s * 21, 2, 0.9]]))
  if (extra === 'chains') for (const s of [-1, 1]) for (let n = 0; n < 3; n++) c.rect(37 + s * 27 - 7, (roar ? 13 : 42) + n * 2, 14, 1, n % 2 ? '#ffffff' : '#565d73')
}

/** A walking fortress with two pincers. */
export const crab: Body = (c, { main, second, eye: glow, extra }, { up, roar }) => {
  both((s) => {
    for (const [knee, foot, y] of [[27, 33, 42], [22, 26, 45], [16, 18, 48]] as const) c.limb([[37 + s * 12, 42, 3.4], [37 + s * knee, y - 4 - up, 2.8], [37 + s * foot, 57, 1.2]], main)
  })
  both((s) => {
    const open = roar ? 5 : 2
    const y = roar ? 13 : 20
    c.limb([[37 + s * 17, 34 - up, 4.5], [37 + s * 28, 32 - up, 4], [37 + s * 27, y + 6, 4]], main)
    c.ball(37 + s * 26, y + 1, 7, 7, main)
    c.limb([[37 + s * 28, y - 1, 4], [37 + s * (28 + open), y - 9, 2.6], [37 + s * 27, y - 12, 0.8]], main)
    c.limb([[37 + s * 23, y - 1, 3], [37 + s * (21 - open / 2), y - 7, 2], [37 + s * 23, y - 11, 0.8]], main)
  })
  c.plate([[18, 32 - up], [24, 22 - up], [31, 17 - up], [43, 17 - up], [50, 22 - up], [56, 32 - up]], second)
  for (const [x, y] of [[27, 21], [37, 16], [47, 21]] as const) c.plate([[x - 4, y + 3 - up], [x, y - 7 - up], [x + 4, y + 3 - up]], main)
  c.ball(37, 38 - up, 21, 12, main)
  both((s) => {
    c.limb([[37 + s * 6, 32 - up, 2], [37 + s * 7, 26 - up, 2]], main)
    c.ball(37 + s * 7, 25 - up, 4, 4, BONE)
  })
  eye(c, 27, 24 - up, 6, glow, 1)
  eye(c, 41, 24 - up, 6, glow)
  c.rect(28, 39 - up, 18, roar ? 7 : 4, K)
  teeth(c, 29, 39 - up, 6, true, 3)
  if (roar) teeth(c, 30, 44 - up, 5, false, 3)
  if (extra === 'crown') crown(c, 30, 19 - up, 14)
  if (extra === 'horns') both((s) => horn(c, [[37 + s * 14, 26 - up, 2.6], [37 + s * 16, 16 - up, 1.8], [37 + s * 12, 10 - up, 0.8]]))
}
