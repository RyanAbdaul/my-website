/**
 * The hero's 3D pixel sword. The sword is a small 3D model stored as surface points; every frame the points
 * are rotated, depth-sorted into a very low-resolution picture and snapped to a few flat tones, so it turns
 * like a real object but still reads as hand-placed pixels. No 3D library, no images.
 */
export const SWORD_W = 144
export const SWORD_H = 72

type RGB = [number, number, number]
const hex = (value: string): RGB => [1, 3, 5].map((i) => parseInt(value.slice(i, i + 2), 16)) as RGB
const ramp = (...tones: string[]) => tones.map(hex)

/** Dark to light tones per material. */
const RAMPS = [
  ramp('#0d2a78', '#1450cc', '#2b8cff', '#7ccbff', '#f2fbff'), // 0 blade
  ramp('#0a1f5c', '#0f3fa8', '#1c6be8', '#4db5ff', '#bfe6ff'), // 1 blade core
  ramp('#5e3208', '#a8660d', '#eaa21c', '#ffd252', '#fff4c2'), // 2 gold
  ramp('#26120a', '#432312', '#66381c', '#87502b', '#a86a3d'), // 3 leather
  ramp('#1c0d07', '#301809', '#4a2812', '#66381c', '#87502b'), // 4 leather wrap
  ramp('#07256e', '#0f5ae0', '#4db5ff', '#b8e8ff', '#ffffff'), // 5 gem
]
const GOLD_BIT = hex('#ffc540')
const BLUE_BIT = hex('#4db5ff')
const GOLD_DIM = hex('#a8660d')
const BLUE_DIM = hex('#1c5fb8')

/** x, y, z, nx, ny, nz, material */
const STRIDE = 7
let cachedModel: Float32Array | undefined

function buildModel() {
  const out: number[] = []
  const add = (x: number, y: number, z: number, nx: number, ny: number, nz: number, material: number) => {
    const length = Math.hypot(nx, ny, nz) || 1
    out.push(x, y, z, nx / length, ny / length, nz / length, material)
  }
  const sphere = (cx: number, cy: number, cz: number, r: number, material: number) => {
    const steps = Math.ceil(r * 7)
    for (let i = 0; i <= steps; i++) {
      const a = (i / steps) * Math.PI
      const around = Math.max(1, Math.ceil(Math.sin(a) * r * 14))
      for (let j = 0; j < around; j++) {
        const b = (j / around) * Math.PI * 2
        const n = [Math.cos(a), Math.sin(a) * Math.cos(b), Math.sin(a) * Math.sin(b)] as const
        add(cx + n[0] * r, cy + n[1] * r, cz + n[2] * r, n[0], n[1], n[2], material)
      }
    }
  }

  // Blade: a diamond cross-section, so its four faces catch the light one after the other.
  const start = -25
  const end = 64
  for (let x = start; x <= end; x += 0.45) {
    const halfWidth = x > 46 ? (7 * (end - x)) / (end - 46) : 7
    const thickness = 3 * Math.min(1, 0.35 + halfWidth / 10)
    for (let y = -halfWidth; y <= halfWidth; y += 0.4) {
      const z = thickness * (1 - Math.abs(y) / Math.max(halfWidth, 0.01))
      const core = Math.abs(y) < 1.6 && x < 50 ? 1 : 0
      const side = Math.sign(y) || 1
      add(x, y, z, 0, core ? 0 : side * 0.55, 1, core)
      add(x, y, -z, 0, core ? 0 : side * 0.55, -1, core)
    }
  }

  // Grip with a leather wrap.
  for (let x = -54; x <= -29; x += 0.45)
    for (let a = 0; a < Math.PI * 2; a += 0.12) {
      const wrap = Math.floor((x + 60) / 2.5 + a / Math.PI) % 2 ? 4 : 3
      add(x, Math.cos(a) * 3, Math.sin(a) * 3, 0, Math.cos(a), Math.sin(a), wrap)
    }

  // Guard: two curved gold arms, thickest at the middle.
  for (let y = -19; y <= 19; y += 0.4) {
    const t = Math.abs(y) / 19
    const cx = -28 - 7 * t * t + (t > 0.8 ? (t - 0.8) * 16 : 0)
    const r = 3.6 - 2.1 * t
    for (let a = 0; a < Math.PI * 2; a += 0.14) add(cx + Math.cos(a) * r, y, Math.sin(a) * r, Math.cos(a), 0, Math.sin(a), 2)
  }
  // Collar that grips the blade.
  for (let x = -26; x <= -17; x += 0.45) {
    const half = 8 - (x + 26) * 0.75
    for (let y = -half; y <= half; y += 0.4) {
      add(x, y, 3.9 - Math.abs(y) * 0.2, 0.2, Math.sign(y) * 0.4, 1, 2)
      add(x, y, -3.9 + Math.abs(y) * 0.2, 0.2, Math.sign(y) * 0.4, -1, 2)
    }
  }
  sphere(-28, 0, 0, 5.6, 2)
  sphere(-28, 0, 3.6, 3.2, 5)
  sphere(-28, 0, -3.6, 3.2, 5)
  sphere(-59, 0, 0, 5.6, 2)
  sphere(-59, 0, 3.4, 3, 5)
  sphere(-59, 0, -3.4, 3, 5)
  return new Float32Array(out)
}

const LIGHT = (() => {
  const v = [-0.35, -0.72, 0.6]
  const length = Math.hypot(...v)
  return v.map((n) => n / length) as RGB
})()
const DIGITS = [
  [0b111, 0b101, 0b101, 0b101, 0b111],
  [0b010, 0b110, 0b010, 0b010, 0b111],
]

const depth = new Float32Array(SWORD_W * SWORD_H)
const solid = new Uint8Array(SWORD_W * SWORD_H)

export type SwordPose = { roll: number; yaw: number; pitch: number; orbit: number; lift: number }

export function drawSword(image: ImageData, pose: SwordPose) {
  const model = (cachedModel ??= buildModel())
  const data = image.data
  data.fill(0)
  depth.fill(-1e9)
  solid.fill(0)

  const [cr, sr] = [Math.cos(pose.roll), Math.sin(pose.roll)]
  const [cy, sy] = [Math.cos(pose.yaw), Math.sin(pose.yaw)]
  const [cp, sp] = [Math.cos(pose.pitch), Math.sin(pose.pitch)]
  const focal = 300
  const midY = SWORD_H / 2 + pose.lift

  const paint = (index: number, [r, g, b]: RGB) => {
    data[index * 4] = r
    data[index * 4 + 1] = g
    data[index * 4 + 2] = b
    data[index * 4 + 3] = 255
  }
  /** Tilt shared by the sword and the bits around it: yaw, then pitch in the picture plane. */
  const place = (x: number, y: number, z: number): RGB => {
    const x1 = x * cy + z * sy
    const z1 = -x * sy + z * cy
    return [x1 * cp - y * sp, x1 * sp + y * cp, z1]
  }

  for (let i = 0; i < model.length; i += STRIDE) {
    const y0 = model[i + 1]!
    const z0 = model[i + 2]!
    const ny0 = model[i + 4]!
    const nz0 = model[i + 5]!
    const [nx, ny, nz] = place(model[i + 3]!, ny0 * cr - nz0 * sr, ny0 * sr + nz0 * cr)
    if (nz < -0.15) continue
    const [x, y, z] = place(model[i]!, y0 * cr - z0 * sr, y0 * sr + z0 * cr)
    const scale = focal / (focal - z)
    const px = Math.floor(SWORD_W / 2 + x * scale)
    const py = Math.floor(midY + y * scale)
    if (px < 1 || py < 1 || px >= SWORD_W - 1 || py >= SWORD_H - 1) continue
    const index = py * SWORD_W + px
    if (z <= depth[index]!) continue
    depth[index] = z
    solid[index] = 1
    const light = nx * LIGHT[0] + ny * LIGHT[1] + nz * LIGHT[2]
    const tone = light > 0.93 ? 4 : light > 0.66 ? 3 : light > 0.32 ? 2 : light > -0.05 ? 1 : 0
    paint(index, RAMPS[model[i + 6]!]![tone]!)
  }

  // One-pixel black outline, like the character's.
  for (let y = 1; y < SWORD_H - 1; y++)
    for (let x = 1; x < SWORD_W - 1; x++) {
      const index = y * SWORD_W + x
      if (solid[index]) continue
      if (solid[index - 1] || solid[index + 1] || solid[index - SWORD_W] || solid[index + SWORD_W]) {
        paint(index, [0, 0, 0])
        depth[index] = Math.max(depth[index - 1]!, depth[index + 1]!, depth[index - SWORD_W]!, depth[index + SWORD_W]!)
      }
    }

  // Two strands of ones and zeros orbit the blade, passing behind and in front of it.
  const dot = (x: number, y: number, z: number, color: RGB) => {
    if (x < 0 || y < 0 || x >= SWORD_W || y >= SWORD_H) return
    const index = y * SWORD_W + x
    if (z > depth[index]!) paint(index, color)
  }
  for (let strand = 0; strand < 2; strand++) {
    for (let n = 0; n < 46; n++) {
      const x = -16 + n * 1.75
      const radius = 15 + 5 * Math.sin((n / 46) * Math.PI)
      const angle = x * 0.085 + pose.orbit + strand * Math.PI
      const [px, py, pz] = place(x, Math.cos(angle) * radius, Math.sin(angle) * radius)
      const scale = focal / (focal - pz)
      const sx = Math.round(SWORD_W / 2 + px * scale)
      const sy2 = Math.round(midY + py * scale)
      const color = pz < 0 ? (strand ? BLUE_DIM : GOLD_DIM) : strand ? BLUE_BIT : GOLD_BIT
      if (n % 7 !== 3) {
        if (n % 2) dot(sx, sy2, pz, color)
        continue
      }
      const glyph = DIGITS[(n + strand) % 2]!
      glyph.forEach((bits, row) => {
        for (let col = 0; col < 3; col++) if (bits & (4 >> col)) dot(sx + col - 1, sy2 + row - 2, pz, color)
      })
    }
  }
}
