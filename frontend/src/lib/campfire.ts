import { PALETTE, rows } from './sprites'

/** The weekly campfire. Heat rises from the logs and cools on the way, so no two flames are the same. */
export const FIRE_W = 40
export const FIRE_H = 44
export const FIRE_FPS = 14
/** 0: only embers. 4: the week's goal is reached. */
export type FireLevel = 0 | 1 | 2 | 3 | 4
export const levelOf = (done: number, goal: number): FireLevel => (done <= 0 ? 0 : (Math.min(4, Math.max(1, Math.floor((4 * done) / goal))) as FireLevel))

const LOGS = rows(`
  ....KKK..............KKK....
  ...KXXTKK..........KKXXTK...
  ...KTXXXTKKK....KKKXXXTTK...
  ....KKTXXXTTKKKKXXXTTKKK....
  ..KKKKKKTTXXXTXXXTTKKKKKKK..
  .KXXTTXXXKKTXXXTKKXXXTTXXTK.
  KXYXKTTTTXXXKKKXXXTTTTTKXYXK
  KTXTKTTTTTTTTTTTTTTTTTTKTXTK
  .KKK.KKKKKKKKKKKKKKKKKK.KKK.
`)
const FLAMES = ['#5a1a1a', '#8c1f2b', '#c23a2b', '#e8622c', '#ff9a2e', '#ffc540', '#ffe39b', '#fff8dc']
const rgb = (hex: string) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)) as [number, number, number]
const TONES = FLAMES.map(rgb)
const HOT = 36
const FLOOR = FIRE_H - 7

export function newFire(random: () => number = Math.random) {
  const heat = new Float32Array(FIRE_W * FIRE_H)
  let sparks: { x: number; y: number; drift: number; life: number }[] = []

  function step(level: FireLevel) {
    const half = [3, 5, 7, 9, 11][level]!
    const cooling = [9, 3, 2.2, 1.75, 1.42][level]!
    for (let x = 0; x < FIRE_W; x++) {
      const away = Math.abs(x - FIRE_W / 2 + 0.5)
      heat[FLOOR * FIRE_W + x] = away < half ? (HOT - (away / half) * 14) * (0.72 + random() * 0.28) : 0
    }
    for (let y = 0; y < FLOOR; y++)
      for (let x = 0; x < FIRE_W; x++) {
        const from = x + Math.round(random() * 2 - 1)
        // Colder at the sides, so the flame ends in a point.
        const edge = Math.abs(x - FIRE_W / 2 + 0.5) / half
        heat[y * FIRE_W + x] = Math.max(0, (heat[(y + 1) * FIRE_W + Math.min(FIRE_W - 1, Math.max(0, from))] ?? 0) - random() * cooling * (1 + edge))
      }
    sparks = sparks.map((s) => ({ ...s, x: s.x + s.drift, y: s.y - 1.1, life: s.life - 1 })).filter((s) => s.life > 0 && s.y > 0)
    if (level > 1 && random() < level * 0.07) sparks.push({ x: FIRE_W / 2 + (random() - 0.5) * half, y: FLOOR - 8 - level * 2, drift: random() - 0.5, life: 10 + random() * 12 })
  }
  function draw(image: { data: Uint8ClampedArray }) {
    const data = image.data
    data.fill(0)
    const put = (x: number, y: number, [r, g, b]: readonly [number, number, number]) => {
      if (x < 0 || y < 0 || x >= FIRE_W || y >= FIRE_H) return
      data.set([r, g, b, 255], (y * FIRE_W + x) * 4)
    }
    const top = FIRE_H - LOGS.length
    const left = Math.round((FIRE_W - LOGS[0]!.length) / 2)
    LOGS.forEach((line, y) => [...line].forEach((key, x) => key !== '.' && put(left + x, top + y, rgb(PALETTE[key]!))))
    for (let y = 0; y <= FLOOR; y++)
      for (let x = 0; x < FIRE_W; x++) {
        const tone = Math.floor((heat[y * FIRE_W + x]! / HOT) * (TONES.length + 1)) - 1
        if (tone >= 0) put(x, y, TONES[Math.min(TONES.length - 1, tone)]!)
      }
    for (const s of sparks) put(Math.round(s.x), Math.round(s.y), TONES[s.life > 6 ? 5 : 3]!)
  }
  return { step, draw }
}
