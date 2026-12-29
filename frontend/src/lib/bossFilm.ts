import { attack, ELEMENTS } from './bossAttacks'
import { BLOW, BLOWS, DOWN, LOW, OUT, running, UP } from './bossBlows'
import { artOf, blowOf, type Boss } from './bosses'
import { bolt, fast, flicker, gather, greatSword, mix, rays, ring, slow } from './bossLight'
import { placeOf } from './bossPlace'
import type { SceneName } from './sprites'
import { along, createStage, random, type Stage } from './stage'

/**
 * How the boss of a course falls: a film of half a minute. It is worked out from the time alone, so any moment of it can
 * be drawn on its own. Times are in twelfths of a second, like those of the other fights, but it runs twice as smoothly.
 */
export const FILM_FPS = 24
export const TICKS = 12
export const CUES = {
  /** Its eyes open in the dark, lightning, and it roars. */
  flash: 14, roar: 26, name: 32, nameOff: 60,
  /** He walks in, and it attacks three times. The third one hits. */
  first: 74, second: 98, third: 122, down: 134,
  /** The approved project: its light comes down into his sword. */
  light: 152, rise: 170, ready: 188,
  /** The last blow starts, and lands. */
  blow: 196, land: 196 + BLOW,
  /** Light breaks out of the boss, and it goes off. */
  burst: 196 + BLOW + 42,
  /** The sun comes up. */
  dawn: 196 + BLOW + 50, prize: 196 + BLOW + 84, panel: 196 + BLOW + 112,
} as const
const LOOP = 96
/** After the panel is there, the end goes round until the film is closed. */
export const filmTime = (f: number) => (f < CUES.panel + LOOP ? f : CUES.panel + ((f - CUES.panel) % LOOP))

type Film = { boss: Boss; scene?: SceneName; width: number; height: number }
type Part = { s: Stage; f: number; boss: Boss; roar: string[]; eyes: string; mouth: readonly [number, number] }

export function drawBossFilm(image: { data: Uint8ClampedArray }, film: Film, at: number) {
  const f = filmTime(at)
  const { boss, scene = boss.scene, width, height } = film
  const art = artOf(boss.id)
  const s = createStage(image.data, art, Math.floor(f), placeOf(scene, f >= CUES.dawn ? 'dawn' : 'night', width, height))
  const part: Part = { s, f, boss, roar: art.roar, eyes: art.eyes, mouth: [s.itsHome + 10, s.itsTop + s.h * 0.38] }
  if (f < CUES.name + 4) entrance(part)
  else if (f < CUES.down) battle(part)
  else if (f < CUES.blow) light(part)
  else if (f < CUES.land) BLOWS[blowOf(boss, BLOWS.length)]!.draw(s, f - CUES.blow, { element: boss.element, roar: art.roar })
  else if (f < CUES.burst) breaking(part)
  else after(part, at)
  if (f < CUES.panel) s.bars(Math.min(6, Math.floor(f)))
}

/** In the dark there are only two eyes. Then lightning shows how large it is. */
function entrance({ s, f, roar, eyes }: Part) {
  const lit = f >= CUES.flash
  const flash = lit && (f < CUES.flash + 2 || (f > CUES.flash + 5 && f < CUES.flash + 7))
  const dark = f < CUES.roar - 4 && !flash
  s.dim(dark ? (lit ? 0.32 : 0.12) : 1)
  if (dark) s.foe({ ink: '#05020e', keep: f > 5 && !(f > 9 && f < 10) ? eyes : '', shadow: false })
  else {
    const loud = f >= CUES.roar
    s.foe({ art: loud ? roar : undefined })
    if (flash) for (const x of [s.cx - 30, s.cx + 24]) bolt(s, x, 0, s.ground, Math.floor(f) + x, ELEMENTS.storm, 5)
    if (loud) for (let n = 0; n < 3; n++) ring(s, s.itsHome + 14, s.itsTop + s.h * 0.4, ((f - CUES.roar) * 7 + n * 16) % 90, 1, '#e4d8ff', 0.7)
    if (loud) s.shake(flicker(f) ? 2 : -2, flicker(f, 2) ? 1 : 0)
  }
  if (Math.floor(f) === CUES.roar) s.impact()
}

/** Leap over the first, slide under the second, and the third one hits. */
function battle({ s, f, boss, roar, mouth }: Part) {
  const { first, second, third } = CUES
  const turn = f < second - 6 ? first : f < third - 6 ? second : third
  const t = f - turn
  const busy = f > first - 9
  const charging = busy && t < 0
  const firing = busy && t >= 0 && t < 14
  s.foe({ x: s.itsHome - (firing ? 2 : 0), art: firing || f < CUES.nameOff - 12 ? roar : undefined })
  const target = [s.home + 5, s.ground - (turn === second ? 14 : 8)] as const

  if (f < first - 6) {
    // He is very small, and walks in all the same.
    const x = mix(-14, s.home, along(f, CUES.nameOff - 14, first - 8))
    if (f > CUES.nameOff - 14) s.boy({ x, ...(x < s.home ? running(f) : {}), pose: { hx: 6, hy: 2, angle: -62 } })
    return
  }
  if (turn === first) {
    const up = Math.sin(Math.PI * along(t, 1, 13))
    s.boy({ x: s.home + 14 * along(t, 1, 13), y: up * 46, pose: up > 0.1 ? UP : LOW, legs: up > 0.1 ? 'jump' : 'lunge', kneel: t > -4 && t < 1 })
    if (t > 13) s.dust(s.home + 14, t - 13, 1.2)
  } else if (turn === second) {
    const slide = along(t, -3, 13)
    s.boy({ x: s.home + 14 + slide * 8, kneel: slide > 0 && slide < 1, lean: -1, pose: slide > 0 && slide < 1 ? { hx: 7, hy: 1, angle: 10 } : OUT, legs: 'lunge' })
    if (slide > 0 && slide < 1) s.dust(s.home + 6 + slide * 8, t % 9, 0.8)
  } else {
    const hit = t >= 6
    const fly = along(t, 6, 13)
    const x = mix(s.home + 22, s.home - 4, fast(fly))
    if (!hit) s.boy({ x: s.home + 22, pose: { hx: 9, hy: 0, angle: -88 }, legs: 'lunge', lean: -1 })
    else s.boy({ x, y: Math.sin(Math.PI * fly) * 16, pose: { hx: 5, hy: 3, angle: 60 }, legs: 'jump', lean: -1, sad: true, ink: t < 8 ? '#ffffff' : undefined })
    if (hit) s.burst(s.home + 20, s.ground - 12, t - 6, ['#ffffff', ELEMENTS[boss.element].main, ELEMENTS[boss.element].rim], 18, 4)
    if (Math.floor(t) === 6) s.impact()
  }
  if (charging) gather(s, mouth[0], mouth[1], along(t, -9, 0), ELEMENTS[boss.element])
  attack(s, boss.element, mouth, turn === third ? [s.home + 24, s.ground - 12] : target, t / 14, f)
  if (firing) s.quake(Math.floor(t) % 4, 2)
}

/** He is on his knees. Then the project comes: letters of light that fall into the sword. */
function light({ s, f, roar }: Part) {
  const { light: from, rise, ready } = CUES
  const strong = along(f, from, rise)
  const him = s.home - 4
  s.dim(mix(0.75, 0.42, strong))
  s.foe({ art: f < from ? roar : undefined, x: s.itsHome + (f > rise ? 3 + (flicker(f) ? 1 : 0) : 0) })
  if (strong > 0) {
    const wide = 13 * strong
    for (let y = 0; y < s.ground; y++) for (let x = Math.floor(him - wide); x <= him + wide; x++) if ((x + y) % 2 || Math.abs(x - him) < wide * 0.55) s.put(x, y, Math.abs(x - him) < wide * 0.3 ? '#fff0b8' : '#ffc540')
    // Ones, zeros and brackets of light.
    for (let n = 0; n < 40; n++) {
      const part = (random(n, 3) + f * (0.02 + random(n, 4) * 0.03)) % 1
      const angle = random(n, 6) * Math.PI * 2 + f * 0.05
      const away = (1 - part) * (26 + random(n, 5) * 50)
      const [x, y] = [him + Math.cos(angle) * away, s.ground - 16 - (1 - part) * s.ground * 0.85]
      const key = n % 3 ? '#fff0b8' : '#ffffff'
      if (n % 2) s.rect(x, y, 1, 4, key)
      else {
        s.rect(x, y, 3, 1, key)
        s.rect(x, y + 3, 3, 1, key)
        s.rect(x, y, 1, 4, key)
        s.rect(x + 2, y, 1, 4, key)
      }
    }
  }
  const up = f >= rise
  if (up) for (let n = 0; n < 3; n++) ring(s, him, s.ground - 1, ((f - rise) * 5 + n * 14) % 60, 1, '#ffc540', 0.22)
  const jump = up ? Math.sin(Math.PI * along(f, rise, rise + 6)) * 5 : 0
  s.boy({ x: him, y: jump, kneel: !up, sad: f < from + 8, pose: up ? { hx: 8, hy: -8, angle: -86 } : { hx: 10, hy: -9, angle: 84 }, sword: !up, legs: jump > 1 ? 'jump' : 'stand', blade: strong > 0.5 ? ['#ffffff', '#ffc540'] : undefined })
  if (up) greatSword(s, him + 9, s.ground - 15 - jump, -86, mix(14, 44, fast(along(f, rise, ready))), 6, f)
  if (Math.floor(f) === rise) s.fill('#ffffff')
  if (up) s.quake(Math.floor(f - rise), 3)
}

/** For a moment nothing moves. Then the light finds its way out. */
function breaking({ s, f }: Part) {
  const t = f - CUES.land
  if (t < 3) {
    s.foe({ ink: '#ffffff' })
    s.boy({ x: s.home, pose: DOWN, legs: 'lunge' })
    return s.impact()
  }
  if (t < 8) {
    // A black picture with one line of light.
    s.fill('#000000')
    s.foe({ ink: '#ffffff', shadow: false })
    s.line(0, s.cy + 18, s.W, s.cy - 18, '#ffffff', t < 5 ? 3 : 1)
    return
  }
  const strong = along(t, 8, 42)
  s.dim(mix(0.6, 0.25, strong))
  rays(s, s.cx, s.cy, strong * 0.9, f * 2, '#ffc540', 7, s.ground)
  rays(s, s.cx, s.cy, strong * 0.55, -f * 3, '#fff0b8', 11, s.ground)
  const shiver = Math.round(strong * 3)
  // More and more of it turns to light.
  s.foe({ x: s.itsHome + (flicker(f) ? shiver : -shiver) })
  s.eachPixel((px, py, _key, chance) => {
    const crack = Math.abs(Math.sin(px * 0.33 + py * 0.21) + Math.sin(py * 0.27 - px * 0.11 + 2)) < strong * 0.5
    return crack || chance < slow(strong) ? [s.itsHome + px + (flicker(f) ? shiver : -shiver), s.itsTop + py, strong > 0.6 ? '#ffffff' : '#fff0b8'] : undefined
  })
  for (let n = 0; n < 5; n++) s.boom(s.itsHome + random(n, 2) * s.w, s.itsTop + random(n, 3) * s.h, t - 12 - n * 6, 9)
  s.boy({ x: s.home, flip: true, pose: { hx: 9, hy: -5, angle: 90 }, bob: 0 })
  s.shake(flicker(f) ? shiver : -shiver, flicker(f, 2) ? 1 : 0)
}

/** It goes off, the dark is blown away, and he stands in the morning sun. */
function after({ s, f, boss }: Part, at: number) {
  const t = f - CUES.burst
  const { cx, cy } = s
  if (t < 2) return s.fill('#ffffff')
  const dawn = f >= CUES.dawn
  if (!dawn) s.dim(0.5)
  if (dawn) rays(s, Math.round(s.W * 0.66), s.ground - 50, along(f, CUES.dawn, CUES.dawn + 16), at * 0.7, '#fff0b8', 12, s.ground)
  // What is left of it flies in all directions, and out of the picture.
  if (t < 34)
    s.eachPixel((px, py, key, chance) => {
      const [dx, dy] = [px - s.w / 2, py - s.h / 2]
      const power = 0.16 + chance * 0.3
      const [x, y] = [cx + dx * (1 + t * power), cy + dy * (1 + t * power) - t * chance * 3 + 0.09 * t * t]
      return y > s.ground - 1 && chance > 0.4 ? [x, s.ground - 1 - (px % 2), key] : [x, y, t < 5 ? '#ffffff' : key]
    })
  if (t < 26) {
    s.boom(cx, cy, t / 1.8, 40)
    for (let n = 0; n < 6; n++) s.boom(cx + (random(n, 1) - 0.5) * 70, cy + (random(n, 2) - 0.5) * 50, t / 1.5 - n * 1.6, 16)
    for (let n = 0; n < 4; n++) ring(s, cx, cy, fast(along(t, n * 2, 20 + n * 3)) * s.W * 1.1, 3 - Math.floor(n / 2), n % 2 ? '#ffc540' : '#ffffff', 0.8)
  }
  s.burst(cx, cy, t / 2, ['#ffffff', '#ffc540', ...s.crumbs], 40, 9)

  // ------------------------------------------------------------ the morning
  const jumps = f > CUES.panel ? Math.max(0, Math.sin((at - CUES.panel) * (Math.PI * 2) / 24)) * 5 : 0
  const raised = f >= CUES.prize
  // On a wide screen the left half is for the page's words.
  const middle = Math.round(mix(s.home, s.W > s.H * 1.25 ? s.W * 0.7 : s.W / 2 - 2, along(f, CUES.dawn + 8, CUES.prize - 6)))
  const walking = f > CUES.dawn + 8 && f < CUES.prize - 6
  s.boy({ x: middle, y: jumps, ...(walking ? { ...running(f), lean: 0 } : {}), legs: jumps > 1 ? 'jump' : walking ? running(f).legs : 'stand', pose: raised ? UP : f < CUES.dawn ? { hx: 9, hy: -5, angle: 90 } : { hx: 1, hy: 2, angle: 168, behind: true }, sword: !raised })
  if (f > CUES.dawn)
    for (let n = 0; n < Math.round(s.W / 2.6); n++) {
      const rounds = 1 + (n % 2)
      const drop = (random(n, 2) + ((at - CUES.dawn) * rounds) / LOOP) % 1
      if (f < CUES.dawn + 30 && drop * s.ground > (f - CUES.dawn) * 5) continue
      s.rect(random(n, 9) * s.W + Math.sin(drop * 9 + n) * 4, drop * (s.ground + 4) - 4, flicker(f + n, 3) ? 2 : 1, 1 + (n % 2), ['G', 'C', 'P', 'L', 'R', 'W'][n % 6]!)
    }
  // Its soul in a golden medal comes down to him.
  if (f > CUES.prize - 30) {
    const y = mix(-24, s.ground - 48, fast(along(f, CUES.prize - 30, CUES.prize))) - jumps
    medal(s, middle + 9, y, boss, at)
  }
  if (Math.floor(f) === CUES.prize) for (let n = 0; n < 3; n++) ring(s, middle + 9, s.ground - 48, 20 + n * 7, 1, '#ffffff')
  if (t < 12) s.quake(Math.floor(t / 2), 6)
}

/** The medal of a boss: its head and shoulders, half as large, in gold. It turns to the light. */
export function medal(s: Stage, x: number, y: number, boss: Boss, f: number) {
  const { frames, swap } = artOf(boss.id)
  const art = frames[0]
  s.disc(x, y, 19, '#000000')
  s.disc(x, y, 18, '#c07a12')
  s.disc(x, y, 17, '#ffc540')
  s.disc(x, y, 14.5, '#2b1163')
  const step = Math.max(art[0]!.length, art.length) / 26
  for (let py = 0; py < art.length / step; py++)
    for (let px = 0; px < art[0]!.length / step; px++) {
      const key = art[Math.floor(py * step)]![Math.floor(px * step)]!
      const [dx, dy] = [px - art[0]!.length / step / 2, py - art.length / step / 2]
      if (key !== '.' && Math.hypot(dx, dy) < 14) s.put(x + dx, y + dy, swap[key]!)
    }
  const shine = ((f * 1.5) % 60) - 20
  for (let d = -16; d <= 16; d++) for (let w = 0; w < 3; w++) if (Math.hypot(shine + w - d * 0.4, d) < 17) s.put(x + shine + w - d * 0.4, y + d, '#ffffff')
}
