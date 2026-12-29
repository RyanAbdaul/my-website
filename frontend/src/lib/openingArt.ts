import { rows } from './sprites'

/**
 * The drawings of the opening film: the hero in full, his sword, the giant Claude he fights and the burning city. He is
 * much bigger than the boy of the class fights (about 185 pixels high), and his body is jointed: every pose is a list
 * of numbers, so any two can be blended.
 */
export type Color = number
const colors = new Map<string, Color>()
/** A hex colour as one number, in the order a canvas keeps it. */
export function ink(hex: string): Color {
  let color = colors.get(hex)
  if (color === undefined) {
    const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)) as [number, number, number]
    colors.set(hex, (color = ((255 << 24) | (b << 16) | (g << 8) | r) >>> 0))
  }
  return color
}
export const BLACK = ink('#000000')
export const WHITE = ink('#ffffff')

const mix = (a: number, b: number, t: number) => a + (b - a) * t
const rad = (degrees: number) => (degrees * Math.PI) / 180
export const noise = (a: number, b = 0) => Math.abs(Math.sin(a * 12.9898 + b * 78.233) * 43758.5453) % 1

export type Point = readonly [number, number]
/** Light, middle and dark. */
type Tones = readonly [Color, Color, Color]
/** The colour at a place inside a drawing; 0 where there is nothing. */
type Drawing = (u: number, v: number) => Color

export function createFilm(image: { data: Uint8ClampedArray; width: number; height: number }) {
  const { width: W, height: H } = image
  const pixels = new Uint32Array(image.data.buffer, image.data.byteOffset, W * H)
  /** Where the camera is: a place in the world lands on the screen at `place * k + x`. */
  const view = { k: 1, x: 0, y: 0 }

  const dot = (x: number, y: number, color: Color) => {
    x = Math.floor(x)
    y = Math.floor(y)
    if (x >= 0 && y >= 0 && x < W && y < H) pixels[y * W + x] = color
  }
  const rect = (x: number, y: number, width: number, height: number, color: Color) => {
    const [left, right] = [Math.max(0, Math.round(x)), Math.min(W, Math.round(x + width))]
    if (right <= left) return
    for (let row = Math.max(0, Math.round(y)); row < Math.min(H, Math.round(y + height)); row++) pixels.fill(color, row * W + left, row * W + right)
  }
  const disc = (cx: number, cy: number, r: number, color: Color) => {
    for (let y = Math.ceil(-r); y <= r; y++) {
      const half = Math.sqrt(r * r - y * y)
      rect(cx - half, Math.round(cy) + y, half * 2, 1, color)
    }
  }
  /** Any drawing, turned and placed in the world. `reach`: how far it goes left, up, right and down of its own middle. */
  const stamp = (x: number, y: number, degrees: number, reach: readonly [number, number, number, number], at: Drawing, scale = 1) => {
    const k = view.k * scale
    const [cx, cy] = [x * view.k + view.x, y * view.k + view.y]
    const [cos, sin] = [Math.cos(rad(degrees)), Math.sin(rad(degrees))]
    let [x0, y0, x1, y1] = [Infinity, Infinity, -Infinity, -Infinity]
    for (const u of [reach[0], reach[2]]) for (const v of [reach[1], reach[3]]) {
      const [X, Y] = [cx + (u * cos - v * sin) * k, cy + (u * sin + v * cos) * k]
      x0 = Math.min(x0, X); x1 = Math.max(x1, X); y0 = Math.min(y0, Y); y1 = Math.max(y1, Y)
    }
    for (let Y = Math.max(0, Math.floor(y0)); Y <= Math.min(H - 1, Math.ceil(y1)); Y++)
      for (let X = Math.max(0, Math.floor(x0)); X <= Math.min(W - 1, Math.ceil(x1)); X++) {
        const [dx, dy] = [(X + 0.5 - cx) / k, (Y + 0.5 - cy) / k]
        const color = at(dx * cos + dy * sin, dy * cos - dx * sin)
        if (color) pixels[Y * W + X] = color
      }
  }
  /**
   * Round pieces that follow each other, like a thigh and a shin, with one outline around all of them. `grown`: the
   * side on which the first piece has grown onto the body, so a sleeve has no line where it meets the chest.
   */
  const limb = (joints: readonly (readonly [number, number, number])[], [light, middle, dark]: Tones, line = 1.4, grown?: Point) => {
    const reach = [
      Math.min(...joints.map(([x, , r]) => x - r)) - line, Math.min(...joints.map(([, y, r]) => y - r)) - line,
      Math.max(...joints.map(([x, , r]) => x + r)) + line, Math.max(...joints.map(([, y, r]) => y + r)) + line,
    ] as const
    stamp(0, 0, 0, reach, (u, v) => {
      let nearest = Infinity
      let lit = 0
      let joined = false
      for (let n = 0; n < joints.length - 1; n++) {
        const [ax, ay, ar] = joints[n]!
        const [bx, by, br] = joints[n + 1]!
        const [ex, ey] = [bx - ax, by - ay]
        const t = Math.min(1, Math.max(0, ((u - ax) * ex + (v - ay) * ey) / (ex * ex + ey * ey || 1)))
        const r = mix(ar, br, t)
        const [dx, dy] = [u - ax - ex * t, v - ay - ey * t]
        const away = Math.hypot(dx, dy) - r
        if (away < nearest) {
          nearest = away
          lit = (-dx * 0.75 - dy * 0.65) / r
          joined = !!grown && n === 0 && t < 0.3 && dx * grown[0] + dy * grown[1] > 0
        }
      }
      if (nearest > line) return 0
      if (joined) return nearest > 0 ? 0 : middle
      if (nearest > 0) return BLACK
      return lit > 0.62 ? light : lit < -0.22 ? dark : middle
    })
  }
  /** The whole picture jumps. */
  const shake = (dx: number, dy: number) => {
    if (!dx && !dy) return
    const before = pixels.slice()
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) pixels[y * W + x] = before[Math.min(H - 1, Math.max(0, y - dy)) * W + Math.min(W - 1, Math.max(0, x - dx))]!
  }
  /** Mixes the whole picture with one colour. */
  const wash = (hex: string, amount: number) => {
    if (amount <= 0) return
    const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)) as [number, number, number]
    const { data } = image
    for (let i = 0; i < W * H * 4; i += 4) {
      data[i] = mix(data[i]!, r, amount)
      data[i + 1] = mix(data[i + 1]!, g, amount)
      data[i + 2] = mix(data[i + 2]!, b, amount)
    }
  }
  /** Two colours only, dark on light: the moment a blow lands. */
  const stark = (dark: Color, light: Color) => {
    for (let i = 0; i < W * H; i++) {
      const color = pixels[i]!
      pixels[i] = (color & 255) * 0.35 + ((color >> 8) & 255) * 0.5 + ((color >> 16) & 255) * 0.25 > 74 ? dark : light
    }
  }
  return { W, H, pixels, view, dot, rect, disc, stamp, limb, shake, wash, stark }
}
export type Film = ReturnType<typeof createFilm>

/** A drawing with a black line around it. */
const outlined = (at: Drawing, line = 1.3): Drawing => (u, v) => at(u, v) || (at(u + line, v) || at(u - line, v) || at(u, v + line) || at(u, v - line) ? BLACK : 0)
const fromRows = (art: string[], palette: Record<string, Color>, left: number, top: number): Drawing => (u, v) => palette[art[Math.floor(v + top)]?.[Math.floor(u + left)] ?? '.'] ?? 0

// ------------------------------------------------------------ the hero
/** His head from the home page, turned a little to the left. The mouth is drawn separately. */
const HEAD = rows(`
  ................................KKK.......KK....................................
  ................................KKKKKK.....KK...................................
  .................................KKKKKKK...KKK..................................
  ........................KKKKKKKK...KKKKKK...KKK.....KKKKK.......................
  .............K........KKKKKKKKKKKK..KKKKKK..KKKK..KKKKKK........................
  .............K.............KKKKKKKKK.KKKKKK..KKK..KKKK................K.........
  .............KK........KKKKKKKKKKKKKKKKKKKKKKKKKKKKKK.................K.........
  .............KKKKK...KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK..........KK.........
  ..............KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK.....KKK.........
  ...............KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK.........
  ................KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK..........
  ..........KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK...........
  .............KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK.............
  ............KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK.........
  ..........KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK........
  .........KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK........
  ........KKKKKKKKKKHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK.......
  .......KKKKKKKKKKHHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK......
  ......KKKKKKKKKKHHHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKHKKKKKKKK.....
  ...KKKKKKKKKKKKHHHKKKKHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKHHHKKKKKKK...K
  ....KKKK.KKKKKHHHHKKKHHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKHHHHKKKKKKKKK.
  ........KKKKKKHHHHHKHHHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKHKKHHHHKKKKKKKK..
  .......KKKKKKHHHHHHHHHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKHHKKHHHHHHHKKKK......
  .......KKKKKKHHKKHHHHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKHKKKHHHKHHHKKKK.....
  ......KKKKKKHHHKKKHHHKKKKHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKHHKHHKKKHHKKKKK....
  .....KKKKKKKHHKKKKHHKKKHHHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKHKHHKKKKHKKKKK....
  ....KKKKKKKKKKKKKKHKKKKHHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKHKKKKKKHKKKKKK...
  ...KKKKKKKKKKKKKKKKKKKHHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK..
  KKKKKKKKKKKKKKKKKKKKKKHKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK.
  KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK.
  ..KKKKKKKKKKKKKKKKKKKKKKKKKKKKKDKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK
  .......KKKKKKKKKKKKKKKKKKKKKKKDDKKKKKKKKKKKKKKKKKKKKDDKKKKKKKKKKKKKKKKKKKKKK.KKK
  ......KKKKKKKKKKKKKKKKKKKKKKKDDSKKKKKKKKKKKKKKKKKKKKDDDKKKKKKKKKKKKKKKKKKKKKK...
  .....KKKKKKKKKKKKKKKKKKKKKKKDDSSKKKKKKKKKKKKKKKKKKKKSSDKKKKKKKKKKKKKKKKKKKKKK...
  .....KKKKKKKKKKKKKKKKKKKKKKDDSSSKKKKKKKKKKKKKKKKKKKKSSSDKKKKKKKKKKKKKKKKKKKKKK..
  ....KKKKKKKKKKKKKKKKKKKKKKKDSSSSDKKKKKKKKKKKKKKKKKKKSSSDKKKKKKKKKKKKKKKKKKKKKK..
  ....KKKKKKKKKKKKKKKKKKKKKKKSSSSSDKKKKKKKKKKKKKKDKKKDSSSSDKKKKKKKKKKKKKKKKKKKKKK.
  ...KKK..KKKKKKKKKKKKKKKKKKKSSSSSSDKKKKKKKKKKKKKDKKKDSSSSDKKKKKKKKKKKKKKKKKK.KKK.
  ...KK...KKKKKKKKKKKKKKKKKKKSSSSSSDKKDKKKKKKKKKKSKKDSSSSSSKKKKKKKKKKKKKKKKKK..KK.
  ...K....KKKKKKKKKKKKKKKKKKKKKSSSSSDKDKKKKKKKKKKSKDDSSSSSKKKKKKKKKKKKKKKKKKK...KK
  .......KKKKKKKKKKKKKKKKKKKKKKKKSSSDDSKKKKKKKKKKSDDSSKKKKKKKKKDKKKKKKKKKKKKKK....
  .......KKKKKKKKKKKKKKKKKKKKKKKKKKKSDSKKKKKKKKKDSDKKKKKKKKKKKKDKKKKKKKKKKKKKK....
  ......KKKKKKKKKKKKKKKDSSKKKKKKKKKKKKSKKKKKKKKDDKKKKKKKKKKKKDSSKKKKKKKKKKKKKK....
  ......KKK.KKKKKKKKKKKDSSSSSDKKKKKKKKSDKKKKKKKKKKKDDDKKDDDSSSSKDDKKKKKKKKKKKKK...
  ......K...KK...KKKKKKSSSKKKKKKKKSSSSSDDKKKKDKKKKKKKKKSSSSSSSSDDDKKKKKSKKKK..K...
  ..........KK...KKKKKKSSKKKKKKKKKKSSSSSDKKKDKKKKKKKKKKKSSSSSSSDSSKKKDKSKKKK......
  ..........KK...KKKKKKSSKWKEEEEKWKSSSSSSDKDDKWKEEEEEKWKSSSSSSSSSSKKKdKSKKKK......
  ...............KKKKKKSSKWKWWEEKWKSSSSSSDDDSKWKWWEEEKWKSSSSSSSSSSKKKdKSKK.K......
  ...............KKKKKKSSKWKWWEEKWKSSSSSSSDSSKWKWWEEDKWKSSSSSSSSSSKKddSSKK........
  ...............KKKKKKSSKWKEEDDKWSSSSSSSSSSSSWKDEEDDKWKSSSSSSSSSSKKdDSSKK........
  ...............KKKKKKSSSWWKDDDWWSSSSSSSSSSSSWWKDDDKWWSSSSSSSSSSSKDdSSSKK........
  ...............KKKKKKSSSDWWKKKWDSSSSSSSSSSSSDWWKKKWWDSSSSSSSSSSKdDSSSKK.........
  .............KKKKKKKKsSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSDDKDSSSKK..........
  ..............KKKKKKKsSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSDDKDSSKK...........
  ...............KKKKKKKsSSSSSSSSSSSSsssSSSSSSSSSSSSSSSSSSSSSDDKKKKKKK............
  ................KKKKKKsSSSSSSSSSSSSsssSSSSSSSSSSSSSSSSSSSSSDDKKKKKK.............
  ..................KKKKsSSSSSSSSSSSDKSKDSSSSSSSSSSSSSSSSSSSSDDKKKK...............
  ...................KKKKsSSSSSSSSSSSDDDSSSSSSSSSSSSSSSSSSSSSDDKKKK...............
  ...................KKKKKsSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSDDKKKK................
  ...................K..KKsSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSDDK..K................
  ......................KKKsSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSDDKK...................
  ........................KsSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSDDKK....................
  ........................KKsSSSSSSSSSSSSSSSSSSSSSSSSSSSSDDKK.....................
  .........................KKsSSSSSSSSSSSSSSSSSSSSSSSSSSDDKK......................
  ...........................KsSSSSSSSSSSSSSSSSSSSSSSSSDDKK.......................
  ............................KsSSSSSSSSSSSSSSSSSSSSSSDDKKK.......................
  .............................KKsSSSSSSSSSSSSSSSSSSSDDKK.........................
  ...............................KsSSSSSSSSSSSSSSSSDDKKK..........................
  ................................KKsSSSSSSSSSSSSSDDKKK...........................
  .................................KKsSSSSSSSSSDDKKKK.............................
  .................................dddKKKKKKKKKKKdddK.............................
`)
const MOUTHS = {
  /** Teeth together, against the blast. */
  grit: rows(`
    ..KKKKKKKKKKKKKK..
    .KWWKWWKWWKWWKWWK.
    KKWWKWWKWWKWWKWWKK
    K.KKKKKKKKKKKKKK.K
    ..KWKWWKWWKWWKWK..
    ...KKKKKKKKKKKK...
  `),
  shut: rows(`
    ..................
    ..................
    ...KKKKKKKKKKK....
    ..K..DDDDDDD......
  `),
  shout: rows(`
    ...KKKKKKKKKKKK...
    ..KWWWWWWWWWWWWK..
    ..KddddddddddddK..
    ..KddRRRRRRRRddK..
    ...KRRRRRRRRRRK...
    ....KKKKKKKKKK....
  `),
}
export type Mouth = keyof typeof MOUTHS
const [HEAD_W, HEAD_H] = [80, 71]
const SKIN = { S: ink('#b0602f'), D: ink('#7f3f1d'), d: ink('#5a2812'), s: ink('#e09a58') }
const FACE: Record<string, Color> = { ...SKIN, K: BLACK, H: ink('#4b3a73'), W: WHITE, Z: ink('#e4d8ff'), E: ink('#2a1408'), R: ink('#c8433f') }
/** Lit from the front by the blast. */
const HOT_FACE: Record<string, Color> = { ...FACE, s: ink('#ffd9a0'), S: ink('#c06a33') }

const SHOE = rows(`
  ...........KKKKKKKKKK.
  ..........KWWWOOWWZZZK
  .......KKKWWWOOWWWZZZK
  ....KKKWKWWWOOWWWWZZZK
  ..KKWWWWWWWOOWWWWWZZZK
  .KWWWWWWWWOOWWWWWZZZZK
  .KWWWWWWWWWWWWWWZZZZZK
  .KZZZZZZZZZZZZZZZZZZZK
  KKKKKKKKKKKKKKKKKKKKKK
  K11111111111111111112K
  .KKKKKKKKKKKKKKKKKKKK.
`)
const SHOE_INK: Record<string, Color> = { K: BLACK, W: ink('#f2ecff'), Z: ink('#bfaee6'), O: ink('#8328e6'), 1: ink('#d5daea'), 2: ink('#8b93a7') }
const FIST = rows(`
  ...KKKKKKKK...
  ..KssssSSSSK..
  .KssSSKSSKSDK.
  KssSSSKSSKSDDK
  KsSSSSKSSKSDDK
  KSSSSSKSSKSDDK
  KSSSSSSSSSDDdK
  KDSSSSSSDDDddK
  .KDDDDDDDdddK.
  ..KKKKKKKKKK..
`)
const FIST_INK = { K: BLACK, ...SKIN }
/** His open hand, flat against the back of the blade. */
const PALM = rows(`
  ..KKKK...
  .KssSSK..
  .KsSSSK..
  KKKKSSSK.
  KssSSSSDK
  KKKKSSSDK
  KssSSSSDK
  KKKKSSSDK
  KssSSSSDK
  .KKKSSDDK
  ..KsSSDK.
  ...KKKK..
`)

const HOODIE: Tones = [ink('#a45cf5'), ink('#8328e6'), ink('#5a1aa8')]
const HOT_HOODIE: Tones = [ink('#ffb0e0'), ink('#8f30ea'), ink('#4c1493')]
const FAR_HOODIE: Tones = [ink('#6f22c4'), ink('#5a1aa8'), ink('#3d1178')]
const JEANS: Tones = [ink('#5069ad'), ink('#33457f'), ink('#212e5c')]
const FAR_JEANS: Tones = [ink('#33457f'), ink('#26356a'), ink('#18224a')]
const HEM = [ink('#5a1aa8'), ink('#3d1178')] as const
const ZIP = [ink('#e4d8ff'), ink('#a99bc9')] as const
const LACE = ink('#e4d8ff')
const LACE_END = ink('#ffc540')

/**
 * A pose, in pixels and degrees. He looks to the left. `hip` and the feet are measured from the spot he stands on, up is
 * minus; hands from the shoulder. `torso` and `head` lean to the left when positive. `blade`: 0 points right, -90 up.
 */
export type HeroPose = {
  hipX: number; hipY: number; torso: number; head: number
  nearX: number; nearY: number; nearTurn: number
  farX: number; farY: number; farTurn: number
  handX: number; handY: number; blade: number
  otherX: number; otherY: number
}
export const blend = (a: HeroPose, b: HeroPose, t: number) => Object.fromEntries((Object.keys(a) as (keyof HeroPose)[]).map((name) => [name, mix(a[name], b[name], t)])) as HeroPose

/** The joint between two bones that go from one place to another: a knee or an elbow. */
function joint(ax: number, ay: number, bx: number, by: number, upper: number, lower: number, way: 1 | -1): Point {
  const [dx, dy] = [bx - ax, by - ay]
  const far = Math.min(upper + lower - 0.01, Math.max(Math.abs(upper - lower) + 0.01, Math.hypot(dx, dy)))
  const along = (upper * upper - lower * lower + far * far) / (2 * far)
  const off = Math.sqrt(Math.max(0, upper * upper - along * along)) * way
  const [ux, uy] = [dx / (Math.hypot(dx, dy) || 1), dy / (Math.hypot(dx, dy) || 1)]
  return [ax + ux * along - uy * off, ay + uy * along + ux * off]
}

const BLADE = { edge: ink('#f2fbff'), light: ink('#7ccbff'), dark: ink('#2b8cff'), deep: ink('#1450cc'), core: ink('#bfe6ff') }
const GOLD = { light: ink('#ffe28a'), middle: ink('#eaa21c'), dark: ink('#a8660d') }
const LEATHER = [ink('#66381c'), ink('#301809')] as const
const GEM = [ink('#b8e8ff'), ink('#0f5ae0')] as const
export const BLADE_END = 118
/** `shine`: where along the blade a light runs. */
const sword = (shine: number): Drawing => outlined((u, v) => {
  const across = Math.abs(v)
  if (u > 19) {
    const half = u > 98 ? (8 * (BLADE_END - u)) / (BLADE_END - 98) : 8
    if (across > half) return 0
    if (Math.abs(u + v * 0.7 - shine) < 5) return WHITE
    if (across > half - 1.3) return v < 0 ? BLADE.edge : BLADE.deep
    if (across < 1.6 && u < 92) return BLADE.core
    return v < 0 ? BLADE.light : BLADE.dark
  }
  if (across <= 21) {
    const middle = 15 - 6 * (across / 21) ** 2 + (across > 17 ? (across - 17) * 1.6 : 0)
    const half = 4.4 - 2.2 * (across / 21)
    if (Math.hypot(u - 15, v) < 3.4) return u + v < 14 ? GEM[0] : GEM[1]
    if (Math.abs(u - middle) < half) return u - middle > half * 0.3 ? GOLD.light : u - middle < -half * 0.4 ? GOLD.dark : GOLD.middle
  }
  const end = Math.hypot(u + 18, v)
  if (end < 5) return end < 2 ? GEM[0] : v < -1 ? GOLD.light : GOLD.middle
  if (u > -15 && u < 13 && across < 3) return LEATHER[Math.floor((u + v + 40) / 3) % 2]!
  return 0
})

export type HeroLook = {
  x: number
  /** Where the ground is. */
  floor: number
  pose: HeroPose
  mouth?: Mouth
  /** 0 shut, 1 open. */
  eyes?: number
  /** How hard the wind blows, to the right. */
  wind?: number
  time?: number
  /** The blast shines on him. */
  hot?: boolean
  shine?: number
  /** The other hand holds the back of the blade. */
  brace?: boolean
  hideSword?: boolean
}

const [THIGH, SHIN, ARM, FOREARM, TORSO] = [35, 34, 25, 25, 48]

export function drawHead(film: Film, x: number, y: number, turn: number, { mouth = 'shut', eyes = 1, wind = 0, time = 0, hot = false }: Partial<HeroLook>) {
  const palette = hot ? HOT_FACE : FACE
  const lips = MOUTHS[mouth]
  const lid = Math.round(eyes * 7)
  film.stamp(x, y, turn, [-60, -82, 62, 6], (u, v) => {
    let hx = u + 40
    const hy = Math.floor(v + 70)
    // The hair streams away from the blast, its ends the most.
    if (hy < 44) {
      const loose = Math.max(0, (44 - hy) / 44) ** 1.4 * 7 + (hx > 58 ? ((hx - 58) / 22) * 5 : 0)
      hx -= wind * loose * (1 + 0.35 * Math.sin(time * 26 - hy * 0.22))
    }
    hx = Math.floor(hx)
    if (hx < 0 || hy < 0 || hx >= HEAD_W || hy >= HEAD_H) return 0
    // The eyes close from the top, to a thick line.
    if (lid < 7 && hy >= 45 && hy <= 51 && ((hx >= 23 && hx <= 32) || (hx >= 43 && hx <= 53))) {
      const open = 51 - hy < lid
      if (!open) return 51 - hy < lid + 2 ? BLACK : palette.S!
    }
    const lip = lips[hy - 58]?.[hx - 28]
    if (lip && lip !== '.') return palette[lip] ?? 0
    return palette[HEAD[hy]![hx]!] ?? 0
  })
}

export function drawHero(film: Film, look: HeroLook) {
  const { x, floor, pose: p, wind = 0, time = 0, hot, brace } = look
  const hoodie = hot ? HOT_HOODIE : HOODIE
  const hip: Point = [x + p.hipX, floor + p.hipY]
  const lean = rad(-p.torso)
  /** A place on his body: `up` from the hips, `front` to the left. */
  const body = (up: number, front: number): Point => [hip[0] + Math.sin(lean) * up - Math.cos(lean) * front, hip[1] - Math.cos(lean) * up - Math.sin(lean) * front]
  const flap = (n: number) => Math.sin(time * 24 - n * 1.3) * (1.5 + wind * 3)

  const leg = (side: 'near' | 'far') => {
    const near = side === 'near'
    const [footX, footY, turn] = near ? [p.nearX, p.nearY, p.nearTurn] : [p.farX, p.farY, p.farTurn]
    const from = body(0, near ? -3 : 5)
    // The ankle sits above the sole, also when the foot is turned.
    const ankle: Point = [x + footX + Math.sin(rad(turn)) * 13, floor + footY - Math.cos(rad(turn)) * 13]
    const knee = joint(from[0], from[1], ankle[0], ankle[1], THIGH, SHIN, 1)
    // The trousers end above the shoe, on the way from the knee.
    const cuff: Point = [mix(knee[0], ankle[0], 0.84), mix(knee[1], ankle[1], 0.84)]
    film.stamp(ankle[0], ankle[1], turn, [-16, -4, 8, 12], fromRows(SHOE, SHOE_INK, 15, 1), 1.25)
    film.limb([[from[0], from[1], 12], [knee[0], knee[1], 9.5], [cuff[0], cuff[1], 7.5]], near ? JEANS : FAR_JEANS)
  }
  // We see his chest from the side: one shoulder at his back, the other one behind his chest.
  const nearShoulder = body(TORSO - 11, -11)
  const farShoulder = body(TORSO - 11, 13)
  const hand: Point = [nearShoulder[0] + p.handX, nearShoulder[1] + p.handY]
  const other: Point = brace
    ? [hand[0] + Math.cos(rad(p.blade)) * 40 + 9, hand[1] + Math.sin(rad(p.blade)) * 40]
    : [farShoulder[0] + p.otherX, farShoulder[1] + p.otherY]
  const chest: Point = [-Math.cos(lean), -Math.sin(lean)]
  const arm = (from: Point, to: Point, tones: Tones, grown?: Point) => {
    const elbow = joint(from[0], from[1], to[0], to[1], ARM, FOREARM, -1)
    film.limb([[from[0], from[1], 9.5], [elbow[0], elbow[1], 8], [to[0], to[1], 6.5]], tones, 1.4, grown)
  }

  // The other arm, when it isn't on the blade, is behind everything.
  if (!brace) {
    arm(farShoulder, other, FAR_HOODIE)
    film.stamp(other[0], other[1], 0, [-7, -6, 7, 5], fromRows(FIST, FIST_INK, 7, 5))
  }
  leg('far')
  // The back of the hoodie flies in the wind.
  const tail = body(5, -13)
  film.limb([[tail[0], tail[1], 7], [tail[0] + 9 + wind * 6, tail[1] + 2 + flap(0) - wind * 2, 5], [tail[0] + 14 + wind * 16, tail[1] + 5 + flap(1) - wind * 5, 2.5]], FAR_HOODIE)
  // The hood behind his neck.
  const hood = body(TORSO - 3, -12)
  const hoodEnd = body(TORSO - 9, -21)
  film.limb([[hood[0], hood[1], 11], [hoodEnd[0] + wind * 3, hoodEnd[1] + flap(2) * 0.4, 8]], FAR_HOODIE)
  leg('near')

  film.stamp(hip[0], hip[1], -p.torso, [-28, -TORSO - 4, 28, 8], outlined((u, v) => {
    const t = -v / TORSO
    if (v > 6 || t > 1) return 0
    const half = 14.5 + 5.5 * Math.sin(Math.min(1, Math.max(0, t) / 0.75) * (Math.PI / 2)) - (t > 0.84 ? ((t - 0.84) / 0.16) ** 2 * 8 : 0)
    if (Math.abs(u) > half) return 0
    const across = (u + half) / (2 * half)
    if (v > 0) return HEM[Math.floor(u + 60) % 3 ? 0 : 1]!
    if (v > -1.3) return BLACK
    const zip = -6 + 2 * t
    if (Math.abs(u - zip) < 0.9) return ZIP[Math.floor(v + 99) % 2]!
    if (Math.abs(u - zip) < 2.3) return BLACK
    // The pocket, with a light upper edge.
    if (v > -21 && u > zip + 4 && u < half - 4) {
      const edge = u - (zip + 4) - Math.max(0, -v - 8) * 0.5
      if (edge > 0 && (v < -19.7 || edge < 1.4)) return BLACK
      if (edge > 0 && v < -18) return hoodie[0]
    }
    if (across < 0.1) return hoodie[0]
    // Folds.
    if (Math.abs(((u * 0.6 + v + 200) % 15) - 2) < 0.8 && across > 0.55 && v < -22) return HEM[1]
    return across > 0.7 ? hoodie[2] : hoodie[1]
  }))

  // The strings hang along his chest, one on each side of the zip.
  for (const [front, long] of [[13, 15], [-3, 17]] as const)
    for (const half of [1.9, 0.9]) for (let n = 0; n < long; n += 0.5) {
      const s = n / long
      const [X, Y] = body(TORSO - 8 - n, front - wind * s * s * 3 - Math.sin(time * 28 - n * 0.4) * wind * s)
      film.stamp(X, Y, -p.torso, [-half, -0.7, half, 0.7], (u, v) => (Math.abs(u) > half || Math.abs(v) > 0.7 ? 0 : half > 1 ? BLACK : n > long - 5 ? LACE_END : LACE))
    }
  // The neck, and the collar around it. They lean with him.
  const chin = body(TORSO + 5, 5)
  const throat = body(TORSO - 5, 1)
  const nape = body(TORSO + 7, -3)
  film.limb([[throat[0], throat[1], 7], [nape[0], nape[1], 7]], [SKIN.S, SKIN.D, SKIN.d])
  const collar = [[TORSO - 1, 15, 4.5], [TORSO - 6, 6, 5], [TORSO - 5, -7, 6], [TORSO, -14, 6.5]] as const
  film.limb(collar.map(([up, front, r]) => [...body(up, front), r] as const), hoodie)
  drawHead(film, chin[0], chin[1], -p.head, look)

  if (brace) arm(farShoulder, other, FAR_HOODIE)
  if (!look.hideSword) film.stamp(hand[0], hand[1], p.blade, [-25, -24, BLADE_END + 2, 24], sword(look.shine ?? -99))
  if (brace) film.stamp(other[0], other[1], 0, [-6, -7, 6, 7], fromRows(PALM, FIST_INK, 6, 6))
  arm(nearShoulder, hand, hoodie, chest)
  film.stamp(hand[0], hand[1], p.blade + 90, [-7, -6, 7, 5], fromRows(FIST, FIST_INK, 7, 5))
  const along = (u: number): Point => [hand[0] + Math.cos(rad(p.blade)) * u, hand[1] + Math.sin(rad(p.blade)) * u]
  return { hand, guard: along(62), tip: along(BLADE_END), head: [chin[0], chin[1] - 34] as Point }
}
/** Only the sword, for the close-up. */
export const drawBlade = (film: Film, x: number, y: number, degrees: number, shine: number, scale = 1) => film.stamp(x, y, degrees, [-25, -24, BLADE_END + 2, 24], sword(shine), scale)

// ------------------------------------------------------------ the giant Claude
const CLAY = ['#2a0d0c', '#7d3524', '#b4553a', '#d97757', '#f29b78', '#ffd0ae'].map(ink) as [Color, Color, Color, Color, Color, Color]
const EYE = ['#3a0610', '#8c1f2b', '#e5484d', '#ff8a4d', '#ffe9a8', '#ffffff'].map(ink) as [Color, Color, Color, Color, Color, Color]
const TOOTH = [ink('#fff3dc'), ink('#d9b18c')] as const

/** Claude's burst burns in its mouth: rays from one point, by angle and length, none quite like the next. */
const RAYS = ([[-92, 1], [-62, 0.92], [-33, 1.02], [-5, 0.98], [22, 0.9], [50, 1.01], [79, 0.91], [108, 1], [138, 0.93], [168, 1.02], [198, 0.92], [232, 0.99]] as const)
  .map(([angle, long]) => [Math.cos(rad(angle)), Math.sin(rad(angle)), long] as const)
/** How far a place is outside the burst, in pixels; below 0 inside. `size`: the length of its rays. */
function burstAt(u: number, v: number, size: number) {
  let nearest = Infinity
  for (const [cos, sin, long] of RAYS) {
    const out = u * cos + v * sin
    if (out < 0) continue
    nearest = Math.min(nearest, Math.max(Math.abs(v * cos - u * sin) - size * 0.07 - out * 0.05, out - size * long))
  }
  return nearest
}

/** Its measures, from the middle of its body: the block, the stubs of its arms and its four legs. */
const BODY = { side: 84, top: -60, bottom: 48, arm: 118, feet: 88 } as const
const LEGS = [[-76, -54], [-40, -18], [18, 40], [54, 76]] as const
export const CLAUDE = {
  feet: BODY.feet,
  /** The middle of its mouth. */
  mouth: 23,
  /** The sword goes through between its eyes and its mouth, a little higher on the right. */
  cut: -5, slope: -0.1,
  /** From arm to arm. */
  width: BODY.arm * 2,
} as const
/** Cracks that run over its body, as lines from point to point. */
const CRACKS = [
  [[-54, 20], [-66, 12], [-62, 2], [-76, -10], [-72, -24], [-84, -32]], [[54, 26], [64, 34], [60, 42], [70, 48]], [[-20, -60], [-14, -52], [-22, -44], [-12, -34], [-16, -26]],
  [[84, -8], [72, -12], [74, -24], [64, -30]], [[30, -60], [36, -54], [28, -46]], [[-54, 28], [-62, 36], [-56, 42], [-64, 48]],
] as const
let cracks: Float32Array | undefined
const [CRACKS_W, CRACKS_H] = [BODY.side + 1, (BODY.bottom - BODY.top) / 2 + 1]
/** How far a place on its body is from a crack. Measured once, for every second pixel: they are asked for in every frame. */
function crackAt(u: number, v: number) {
  cracks ??= Float32Array.from({ length: CRACKS_W * CRACKS_H }, (_, n) => measureCrack((n % CRACKS_W) * 2 - BODY.side + 1, Math.floor(n / CRACKS_W) * 2 + BODY.top + 1))
  return cracks[Math.floor((v - BODY.top) / 2) * CRACKS_W + Math.floor((u + BODY.side) / 2)]!
}
function measureCrack(u: number, v: number) {
  let nearest = Infinity
  for (const line of CRACKS)
    for (let n = 0; n < line.length - 1; n++) {
      const [[ax, ay], [bx, by]] = [line[n]!, line[n + 1]!]
      const [ex, ey] = [bx - ax, by - ay]
      const t = Math.min(1, Math.max(0, ((u - ax) * ex + (v - ay) * ey) / (ex * ex + ey * ey)))
      nearest = Math.min(nearest, Math.hypot(u - ax - ex * t, v - ay - ey * t))
    }
  return nearest
}

export type ClaudeLook = {
  /** 0 the friendly little face everybody knows, 1 the monster: slanted burning eyes and an open mouth. */
  anger: number
  /** 0 its mouth glows, 1 it is about to fire. */
  charge: number
  /** Which way it looks: -1 left, 1 right. */
  gaze?: number
  /** Which legs are off the ground: above 0 the first and the third, below 0 the others. */
  stride?: number
  /** How high its arms are raised, 0 to 1. */
  arms?: number
  /** 0 to 1: its eyes are closed for a blink, or go out. */
  lids?: number
  /** After the cut: only what is above it, or below it. */
  part?: 'top' | 'bottom'
  /** Degrees it leans to the right. */
  turn?: number
}
/** The small Claude, as high as a tower: one block of clay with two eyes, two stubs and four legs. */
export function drawClaude(film: Film, x: number, y: number, { anger, charge, gaze = 0, stride = 0, arms = 0, lids = 0, part, turn = 0 }: ClaudeLook) {
  const lift = LEGS.map((_, n) => Math.max(0, n % 2 ? -stride : stride) * 16)
  const armTop = -6 - arms * 24
  /** 1 the body, 2 an arm, 3 a leg. */
  const shape = (u: number, v: number) => {
    const side = Math.abs(u)
    if (part) {
      const below = v - CLAUDE.cut - u * CLAUDE.slope
      if (part === 'top' ? below > 0 : below < 0) return 0
    }
    if (side <= BODY.side && v >= BODY.top && v <= BODY.bottom) return 1
    // Its stubs have grown claws: the end of each is split in three.
    if (side > BODY.side && side <= BODY.arm && v >= armTop && v <= armTop + 34) {
      const claw = (v - armTop) % 12
      return side > BODY.arm - 12 * anger && claw > 10 - ((side - BODY.arm + 12) / 12) * 5 ? 0 : 2
    }
    if (v > BODY.bottom && v <= BODY.feet) for (let n = 0; n < 4; n++) if (u >= LEGS[n]![0] && u <= LEGS[n]![1] && v <= BODY.feet - lift[n]!) return 3
    return 0
  }
  const open = anger * (0.72 + charge * 0.28)
  const jaw = 17 * open
  const size = 8 + charge * 9
  const [spinCos, spinSin] = [Math.cos(charge * 1.6), Math.sin(charge * 1.6)]
  const heat = anger * (0.35 + charge * 0.65)

  const line = 1.9
  const at: Drawing = (u, v) => {
    const kind = shape(u, v)
    if (!kind) return shape(u + line, v) || shape(u - line, v) || shape(u, v + line) || shape(u, v - line) ? BLACK : 0
    // It is built from blocks, so light and dirt change from block to block.
    const [bu, bv] = [Math.floor(u / 6) * 6 + 3, Math.floor(v / 6) * 6 + 3]
    if (part) {
      // The cut still glows.
      const deep = Math.abs(v - CLAUDE.cut - u * CLAUDE.slope)
      if (deep < 5) return EYE[deep < 1.5 ? 5 : deep < 3 ? 4 : 3]!
    }
    if (kind === 1) {
      // The eyes: two dark slots. When it is angry they burn, and their upper edge comes down towards the middle.
      const own = Math.abs(u) - 42
      const wide = 8 + anger * 5
      if (Math.abs(own) <= wide) {
        const brow = -42 + anger * Math.floor(((wide - own) / (wide * 2)) * 6) * 3.4
        const [top, bottom] = [mix(brow, -12, lids), -12]
        if (v > top && v < bottom) {
          if (anger < 0.15) return BLACK
          const [px, py] = [u - Math.sign(u) * 42 - gaze * 5, v + 20]
          const glow = Math.max(Math.abs(px) / 6, Math.abs(py) / 7)
          return v < top + 2 || Math.abs(own) > wide - 2 ? BLACK : glow < 0.5 + charge * 0.3 ? EYE[5] : glow < 1.05 ? EYE[4] : (Math.floor(u) + Math.floor(v)) % 2 || charge > 0.5 ? EYE[2] : EYE[1]
        }
        // The brow over it, one block thick.
        if (anger > 0.5 && lids < 0.5 && v <= top && v > top - 6) return CLAY[1]
      }
      // The mouth tears open, with teeth like broken blocks.
      const [mu, mv] = [Math.abs(u), v - CLAUDE.mouth]
      if (open > 0.02 && mu < 60 && Math.abs(mv) < jaw + 2) {
        const corner = mu > 48 ? (mu - 48) * 0.7 * open : 0
        const edge = jaw - corner
        if (Math.abs(mv) < edge + 2 && Math.abs(mv) >= edge) return BLACK
        if (Math.abs(mv) < edge) {
          const step = Math.abs((((u + (mv > 0 ? 8 : 0)) % 16) + 16) % 16 - 8)
          const long = Math.floor(step / 2) * 2.4 * open + 1
          const deep = edge - Math.abs(mv)
          if (deep < long) return step > 4 && mv < 0 ? TOOTH[0] : TOOTH[step > 5 ? 0 : 1]
          if (deep < long + 1.6) return BLACK
          const far = Math.hypot(u, mv)
          if (far < size + 3) {
            const ray = burstAt(u * spinCos + mv * spinSin, mv * spinCos - u * spinSin, size)
            if (ray < 0) return far < 2 + charge * 5 ? EYE[5] : far < 4 + charge * 8 ? EYE[4] : EYE[3]
          }
          const glow = far / (0.45 + charge)
          return glow < 26 ? EYE[2] : glow < 44 ? ((Math.floor(u) + Math.floor(v)) % 2 ? EYE[2] : EYE[1]) : glow < 70 ? EYE[1] : EYE[0]
        }
      }
      const crack = anger > 0.1 ? crackAt(u, v) : 99
      if (crack < 2.4 * anger) return crack < 1.4 && heat > 0.3 ? EYE[heat > 0.8 ? 4 : 3]! : heat > 0.6 ? EYE[2] : CLAY[0]
    }
    let [left, right, top] = [-BODY.side as number, BODY.side as number, BODY.top as number]
    if (kind === 2) {
      left = u < 0 ? -BODY.arm : BODY.side
      right = left + BODY.arm - BODY.side
      top = armTop
    } else if (kind === 3) for (const leg of LEGS) if (u >= leg[0] && u <= leg[1]) [left, right] = leg
    // The legs, in the shadow of the body.
    let tone = kind === 3 ? (v < BODY.bottom + 9 ? 1 : 2) : bv > 34 ? 2 : 3
    if (v - top < 5 && kind !== 3) tone = 5
    else if (u - left < 5) tone++
    else if (right - u < (kind === 1 ? 11 : 6)) tone--
    const rough = noise(bu, bv)
    if (rough > 0.955) tone--
    else if (rough < 0.04) tone++
    // The fire in its mouth shines on it.
    const lit = Math.hypot(bu * 0.8, bv - CLAUDE.mouth) < 34 + heat * 34
    if (kind === 1 && heat > 0.25 && lit && (heat > 0.7 || (Math.floor(u) + Math.floor(v)) % 2)) tone++
    return CLAY[Math.min(5, Math.max(1, tone))]!
  }
  film.stamp(x, y, turn, [-BODY.arm - 3, BODY.top - 3, BODY.arm + 3, BODY.feet + 3], at)
}

// ------------------------------------------------------------ his eyes, close by
/** What he sees, inside a circle: `u` and `v` go from -1 to 1. */
export type Sight = (u: number, v: number) => Color
export const GLARE = ['#ffffff', '#fff0b8', '#ffc540', '#ff7a3d', '#c22f3f', '#5e1436', '#2a0d2e'].map(ink) as Color[]
const SHADOW = ink('#07020f')

/**
 * The end of the giant, as it mirrors in his eyes: all of it black against the fire. `flies`: 0 its upper half still
 * lies on the lower one, 1 it is far away. `burst`: 0 not yet, 1 the explosion fills everything.
 */
export function claudeSight(flies: number, burst: number, time: number): Sight {
  // Up and to the side, turning, smaller and smaller.
  const [hx, hy] = [0.02 + flies * 0.4, 0.06 - Math.sin(Math.min(1, flies * 1.15) * (Math.PI / 2)) * 0.52]
  const size = 0.56 - flies * 0.2
  const turn = rad(flies * 205)
  const [cos, sin] = [Math.cos(turn), Math.sin(turn)]
  return (u, v) => {
    const bang = Math.hypot(u - hx, v - hy) + 0.09 * Math.sin(Math.atan2(v - hy, u - hx) * 9 + time * 5)
    if (burst > 0) {
      const r = burst * 2.4
      if (bang < r) return GLARE[Math.min(5, Math.floor((bang / r) ** 1.6 * 5.4))]!
    }
    // The upper half: a flat block with two dying eyes.
    const [dx, dy] = [((u - hx) * cos + (v - hy) * sin) / size, ((v - hy) * cos - (u - hx) * sin) / size]
    if (burst < 0.3 && Math.abs(dx) < 0.92 && Math.abs(dy) < 0.42) {
      if (Math.abs(Math.abs(dx) - 0.45) < 0.13 && Math.abs(dy) < 0.22 && Math.sin(time * 38) > -0.3) return GLARE[2]!
      return SHADOW
    }
    // The lower half, with its stubs and four legs.
    const across = Math.abs(u - 0.02)
    if (across < 0.52 && v > 0.32 && v < 0.62) return v < 0.38 && flies > 0.02 ? GLARE[1]! : SHADOW
    if (across < 0.72 && v > 0.36 && v < 0.52) return SHADOW
    if (v >= 0.62 && v < 0.86 && ((across > 0.12 && across < 0.24) || (across > 0.36 && across < 0.48))) return SHADOW
    if (v > 0.84 + 0.05 * Math.sin(u * 23)) return SHADOW
    // Sparks between the two.
    if (flies > 0.02 && flies < 0.75 && v < 0.34 && v > hy + size * 0.5) {
      const line = 0.02 + (0.34 - v) * flies * 0.5 + Math.sin(v * 31 + Math.floor(time * 24) * 2.1) * 0.06
      if (Math.abs(u - line) < 0.035) return GLARE[1]!
    }
    // The burning sky behind it.
    const heat = Math.hypot(u * 0.75, v - 0.55)
    return GLARE[heat < 0.34 ? 2 : heat < 0.62 ? 3 : heat < 0.98 ? 4 : 5]!
  }
}

export type EyesLook = {
  /** How wide they are open: 1 as always. */
  open: number
  /** Where he looks, in pixels. */
  lookX: number; lookY: number
  sight: Sight
  /** How much light falls on his face, 0 to 1. */
  light: number
  time: number
}
/** Only his eyes, over the whole picture. The middle is the place between them. */
export function drawEyes(film: Film, { open, lookX, lookY, sight, light, time }: EyesLook) {
  const { W, H, view } = film
  const [skin, shade, deep, bright] = light > 0.6 ? [ink('#f0a45c'), ink('#b0602f'), ink('#7f3f1d'), ink('#ffe0a8')] : light > 0.25 ? [ink('#cf7d42'), ink('#92491f'), ink('#5a2812'), ink('#ffc07a')] : [SKIN.S, SKIN.D, SKIN.d, SKIN.s]
  const [left, top] = [-view.x / view.k, -view.y / view.k]
  const all = [left, top, left + W / view.k, top + H / view.k] as const
  film.stamp(0, 0, 0, all, (u, v) => {
    const mixed = (Math.floor(u * view.k) + Math.floor(v * view.k)) % 2 ? 2 : -2
    const side = Math.abs(u)
    // The bridge of the nose is lit; the hollows beside it, under the brows, are not.
    if (v > 6 && Math.abs(u + 2) < Math.min(4, (v - 6) * 0.12)) return bright
    if (v > -40 && u > 9 && u < 9 + (v + 40) * 0.09) return shade
    if (v < -46 + mixed + side * -0.05) return shade
    if (u > 142 + mixed + v * 0.2) return deep
    if (u > 128 + mixed + v * 0.2) return shade
    // Under the eyes.
    const under = v - 45 - ((side - 78) / 50) ** 2 * -9
    if (under > 0 && under < 2.4 && side > 44 && side < 116) return shade
    if (v > 78 + mixed) return shade
    return skin
  })
  for (const side of [-1, 1]) {
    film.stamp(side * 78, 0, 0, [-64, -62, 64, 48], (u, v) => {
      // -1 at the outer corner, 1 at the inner one.
      const a = (-u * side) / 55
      if (Math.abs(a) > 1.12) return 0
      const round = Math.sqrt(Math.max(0, 1 - Math.min(1, Math.abs(a)) ** 2.4))
      // The upper lid comes down towards the nose: he is angry.
      const upper = (-36 * round + (a > 0 ? a * 13 : a * 3)) * open + 4 * (1 - open)
      const lower = 31 * round ** 1.2 * (0.45 + 0.55 * open) + a * 2
      const lash = 8 - a * 2.5 + (a < -0.8 ? (-a - 0.8) * 14 : 0)
      if (v < upper) return v > upper - lash ? BLACK : 0
      if (v > lower) return v < lower + 2.6 && Math.abs(a) < 0.93 ? BLACK : 0
      if (Math.abs(a) > 1) return 0
      const [x, y] = [u - lookX, v - lookY]
      const far = Math.hypot(x, y * 0.96)
      // Two small lights on the wet of the eye stay in front of what mirrors in it.
      if (Math.hypot(x + 19, y + 17) < 5.5 || Math.hypot(x - 18, y - 17) < 2.8) return WHITE
      if (far < 30) return sight(x / 30, y / 30)
      if (far < 32) return ink('#2a1408')
      if (far < 36) return Math.sin(Math.atan2(y, x) * 26) > 0.2 ? SKIN.D : SKIN.d
      if (far < 38.5) return BLACK
      return v < upper + 7 ? ink('#a898d0') : light > 0.5 ? ink('#fff0d0') : ink('#f2ecff')
    })
    // The brow, thick and low at the nose.
    film.limb([[side * 24, -39 + (1 - open) * 7, 7.5], [side * 66, -56 + (1 - open) * 5, 8.5], [side * 132, -67, 3.5]], [BLACK, BLACK, BLACK])
  }
  // His hair hangs into the picture.
  film.stamp(0, 0, 0, [all[0], all[1], all[2], -30], (u, v) => {
    const sway = Math.sin(time * 7 + u * 0.03) * 2.5 * Math.max(0, (v + 100) / 50)
    const x = u - sway + 400
    let edge = -200
    for (const [every, shift, low, wide] of [[74, 10, -50, 27], [58, 41, -66, 24], [46, 5, -76, 23]] as const) {
      const at = ((x + shift) % every) - every / 2
      edge = Math.max(edge, low - (Math.abs(at + (low - v) * 0.12) / wide) * 38)
    }
    if (v < edge) return v < edge - 9 && Math.abs(((x * 0.7 + v) % 97) - 40) < 3 ? FACE.H! : BLACK
    return 0
  })
}

// ------------------------------------------------------------ the city
type Tile = { width: number; height: number; pixels: Uint32Array }
const SKY = ['#0d0620', '#140a2c', '#1c0f3a', '#2a1555', '#43206f', '#6d2a6c', '#a5394f'].map(ink)
let skies: { key: string; pixels: Uint32Array } | undefined

/** The night over a burning city: dark above, red at the horizon, in steps with a mixed row between them. */
function sky(W: number, H: number, floor: number) {
  const key = `${W}/${H}/${floor}`
  if (skies?.key === key) return skies.pixels
  const pixels = new Uint32Array(W * H)
  const stars = [ink('#c9a6ff'), ink('#5a3d94')]
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
    const at = Math.min(0.999, Math.max(0, y / floor)) ** 1.5 * SKY.length
    const step = Math.min(SKY.length - 1, Math.floor(at + ((x + y) % 2 ? 0.12 : -0.12)))
    let color = SKY[Math.max(0, step)]!
    if (y < floor * 0.55 && noise(x, y) > 0.9975) color = stars[noise(y, x) > 0.5 ? 0 : 1]!
    pixels[y * W + x] = color
  }
  skies = { key, pixels }
  return pixels
}

const tiles = new Map<string, Tile>()
/** Broken towers, some windows still burning. The tile repeats. `size`: how wide they are, and how close their windows. */
function ruins(name: string, width: number, height: number, body: string, edge: string, seed: number, window?: string, size = 1): Tile {
  let tile = tiles.get(name)
  if (tile) return tile
  const pixels = new Uint32Array(width * height)
  const [across, down] = [Math.round(6 * size), Math.round(9 * size)]
  const [fill, rim, lit] = [ink(body), ink(edge), window ? ink(window) : 0]
  for (let x = 0, n = 0; x < width; n++) {
    const wide = Math.min(width - x, Math.floor((18 + noise(n, seed) * 34) * size))
    const tall = Math.floor(height * (0.25 + 0.7 * noise(n, seed + 1)))
    const bite = noise(n, seed + 2)
    const gap = noise(n, seed + 3) > 0.7
    for (let dx = 0; dx < wide; dx++) {
      // The roof is broken off at an angle, with teeth.
      const top = Math.max(0, Math.round(height - tall + (bite - 0.5) * dx * 1.3 + noise(Math.floor(dx / 3), n) * 7) + (gap ? Math.floor(tall * 0.55) : 0))
      for (let y = top; y < height; y++) {
        const windows = lit && dx > 3 * size && dx < wide - 4 * size && dx % across < across / 2 && (y - top) % down > down / 2 && y - top >= down && noise(Math.floor(dx / across) + n * 9, Math.floor((y - top) / down)) > 0.8
        pixels[y * width + x + dx] = windows ? lit : y < top + 1 || dx === 0 ? rim : fill
      }
    }
    x += wide
  }
  tile = { width, height, pixels }
  tiles.set(name, tile)
  return tile
}
const wrap = (n: number, size: number) => ((Math.floor(n) % size) + size) % size
function layer(film: Film, tile: Tile, bottom: number, scroll: number) {
  for (let y = 0; y < tile.height; y++) {
    const Y = bottom - tile.height + y
    if (Y < 0 || Y >= film.H) continue
    for (let x = 0; x < film.W; x++) {
      const color = tile.pixels[y * tile.width + wrap(x + scroll, tile.width)]!
      if (color) film.pixels[Y * film.W + x] = color
    }
  }
}
const EARTH = ['#8328e6', '#4a1f8f', '#34167a', '#2a1260', '#1b0b42', '#100628'].map(ink) as [Color, Color, Color, Color, Color, Color]

/**
 * Everything behind the fighters. `camera`: how far the camera has moved to the right. `giant` draws what stands in the
 * middle of the city: behind the ground and a last row of ruins, before the towers.
 */
export function drawCity(film: Film, floor: number, camera: number, time: number, giant?: () => void) {
  const { W, H, pixels } = film
  pixels.set(sky(W, H, floor))
  // Pillars of smoke over the city, bent by the wind.
  for (let n = 0; n < 3; n++) {
    const x = wrap(n * 230 + 60 - camera * 0.06, 690) - 90
    for (let s = 0; s < 46; s++) {
      const wide = 4 + s * 0.42 + noise(s, n) * 7
      film.disc(x + s * s * 0.055 + (noise(s, n + 4) - 0.5) * 12 + Math.sin(time * 1.2 + s * 0.4) * 1.5, floor - 40 - s * 3.4, wide, s < 9 ? SKY[4]! : SKY[s < 22 ? 3 : 2]!)
    }
  }
  if (giant) {
    // Seen from further away: the towers only reach up to its belly.
    layer(film, ruins('low', 620, 62, '#2b1250', '#4a1f6b', 5, '#ff8a4d', 0.6), floor + 2, camera * 0.12)
    layer(film, ruins('lower', 700, 40, '#170a33', '#4a1f6b', 11, '#ffc540', 0.5), floor + 2, camera * 0.32)
    giant()
    layer(film, ruins('front', 540, 24, '#0d0522', '#5a2a86', 23, '#ffc540', 0.45), floor + 2, camera * 0.6)
  } else {
    layer(film, ruins('far', 620, 104, '#2b1250', '#4a1f6b', 3, '#ff8a4d'), floor + 2, camera * 0.12)
    layer(film, ruins('near', 760, 80, '#170a33', '#33185e', 11, '#ffc540'), floor + 2, camera * 0.32)
  }
  for (let y = Math.max(0, floor); y < H; y++) {
    const deep = y - floor
    // Rows nearer to the viewer pass by faster.
    const scroll = camera * (1 + deep * 0.006)
    for (let x = 0; x < W; x++) {
      const across = wrap(x + scroll + (deep > 14 && deep <= 30 ? 26 : 0), 52)
      let color = deep < 2 ? EARTH[0] : deep < 4 ? EARTH[1] : deep < 14 ? EARTH[2] : deep < 30 ? EARTH[3] : deep < 52 ? EARTH[4] : EARTH[5]
      if (deep === 14 || deep === 30 || deep === 52 || (deep > 4 && deep < 52 && across < 2)) color = EARTH[5]
      else if (deep > 5 && deep < 30 && noise(Math.floor((x + scroll) / 3), Math.floor(deep / 2)) > 0.94) color = EARTH[4]
      pixels[y * W + x] = color
    }
  }
}
/** Glowing ash in the air. */
export function drawEmbers(film: Film, camera: number, time: number, count = 26) {
  const [hot, warm] = [ink('#ffc540'), ink('#e5484d')]
  for (let n = 0; n < count; n++) {
    const x = wrap(noise(n, 1) * 900 - camera * (0.5 + noise(n, 2)) + time * 30, film.W + 20) - 10
    const y = wrap(noise(n, 3) * film.H - time * (18 + noise(n, 4) * 40), film.H)
    const size = noise(n, 5) > 0.75 ? 2 : 1
    film.rect(x, y, size, size, Math.sin(time * 9 + n) > 0 ? hot : warm)
  }
}
