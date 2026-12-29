/**
 * Bosses are far bigger than the monsters of a class, so they aren't typed out pixel by pixel: they are modelled from
 * balls, limbs and plates. Every piece gets the black outline of the other sprites and light from the upper left.
 */
export type Ramp = readonly [light: string, base: string, dark: string, deep: string]
export type Point = readonly [x: number, y: number]
/** A point of a limb and how thick it is there. */
export type Joint = readonly [x: number, y: number, r: number]
export type Clay = ReturnType<typeof createClay>

export const CLAY_W = 72
export const CLAY_H = 60
const BLACK = '#000000'

export function createClay() {
  const grid: (string | null)[] = Array(CLAY_W * CLAY_H).fill(null)
  const put = (x: number, y: number, color: string | null) => {
    x = Math.round(x)
    y = Math.round(y)
    if (x >= 0 && y >= 0 && x < CLAY_W && y < CLAY_H) grid[y * CLAY_W + x] = color
  }
  type Box = readonly [left: number, top: number, right: number, bottom: number]
  /** `light` says how bright a pixel of the piece is, from -1 to 1, or null outside of it. */
  function piece([left, top, right, bottom]: Box, light: (x: number, y: number) => number | null, ramp: Ramp, outline = true) {
    const lit = new Map<number, number>()
    for (let y = Math.max(0, Math.floor(top)); y <= Math.min(CLAY_H - 1, bottom); y++) for (let x = Math.max(0, Math.floor(left)); x <= Math.min(CLAY_W - 1, right); x++) {
      const value = light(x, y)
      if (value !== null) lit.set(y * CLAY_W + x, value)
    }
    if (outline)
      for (const at of lit.keys()) for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]] as const) {
        const [x, y] = [(at % CLAY_W) + dx, Math.floor(at / CLAY_W) + dy]
        if (x >= 0 && x < CLAY_W && y < CLAY_H && !lit.has(y * CLAY_W + x)) put(x, y, BLACK)
      }
    for (const [at, value] of lit) {
      const shade = value + ((at % CLAY_W) + Math.floor(at / CLAY_W)) % 2 * 0.1 - 0.05
      grid[at] = ramp[shade > 0.5 ? 0 : shade > -0.18 ? 1 : shade > -0.6 ? 2 : 3]
    }
  }
  const lightOn = (nx: number, ny: number) => 0.12 - nx * 0.45 - ny * 0.78

  const ball = (cx: number, cy: number, rx: number, ry: number, ramp: Ramp, outline = true) =>
    piece([cx - rx, cy - ry, cx + rx, cy + ry], (x, y) => {
      const [nx, ny] = [(x - cx) / rx, (y - cy) / ry]
      return nx * nx + ny * ny <= 1 ? lightOn(nx, ny) : null
    }, ramp, outline)

  /** A tail, an arm or a neck: one piece through all its joints. */
  const limb = (joints: readonly Joint[], ramp: Ramp, outline = true) =>
    piece([Math.min(...joints.map(([x, , r]) => x - r)), Math.min(...joints.map(([, y, r]) => y - r)), Math.max(...joints.map(([x, , r]) => x + r)), Math.max(...joints.map(([, y, r]) => y + r))], (x, y) => {
      let best: number | null = null
      let deepest = 0
      for (let n = 1; n < joints.length; n++) {
        const [a, b] = [joints[n - 1]!, joints[n]!]
        const [dx, dy] = [b[0] - a[0], b[1] - a[1]]
        const t = Math.min(1, Math.max(0, ((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy || 1)))
        const r = a[2] + (b[2] - a[2]) * t
        const [nx, ny] = [(x - a[0] - dx * t) / r, (y - a[1] - dy * t) / r]
        const inside = 1 - Math.hypot(nx, ny)
        if (inside >= 0 && (best === null || inside > deepest)) {
          deepest = inside
          best = lightOn(nx, ny)
        }
      }
      return best
    }, ramp, outline)

  const within = (points: readonly Point[], x: number, y: number) => {
    let inside = false
    for (let i = 0, j = points.length - 1; i < points.length; j = i++) {
      const [[xi, yi], [xj, yj]] = [points[i]!, points[j]!]
      if (yi > y !== yj > y && x < ((xj - xi) * (y - yi)) / (yj - yi) + xi) inside = !inside
    }
    return inside
  }
  /** A flat piece with corners: a wing, a horn, armour. */
  const plate = (points: readonly Point[], ramp: Ramp, outline = true) => {
    const [left, right] = [Math.min(...points.map((p) => p[0])), Math.max(...points.map((p) => p[0]))]
    const [top, bottom] = [Math.min(...points.map((p) => p[1])), Math.max(...points.map((p) => p[1]))]
    piece([left, top, right, bottom], (x, y) => (within(points, x + 0.01, y + 0.01) ? 0.75 - 1.2 * ((y - top) / (bottom - top || 1)) - 0.35 * ((x - left) / (right - left || 1)) : null), ramp, outline)
  }
  const flat = (points: readonly Point[], color: string) => {
    const [left, right] = [Math.min(...points.map((p) => p[0])), Math.max(...points.map((p) => p[0]))]
    const [top, bottom] = [Math.min(...points.map((p) => p[1])), Math.max(...points.map((p) => p[1]))]
    for (let y = Math.floor(top); y <= bottom; y++) for (let x = Math.floor(left); x <= right; x++) if (within(points, x + 0.01, y + 0.01)) put(x, y, color)
  }
  const rect = (x: number, y: number, w: number, h: number, color: string) => {
    for (let dy = 0; dy < h; dy++) for (let dx = 0; dx < w; dx++) put(x + dx, y + dy, color)
  }
  const line = (x1: number, y1: number, x2: number, y2: number, color: string, thick = 1) => {
    const steps = Math.max(1, Math.ceil(Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1))))
    for (let n = 0; n <= steps; n++) rect(Math.round(x1 + ((x2 - x1) * n) / steps), Math.round(y1 + ((y2 - y1) * n) / steps), thick, thick, color)
  }
  /** Marks only on what is there already, such as stripes or cracks. */
  const mark = (x: number, y: number, color: string) => {
    const old = grid[Math.round(y) * CLAY_W + Math.round(x)]
    if (old && old !== BLACK) put(x, y, color)
  }
  return { put, ball, limb, plate, flat, rect, line, mark, read: () => grid }
}

const LETTERS = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789+-*/=<>!?@#$%&()[]{}^~|:;,_'

/** Turns the models of a boss into sprites like all the others, cut to the same size, with a letter for every colour. */
export function bake(models: Clay[]): { frames: string[][]; swap: Record<string, string> } {
  const grids = models.map((model) => model.read())
  const used = grids.flatMap((grid) => grid.flatMap((color, at) => (color ? [at] : [])))
  const [left, right] = [Math.min(...used.map((at) => at % CLAY_W)), Math.max(...used.map((at) => at % CLAY_W))]
  const [top, bottom] = [Math.min(...used.map((at) => Math.floor(at / CLAY_W))), Math.max(...used.map((at) => Math.floor(at / CLAY_W)))]
  const swap: Record<string, string> = {}
  const letters = new Map<string, string>()
  const letterOf = (color: string) => {
    let letter = letters.get(color)
    if (!letter) {
      letter = LETTERS[letters.size]!
      letters.set(color, letter)
      swap[letter] = color
    }
    return letter
  }
  const frames = grids.map((grid) => Array.from({ length: bottom - top + 1 }, (_, y) => Array.from({ length: right - left + 1 }, (_, x) => {
    const color = grid[(top + y) * CLAY_W + left + x]
    return color ? letterOf(color) : '.'
  }).join('')))
  return { frames, swap }
}
