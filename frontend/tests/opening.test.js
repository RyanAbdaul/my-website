import assert from 'node:assert/strict'
import { registerHooks } from 'node:module'
import { test } from 'node:test'

// The page's files import each other without ".ts", which only the bundler understands.
registerHooks({ resolve: (name, context, next) => next(name.startsWith('./') && context.parentURL?.includes('/src/lib/') ? `${name}.ts` : name, context) })
const { CUES, drawOpening, heroAt, heroOnScreen, OPENING_FPS, OPENING_LASTS, openingSize, STOMPS } = await import('../src/lib/opening.ts')
const { playsOpening, rememberOpening } = await import('../src/lib/openingSeen.ts')
const { SOUNDS } = await import('../src/lib/openingSound.ts')

const every = (from, to, look) => { for (let time = from; time <= to; time += 1 / OPENING_FPS) look(time) }
const frame = (width, height, time) => {
  const image = { width, height, data: new Uint8ClampedArray(width * height * 4) }
  drawOpening(image, time)
  return image.data
}

test('the blast throws him from the left to the right, slower and slower, until he stands', () => {
  let before = heroOnScreen(CUES.thrown, 400)
  assert.ok(before < 0, 'he comes in from outside the picture')
  every(CUES.thrown + 0.03, CUES.stop, (time) => {
    const now = heroOnScreen(time, 400)
    assert.ok(now >= before, `at ${time}`)
    before = now
  })
  const first = heroAt(CUES.land + 0.1) - heroAt(CUES.land)
  const later = heroAt(CUES.stop) - heroAt(CUES.stop - 0.1)
  assert.ok(later < first / 5)
  assert.equal(heroAt(CUES.stop), heroAt(CUES.go))
})
test('then he runs back to the left and out of the picture', () => {
  for (const width of [196, 400, 700]) {
    let before = heroOnScreen(CUES.go, width)
    every(CUES.go + 0.03, CUES.meet, (time) => {
      const now = heroOnScreen(time, width)
      assert.ok(now <= before)
      before = now
    })
    // His sword trails 160 pixels behind him.
    assert.ok(heroOnScreen(CUES.meet, width) < -170)
  }
})
test('the drawing covers every screen, and he is big on all of them', () => {
  for (const [w, h] of [[320, 568], [390, 844], [844, 390], [1024, 768], [1440, 900], [3440, 1440]]) {
    const { width, height, scale } = openingSize(w, h)
    assert.ok(width * scale >= w && height * scale >= h, `${w}x${h}`)
    // He is about 185 pixels high.
    assert.ok(185 * scale > Math.min(h * 0.8, w * 0.9), `${w}x${h}`)
  }
})
test('every frame can be drawn, on a phone and on a wide screen, and has no holes', () => {
  for (const [w, h] of [[390, 844], [844, 390], [1440, 900]]) {
    const { width, height } = openingSize(w, h)
    every(0, OPENING_LASTS, (time) => {
      const data = frame(width, height, time)
      for (let i = 3; i < data.length; i += 4) if (data[i] !== 255) assert.fail(`${w}x${h} at ${time}: pixel ${(i - 3) / 4}`)
    })
  }
})
test('the sounds come in the order of the film, and none of them after it', () => {
  SOUNDS.forEach((sound, n) => {
    assert.ok(sound.at < OPENING_LASTS, sound.name)
    assert.ok(!n || sound.at >= SOUNDS[n - 1].at, sound.name)
  })
  const at = Object.fromEntries(SOUNDS.map((sound) => [sound.name, sound.at]))
  assert.deepEqual([at.shot, at.landing, at['eyes open'], at.leap, at.cut, at.explosion], [CUES.fire, CUES.land, CUES.wake, CUES.go, CUES.cut, CUES.burst])
})
test('the giant stamps in, turns into a monster and only then fires', () => {
  assert.ok(STOMPS.every((at, n) => at > (STOMPS[n - 1] ?? 0) && at < CUES.angry))
  const order = Object.values(CUES)
  assert.deepEqual(order, order.toSorted((a, b) => a - b))
  const at = Object.fromEntries(SOUNDS.map((sound) => [sound.name, sound.at]))
  assert.equal(at.roar, CUES.angry)
  assert.ok(at.charge > at.roar && at.charge < CUES.fire)
})
test('the film is only for the first time, and only on the home page', () => {
  const kept = new Map()
  globalThis.localStorage = { getItem: (key) => kept.get(key) ?? null, setItem: (key, value) => kept.set(key, value) }
  assert.equal(playsOpening('/courses', ''), false)
  assert.equal(playsOpening('/', ''), true)
  rememberOpening()
  assert.equal(playsOpening('/', ''), false)
  assert.equal(playsOpening('/', '?opening'), true)
  delete globalThis.localStorage
})
