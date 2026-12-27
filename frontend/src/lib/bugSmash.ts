import { ARCS, BUG, SHELLS, SWINGS } from './bugFight'
import { createStage, GROUND, type Pose } from './stage'

/** The game on the lost page: bugs walk in from both edges, and he strikes to the left or to the right. */
export const SMASH_FPS = 24
export const HEARTS = 3
/** How far his sword reaches, and how close a bug has to come to bite, in pixels from the middle of him. */
const REACH = 25
const BITE = 9
const SWING = 0.2
const REST = 0.12
const SHELL_NAMES = Object.keys(SHELLS) as (keyof typeof SHELLS)[]

type Side = -1 | 1
type Bug = { side: Side; /** From the middle of the stage. */ away: number; shell: keyof typeof SHELLS; speed: number; /** Seconds since it was hit. */ gone: number | null }
export type Smash = { playing: boolean; over: boolean; time: number; /** How long this round has gone on; it gets harder. */ lasted: number; score: number; hearts: number; bugs: Bug[]; next: number; swing: { side: Side; age: number } | null; facing: Side; hurt: number }

export const newSmash = (playing = false): Smash => ({ playing, over: false, time: 0, lasted: 0, score: 0, hearts: HEARTS, bugs: [], next: 0.5, swing: null, facing: 1, hurt: 9 })

/** He strikes, unless he is still busy with the last one. */
export function strike(game: Smash, side: Side) {
  if (!game.playing || (game.swing && game.swing.age < SWING + REST)) return
  game.swing = { side, age: 0 }
  game.facing = side
}
/** `half`: from the middle to an edge, so the bugs always come from outside. */
export function stepSmash(game: Smash, seconds: number, half: number, random: () => number = Math.random) {
  // He goes on breathing before the game and after it.
  game.time += seconds
  game.hurt += seconds
  if (!game.playing) return
  game.lasted += seconds
  if (game.swing) {
    game.swing.age += seconds
    if (game.swing.age <= SWING) {
      const hit = game.bugs.filter((bug) => bug.gone === null && bug.side === game.swing!.side && bug.away <= REACH).sort((a, b) => a.away - b.away)[0]
      if (hit) {
        hit.gone = 0
        game.score++
      }
    } else if (game.swing.age > SWING + REST) game.swing = null
  }
  for (const bug of game.bugs) {
    if (bug.gone !== null) bug.gone += seconds
    else bug.away -= bug.speed * seconds
  }
  for (const bug of game.bugs.filter((one) => one.gone === null && one.away <= BITE)) {
    game.bugs.splice(game.bugs.indexOf(bug), 1)
    game.hearts--
    game.hurt = 0
  }
  game.bugs = game.bugs.filter((bug) => bug.gone === null || bug.gone < 0.6)
  if (game.hearts <= 0) {
    game.playing = false
    game.over = true
    return
  }
  game.next -= seconds
  if (game.next <= 0) {
    const hard = Math.min(1, game.lasted / 60)
    game.bugs.push({ side: random() < 0.5 ? -1 : 1, away: half + 10, shell: SHELL_NAMES[Math.floor(random() * SHELL_NAMES.length)]!, speed: (26 + hard * 38) * (0.85 + random() * 0.4), gone: null })
    game.next = (1.35 - hard * 0.85) * (0.75 + random() * 0.5)
  }
}

function poseAt(age: number): Pose {
  const keys = SWINGS.slash
  const f = -1 + (age / SWING) * 6
  const i = Math.max(0, keys.filter((key) => key.f <= f).length - 1)
  return keys[Math.min(i, keys.length - 1)]!
}
export function drawSmash(image: { data: Uint8ClampedArray }, game: Smash) {
  const frame = Math.floor(game.time * 12)
  const s = createStage(image.data, 0, frame)
  const middle = Math.round(s.W / 2)

  for (const bug of game.bugs) {
    const [light, dark] = SHELLS[bug.shell]
    const flash = bug.gone !== null && bug.gone < 0.08
    let art = BUG[Math.floor(game.time * 8) % 2]!.map((line) => line.replaceAll('1', light).replaceAll('2', dark))
    if (flash) art = art.map((line) => line.replace(/[^.]/g, 'W'))
    // The drawing looks to the left, so it comes from the right as it is.
    if (bug.side < 0) art = art.map((line) => [...line].reverse().join(''))
    const wide = art[0]!.length
    let x = middle + bug.side * bug.away - (bug.side < 0 ? wide : 0)
    let y = GROUND - 9
    if (bug.gone !== null) {
      const t = bug.gone * 12
      x += bug.side * t * 4
      y += -4.6 * t + 0.6 * t * t
      if (!flash) art = [...art].reverse()
    }
    s.sprite(art, Math.round(x), Math.round(y))
  }

  const age = game.swing?.age ?? 9
  const swinging = age < SWING + REST
  const hurt = game.hurt < 0.5
  const { shoulderY } = s.boy({
    x: middle, flip: game.facing < 0, pose: swinging ? poseAt(Math.min(age, SWING)) : undefined,
    legs: swinging ? 'lunge' : 'stand', kneel: game.over, sad: hurt || game.over, lean: swinging ? 1 : 0,
    bob: !swinging && Math.floor(game.time * 2) % 2 ? 1 : 0, ink: hurt && Math.floor(game.hurt * 12) % 2 === 0 ? 'R' : undefined,
  })
  if (swinging) {
    const [from, to] = ARCS.slash
    if (game.facing > 0) s.sweep(middle + 1, shoulderY, from, to, Math.floor((age / SWING) * 4))
    else s.sweep(middle - 2, shoulderY, 180 - from, 180 - to, Math.floor((age / SWING) * 4))
  }
  if (hurt) s.quake(Math.floor(game.hurt * 12), 2)
}
