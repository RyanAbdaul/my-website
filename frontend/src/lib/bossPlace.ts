import { SCENES, type SceneName } from './sprites'
import { random, type Place } from './stage'

/** Where the bosses live: a dark land in the colour of the course, and the same land in the morning after the fight. */
export type Rgb = readonly [number, number, number]
export type Hour = 'night' | 'dawn'
/** The lowest and the narrowest picture the fights are made for. */
const LOW = 100
const NARROW = 112

/** The size of the drawing for a box on the page, and how many screen pixels one of its pixels is. */
export function filmSize(width: number, height: number) {
  const scale = Math.max(0.5, Math.min(height / LOW, width / NARROW))
  return { width: Math.ceil(width / scale - 0.01), height: Math.ceil(height / scale - 0.01), scale }
}
/** On a phone held upright there is more earth below, so the fight stays near the middle. */
export const groundOf = (height: number) => height - 14 - Math.round((height - LOW) * 0.38)

const rgb = (hex: string): Rgb => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)) as unknown as Rgb
export const blend = (a: Rgb, b: Rgb, t: number): Rgb => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t]
const NIGHT = rgb('#0d0620'), MIDNIGHT = rgb('#241048'), BLACK = rgb('#05020e')
const GOLD = rgb('#ffc540'), PEACH = rgb('#ff9a6b'), CREAM = rgb('#fff0b8'), SKY = rgb('#7a5cd6')

const places = new Map<string, Place>()
/** Drawn once for each size. */
export function placeOf(scene: SceneName, hour: Hour, width: number, height: number): Place {
  const id = `${scene} ${hour} ${width} ${height}`
  const known = places.get(id)
  if (known) return known
  const picture = new Uint8ClampedArray(width * height * 4)
  const ground = groundOf(height)
  const glow = rgb(SCENES[scene].glow)
  const dark = hour === 'night'
  const bands: Rgb[] = dark
    ? [NIGHT, blend(NIGHT, MIDNIGHT, 0.6), MIDNIGHT, blend(MIDNIGHT, glow, 0.35), blend(MIDNIGHT, glow, 0.7), blend(glow, BLACK, 0.12)]
    : [blend(SKY, glow, 0.45), blend(SKY, glow, 0.25), blend(SKY, PEACH, 0.5), PEACH, blend(PEACH, GOLD, 0.6), CREAM]
  const [sunX, sunY, sunR] = [width * 0.66, ground - 50, 26]
  /** Spires in the distance, and torn hills in front of them. */
  const far = (x: number) => {
    const spire = Math.floor(x / 13)
    const tall = random(spire, 4) > 0.45 ? 10 + random(spire, 5) * 22 : 0
    const from = Math.abs((x % 13) - 6)
    return ground - 9 - 4 * Math.sin(x / 15 + 1) - (from < 4 ? Math.max(0, tall - from * (from > 2 ? 5 : 2)) : 0)
  }
  const near = (x: number) => ground - 5 - 3.5 * Math.sin(x / 9 + 2) - 2.5 * Math.sin(x / 3.7)
  for (let y = 0; y < height; y++)
    for (let x = 0; x < width; x++) {
      const checker = (x + y) % 2
      const at = (Math.min(1, y / ground) * (bands.length - 1)) ** 1
      const band = Math.floor(at + (checker ? 0.28 : 0) + 0.3)
      let color = bands[Math.min(bands.length - 1, band)]!
      if (dark && y < ground * 0.6 && random(x, y) > 0.991) color = random(y, x) > 0.5 ? [255, 255, 255] : [160, 130, 220]
      const away = Math.hypot(x - sunX, y - sunY)
      if (away < sunR) {
        const crater = Math.hypot(x - sunX + 9, y - sunY - 6) < 5 || Math.hypot(x - sunX - 8, y - sunY + 9) < 6.5 || Math.hypot(x - sunX - 12, y - sunY - 9) < 3
        color = dark ? blend(glow, [255, 240, 230], crater ? 0.45 : 0.68) : away < sunR - 3 ? [255, 255, 240] : CREAM
      } else if (away < sunR + 5 && checker) color = blend(color, dark ? glow : CREAM, 0.6)
      if (y >= far(x)) color = dark ? blend(glow, BLACK, 0.74) : blend(glow, SKY, 0.45)
      if (y >= near(x)) color = dark ? blend(glow, BLACK, 0.86) : blend(glow, [40, 18, 80], 0.35)
      if (y >= ground) {
        const deep = y - ground
        const row = Math.floor((deep - 3) / 7)
        const seam = deep > 3 && ((deep - 3) % 7 === 0 || (x + (row % 2) * 9) % 18 === 0)
        const base = dark ? blend(glow, BLACK, 0.42) : blend(glow, CREAM, 0.12)
        color = deep === 0 ? blend(glow, [255, 255, 255], dark ? 0.55 : 0.75) : deep < 3 ? blend(glow, [255, 255, 255], 0.18) : deep === 3 ? blend(glow, BLACK, 0.6) : blend(base, BLACK, Math.min(0.7, (seam ? 0.4 : 0) + deep / 110))
      }
      picture.set([color[0], color[1], color[2], 255], (y * width + x) * 4)
    }
  const place = { height, ground, picture }
  // A window that is being resized asks for many sizes.
  if (places.size > 12) places.clear()
  places.set(id, place)
  return place
}
