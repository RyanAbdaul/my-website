import { random } from './stage'

/**
 * The home page's sky at the visitor's own time of day: dawn, day, dusk and a night with a moon and fireflies. White
 * text lies on it, so it never gets bright, and the warm colours stay low, near the ground.
 */
export const SKY_FPS = 6
type Rgb = [number, number, number]
const rgb = (hex: string): Rgb => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)) as Rgb
/** Colours from the top (0) to the ground (1). */
type Look = { stops: [number, Rgb][]; stars: number }
const look = (stars: number, ...stops: [number, string][]): Look => ({ stars, stops: stops.map(([at, hex]) => [at, rgb(hex)]) })
const NIGHT = look(1, [0, '#1a0e33'], [0.35, '#28135a'], [0.7, '#331a72'], [1, '#5424a8'])
const DAWN = look(0.25, [0, '#25154f'], [0.45, '#4b2374'], [0.72, '#6d2868'], [1, '#d9705a'])
const DAY = look(0, [0, '#252a78'], [0.45, '#2d388e'], [0.72, '#35449b'], [1, '#6f7fdc'])
const DUSK = look(0.35, [0, '#1f1248'], [0.45, '#43206a'], [0.72, '#6e2a68'], [1, '#c9583f'])
const HOURS: [number, Look][] = [[0, NIGHT], [4.8, NIGHT], [6.2, DAWN], [8, DAY], [15.8, DAY], [17.6, DUSK], [19.2, NIGHT], [24, NIGHT]]

const mix = (a: number, b: number, t: number) => a + (b - a) * t
function between(stops: [number, Rgb][], at: number): Rgb {
  const i = Math.max(1, stops.findIndex(([place]) => place >= at))
  const [from, a] = stops[i - 1]!
  const [to, b] = stops[i]!
  const t = Math.min(1, Math.max(0, (at - from) / (to - from)))
  return [0, 1, 2].map((n) => mix(a[n]!, b[n]!, t)) as Rgb
}
export function lookAt(hour: number): { colour: (height: number) => Rgb; stars: number; night: number } {
  const i = Math.max(1, HOURS.findIndex(([at]) => at >= hour))
  const [from, a] = HOURS[i - 1]!
  const [to, b] = HOURS[i]!
  const t = (hour - from) / (to - from)
  const dark = (one: Look) => (one === NIGHT ? 1 : 0)
  return {
    stars: mix(a.stars, b.stars, t), night: mix(dark(a), dark(b), t),
    colour: (height) => {
      const [one, two] = [between(a.stops, height), between(b.stops, height)]
      return [0, 1, 2].map((n) => mix(one[n]!, two[n]!, t)) as Rgb
    },
  }
}

const BAYER = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5]
const STEPS = 16
/** The part that stands still: the colours in steps with a dither between them, like the drawings. */
export function paintSky(width: number, height: number, hour: number) {
  const { colour } = lookAt(hour)
  const tones = Array.from({ length: STEPS + 1 }, (_, n) => colour(n / STEPS))
  const data = new Uint8ClampedArray(width * height * 4)
  for (let y = 0; y < height; y++) {
    const at = (y / height) * STEPS
    const step = Math.floor(at)
    for (let x = 0; x < width; x++) {
      const [r, g, b] = tones[Math.min(STEPS, step + (at - step > (BAYER[(y % 4) * 4 + (x % 4)]! + 0.5) / 16 ? 1 : 0))]!
      const i = (y * width + x) * 4
      data[i] = r
      data[i + 1] = g
      data[i + 2] = b
      data[i + 3] = 255
    }
  }
  return data
}

const CLOUD = ['....####......', '..#######.##..', '.############.', '##############']
/** Where the sun or the moon stands, as parts of the picture: it rises on one side and goes down on the other. */
export function lightAt(hour: number) {
  const moon = hour < 5.5 || hour >= 18.5
  const t = moon ? ((hour + 24 - 18.5) % 24) / 11 : (hour - 5.5) / 13
  return { moon, along: t, high: Math.sin(Math.PI * t) }
}

type Scene = { width: number; height: number; hour: number; time: number; /** Where the sun or moon may be, away from the text. */ from: number; to: number; top: number; bottom: number; /** Where the ground begins. */ floor: number }
/** What moves, on top of a copy of the painted sky. */
export function drawSky(data: Uint8ClampedArray, still: Uint8ClampedArray, { width: W, height: H, hour, time, from, to, top, bottom, floor }: Scene) {
  data.set(still)
  const { stars, night } = lookAt(hour)
  const put = (x: number, y: number, [r, g, b]: Rgb, strength = 1) => {
    x = Math.round(x)
    y = Math.round(y)
    if (x < 0 || y < 0 || x >= W || y >= H) return
    const i = (y * W + x) * 4
    data[i] = mix(data[i]!, r, strength)
    data[i + 1] = mix(data[i + 1]!, g, strength)
    data[i + 2] = mix(data[i + 2]!, b, strength)
  }

  // ------------------------------------------------------------ stars, each with its own rhythm
  const count = Math.round((W * H * stars) / 620)
  for (let n = 0; n < count; n++) {
    const [x, y] = [random(n, 1) * W, random(n, 2) * H * 0.62]
    const blink = Math.floor(time * (0.6 + random(n, 3)) + random(n, 4) * 9) % 7
    const colour: Rgb = n % 4 ? [138, 104, 200] : [228, 212, 255]
    if (blink) put(x, y, colour)
    if (n % 9 === 0 && blink > 1) for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]] as const) put(x + dx, y + dy, [150, 110, 230], 0.8)
  }

  // ------------------------------------------------------------ the sun or the moon
  const light = lightAt(hour)
  const cx = Math.round(mix(from, to, light.along) * W)
  const cy = Math.round(mix(bottom, top, light.high) * H)
  const r = Math.max(6, Math.min(11, Math.round(W / 30)))
  for (let y = -r - 5; y <= r + 5; y++)
    for (let x = -r - 5; x <= r + 5; x++) {
      const far = Math.hypot(x, y)
      if (far > r + 0.3) {
        if (far <= r + 4.5 && (cx + x + cy + y) % 2 === 0) put(cx + x, cy + y, light.moon ? [90, 61, 148] : [232, 150, 90], 0.7)
      } else if (light.moon) {
        const crater = Math.hypot(x + r * 0.3, y - r * 0.25) < r * 0.24 || Math.hypot(x - r * 0.35, y + r * 0.4) < r * 0.17 || Math.hypot(x - r * 0.25, y - r * 0.5) < r * 0.13
        put(cx + x, cy + y, crater ? [184, 166, 224] : x + y > r * 0.75 ? [205, 190, 238] : [242, 236, 255])
      } else put(cx + x, cy + y, x + y > r * 0.75 ? [255, 180, 60] : far < r * 0.6 ? [255, 233, 168] : [255, 210, 82])
    }

  // ------------------------------------------------------------ clouds by day, hardly lighter than the sky
  const cloudy = 1 - night
  if (cloudy > 0.15)
    for (let n = 0; n < 6; n++) {
      const size = 1 + (n % 3)
      const wide = CLOUD[0]!.length * size
      const x = ((random(n, 5) * (W + wide) + time * (0.5 + size * 0.35)) % (W + wide)) - wide
      const y = Math.round(H * (0.04 + 0.07 * n)) // above the small text
      CLOUD.forEach((line, dy) => [...line].forEach((pixel, dx) => {
        if (pixel === '#') for (let a = 0; a < size; a++) for (let b = 0; b < size; b++) put(Math.floor(x) + dx * size + a, y + dy * size + b, [255, 255, 255], (dy < 2 ? 0.11 : 0.07) * cloudy)
      }))
    }

  // ------------------------------------------------------------ fireflies at night, near the ground
  if (night > 0.6)
    for (let n = 0; n < Math.min(26, Math.round(W / 14)); n++) {
      const x = random(n, 11) * W + Math.sin(time * (0.3 + random(n, 12) * 0.4) + n) * 11
      const y = H * (floor - 0.28 + random(n, 13) * 0.26) + Math.sin(time * 0.7 + n * 2) * 5
      const glow = Math.sin(time * (0.9 + random(n, 14)) + n * 1.7)
      if (glow < -0.1) continue
      put(x, y, glow > 0.4 ? [255, 243, 160] : [190, 170, 80])
      if (glow > 0.4) for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]] as const) put(x + dx, y + dy, [214, 200, 90], 0.45)
    }
}
