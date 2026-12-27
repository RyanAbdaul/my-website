import { GUARD } from './bugFight'
import { along, createStage, GROUND, random, type Pose } from './stage'
import { STONE } from './worldArt'

/**
 * The end of a course, as a short film: he pulls the sword out of the stone. Worked out from the frame number alone,
 * like the fights. From LOOP_FROM on he stands there in the light, and that part goes round until the film is closed.
 */
export const ENDING_FPS = 12
/** The frame the sword comes free. */
export const FREE = 58
const LOOP_FROM = 84
const LOOP = 48
export const PANEL_AT = 92
export const endingFrame = (frame: number) => (frame < LOOP_FROM + LOOP ? frame : LOOP_FROM + ((frame - LOOP_FROM) % LOOP))

const CONFETTI = ['G', 'C', 'P', 'L', 'R', 'W'] as const
const UP: Pose = { hx: 8, hy: -8, angle: -86 }

export function drawEnding(image: { data: Uint8ClampedArray }, at: number) {
  const f = endingFrame(at)
  const s = createStage(image.data, 0, f)
  const stoneX = Math.round(s.W / 2) + 6
  const top = GROUND - STONE.length
  const free = f >= FREE
  const his = stoneX - 11

  // ------------------------------------------------------------ the light
  if (free) {
    const strong = along(f, FREE, FREE + 10)
    const [cx, cy] = [his + 9, GROUND - 26]
    for (let y = 0; y < GROUND; y++)
      for (let x = 0; x < s.W; x++) {
        const turn = (Math.atan2(y - cy, x - cx) / Math.PI) * 8 + (at - FREE) * (Math.PI / LOOP)
        const far = Math.hypot(x - cx, y - cy)
        if (((turn % 2) + 2) % 2 < 1 && far < strong * s.W && (far < 34 || (x + y) % 2)) s.put(x, y, far < 20 ? '#7a45d8' : '#4a2aa0')
      }
  } else if (f > 34) {
    // It shines through the cracks before it gives way.
    const high = Math.round(along(f, 34, FREE) * 30)
    for (let n = -4; n <= 4; n++) for (let y = 0; y < high - Math.abs(n) * 3; y++) if ((y + n + f) % 3) s.put(stoneX + n * 2, top - y, y > high * 0.6 ? '#7a45d8' : 'F')
  }

  // ------------------------------------------------------------ the stone, and the sword as long as it is in there
  const pulling = f >= 26 && !free
  const loose = f >= 50 ? 3 : f >= 42 ? 2 : f >= 32 ? 1 : 0
  const jerk = pulling && f % 8 < 3 ? 1 : 0
  if (!free) {
    const y = top - 8 - loose - jerk
    s.rect(stoneX - 2, y - 1, 5, 6, 'K')
    s.rect(stoneX - 1, y, 3, 4, 'X')
    s.rect(stoneX - 1, y - 1, 3, 1, 'G')
    s.rect(stoneX - 6, y + 4, 13, 4, 'K')
    s.rect(stoneX - 5, y + 5, 11, 2, 'G')
    s.rect(stoneX - 2, y + 8, 5, 8, 'K')
    s.rect(stoneX - 1, y + 8, 3, 8, 'C')
    s.rect(stoneX - 1, y + 8, 1, 8, 'I')
  }
  s.shade(stoneX, 13)
  s.sprite(STONE, stoneX - 11, top)
  if (free) s.rect(stoneX - 2, top, 4, 2, 'K')

  // ------------------------------------------------------------ the boy
  if (!free) {
    const x = Math.round(-10 + (his + 10) * along(f, 0, 22))
    const walking = f < 22
    s.boy({
      x: x - jerk, sword: false, legs: walking ? (f % 4 < 2 ? 'jump' : 'stand') : pulling ? 'lunge' : 'stand',
      pose: pulling || f > 23 ? { hx: 9, hy: -9 - loose - jerk, angle: 0 } : { ...GUARD, hx: 3, hy: 4 },
      lean: pulling ? -1 : 0, bob: walking && f % 4 < 2 ? 1 : 0, sad: pulling && f % 8 < 4,
    })
    // He sweats.
    if (pulling && f > 34) for (let n = 0; n < 2; n++) s.block(x - 9 - ((f + n * 4) % 8), GROUND - 19 + ((f + n * 4) % 8) / 2 - n * 3, 1, 'C')
    return s.quake(pulling && f >= 50 ? (f - 50) % 3 : -1, 1)
  }
  const t = f - FREE
  const jump = t < 12 ? Math.round(9 * Math.sin((Math.PI * t) / 12)) : f % 24 < 6 ? 2 : 0
  const { tipX, tipY } = s.boy({ x: his - Math.round(3 * along(t, 0, 6)), y: jump, pose: UP, legs: jump > 1 ? 'jump' : 'stand', reach: 16 })
  // The blade catches the light.
  const shine = t % 24
  if (shine < 5) for (let r = 0; r <= Math.min(shine, 4 - shine) * 3 + 1; r++) for (const [dx, dy] of [[r, 0], [-r, 0], [0, r], [0, -r]] as const) s.put(tipX + dx, tipY + dy, 'W')

  // ------------------------------------------------------------ what flies around
  s.burst(stoneX, top, t, ['W', '3', '1', 'G'], 18, 3.4)
  s.dust(stoneX, t, 1.4)
  if (t > 4)
    for (let n = 0; n < Math.round(s.W / 2.4); n++) {
      // Every piece falls a whole number of times in one round, so the round closes without a jump.
      const rounds = 1 + (n % 2)
      const drop = (random(n, 2) + ((at - FREE) * rounds) / LOOP) % 1
      if (at - FREE < 40 && drop * 58 > (t - 4) * 3) continue
      const x = random(n, 9) * s.W + Math.sin(drop * 9 + n) * 3
      const key = CONFETTI[n % CONFETTI.length]!
      s.rect(x, drop * 58 - 4, (f + n) % 6 < 3 ? 2 : 1, 1 + (n % 2), key)
    }
  if (t < 2) s.fill(t ? 'Z' : 'W')
  s.quake(t - 2, 3)
}
