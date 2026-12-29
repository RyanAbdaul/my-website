import assert from 'node:assert/strict'
import { registerHooks } from 'node:module'
import { test } from 'node:test'

registerHooks({ resolve: (name, context, next) => next(name.startsWith('./') && context.parentURL?.includes('/src/lib/') ? `${name}.ts` : name, context) })
globalThis.localStorage = { getItem: () => null, setItem: () => undefined }
const { CATALOG } = await import('../src/lib/bossCatalog.ts')
const { artOf, BOSSES, bossOf } = await import('../src/lib/bosses.ts')
const { CUES, drawBossFilm, filmTime } = await import('../src/lib/bossFilm.ts')
const { drawLair } = await import('../src/lib/bossLair.ts')
const { filmSize } = await import('../src/lib/bossPlace.ts')
const { layOutLand, lengthOf, spotOn, stones, wayTo, whereNow } = await import('../src/lib/pathMap.ts')
const { LAND_DECOR, CAMPFIRE } = await import('../src/lib/pathArt.ts')
const { PALETTE, SCENES } = await import('../src/lib/sprites.ts')

test('every boss has an id the server accepts, that no other boss has', () => {
  assert.ok(BOSSES.length >= 48)
  assert.equal(new Set(BOSSES.map((boss) => boss.id)).size, BOSSES.length)
  assert.equal(new Set(BOSSES.map((boss) => boss.name)).size, BOSSES.length)
  for (const { id, scene } of BOSSES) {
    assert.match(id, /^[a-z0-9-]{1,60}$/)
    assert.ok(SCENES[scene], id)
  }
})
test('every boss is a large, clean sprite in three frames that differ', () => {
  for (const { id } of BOSSES) {
    const { frames, roar, swap, eyes } = artOf(id)
    const [width, height] = [frames[0][0].length, frames[0].length]
    assert.ok(width >= 40 && height >= 50, `${id}: ${width} x ${height}`)
    for (const art of [...frames, roar]) {
      assert.equal(art.length, height, id)
      for (const line of art) assert.equal(line.length, width, id)
      for (const letter of new Set(art.join(''))) assert.ok(letter === '.' || /^#[0-9a-f]{6}$/i.test(swap[letter]), `${id}: ${letter}`)
    }
    assert.notDeepEqual(frames[0], frames[1], id)
    assert.notDeepEqual(frames[0], roar, id)
    assert.ok(eyes && frames[0].join('').includes(eyes), `${id} has no eyes`)
  }
})
test('no two bosses look the same', () => {
  const looks = CATALOG.map(([, , , body, main, second, eye, , , extra]) => [body.name, main, second, eye, extra].join())
  assert.equal(new Set(looks).size, looks.length)
})
test('a course without a boss always gets the same one, and one that is gone does no harm', () => {
  assert.equal(bossOf(null, 'abc').id, bossOf(undefined, 'abc').id)
  assert.equal(bossOf('kernel-panic', 'abc').id, 'kernel-panic')
  assert.equal(bossOf('not-there-any-more', 'abc').id, bossOf(null, 'abc').id)
  assert.ok(new Set(Array.from({ length: 200 }, (_, n) => bossOf(null, `course ${n}`).id)).size > 30)
})
const full = (data) => data.every((value, i) => i % 4 !== 3 || value === 255)
test('the film fills every pixel of a computer and of a phone, for every kind of attack and every blow', () => {
  const shown = [...new Map(BOSSES.map((boss) => [boss.element, boss])).values(), ...BOSSES.slice(0, 5)]
  for (const boss of shown)
    for (const [w, h] of [[1440, 900], [390, 844]]) {
      const { width, height } = filmSize(w, h)
      assert.ok(width >= 112 && height >= 100)
      for (let f = 0; f < CUES.panel + 96; f += 9.5) {
        const data = new Uint8ClampedArray(width * height * 4)
        drawBossFilm({ data }, { boss, width, height }, f)
        assert.ok(full(data), `${boss.id} at ${f}`)
      }
    }
})
test('the end of the film goes round, and the standing fight can be drawn at any time', () => {
  assert.equal(filmTime(CUES.panel + 96), CUES.panel)
  for (const standing of ['open', 'sent', 'hurt', 'beaten'])
    for (let f = 0; f < 340; f += 7) {
      const data = new Uint8ClampedArray(160 * 100 * 4)
      drawLair({ data }, { boss: BOSSES[7], width: 160, height: 100, standing }, f)
      assert.ok(full(data), `${standing} ${f}`)
    }
})

// ------------------------------------------------------------ the map
const lesson = (id, extra = {}) => ({ id, title: id, locked: false, assignmentCount: 0, ...extra })
const section = (id, count, extra) => ({ id, title: id, units: [{ id: `u${id}`, title: '', lessons: Array.from({ length: count }, (_, n) => lesson(`${id}-${n}`, extra)) }] })
test('the road passes every video in order, stays on the map, and ends at the boss', () => {
  for (const width of [320, 390, 768, 1440, 2560])
    for (const sections of [[section('a', 7, { assignmentCount: 2 }), section('b', 0), section('c', 24)], [section('a', 1)], []]) {
      const land = layOutLand(sections, width)
      const count = sections.reduce((sum, { units }) => sum + units[0].lessons.length, 0)
      assert.equal(land.stops.length, count)
      assert.equal(land.camps.length, sections.filter(({ units }) => units[0].lessons.length).length)
      assert.deepEqual(land.road.flatMap((place) => place.stop ?? []), land.stops.map((_, n) => n))
      for (const { x, y } of [...land.stops, ...land.camps, ...land.stops.flatMap((stop) => stop.guard ?? []), ...stones(land)]) assert.ok(x > 10 && x < width - 10 && y >= 0 && y <= land.height, `${width}: ${x} ${y}`)
      for (const a of land.stops) for (const b of land.stops) if (a !== b) assert.ok(Math.hypot(a.x - b.x, a.y - b.y) > 60, `${width}: ${a.number} and ${b.number}`)
      assert.ok(land.boss.y < land.height && land.stops.every((stop) => stop.y < land.boss.y - 200))
    }
})
test('he walks along the road, both ways, and up to the boss', () => {
  const land = layOutLand([section('a', 9)], 1000)
  const way = wayTo(land, 2, 6)
  assert.equal(way.length, 5)
  assert.deepEqual([way[0].x, way.at(-1).x], [land.stops[2].x, land.stops[6].x])
  assert.equal(spotOn(way, lengthOf(way) + 5).x, land.stops[6].x)
  assert.equal(wayTo(land, 6, 2)[0].x, land.stops[6].x)
  assert.ok(wayTo(land, 8, 9).at(-1).y > land.stops[8].y)
  assert.equal(wayTo(land, null, 0).at(-1).x, land.stops[0].x)
})
test('he stands where the student is on the path', () => {
  const lessons = [lesson('1'), lesson('2'), lesson('3')]
  const at = (extra) => ({ lessons, done: new Set(), lastLessonId: null, mine: true, beaten: false, hasBoss: true, ...extra })
  const all = new Set(['1', '2', '3'])
  assert.deepEqual(whereNow([at({ mine: false }), at({ mine: false })]), { course: 0, stop: null })
  assert.deepEqual(whereNow([at({})]), { course: 0, stop: null })
  assert.deepEqual(whereNow([at({ done: new Set(['1']), lastLessonId: '1' })]), { course: 0, stop: 1 })
  assert.deepEqual(whereNow([at({ done: new Set(['1']), lastLessonId: '3' })]), { course: 0, stop: 2 })
  assert.deepEqual(whereNow([at({ done: all }), at({})]), { course: 0, stop: 3 })
  assert.deepEqual(whereNow([at({ done: all, beaten: true }), at({ mine: false })]), { course: 1, stop: null })
  assert.deepEqual(whereNow([at({ done: all, hasBoss: false }), at({ done: new Set(['1']), lastLessonId: '2' })]), { course: 1, stop: 1 })
  assert.deepEqual(whereNow([at({ done: all, beaten: true })]), { course: 0, stop: 3 })
  assert.deepEqual(whereNow([]), { course: 0, stop: null })
})
test('what grows in the lands is a clean rectangle in the palette', () => {
  for (const [name, sprites] of Object.entries({ ...LAND_DECOR, CAMPFIRE })) for (const sprite of sprites) {
    assert.deepEqual(sprite.map((line) => line.length), sprite.map(() => sprite[0].length), name)
    for (const pixel of sprite.join('')) assert.ok(pixel === '.' || PALETTE[pixel], `${name}: ${pixel}`)
  }
})
