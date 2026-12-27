import assert from 'node:assert/strict'
import { registerHooks } from 'node:module'
import { test } from 'node:test'

registerHooks({ resolve: (name, context, next) => next(name.startsWith('./') && context.parentURL?.includes('/src/lib/') ? `${name}.ts` : name, context) })
const store = new Map()
globalThis.localStorage = { getItem: (key) => store.get(key) ?? null, setItem: (key, value) => store.set(key, value), removeItem: (key) => store.delete(key) }
const { forgetWatched, watcher } = await import('../src/lib/watched.ts')
const { dots, layOut, lengthOfWay, placeOn, route } = await import('../src/lib/courseMap.ts')
const art = await import('../src/lib/worldArt.ts')
const { PALETTE } = await import('../src/lib/sprites.ts')
const { MONSTERS } = await import('../src/lib/monsters.ts')
const { FIRE_H, FIRE_W, levelOf, newFire } = await import('../src/lib/campfire.ts')

/** Plays from one second to another; true when that was the moment it counted as watched. */
const play = (note, from, to, length = 600, step = 0.5) => {
  let done = false
  for (let at = from; at <= to; at += step) done = note(at, length) || done
  return done
}
test('a video counts when nearly all of it played, at any speed', () => {
  assert.equal(play(watcher('a'), 0, 500), false)
  assert.equal(play(watcher('b'), 0, 545), true)
  assert.equal(play(watcher('c'), 0, 545, 600, 1.9), true)
})
test('jumping to the end is not watching', () => {
  const note = watcher('d')
  assert.equal(play(note, 0, 60) || play(note, 560, 600), false)
})
test('it goes on where it stopped yesterday, and tells only once', () => {
  assert.equal(play(watcher('e'), 0, 300), false)
  const note = watcher('e')
  assert.equal(play(note, 300, 600), true)
  assert.equal(play(note, 0, 600), false)
  assert.equal(play(watcher('e'), 0, 100), false)
  forgetWatched('e')
  assert.equal(store.has('watched:e'), false)
})
test('a player without a length yet does no harm', () => assert.equal(watcher('f')(3, 0), false))

const lesson = (id, extra = {}) => ({ id, title: id, locked: false, assignmentCount: 0, ...extra })
const course = [
  { id: 's1', title: 'One', units: [{ id: 'u', title: '', lessons: [lesson('1'), lesson('2', { assignmentCount: 3 })] }] },
  { id: 's2', title: 'Two', units: [{ id: 'v', title: '', lessons: [] }] },
  { id: 's3', title: 'Three', units: [{ id: 'w', title: '', lessons: [lesson('3', { locked: true }), lesson('4', { locked: true, assignmentCount: 1 })] }] },
]
test('the road goes forward through every video, and the gate stands before the first locked one', () => {
  for (const tall of [false, true]) {
    const map = layOut(course, tall)
    assert.deepEqual(map.stops.map((stop) => stop.lesson.id), ['1', '2', '3', '4'])
    assert.deepEqual(map.worlds.map((world) => world.title), ['One', 'Three'])
    const order = [map.start, map.stops[0], map.stops[1], map.stops[1].guard, map.gate, map.stops[2], map.stops[3], map.stops[3].guard, map.end].map((place) => place.along)
    assert.deepEqual(order, [...order].sort((a, b) => a - b))
    assert.equal(map.worlds.reduce((sum, world) => sum + world.size, 0), map.size)
    assert.ok(map.end.along < map.size)
  }
  assert.equal(layOut(course.slice(0, 1), false).gate, null)
  assert.equal(layOut([], false).stops.length, 0)
})
test('he walks along the road, both ways', () => {
  const map = layOut(course, false)
  const way = route(map, 0, 2)
  assert.equal(way.length, 3)
  assert.deepEqual(placeOn(way, 0), { along: map.stops[0].along, across: map.stops[0].across })
  assert.equal(placeOn(way, 1e9).along, map.stops[2].along)
  assert.equal(placeOn(route(map, 2, 0), lengthOfWay(way)).along, map.stops[0].along)
  assert.equal(route(map, null, 0)[0], map.start)
  assert.ok(dots(map).every((dot) => dot.after >= 0 && dot.after <= map.stops.length))
})
test('every new sprite is a clean rectangle in the palette', () => {
  const sprites = Object.entries(art).flatMap(([name, value]) => (typeof value === 'function' ? [] : Array.isArray(value[0]) ? value.map((sprite, n) => [`${name} ${n}`, sprite]) : [[name, value]]))
  for (const [name, sprite] of sprites) {
    assert.deepEqual(sprite.map((line) => line.length), sprite.map(() => sprite[0].length), name)
    for (const pixel of sprite.join('')) assert.ok(pixel === '.' || PALETTE[pixel], `${name}: ${pixel}`)
  }
})
test('monsters keep their own colours on the map', () => {
  for (const n of MONSTERS.keys()) for (const { fill } of art.monsterPaths(n, 0)) assert.match(fill, /^#[0-9a-f]{6}$/i)
  assert.ok(art.monsterPaths(3, 1, '#000000').every(({ fill }) => fill === '#000000'))
})
test('the fire grows with the week and is full at the goal', () => {
  assert.deepEqual([0, 1, 2, 3, 5, 9].map((done) => levelOf(done, 5)), [0, 1, 1, 2, 4, 4])
  const height = (level) => {
    let seed = 1
    const fire = newFire(() => (seed = (seed * 16807) % 2147483647) / 2147483647)
    for (let n = 0; n < 80; n++) fire.step(level)
    const image = { data: new Uint8ClampedArray(FIRE_W * FIRE_H * 4) }
    fire.draw(image)
    return Array.from({ length: FIRE_H }, (_, y) => image.data.slice(y * FIRE_W * 4, (y + 1) * FIRE_W * 4).some(Boolean)).filter(Boolean).length
  }
  const heights = [0, 1, 2, 3, 4].map(height)
  assert.ok(heights[0] < heights[2] && heights[2] < heights[4], heights.join())
})

const { drawEnding, endingFrame, FREE, PANEL_AT } = await import('../src/lib/ending.ts')
const { HEARTS, newSmash, stepSmash, strike, drawSmash } = await import('../src/lib/bugSmash.ts')
const { drawSky, lightAt, lookAt, paintSky } = await import('../src/lib/sky.ts')
const { STAGE_H } = await import('../src/lib/stage.ts')

test('the ending fills every pixel, on narrow and wide screens, and goes round without a jump', () => {
  const picture = (frame, width) => {
    const data = new Uint8ClampedArray(width * STAGE_H * 4)
    drawEnding({ data }, frame)
    return data
  }
  assert.ok(FREE < PANEL_AT)
  for (const width of [80, 107, 160]) for (let frame = 0; frame < 135; frame += 3) assert.ok(picture(frame, width).every((value, i) => i % 4 !== 3 || value === 255), `${width} ${frame}`)
  assert.equal(endingFrame(131), 131)
  assert.equal(endingFrame(132), 84)
})
const seeded = (seed = 5) => () => (seed = (seed * 16807) % 2147483647) / 2147483647
test('nobody survives without striking, and bugs come in from outside', () => {
  const game = newSmash(true)
  const random = seeded()
  let nearest = Infinity
  for (let n = 0; n < 24 * 60 && !game.over; n++) {
    const known = game.bugs.length
    stepSmash(game, 1 / 24, 60, random)
    if (game.bugs.length > known) nearest = Math.min(nearest, game.bugs.at(-1).away)
  }
  assert.ok(game.over && game.hearts === 0 && game.score === 0)
  assert.ok(nearest >= 60)
})
test('a good player lasts, and striking the wrong side does nothing', () => {
  const play = (aim) => {
    const game = newSmash(true)
    const random = seeded(11)
    for (let n = 0; n < 24 * 25 && !game.over; n++) {
      stepSmash(game, 1 / 24, 60, random)
      const close = game.bugs.filter((bug) => bug.gone === null && bug.away < 24).sort((a, b) => a.away - b.away)[0]
      if (close) strike(game, close.side * aim)
      drawSmash({ data: new Uint8ClampedArray(120 * STAGE_H * 4) }, game)
    }
    return game
  }
  const good = play(1)
  assert.ok(good.score > 10 && good.hearts === HEARTS, `${good.score} ${good.hearts}`)
  assert.equal(play(-1).over, true)
})
test('the text on the home page can be read at every hour', () => {
  const light = (rgb) => rgb.map((v) => v / 255).map((v) => (v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4)).reduce((sum, v, i) => sum + v * [0.2126, 0.7152, 0.0722][i], 0)
  const text = light([0xc5, 0xb8, 0xe2])
  for (let hour = 0; hour < 24; hour += 0.25) for (let height = 0; height <= 0.72; height += 0.04) {
    const contrast = (text + 0.05) / (light(lookAt(hour).colour(height)) + 0.05)
    assert.ok(contrast >= 4.5, `${hour}h at ${height}: ${contrast.toFixed(2)}`)
  }
})
test('the sun is up by day, the moon at night, and each stays above the ground', () => {
  assert.deepEqual([0, 3, 12, 17, 21].map((hour) => lightAt(hour).moon), [true, true, false, false, true])
  for (let hour = 0; hour < 24; hour += 0.1) assert.ok(lightAt(hour).high > -0.01 && lightAt(hour).along >= 0 && lightAt(hour).along <= 1.001, String(hour))
  const still = paintSky(100, 60, 21)
  const data = new Uint8ClampedArray(still.length)
  for (let time = 0; time < 20; time += 3) drawSky(data, still, { width: 100, height: 60, hour: 21, time, from: 0.6, to: 0.9, top: 0.1, bottom: 0.3, floor: 0.9 })
  assert.ok(data.every((value, i) => i % 4 !== 3 || value === 255))
})
