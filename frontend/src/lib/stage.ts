import { GUARD, HEAD, LEGS, TORSO, type Key } from './bugFight'
import { MONSTERS, type Monster } from './monsters'
import { PALETTE } from './sprites'

/** The stage of the class fights: the night behind them, the ground, the two fighters and the camera tricks. */
export const STAGE_H = 60
/** The first row of the ground. Feet end right above it. */
export const GROUND = 52
/** The narrowest stage the fights are made for. */
export const STAGE_W = 96
/** A film may be a little narrower, so it fills any screen that is wider than it is high. */
export const FILM_W = 80

export type Pose = Omit<Key, 'f'> & { /** The arm and sword go behind him. */ behind?: boolean }
export const radians = (degrees: number) => (degrees * Math.PI) / 180
/** 0 before `from`, 1 after `to`, evenly in between. */
export const along = (frame: number, from: number, to: number) => Math.min(1, Math.max(0, (frame - from) / (to - from)))
/** Out at `from`..`there`, back again at `leave`..`home`. */
export const outAndBack = (frame: number, from: number, there: number, leave: number, home: number) => along(frame, from, there) - along(frame, leave, home)
/** Between 0 and 1; the same two numbers always give the same one. */
export const random = (a: number, b = 0) => Math.abs(Math.sin(a * 12.9898 + b * 78.233) * 43758.5453) % 1

type Rgb = readonly [number, number, number]
const COLORS = new Map<string, Rgb>()
/** A letter of the palette, or a hex colour. */
function rgbOf(key: string): Rgb {
  let rgb = COLORS.get(key)
  if (!rgb) {
    const hex = PALETTE[key] ?? key
    rgb = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)) as unknown as Rgb
    COLORS.set(key, rgb)
  }
  return rgb
}

const nights = new Map<number, Uint8ClampedArray>()
/** Stars, far hills and the ground. The same for every frame, so it is drawn once for each width. */
function night(width: number) {
  let picture = nights.get(width)
  if (picture) return picture
  picture = new Uint8ClampedArray(width * STAGE_H * 4)
  const far = (x: number) => 39 + Math.round(3 * Math.sin(x / 9) + 2 * Math.sin(x / 4.3 + 1))
  const near = (x: number) => 45 + Math.round(2.5 * Math.sin(x / 7 + 2) + 1.5 * Math.sin(x / 3.1))
  for (let y = 0; y < STAGE_H; y++)
    for (let x = 0; x < width; x++) {
      const dither = (x + y) % 2
      let key = y < 20 ? '#190d33' : y < 23 ? (dither ? '#190d33' : '#24154a') : y < 34 ? '#24154a' : y < 37 ? (dither ? '#24154a' : '#33206b') : '#33206b'
      if (y < 36 && random(x, y) > 0.988) key = random(y, x) > 0.6 ? '#c9a6ff' : '#5a3d94'
      if (y >= far(x)) key = '#271555'
      if (y >= near(x)) key = '#1c0e3f'
      if (y === GROUND) key = 'F'
      else if (y === GROUND + 1 || y === GROUND + 2) key = 'O'
      else if (y === GROUND + 3) key = (x % 8) < 5 ? '#2b1163' : 'O'
      else if (y > GROUND) key = (y - GROUND) % 4 === 3 || (x + (y > GROUND + 6 ? 6 : 0)) % 12 === 0 ? '#23104f' : '#34167a'
      const [r, g, b] = rgbOf(key)
      picture.set([r, g, b, 255], (y * width + x) * 4)
    }
  nights.set(width, picture)
  return picture
}

/** Without the smile. */
const SAD = HEAD.map((row) => row.replace('WWWW', 'DDDD'))

export type BoyLook = {
  x: number
  /** Above the ground. */
  y?: number
  pose?: Pose
  legs?: keyof typeof LEGS
  kneel?: boolean
  sad?: boolean
  lean?: number
  bob?: number
  /** Looks and strikes to the left. */
  flip?: boolean
  /** False when his sword is somewhere else. */
  sword?: boolean
  /** The arm and sword go behind him. */
  behind?: boolean
  blade?: [string, string]
  reach?: number
  /** Everything in one colour, except the colours in `keep`. */
  ink?: string
  keep?: string
  size?: number
  /** Where his feet are, for the close-up. */
  floor?: number
  shadow?: boolean
}
export type FoeLook = {
  /** Its left edge. */
  x?: number
  y?: number
  ink?: string
  keep?: string
  /** Frozen: all its colours turn to blues. */
  cold?: boolean
  /** Degrees. */
  turn?: number
  sx?: number
  sy?: number
  /** It grows and shrinks from its feet, not from its middle. */
  feet?: boolean
  /** Which of its pixels to draw: in the sprite, then on the stage. */
  only?: (px: number, py: number, x: number, y: number) => boolean
  shadow?: boolean
  /** Another picture of it, as large as its own. */
  art?: string[]
}

/** Another place than the night of the class fights: `picture` is as large as the stage, `ground` its first row to stand on. */
export type Place = { height: number; ground: number; picture: Uint8ClampedArray }
/** `monster`: its number in MONSTERS, or one that isn't in there, such as the boss of a course. */
export function createStage(data: Uint8ClampedArray, monster: number | Monster, frame: number, place?: Place) {
  const H = place?.height ?? STAGE_H
  const floorAt = place?.ground ?? GROUND
  const W = data.length / 4 / H
  const side = Math.round((W - STAGE_W) / 4)
  const { frames, hover, swap, crumbs } = typeof monster === 'number' ? MONSTERS[monster]! : monster
  const art = frames[Math.floor(frame / (hover ? 2 : 5)) % 2]!
  const w = frames[0][0]!.length
  const h = frames[0].length
  /** Where the boy stands and where the monster does. */
  const home = 16 + side
  const itsHome = W - 4 - side - w
  data.set(place?.picture ?? night(W))

  const put = (x: number, y: number, key: string) => {
    x = Math.round(x)
    y = Math.round(y)
    if (x < 0 || y < 0 || x >= W || y >= H) return
    const rgb = rgbOf(key)
    const i = (y * W + x) * 4
    data[i] = rgb[0]
    data[i + 1] = rgb[1]
    data[i + 2] = rgb[2]
  }
  const block = (x: number, y: number, size: number, key: string) => {
    for (let dy = 0; dy < size; dy++) for (let dx = 0; dx < size; dx++) put(x + dx, y + dy, key)
  }
  const rect = (x: number, y: number, width: number, height: number, key: string) => {
    for (let dy = 0; dy < height; dy++) for (let dx = 0; dx < width; dx++) put(x + dx, y + dy, key)
  }
  const sprite = (lines: string[], left: number, top: number, size = 1) =>
    lines.forEach((line, y) => {
      for (let x = 0; x < line.length; x++) if (line[x] !== '.') block(left + x * size, top + y * size, size, line[x]!)
    })
  const line = (x1: number, y1: number, x2: number, y2: number, key: string, thick = 1) => {
    const steps = Math.max(1, Math.ceil(Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)) * 1.5))
    for (let n = 0; n <= steps; n++) block(x1 + ((x2 - x1) * n) / steps - (thick - 1) / 2, y1 + ((y2 - y1) * n) / steps - (thick - 1) / 2, thick, key)
  }
  const disc = (cx: number, cy: number, r: number, key: string, inner = 0) => {
    for (let y = -Math.ceil(r); y <= r; y++) for (let x = -Math.ceil(r); x <= r; x++) if (x * x + y * y <= r * r && x * x + y * y >= inner * inner) put(cx + x, cy + y, key)
  }
  const shade = (x: number, half: number) => {
    if (half < 1) return
    rect(x - half, floorAt, half * 2, 1, 'P')
    rect(x - half + 1, floorAt + 1, half * 2 - 2, 1, '#3a1580')
  }

  // ------------------------------------------------------------ the fighters
  function boy(look: BoyLook) {
    const { x, y = 0, pose = GUARD as Pose, kneel, lean = 0, bob = 0, sword = true, blade = ['I', 'C'], reach = 15, size = 1, floor = floorAt, ink, flip } = look
    if (look.shadow ?? size === 1) shade(x, 8 - y / 4)
    const behind = look.behind ?? pose.behind
    const plot = (px: number, py: number, key: string) => {
      if (ink && !look.keep?.includes(key)) key = ink
      if (flip) px = 2 * x - 1 - px
      if (size === 1) put(px, py, key)
      else block(x + (px - x) * size, floor + (py - floor) * size, size, key)
    }
    const draw = (lines: string[], left: number, top: number) => lines.forEach((row, dy) => {
      for (let dx = 0; dx < row.length; dx++) if (row[dx] !== '.') plot(left + dx, top + dy, row[dx]!)
    })
    const top = Math.round(floor - 21 - y + (kneel ? 3 : 0))
    const left = Math.round(x) - 9
    const shoulderX = left + 10
    const shoulderY = top + 15 + bob
    const handX = shoulderX + pose.hx
    const handY = shoulderY + pose.hy
    const [ux, uy] = [Math.cos(radians(pose.angle)), Math.sin(radians(pose.angle))]
    // Arm and sword, outlined as one piece.
    const piece = new Map<number, string>()
    const add = (px: number, py: number, key: string) => piece.set((Math.round(py) + 500) * 1000 + Math.round(px) + 500, key)
    for (let s = 0; s <= 1; s += 0.1) for (const [dx, dy] of [[0, 0], [1, 0], [0, 1]] as const) add(shoulderX + pose.hx * s + dx, shoulderY + pose.hy * s + dy, 'O')
    if (sword) {
      for (let s = 3; s <= reach; s += 0.4) {
        if (handY + uy * s >= floor - 1) break
        add(handX + ux * s, handY + uy * s, blade[0])
        if (s < reach - 1) add(handX + ux * s - uy, handY + uy * s + ux, blade[1])
      }
      for (let s = -2.5; s <= 2.5; s += 0.5) add(handX + ux * 2.5 - uy * s, handY + uy * 2.5 + ux * s, 'G')
      add(handX - ux * 2, handY - uy * 2, 'G')
    }
    for (const [dx, dy] of [[0, 0], [1, 0], [0, 1], [1, 1]] as const) add(handX + dx, handY + dy, 'S')
    const arm = () => {
      for (const at of piece.keys()) for (const step of [1, -1, 1000, -1000]) if (!piece.has(at + step)) plot(((at + step) % 1000) - 500, Math.floor((at + step) / 1000) - 500, 'K')
      for (const [at, key] of piece) plot((at % 1000) - 500, Math.floor(at / 1000) - 500, key)
    }
    if (behind) arm()
    const legs = LEGS[look.legs ?? (kneel ? 'lunge' : 'stand')]
    draw(kneel ? legs.slice(0, 1).concat(legs.slice(2)) : legs, left, kneel ? floor - 2 : top + 18)
    draw(TORSO, left, top + 13 + bob)
    draw(look.sad ? SAD : HEAD, left + lean, top + bob)
    if (!behind) arm()
    return { top, shoulderX, shoulderY, tipX: handX + ux * reach, tipY: handY + uy * reach }
  }

  const frozen = (key: string) => {
    const [r, g, b] = rgbOf(key)
    const light = r * 0.35 + g * 0.5 + b * 0.25
    return light < 30 ? 'N' : light < 110 ? 'U' : light < 190 ? 'C' : 'I'
  }
  /** Every pixel of the monster, to be moved one by one. */
  const eachPixel = (move: (px: number, py: number, key: string, random: number) => readonly [number, number, string?] | undefined) =>
    art.forEach((row, py) => {
      for (let px = 0; px < row.length; px++) {
        if (row[px] === '.') continue
        const key = swap[row[px]!] ?? row[px]!
        const to = move(px, py, key, random(px, py))
        if (to) put(to[0], to[1], to[2] ?? key)
      }
    })
  const float = hover ? hover + Math.round(Math.sin(frame / 5)) : 0
  /** Its top row when it stands (or floats) where it belongs. */
  const itsTop = floorAt - h - float

  function foe(look: FoeLook = {}) {
    const { x = itsHome, y = 0, turn = 0, sx = 1, sy = 1, ink, only, art: shown = art } = look
    const middle = x + w / 2
    if (look.shadow ?? true) shade(middle, (w / 2) * Math.min(1, sx) - 1 - (y + float) / 5)
    const paint = (px: number, py: number, X: number, Y: number) => {
      const key = shown[py]?.[px]
      if (!key || key === '.' || (only && !only(px, py, X, Y))) return
      const own = swap[key] ?? key
      put(X, Y, ink && !look.keep?.includes(key) ? ink : look.cold ? frozen(own) : own)
    }
    if (!turn && sx === 1 && sy === 1) {
      for (let py = 0; py < h; py++) for (let px = 0; px < w; px++) paint(px, py, x + px, itsTop - y + py)
      return
    }
    if (sx <= 0.02 || sy <= 0.02) return
    const cy = look.feet ? floorAt - float - y - (h * sy) / 2 : itsTop - y + h / 2
    const far = Math.ceil(Math.hypot(w * sx, h * sy) / 2) + 1
    const [cos, sin] = [Math.cos(radians(turn)), Math.sin(radians(turn))]
    for (let Y = Math.floor(cy) - far; Y <= cy + far; Y++)
      for (let X = Math.floor(middle) - far; X <= middle + far; X++) {
        const [dx, dy] = [X + 0.5 - middle, Y + 0.5 - cy]
        paint(Math.floor((dx * cos + dy * sin) / sx + w / 2), Math.floor((dy * cos - dx * sin) / sy + h / 2), X, Y)
      }
  }
  /** It falls apart, from the top down. `t`: frames since it started. */
  const crumble = (t: number, { x = itsHome, y = 0, ink }: Pick<FoeLook, 'x' | 'y' | 'ink'> = {}) =>
    eachPixel((px, py, key, chance) => {
      const own = t - (py / h) * 7 - chance * 3
      if (own > 11) return
      const [X, Y] = [x + px, itsTop - y + py]
      if (own <= 0) return [X, Y, ink]
      return [X + (chance - 0.3) * own * 2, Math.min(floorAt - 1, Y - chance * own * 1.6 + 0.16 * own * own), own < 2 ? 'W' : ink ?? key]
    })

  // ------------------------------------------------------------ effects
  const spark = (x: number, y: number, f: number) => {
    if (f < 0 || f > 2) return
    for (const [dx, dy] of [[0, -1], [1, 0], [0, 1], [-1, 0]] as const) for (let r = f * 2; r < 5 + f * 2; r++) put(x + dx * r, y + dy * r, 'W')
    for (const [dx, dy] of [[1, -1], [1, 1], [-1, -1], [-1, 1]] as const) for (let r = 1 + f * 2; r < 4 + f * 2; r++) put(x + dx * r, y + dy * r, 'G')
  }
  /** Bits that fly out and fall. */
  const burst = (x: number, y: number, t: number, keys: readonly string[] = crumbs, count = 14, speed = 3) => {
    if (t < 0 || t > 14) return
    for (let n = 0; n < count; n++) {
      const angle = -Math.PI * random(n, 3) * 1.1 + 0.15
      const power = speed * (0.4 + random(n, 7) * 0.8)
      const Y = y + Math.sin(angle) * power * t + 0.18 * t * t
      if (t < 8 + random(n, 5) * 6) block(x + Math.cos(angle) * power * t, Math.min(floorAt - 1, Y), t < 6 && n % 2 ? 2 : 1, keys[n % keys.length]!)
    }
  }
  /** An explosion of about `r` pixels, over in 14 frames. */
  const boom = (x: number, y: number, t: number, r: number) => {
    if (t < 0 || t > 13) return
    const size = r * Math.min(1, 0.55 + t * 0.15)
    if (t < 2) return disc(x, y, size, 'W')
    const fade = t < 6 ? 0 : (t - 5) / 9
    for (let n = 0; n < 9; n++) {
      const angle = (n * Math.PI * 2) / 9 + r
      const away = size * (0.45 + 0.35 * random(n, r) + t * 0.02)
      const [X, Y] = [x + Math.cos(angle) * away, y + Math.sin(angle) * away - (t > 5 ? (t - 5) * 0.8 : 0)]
      const own = size * (0.5 + 0.2 * random(r, n)) * (1 - fade)
      disc(X, Y, own + 1, t < 6 ? 'R' : '2')
      disc(X, Y, own, t < 6 ? 'G' : '#3b3f52')
    }
    if (t < 7) {
      disc(x, y, size * 0.75 * (1 - fade), 'G')
      disc(x, y, size * 0.5 * (1 - fade), t < 4 ? 'W' : 'Y')
    }
  }
  /** Dust that rolls away over the ground to both sides. */
  const dust = (x: number, t: number, size = 1) => {
    if (t < 0 || t > 9) return
    for (const way of [-1, 1]) for (let n = 0; n < 4; n++) disc(x + way * (4 + t * (1.6 + n * 0.8) * size), floorAt - 1 - (n % 2) * 2 - t * 0.2, Math.max(0, (2.6 - t * 0.27) * size), n % 2 ? '3' : '1')
  }
  /** One stroke of a blade, over in 6 frames: it is thrown across, then thins out. */
  const stroke = (x1: number, y1: number, x2: number, y2: number, t: number, key = 'I') => {
    if (t < 0 || t > 5) return
    const from = t < 2 ? 0 : (t - 1) / 5
    const to = t < 1 ? 0.7 : 1
    const steps = 80
    for (let n = Math.floor(from * steps); n <= to * steps; n++) {
      const s = n / steps
      const thick = (t < 3 ? 3 : 2) * Math.sin(Math.PI * s)
      const [X, Y] = [x1 + (x2 - x1) * s, y1 + (y2 - y1) * s]
      block(X - thick / 2, Y - thick / 2, Math.max(1, Math.round(thick) + 1), key)
      put(X, Y, 'W')
    }
  }
  /** The sweep of the sword: a white crescent that thins to blue. */
  const sweep = (x: number, y: number, from: number, to: number, t: number, r = 23, colors: readonly [string, string, string] = ['W', 'I', 'C']) => {
    if (t < -1 || t > 4) return
    const tail = Math.min(1, Math.max(0, (t - 0.5) / 4))
    const head = t === -1 ? 0.55 : 1
    for (let s = tail; s <= head; s += 0.25 / r) {
      const angle = radians(from + (to - from) * s)
      const thick = (r / 4) * Math.sin(Math.PI * Math.min(1, (s - tail) / Math.max(head - tail, 0.01)) * 0.85) * (1 - tail * 0.6)
      for (let d = 0; d < thick; d += 0.5) put(x + Math.cos(angle) * (r - d), y + Math.sin(angle) * (r - d), d < 1.5 ? colors[0] : d < 3.5 ? colors[1] : colors[2])
    }
  }
  /** Lines rushing by, when somebody is very fast. */
  const rush = (t: number, key = '#5a3d94', way = -1) => {
    for (let n = 0; n < 16; n++) {
      const y = Math.floor(random(n, 1) * (floorAt - 4)) + 2
      const x = (((random(n, 2) * W * 2 + way * t * (9 + n % 5)) % (W + 40)) + W + 40) % (W + 40) - 30
      rect(x, y, 10 + (n % 4) * 6, 1, key)
    }
  }

  // ------------------------------------------------------------ the camera
  const recolor = (change: (r: number, g: number, b: number) => Rgb) => {
    for (let i = 0; i < data.length; i += 4) {
      const [r, g, b] = change(data[i]!, data[i + 1]!, data[i + 2]!)
      data[i] = r
      data[i + 1] = g
      data[i + 2] = b
    }
  }
  const fill = (key: string) => rect(0, 0, W, H, key)
  const dim = (left: number) => recolor((r, g, b) => [r * left, g * left, b * left])
  const gray = () => recolor((r, g, b) => {
    const light = r * 0.35 + g * 0.5 + b * 0.25
    return [light * 0.9, light * 0.95, light * 1.1]
  })
  /** One frame in two colours, dark on light: the moment a blow lands. */
  const impact = () => recolor((r, g, b) => (r * 0.35 + g * 0.5 + b * 0.25 > 96 ? [43, 17, 99] : r + g + b < 12 ? [201, 166, 255] : [242, 236, 255]))
  const shake = (dx: number, dy = 0) => {
    const before = data.slice()
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      const from = (Math.min(H - 1, Math.max(0, y - dy)) * W + Math.min(W - 1, Math.max(0, x - dx))) * 4
      for (let c = 0; c < 3; c++) data[(y * W + x) * 4 + c] = before[from + c]!
    }
  }
  /** `t`: frames since the blow. */
  const quake = (t: number, power = 3) => {
    if (t < 0 || t > 6) return
    const left = Math.ceil(power * (1 - t / 7))
    shake(t % 2 ? left : -left, t % 3 === 1 ? 1 : 0)
  }
  const zoom = (by: number, cx: number, cy: number) => {
    if (by <= 1) return
    const before = data.slice()
    const left = Math.min(W - W / by, Math.max(0, cx - W / by / 2))
    const top = Math.min(H - H / by, Math.max(0, cy - H / by / 2))
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      const from = (Math.floor(top + y / by) * W + Math.floor(left + x / by)) * 4
      for (let c = 0; c < 3; c++) data[(y * W + x) * 4 + c] = before[from + c]!
    }
  }
  /** The black bars of the cinema. */
  const bars = (size: number) => {
    rect(0, 0, W, size, 'K')
    rect(0, H - size, W, size, 'K')
  }

  return {
    W, H, ground: floorAt, home, itsHome, w, h, itsTop, float, crumbs, art, monster,
    cx: itsHome + w / 2, cy: itsTop + h / 2,
    /** Where he stands to reach it with the sword. */
    near: itsHome - 13,
    put, block, rect, sprite, line, disc, shade, boy, foe, eachPixel, crumble,
    spark, burst, boom, dust, stroke, sweep, rush, recolor, fill, dim, gray, impact, shake, quake, zoom, bars,
  }
}
export type Stage = ReturnType<typeof createStage>
