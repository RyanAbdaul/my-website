import assert from 'node:assert/strict'
import { registerHooks } from 'node:module'
import { test } from 'node:test'

// The page's files import each other without ".ts", which only the bundler understands.
registerHooks({ resolve: (name, context, next) => next(name.startsWith('./') && context.parentURL?.includes('/src/lib/') ? `${name}.ts` : name, context) })
const { blowsSince, currentTask, heroHealth, monsterFor, monsterHealth, MONSTERS, plainTitle, scoreOf, statusOf } = await import('../src/lib/duel.ts')
const { MONSTER_ART } = await import('../src/lib/monsters.ts')
const { drawDuel, DUEL_H, DUEL_W, LENGTHS } = await import('../src/lib/duelArt.ts')

const task = (id, ...statuses) => ({ id, level: 'EASY', statuses })

test('the monster dies only when every assignment is approved', () => {
  const four = scoreOf([1, 2, 3, 4].map((n) => task(`${n}`, 'APPROVED')).concat(task('5', 'PENDING')))
  assert.equal(monsterHealth(four, 5), 20)
  assert.equal(monsterHealth({ hits: 5, hurts: 0 }, 5), 0)
})
test('needs work hurts the character once per assignment and never kills him', () => {
  const score = scoreOf([task('1', 'NEEDS_WORK', 'NEEDS_WORK'), task('2', 'NEEDS_WORK'), task('3', 'NEEDS_WORK')])
  assert.deepEqual(score, { hits: 0, hurts: 3 })
  assert.equal(heroHealth(score, 3), 10)
})
test('fixing an answer hits the monster but heals nobody', () => {
  assert.deepEqual(scoreOf([task('1', 'APPROVED', 'NEEDS_WORK'), task('2')]), { hits: 1, hurts: 1 })
})
test('an answer that waits for review changes nothing', () => {
  assert.deepEqual(scoreOf([task('1', 'PENDING')]), { hits: 0, hurts: 0 })
  assert.equal(statusOf(task('1', 'PENDING', 'NEEDS_WORK')), 'PENDING')
})
test('only what is new since the last visit is played', () => {
  assert.deepEqual(blowsSince({ hits: 0, hurts: 0 }, { hits: 1, hurts: 1 }, 3), ['hurt', 'hit'])
  assert.deepEqual(blowsSince({ hits: 2, hurts: 1 }, { hits: 3, hurts: 1 }, 3), ['kill'])
  assert.deepEqual(blowsSince({ hits: 2, hurts: 1 }, { hits: 1, hurts: 1 }, 3), [])
})
test('an assignment keeps its monster, and every monster of a level turns up', () => {
  for (const [level, names] of Object.entries(MONSTERS)) {
    const met = Array.from({ length: 200 }, (_, n) => monsterFor({ id: `id-${n}`, level }))
    assert.deepEqual(met, Array.from({ length: 200 }, (_, n) => monsterFor({ id: `id-${n}`, level })))
    assert.deepEqual([...new Set(met)].sort(), [...names].sort())
  }
})
test('the class moves on to the next open assignment', () => {
  assert.equal(currentTask([task('1', 'APPROVED'), task('2', 'NEEDS_WORK'), task('3')]).id, '2')
  assert.equal(currentTask([task('1', 'APPROVED'), task('2', 'APPROVED')]).id, '2')
  assert.equal(currentTask([]), undefined)
})
test('the level is taken off the title', () => {
  assert.equal(plainTitle('[Hard] Design a Todo API'), 'Design a Todo API')
  assert.equal(plainTitle('Active users'), 'Active users')
})
test('every monster is drawn on a clean rectangle and in every scene', () => {
  for (const name of Object.values(MONSTERS).flat()) {
    for (const art of MONSTER_ART[name].frames) assert.ok(art.every((line) => line.length === art[0].length), name)
    for (const act of Object.keys(LENGTHS)) for (const weak of [false, true]) for (let frame = 0; frame < LENGTHS[act]; frame++) {
      const image = { width: DUEL_W, height: DUEL_H, data: new Uint8ClampedArray(DUEL_W * DUEL_H * 4) }
      drawDuel(image, { act, frame, monster: name, weak })
      assert.ok(image.data.some(Boolean), `${name} ${act} ${frame}`)
    }
  }
})
test('a dead monster does not come back', () => {
  const pixels = (scene) => {
    const image = { data: new Uint8ClampedArray(DUEL_W * DUEL_H * 4) }
    drawDuel(image, { monster: 'skull', weak: false, ...scene })
    let right = 0
    for (let y = 0; y < DUEL_H; y++) for (let x = DUEL_W - 30; x < DUEL_W; x++) if (image.data[(y * DUEL_W + x) * 4 + 3]) right++
    return right
  }
  const alive = pixels({ act: 'spar', frame: 0 })
  for (let frame = 34; frame < LENGTHS.kill; frame++) assert.ok(pixels({ act: 'kill', frame }) < alive / 2, `${frame}`)
})
