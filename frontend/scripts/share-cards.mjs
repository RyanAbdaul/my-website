// Draws the pictures shown when a link to the site is shared (1200x630), from the site's own sprites.
// Run after changing src/lib/sprites.ts:  npm run share-cards
// public/share/about.png is not made here: it has the real photo in it.
import { mkdirSync, writeFileSync } from 'node:fs'
import { deflateSync } from 'node:zlib'
import { ITEMS, LOGO, MASCOT, PALETTE, SCENES } from '../src/lib/sprites.ts'

const W = 240, H = 126, SCALE = 5, GROUND = 106
const OUT = new URL('../public/share/', import.meta.url)

// "BashMobarmeg Academy" in Handjet, one character per dot.
const WORDMARK = `
......................#......................#......................................................................#............
.####.................#......#.....#.........#...............................................##.....................#............
.#...#................#......#.....#.........#...............................................#.#....................#............
.#...#................#......##...##.........#.......................................#......#..#....................#............
.#...#...###....###...#.##...##..#.#...###...#.##...###....##...#.##..##....###...###.......#...#...###...###....##.#...###..#.##..##...#...#
.#...#..#...#..#...#..##..#..#.#.#.#..#...#..##..#.#...#..#..#..##..##..#..#...#.#...#......#...#..#...#.#...#..#..##..#...#.##..##..#..#...#
.####.......#..#...#..#...#..#.##..#..#...#..#...#.....#..#..#..#...#...#..#...#.#...#......#...#..#.........#..#...#..#...#.#...#...#..#...#
.#...#......#...#.....#...#..#..#..#..#...#..#...#.....#..#.....#...#...#..#####.#...#......#...#..#.........#..#...#..#####.#...#...#..#...#
.#...#...####....##...#...#..#.....#..#...#..#...#..####..#.....#...#...#..#.....#...#......#####..#......####..#...#..#.....#...#...#..#...#
.#...#..#...#..#...#..#...#..#.....#..#...#..#...#.#...#..#.....#...#...#..#......###.......#...#..#.....#...#..#...#..#.....#...#...#..#..#.
.#...#..#..##..#...#..#...#..#.....#..#...#..##..#.#..##..#.....#...#...#..#...#..#.........#...#..#...#.#..##..#..##..#...#.#...#...#...#.#.
.####....##.#...###...#...#..#.....#...###...#.##...##.#..#.....#...#...#...###...###.......#...#...###...##.#...##.#...###..#...#...#...##..
.....................................................................................#....................................................#..
.....................................................................................#...................................................#...
.................................................................................####..................................................###...`.trim().split('\n')
const ACADEMY_AT = 91

const mix = (a, b, share) => '#' + [1, 3, 5].map((i) =>
  Math.round(parseInt(a.slice(i, i + 2), 16) * share + parseInt(b.slice(i, i + 2), 16) * (1 - share)).toString(16).padStart(2, '0')).join('')

function card(sprite, scene) {
  const art = Array.from({ length: H }, () => Array(W).fill('#24134c'))
  const dot = (x, y, color) => { if (x >= 0 && y >= 0 && x < W && y < H) art[y][x] = color }
  const box = (x, y, w, h, color) => { for (let j = y; j < y + h; j++) for (let i = x; i < x + w; i++) dot(i, j, color) }
  const draw = (rows, x, y, scale, color = (key) => PALETTE[key]) => rows.forEach((row, j) => [...row].forEach((key, i) => {
    if (key !== '.') box(x + i * scale, y + j * scale, scale, scale, color(key, i))
  }))

  // The same stepped night sky as the course covers.
  const { glow } = SCENES[scene]
  box(0, 36, W, 28, mix(glow, '#24134c', 0.45))
  box(0, 64, W, 24, mix(glow, '#24134c', 0.75))
  box(0, 88, W, 20, glow)
  for (const [x, y] of [[20, 44], [118, 40], [214, 8], [228, 30], [100, 52], [204, 46], [132, 58]]) dot(x, y, '#e4d8ff')

  // Brick ground with a lit edge.
  box(0, GROUND, W, H - GROUND, '#2b1759')
  box(0, GROUND - 1, W, 1, '#000000')
  box(0, GROUND, W, 1, '#c9a6ff')
  box(0, GROUND + 1, W, 2, '#8328e6')
  for (let row = 0; row < 3; row++) {
    const y = GROUND + 4 + row * 6
    box(0, y + 5, W, 1, '#130929')
    for (let x = row % 2 ? 8 : 0; x < W; x += 16) { box(x, y, 1, 5, '#130929'); box(x + 1, y, 15, 1, '#42228a') }
  }

  draw(LOGO, 12, 12, 2)
  draw(WORDMARK, 48, 15, 1, (_, column) => (column < ACADEMY_AT ? '#ffffff' : '#c9a6ff'))
  const boy = MASCOT.cheer.open
  draw(boy, 36, GROUND - 1 - boy.length * 3, 3)
  draw(sprite, 138, 38, 4)
  return art
}

function png(art) {
  const colors = [...new Set(art.flat())]
  const index = new Map(colors.map((color, i) => [color, i]))
  const rows = art.flatMap((row) => {
    const line = Buffer.from([0, ...row.flatMap((color) => Array(SCALE).fill(index.get(color)))])
    return Array(SCALE).fill(line)
  })
  const header = Buffer.alloc(13)
  header.writeUInt32BE(W * SCALE, 0)
  header.writeUInt32BE(H * SCALE, 4)
  header.set([8, 3, 0, 0, 0], 8)
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 13, 10, 26, 10]),
    chunk('IHDR', header),
    chunk('PLTE', Buffer.from(colors.map((color) => color.slice(1)).join(''), 'hex')),
    chunk('IDAT', deflateSync(Buffer.concat(rows), { level: 9 })),
    chunk('IEND', Buffer.alloc(0)),
  ])
}
function chunk(type, data) {
  const body = Buffer.concat([Buffer.from(type), data])
  const out = Buffer.alloc(body.length + 8)
  out.writeUInt32BE(data.length, 0)
  body.copy(out, 4)
  out.writeUInt32BE(crc(body), body.length + 4)
  return out
}
function crc(bytes) {
  let value = ~0
  for (const byte of bytes) {
    value ^= byte
    for (let bit = 0; bit < 8; bit++) value = value & 1 ? (value >>> 1) ^ 0xedb88320 : value >>> 1
  }
  return ~value >>> 0
}

mkdirSync(OUT, { recursive: true })
let bytes = 0
for (const [item, sprite] of Object.entries(ITEMS)) for (const scene of Object.keys(SCENES)) {
  const file = png(card(sprite, scene))
  bytes += file.length
  writeFileSync(new URL(`${item}-${scene}.png`, OUT), file)
}
writeFileSync(new URL('home.png', OUT), png(card(ITEMS.sword, 'violet')))
console.log(`${Object.keys(ITEMS).length * Object.keys(SCENES).length + 1} cards, ${Math.round(bytes / 1024)} KB`)
