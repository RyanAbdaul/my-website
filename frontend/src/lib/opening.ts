import { blend, BLACK, CLAUDE, claudeSight, createFilm, drawBlade, drawCity, drawClaude, drawEmbers, drawEyes, drawHead, drawHero, GLARE, ink, noise, WHITE, type Color, type Film, type HeroPose, type Point } from './openingArt'

/**
 * The film that opens the home page. The small Claude everybody knows is as high as a tower: it stamps into the city,
 * its friendly face turns into a monster's, and it fires at the hero. The blast throws him from the left to the right, he
 * digs his feet into the ground behind his sword until he stops, runs back to the left, and cuts it in two. His eyes
 * show how it ends.
 * Everything is worked out from the time alone, so any moment can be drawn on its own.
 */
export const OPENING_FPS = 30
/** The lowest and the narrowest picture the film is made for. */
const LOW = 226
const NARROW = 196

/** The moments of the film, in seconds. */
export const CUES = {
  /** Its friendly face is over: the eyes burn, and the mouth tears open. */
  angry: 0.95,
  /** Its mouth is full and it fires. */
  fire: 2,
  /** He flies in from the left. */
  thrown: 2.2,
  /** His feet find the ground. */
  land: 2.7,
  /** The blast is over. */
  over: 4.3,
  /** He has stopped. */
  stop: 4.7,
  /** His face, close by. */
  face: 5,
  /** He opens his eyes. */
  wake: 5.3,
  /** The whole of him again, about to leap. */
  back: 5.9,
  go: 6.2,
  /** He has left the picture, and is in front of the giant. */
  meet: 7,
  /** His sword goes through it, under its eyes. */
  cut: 7.45,
  /** Its upper half comes off. */
  off: 7.8,
  /** His eyes, and in them the half that flies away. */
  eyes: 8.2,
  /** It explodes. */
  burst: 9.5,
  end: 10.25,
} as const
/** Its feet come down. */
export const STOMPS = [0.3, 0.6, 0.9] as const
export const OPENING_LASTS = CUES.end

/** The size of the drawing for a screen, and how many screen pixels one of its pixels is. */
export function openingSize(width: number, height: number) {
  const scale = Math.max(0.5, Math.min(height / LOW, width / NARROW))
  return { width: Math.ceil(width / scale), height: Math.ceil(height / scale), scale }
}

const mix = (a: number, b: number, t: number) => a + (b - a) * t
/** 0 before `from`, 1 after `to`. */
const along = (time: number, from: number, to: number) => Math.min(1, Math.max(0, (time - from) / (to - from)))
const out = (t: number) => 1 - (1 - t) ** 3
const soft = (t: number) => t * t * (3 - 2 * t)

// ------------------------------------------------------------ his poses
const pose = (hip: Point, torso: number, head: number, near: readonly [number, number, number], far: readonly [number, number, number], hand: Point, blade: number, other: Point): HeroPose => ({
  hipX: hip[0], hipY: hip[1], torso, head, nearX: near[0], nearY: near[1], nearTurn: near[2], farX: far[0], farY: far[1], farTurn: far[2], handX: hand[0], handY: hand[1], blade, otherX: other[0], otherY: other[1],
})
/** Hit in the stomach: arms and legs stay behind while the rest of him flies. */
const THROWN = pose([0, -52], -42, 26, [-58, -48, 34], [-50, -20, 22], [-45, -12], -150, [-42, 8])
const FALLING = pose([2, -52], -20, 14, [-50, -14, 26], [10, -12, 4], [-42, -4], -120, [-36, 12])
const LANDED = pose([4, -34], 8, 6, [-46, 0, 20], [54, 0, -16], [-35, 10], -96, [-26, 12])
/** Behind the sword: one leg dug in to the front, the other one stretched out behind him. */
const BRACED = pose([4, -42], 24, 8, [-46, 0, 14], [66, 0, -30], [-37, 16], -84, [-26, 12])
const PRESSED = pose([10, -36], 17, 13, [-46, 0, 20], [70, 0, -34], [-34, 16], -80, [-26, 12])
const HELD = pose([-2, -46], 30, 4, [-40, 0, 0], [56, 0, -30], [-38, 14], -90, [-26, 12])
/** Out of breath. */
const STOPPED = pose([2, -52], 22, 10, [-28, 0, 0], [34, 0, 0], [-32, 22], -128, [-14, 32])
/** Low, the sword behind him, ready to leap. */
const CROUCHED = pose([10, -44], 34, 8, [-30, 0, 0], [66, 0, -36], [45, 19], 20, [-24, 10])

type Key = readonly [time: number, pose: HeroPose]
const KEYS: readonly Key[] = [
  [CUES.thrown, THROWN], [CUES.land - 0.16, FALLING], [CUES.land, FALLING], [CUES.land + 0.07, LANDED], [CUES.land + 0.24, BRACED],
  [CUES.land + 0.75, PRESSED], [CUES.over - 0.3, BRACED], [CUES.over, HELD], [CUES.stop, HELD], [CUES.stop + 0.24, STOPPED], [CUES.back, STOPPED],
  [CUES.back + 0.2, CROUCHED], [CUES.go, CROUCHED],
]
function running(time: number): HeroPose {
  const step = time * 25
  const foot = (phase: number) => {
    const up = Math.sin(phase)
    return [Math.cos(phase) * 42 + 4, up > 0 ? -up * 32 : 0, up > 0 ? -38 * up : Math.cos(phase) > 0 ? -18 : 10] as const
  }
  const swing = Math.cos(step)
  // One arm trails behind with the sword, the other one swings.
  return pose([-2, -54 - Math.abs(Math.sin(step)) * 6], 30, 5, foot(step), foot(step + Math.PI), [47, 12 + swing * 3], 13 + swing * 3, [-20 + swing * 12, 6 - swing * 6])
}
function poseAt(time: number): HeroPose {
  if (time >= CUES.go) return blend(CROUCHED, running(time - CUES.go), soft(along(time, CUES.go, CUES.go + 0.12)))
  const next = KEYS.findIndex(([at]) => at > time)
  if (next < 0) return KEYS.at(-1)![1]
  if (next === 0) return KEYS[0]![1]
  const [[from, a], [to, b]] = [KEYS[next - 1]!, KEYS[next]!]
  return blend(a, b, soft(along(time, from, to)))
}

// ------------------------------------------------------------ where he is
const FLIGHT = 270
const FLIES = CUES.land - CUES.thrown
const SLIDES = CUES.stop - CUES.land
/** He touches the ground as fast as he flew, and slows down evenly. */
const SLIDE = (FLIGHT / FLIES) * (SLIDES / 2)
/** His place in the world, to the right. */
export function heroAt(time: number) {
  if (time < CUES.land) return FLIGHT * along(time, CUES.thrown, CUES.land)
  const place = FLIGHT + SLIDE * (1 - (1 - along(time, CUES.land, CUES.stop)) ** 2)
  return time < CUES.go ? place : place - 1500 * (time - CUES.go) ** 1.6
}
const speedAt = (time: number) => (heroAt(time + 0.01) - heroAt(time - 0.01)) / 0.02
/** His place in the picture. */
export function heroOnScreen(time: number, W: number) {
  const stops = W * 0.6
  if (time < CUES.land) return mix(-80, W * 0.4, along(time, CUES.thrown, CUES.land) ** 0.85)
  if (time < CUES.go) return mix(W * 0.4, stops, 1 - (1 - along(time, CUES.land, CUES.stop)) ** 2)
  return mix(stops, -190, along(time, CUES.go, CUES.meet) ** 2.4)
}
const heightAt = (time: number) => {
  const t = along(time, CUES.thrown, CUES.land)
  return 6 * (1 - t) + 40 * t * (1 - t)
}
/** How strong the blast is. It comes in waves. */
const blastAt = (time: number) => {
  if (time < CUES.thrown || time > CUES.over) return 0
  return (1 - along(time, CUES.over - 0.35, CUES.over) ** 2) * (0.86 + 0.14 * Math.sin(time * 21))
}

// ------------------------------------------------------------ fire, sparks and dust
const FIRE = ['#ffffff', '#fff0b8', '#ffc540', '#ff7a3d', '#c22f3f', '#5e1436'].map(ink) as Color[]
const DUST = ['#a98bd6', '#7a5cb0', '#51378a', '#32205f'].map(ink) as Color[]
const SHIELD = ['#ffffff', '#c4e8ff', '#4db5ff', '#1c6be8'].map(ink) as Color[]
const CLAY_BITS = ['#f29b78', '#d97757', '#b4553a'].map(ink) as Color[]
const [HOT_EDGE, DARK_EDGE] = [ink('#ff7a3d'), ink('#0a0318')]

function fireball(film: Film, x: number, y: number, t: number, size: number, seed = 0) {
  if (t < 0 || t > 1) return
  const grown = size * out(Math.min(1, t * 2.4))
  for (let shell = 5; shell >= 0; shell--) {
    const r = grown * (1 - (5 - shell) * 0.15) * (1 - Math.max(0, t - 0.35 - shell * 0.02) * 1.1)
    if (r < 2 || (t > 0.55 && shell < 2)) continue
    for (let n = 0; n < 9; n++) {
      const angle = (n * Math.PI * 2) / 9 + seed
      const away = r * (0.55 + 0.25 * noise(n, seed + shell))
      film.disc(x + Math.cos(angle) * away, y + Math.sin(angle) * away - t * 26, r * (0.42 + 0.2 * noise(n, seed)), FIRE[shell]!)
    }
    film.disc(x, y - t * 26, r * 0.7, FIRE[shell]!)
  }
}
/** The beam, from the left edge to his sword. */
function beam(film: Film, x: number, y: number, power: number, time: number) {
  if (power <= 0) return
  const widths = [0.24, 0.4, 0.58, 0.8, 1, 1.22]
  for (let shell = 5; shell >= 0; shell--)
    for (let X = 0; X < x; X++) {
      const cell = Math.floor((X - time * 900) / 7)
      const swell = 1 + 0.12 * Math.sin((X - time * 700) / 23)
      const half = 44 * power * widths[shell]! * swell + (noise(cell, shell) - 0.5) * 10 * power
      const round = Math.min(1, (x - X) / 16) ** 0.5
      if (half > 0.5) film.rect(X, y - half * round, 1, half * 2 * round, FIRE[shell]!)
    }
}
/** Where the beam breaks on the sword: it runs over and under him, in streams. */
function split(film: Film, x: number, y: number, power: number, time: number, front: boolean) {
  if (power <= 0.05) return
  for (let n = 0; n < 30; n++) {
    if (front !== n % 3 > 1) continue
    const up = n % 2 ? 1 : -1
    const spread = (0.35 + noise(n, 4) * 0.9) * up
    const start = (time * (2.6 + noise(n, 5) * 1.6) + noise(n, 6)) % 1
    for (let s = 0; s < 0.24; s += 0.012) {
      const t = start + s
      if (t > 1) break
      const X = x - 6 + t * t * 230 + t * 26
      const Y = y - Math.sin(Math.min(1, t * 1.25) * (Math.PI / 2)) * 104 * spread * (0.6 + power * 0.4) - up * 4
      const thick = (1 - t) * 6.5 * power * (0.4 + s * 3)
      film.disc(X, Y, thick, FIRE[Math.min(4, Math.floor(1 + t * 3 + (0.24 - s) * 5))]!)
    }
  }
}
/** The sword holds: bows of blue light in front of it. */
function shield(film: Film, x: number, y: number, power: number, time: number) {
  if (power <= 0.05) return
  for (let ring = 3; ring >= 0; ring--) {
    const r = 62 + ring * 2.2 + Math.sin(time * 40 + ring) * 1.5
    for (let a = -68; a <= 68; a += 0.7) {
      if (noise(Math.floor(a / 5), Math.floor(time * 18) + ring) < 0.16) continue
      const angle = (a * Math.PI) / 180
      const thick = (4 - ring) * 0.8 * Math.cos(angle) + 0.6
      film.disc(x + 44 - Math.cos(angle) * r, y + Math.sin(angle) * r * 1.12, thick, SHIELD[ring]!)
    }
  }
  const star = 13 + 9 * noise(Math.floor(time * 24))
  for (let n = 0; n < 8; n++) {
    const angle = (n * Math.PI) / 4 + Math.floor(time * 15) * 0.5
    const long = n % 2 ? star : star * 1.9
    for (let r = 0; r < long; r++) film.disc(x + Math.cos(angle) * r, y + Math.sin(angle) * r, (1 - r / long) * 3.4, WHITE)
  }
}

type Bit = { t: number; n: number; x: number }
/** Bits thrown off at fixed moments between `from` and `to`; the callback draws the ones still in the air. */
function thrown(time: number, from: number, to: number, every: number, life: number, draw: (bit: Bit) => void) {
  const first = Math.max(0, Math.ceil((time - life - from) / every))
  for (let n = first; from + n * every <= Math.min(time, to); n++) {
    const born = from + n * every
    draw({ t: (time - born) / life, n, x: heroAt(born) })
  }
}
/** The ground under his feet: two burning furrows, and the dirt and sparks that fly out of them. */
function furrows(film: Film, floor: number, camera: number, time: number) {
  if (time < CUES.land) return
  const now = heroAt(Math.min(time, CUES.stop))
  for (const [foot, deep] of [[-46, 5], [66, 1]] as const) {
    const [from, to] = [FLIGHT + foot - camera, now + foot - camera]
    for (let X = Math.max(0, Math.floor(from)); X < Math.min(film.W, to); X++) {
      const age = to - X
      const rough = noise(Math.floor((X + camera) / 4), foot) * 3
      film.rect(X, floor + deep - 1, 1, 5 + rough, DARK_EDGE)
      const cool = time > CUES.stop ? 1 - along(time, CUES.stop, CUES.back) : 1
      if (age < 150 * cool && noise(Math.floor(X + camera), 9) > age / 160) film.rect(X, floor + deep + 3 + rough, 1, 2, age < 40 * cool ? FIRE[2]! : HOT_EDGE)
    }
  }
}
/** Clouds of dust that stay where he passed. Only low, small ones pass in front of his feet. */
function dust(film: Film, floor: number, camera: number, time: number, front: boolean) {
  thrown(time, CUES.land, CUES.stop - 0.1, 0.022, 0.95, ({ t, n, x }) => {
    if (front !== (n % 4 === 3)) return
    const size = (front ? 3 + noise(n, 1) * 4 : 6 + noise(n, 1) * 15) * (0.4 + out(t)) * (1 - t * t)
    const X = x + (n % 4 < 2 ? 62 : -46) - camera + noise(n, 2) * 22 - t * 26
    const Y = floor - 2 - out(t) * (front ? 6 : 12 + noise(n, 3) * 44)
    film.disc(X, Y, size, DUST[Math.min(3, 1 + Math.floor(t * 3))]!)
    film.disc(X - size * 0.25, Y - size * 0.3, size * 0.62, DUST[Math.min(3, Math.floor(t * 3))]!)
  })
}
/** Dirt and sparks jump ahead of the feet. */
function sparks(film: Film, floor: number, camera: number, time: number) {
  thrown(time, CUES.land, CUES.stop - 0.2, 0.007, 0.5, ({ t, n, x }) => {
    const speed = speedAt(CUES.land + n * 0.007) / 540
    const X = x + (n % 2 ? 68 : -42) - camera + t * (40 + noise(n, 1) * 210) * speed
    const Y = floor - t * (30 + noise(n, 2) * 150) * speed + t * t * 95
    if (Y > floor + 6) return
    const long = 1 + Math.floor((1 - t) * 6 * speed)
    if (n % 4 === 0) film.rect(X, Y, 2 + (n % 3), 2 + (n % 3), DUST[3]!)
    else film.rect(X, Y, long, n % 3 ? 1 : 2, FIRE[Math.min(4, Math.floor(t * 4) + (n % 2))]!)
  })
}
/** Lines that rush by. `way`: -1 to the left. */
function rush(film: Film, time: number, way: number, count: number, tones: readonly Color[], top = 0, bottom = film.H) {
  for (let n = 0; n < count; n++) {
    const long = 40 + noise(n, 2) * 120
    const span = film.W + long * 2
    const X = ((noise(n, 1) * span + way * time * (900 + noise(n, 3) * 900)) % span + span) % span - long
    film.rect(X, top + noise(n, 4) * (bottom - top), long, noise(n, 5) > 0.7 ? 2 : 1, tones[n % tones.length]!)
  }
}

// ------------------------------------------------------------ the shots
/** How big the giant is, and where its middle is when it stands on the ground. On a phone its arms reach out of the picture. */
const giantAt = (film: Film, floor: number, size = 1) => {
  const k = Math.min(1, film.W / (CLAUDE.width * 0.83)) * size
  return { k, x: film.W / 2, y: floor - (CLAUDE.feet - 8) * k }
}
/** Dust and stones that a foot of the giant throws up. */
function stomp(film: Film, x: number, floor: number, t: number, seed: number) {
  if (t < 0 || t > 1) return
  for (let n = 0; n < 14; n++) {
    const way = n % 2 ? 1 : -1
    film.disc(x + way * out(t) * (18 + noise(n, seed) * 46), floor - 2 - out(t) * noise(n, seed + 1) * 20, (1 - t) * (5 + noise(n, seed + 2) * 8), DUST[1 + (n % 3)]!)
    film.rect(x + way * t * (20 + noise(n, seed + 3) * 70), floor - t * (50 + noise(n, seed + 4) * 90) + t * t * 130, 2 + (n % 2), 2 + (n % 2), n % 3 ? DUST[3]! : FIRE[3]!)
  }
}

/** It stamps nearer, looks at us with its small friendly eyes, turns into a monster, and fires. */
function giantShot(film: Film, floor: number, time: number) {
  const { W, H, view } = film
  const anger = out(along(time, CUES.angry, CUES.angry + 0.22))
  const charge = soft(along(time, CUES.angry + 0.25, CUES.fire))
  const steps = STOMPS.filter((at) => time >= at).length
  const last = STOMPS[steps - 1] ?? 0
  const next = STOMPS[steps]
  // Every step brings it nearer; between two of them a pair of legs is in the air.
  const walk = next === undefined ? 0 : along(time, last, next)
  const near = 0.76 + 0.08 * (steps + soft(walk))
  const place = giantAt(film, floor, near * (1 + 0.13 * charge))
  const stride = Math.sin(walk * Math.PI) * (steps % 2 ? 1 : -1)
  const trembles = charge > 0.3 ? Math.round(Math.sin(time * 90) * (1 + charge)) : 0
  drawCity(film, floor, 40 + time * 14, time, () => {
    Object.assign(view, { ...place, x: place.x + trembles + stride * 3, y: place.y - Math.abs(stride) * 4 })
    drawClaude(film, 0, 0, {
      anger, charge, stride, arms: 0.15 * Math.abs(stride) + anger * 0.65 + charge * 0.35,
      lids: 1 - Math.min(1, Math.abs(time - 0.74) / 0.07),
    })
    Object.assign(view, { k: 1, x: 0, y: 0 })
  })
  STOMPS.forEach((at, n) => {
    for (const leg of n % 2 ? [-29, 65] : [-65, 29]) stomp(film, place.x + leg * place.k, floor, (time - at) / 0.55, n * 5 + (leg > 0 ? 2 : 0))
  })
  const [ex, ey] = [place.x, place.y + CLAUDE.mouth * place.k]
  // Ones and zeros are drawn into the mouth.
  if (charge > 0)
    for (let n = 0; n < 46; n++) {
      const t = (time * 1.9 + noise(n, 1)) % 1
      const angle = noise(n, 2) * Math.PI * 2 + t * 1.2
      const far = (1 - t * t) * (110 + noise(n, 3) * 90)
      if (far < 24 || t > charge + 0.35) continue
      const [X, Y] = [ex + Math.cos(angle) * far * 1.25, ey + Math.sin(angle) * far * 0.8]
      const color = FIRE[1 + (n % 3)]!
      if (n % 2) film.rect(X, Y, 2, 7, color)
      else {
        film.rect(X, Y, 5, 7, color)
        film.rect(X + 2, Y + 2, 1, 3, BLACK)
      }
    }
  // The light flares sideways just before the shot.
  const flare = along(time, CUES.fire - 0.45, CUES.fire) ** 2
  if (flare > 0) for (let y = -3; y <= 3; y++) film.rect(ex - flare * W * 0.6 * (1 - Math.abs(y) / 4), ey + y, flare * W * 1.2 * (1 - Math.abs(y) / 4), 1, FIRE[Math.abs(y) < 1 ? 0 : Math.abs(y)]!)
  drawEmbers(film, time * 30, time, 26 + Math.round(charge * 30))
  // The ground jumps under its steps, and the air under its roar.
  const hit = steps ? 1 - along(time, last, last + 0.2) : 0
  if (hit > 0) film.shake(0, Math.round(hit * 6 * (Math.floor((time - last) * 30) % 2 ? 1 : -1)))
  const roar = along(time, CUES.angry, CUES.angry + 0.04) * (1 - along(time, CUES.angry + 0.1, CUES.angry + 0.45))
  if (roar > 0) {
    film.shake(Math.round(Math.sin(time * 130) * 5 * roar), Math.round(Math.cos(time * 101) * 3 * roar))
    film.wash('#e5484d', roar * 0.28)
  }
  // It fires: the light fills the picture.
  const shot = along(time, CUES.fire, CUES.thrown)
  if (shot > 0) for (let shell = 5; shell >= 0; shell--) film.disc(ex, ey, Math.max(0, Math.hypot(W, H) * shot ** 1.4 * (0.62 + shell * 0.12)), FIRE[shell]!)
}

function heroShot(film: Film, floor: number, time: number) {
  const { W } = film
  const x = heroOnScreen(time, W)
  const camera = heroAt(time) - x
  const power = blastAt(time)
  const speed = speedAt(time)
  drawCity(film, floor, camera, time)
  if (Math.abs(speed) > 120) rush(film, time, speed > 0 ? -1 : 1, Math.round(Math.min(26, Math.abs(speed) / 22)), power ? [FIRE[3]!, FIRE[4]!, DUST[2]!] : [SHIELD[2]!, DUST[1]!, DUST[2]!], 0, floor)
  drawEmbers(film, camera, time, 34)
  furrows(film, floor, camera, time)

  // The explosion that threw him stays behind.
  const hit = heroAt(CUES.thrown) - camera + 10
  for (let n = 0; n < 4; n++) fireball(film, hit - 20 + n * 26, floor - 24 - noise(n, 8) * 80, (time - CUES.thrown - n * 0.05) / 0.8, 58 + noise(n, 7) * 34, n + 1)

  const flying = time < CUES.land
  const p = poseAt(time)
  // He trembles under the pressure, and breathes heavily after it.
  if (power && !flying) p.hipX += Math.sin(time * 95) * 1.2 * power
  if (time > CUES.stop && time < CUES.back) p.hipY += Math.sin((time - CUES.stop) * 13) * 1.6
  const wind = power ? 0.75 + power * 0.35 : time >= CUES.go ? Math.min(1.1, (time - CUES.go) * 5) : 0.9 * (1 - along(time, CUES.over, CUES.stop + 0.2))
  const lift = flying ? heightAt(time) : 0
  const braced = time > CUES.land + 0.06 && time < CUES.stop + 0.1

  dust(film, floor, camera, time, false)
  const shade = 58 - lift * 0.25
  for (let row = 0; row < 5; row++) film.rect(x + 4 - shade * (1 - (row - 2) ** 2 / 9), floor + row, shade * 2 * (1 - (row - 2) ** 2 / 9), 1, row < 2 ? ink('#4a1f8f') : ink('#1b0b42'))

  // The sword is where the beam ends, so its place is worked out before he is drawn.
  const guard: Point = [x + p.hipX - 48, floor + p.hipY - 72]
  if (power) {
    const reaches = flying ? x - 44 : guard[0] + 6
    beam(film, reaches, flying ? floor - lift - 88 : guard[1], power * (flying ? 1.25 : 1), time)
    if (!flying) split(film, guard[0], guard[1], power, time, false)
  }
  const shine = time > CUES.over ? along(time, CUES.over, CUES.over + 0.35) * 160 - 20 : power ? 20 + ((time * 420) % 110) : -99
  drawHero(film, {
    x, floor: floor - lift, pose: p, wind, time, hot: power > 0.25, shine, brace: braced,
    mouth: time >= CUES.go ? 'shout' : time > CUES.over + 0.2 && time < CUES.back ? 'shut' : flying ? 'shout' : 'grit',
    eyes: flying ? 0 : power ? 0.6 : 1,
  })
  if (power && !flying) {
    split(film, guard[0], guard[1], power, time, true)
    shield(film, guard[0] - 2, guard[1], power, time)
  }
  dust(film, floor, camera, time, true)
  sparks(film, floor, camera, time)
  // The blast is spent: the shield breaks into splinters of light.
  const broke = along(time, CUES.over - 0.06, CUES.over + 0.5)
  if (broke > 0 && broke < 1)
    for (let n = 0; n < 34; n++) {
      const angle = ((noise(n, 1) * 150 - 75) * Math.PI) / 180
      const far = 58 + out(broke) * (20 + noise(n, 2) * 90)
      const size = (1 - broke) * (2 + noise(n, 3) * 5)
      film.disc(guard[0] + 42 - Math.cos(angle) * far, guard[1] + Math.sin(angle) * far + broke * broke * 40, size, SHIELD[n % 3]!)
    }

  // He kicks off: a cloud where he stood, and a ring of dust.
  const gone = time - CUES.go
  if (gone > 0) {
    const stood = heroAt(CUES.go) - camera + 30
    for (let n = 0; n < 16; n++) {
      const t = gone / 0.75
      const angle = -Math.PI * (n / 15)
      const away = out(t) * (50 + noise(n, 3) * 70)
      film.disc(stood + Math.cos(angle) * away * 1.5, floor - 4 + Math.sin(angle) * away * 0.5, (1 - t) * (12 + noise(n, 4) * 12), DUST[n % 3]!)
    }
  }
  if (power) film.shake(Math.round(Math.sin(time * 120) * 1.6 * power), Math.round(Math.cos(time * 97) * 1.4 * power))
  const landed = time - CUES.land
  if (landed > 0 && landed < 0.25) film.shake(0, Math.round((1 - landed / 0.25) * 7 * (Math.floor(landed * 30) % 2 ? 1 : -1)))
  film.wash('#fff0b8', 1 - along(time, CUES.thrown, CUES.thrown + 0.22))
}

/** His face behind the sword. He opens his eyes: this isn't over. */
function faceShot(film: Film, time: number) {
  const { W, H, view } = film
  const t = along(time, CUES.face, CUES.back)
  const wakes = CUES.wake
  const back = [ink('#0d0620'), ink('#170a36'), ink('#241150')]
  for (let y = 0; y < H; y++) {
    const step = Math.floor(Math.abs(y / H - 0.5) * 5 + ((y % 2) * 0.3))
    film.rect(0, y, W, 1, back[Math.max(0, 2 - step)]!)
  }
  if (time > wakes) rush(film, time, 1, 34, [ink('#5a1aa8'), ink('#1c6be8'), ink('#3a2176')])
  drawEmbers(film, time * 60, time, 30)
  const k = Math.min(W / 86, H / 84, 3) * (1 + t * 0.12)
  view.k = k
  view.x = W * 0.5 + (time > wakes ? Math.sin(time * 80) * 2 * (1 - along(time, wakes, wakes + 0.2)) : 0)
  view.y = H * 0.5 + 15 * k
  film.limb([[-17, 13, 12], [0, 18, 12], [22, 13, 14]], [ink('#a45cf5'), ink('#8328e6'), ink('#5a1aa8')], 1.2)
  drawHead(film, 0, 6, 0, { mouth: 'shut', eyes: time < wakes ? 0 : along(time, wakes, wakes + 0.1), wind: 0.35, time })
  // The blade crosses the picture in front of him, and light runs along it.
  drawBlade(film, 66, 26, -172, -20 + along(time, wakes + 0.05, CUES.back - 0.1) * 170)
  Object.assign(view, { k: 1, x: 0, y: 0 })
  // A star of light in the eye that is nearer to us.
  const star = along(time, wakes + 0.04, wakes + 0.5)
  if (star > 0 && star < 1) {
    const size = Math.sin(star * Math.PI) * 15 * k
    const [x, y] = [W * 0.5 + 8 * k, H * 0.5 - 1.5 * k]
    for (let ring = 2; ring >= 0; ring--)
      for (let r = -size; r <= size; r++) {
        const thick = (1 - Math.abs(r) / size) ** 2 * (1.6 + ring * 1.8)
        film.rect(x + r, y - thick, 1, thick * 2, SHIELD[ring]!)
        film.rect(x - thick, y + r * 0.62, thick * 2, 1, SHIELD[ring]!)
      }
  }
}

/** In the air, the sword far behind him; and the moment it has gone through. */
const LEAPING = pose([0, -62], 28, 6, [-34, -40, 18], [44, -34, -40], [46, 6], -8, [-24, 4])
const SWUNG = pose([0, -60], 44, 2, [-46, -30, 14], [58, -40, -44], [-46, 6], -188, [-10, 26])

/** He flies past the giant, from the right to the left. For a moment nothing happens. Then its upper half comes off. */
function cutShot(film: Film, floor: number, time: number) {
  const { W, view } = film
  const giant = giantAt(film, floor, Math.min(0.98, W / 215))
  giant.x = W * 0.54
  const [mx, near] = [giant.x, giant.k]
  const plain = { k: 1, x: 0, y: 0 }
  /** Where the cut runs, in the picture. */
  const neck = giant.y + CLAUDE.cut * near
  const after = time - CUES.cut
  const off = along(time, CUES.off, CUES.eyes + 0.1)

  drawCity(film, floor, 40 + time * 14, time, () => {
    Object.assign(view, giant)
    // It sees him coming: it burns, and then goes out.
    const charge = after < 0 ? 0.45 + 0.4 * along(time, CUES.meet, CUES.cut) : 0.5 * (1 - along(after, 0.05, 0.4)) * (Math.floor(time * 24) % 2 ? 1 : 0.4)
    if (after < 0) drawClaude(film, 0, 0, { anger: 1, charge, gaze: 1, arms: 1 })
    else {
      const slip = along(after, 0.12, CUES.off - CUES.cut)
      drawClaude(film, 0, 0, { anger: 1, charge, arms: 1 - 1.3 * soft(along(after, 0.1, 0.6)), part: 'bottom' })
      // It slides down along the cut, and then the fire inside throws it into the air.
      const way = off > 0 ? off * 130 : 0
      drawClaude(film, -slip * 9 + way, slip * 1.5 - out(off) * 84, { anger: 1, charge, gaze: -1, lids: 0.45 * slip, arms: 1, part: 'top', turn: -slip * 3 + off * 66 })
    }
    Object.assign(view, plain)
  })

  // Sparks and blocks of clay out of the cut.
  if (after > 0.1)
    for (let n = 0; n < 90; n++) {
      const born = 0.1 + noise(n, 1) * 0.55
      const t = (after - born) / 0.5
      if (t < 0 || t > 1) continue
      const angle = -Math.PI * (0.12 + noise(n, 2) * 0.76)
      const speed = 40 + noise(n, 3) * 120
      const from = (noise(n, 4) - 0.5) * 150 * near
      const [X, Y] = [mx + from + Math.cos(angle) * speed * t, neck + from * CLAUDE.slope + Math.sin(angle) * speed * t + t * t * 110]
      if (n % 4) film.rect(X, Y, n % 3 ? 2 : 4, n % 3 ? 2 : 3, FIRE[Math.min(4, Math.floor(t * 4) + (n % 2))]!)
      else {
        const wide = 4 + (n % 5)
        film.rect(X - 1, Y - 1, wide + 2, wide + 2, BLACK)
        film.rect(X, Y, wide, wide, CLAY_BITS[n % 3]!)
      }
    }

  // The hero, small in front of the giant but quick as light.
  const size = Math.min(0.68, W / 330)
  const arrives = along(time, CUES.meet + 0.12, CUES.cut)
  const past = Math.max(60 * size, mx - 96 * near - 40 * size)
  const x = after < 0 ? mix(W + 110, mx + 26, arrives ** 1.5) : mix(mx - 10, past, out(along(after, 0, 0.14))) - along(after, 0.14, 0.75) * 14
  if (after < 0) rush(film, time, -1, 22, [SHIELD[2]!, DUST[1]!, SHIELD[1]!], neck - 60, neck + 50)
  Object.assign(view, { k: size, x, y: neck + 74 * size + (after > 0 ? after * after * 60 : -Math.sin(arrives * Math.PI) * 16) })
  const p = after < 0 ? blend(LEAPING, SWUNG, along(time, CUES.cut - 0.06, CUES.cut) * 0.35) : SWUNG
  drawHero(film, { x: 0, floor: 0, pose: p, wind: 1, time, mouth: 'shout', shine: after > 0 ? 20 + after * 260 : -99 })
  Object.assign(view, plain)

  // The cut itself: one line of light through the whole picture, that thins out.
  const line = along(after, -0.02, 0.42)
  if (line > 0 && line < 1)
    for (let ring = 3; ring >= 0; ring--)
      for (let X = 0; X < W; X++) {
        const s = X / W
        const thick = Math.sin(Math.PI * Math.min(1, s * 0.92 + 0.04)) ** 0.7 * (1 - line) ** 1.6 * (5 + ring * 5)
        if (thick > 0.4) film.rect(X, neck + (X - mx) * CLAUDE.slope - thick / 2, 1, thick, SHIELD[ring]!)
      }
  if (after >= 0 && after < 0.07) film.stark(ink('#12062b'), WHITE)
  if (after >= 0 && after < 0.3) film.shake(Math.round((1 - after / 0.3) * 6 * (Math.floor(after * 30) % 2 ? 1 : -1)), 0)
}

/** Only his eyes. What he did mirrors in them: half of a black giant flies off the other half, and explodes. */
function eyesShot(film: Film, bars: number, time: number) {
  const { W, H, view } = film
  const flies = out(along(time, CUES.eyes + 0.12, CUES.burst + 0.05)) * 0.96
  const bang = along(time, CUES.burst, CUES.end)
  const light = bang > 0 ? Math.min(1, 0.45 + bang * 2.2) : 0.12 + 0.12 * Math.sin(time * 9)
  // On a narrow screen one eye is worth more than two small ones.
  const both = (W / 318) > ((H - bars * 2) / 330)
  const slow = 1 + 0.1 * along(time, CUES.eyes, CUES.end)
  const k = (both ? Math.min(W / 318, (H - bars * 2) / 158) : W / 172) * slow
  Object.assign(view, { k, x: both ? W / 2 : W / 2 - 66 * k, y: H / 2 + 10 * k })
  const narrow = 0.8 + 0.2 * along(time, CUES.eyes + 0.1, CUES.eyes + 0.4) - 0.24 * Math.min(1, bang * 5) * (1 - bang * 0.5)
  drawEyes(film, { open: narrow, lookX: -3 + flies * 6, lookY: -1 - flies * 5, sight: claudeSight(flies, out(bang), time), light, time })
  Object.assign(view, { k: 1, x: 0, y: 0 })
  drawEmbers(film, time * 40, time, bang ? 60 : 24)
  if (bang > 0) {
    if (bang < 0.7) film.shake(Math.round(Math.sin(time * 110) * 5 * (1 - bang / 0.7)), Math.round(Math.cos(time * 87) * 4 * (1 - bang / 0.7)))
    // In the end the light is everywhere, and the page opens.
    film.wash('#ff9a4d', 0.22 * Math.min(1, bang * 6))
    const glare = along(bang, 0.45, 1) ** 1.5
    if (glare > 0) for (let shell = 3; shell >= 0; shell--) film.disc(W * 0.5, H * 0.5, Math.hypot(W, H) * 0.62 * glare * (0.7 + shell * 0.18), GLARE[shell]!)
  }
}

export function drawOpening(image: { data: Uint8ClampedArray; width: number; height: number }, time: number) {
  const film = createFilm(image)
  const { W, H } = film
  // On a phone held upright the film gets high black bars, like a wide film on an old television.
  const bars = Math.max(Math.round(H * 0.07), Math.round((H - 300) / 2))
  const floor = H - bars - 24
  if (time < CUES.thrown) giantShot(film, floor, time)
  else if (time >= CUES.face && time < CUES.back) faceShot(film, time)
  else if (time < CUES.meet) heroShot(film, floor, time)
  else if (time < CUES.eyes) cutShot(film, floor, time)
  else eyesShot(film, bars, time)
  const shut = 1 - out(along(time, 0, 0.35))
  const bar = Math.round(mix(bars, H / 2, shut))
  film.rect(0, 0, W, bar, BLACK)
  film.rect(0, H - bar, W, bar, BLACK)
}
