import assert from 'node:assert/strict'
import { registerHooks } from 'node:module'
import { test } from 'node:test'

// The page's files import each other without ".ts", which only the bundler understands.
registerHooks({ resolve: (name, context, next) => next(name.startsWith('./') && context.parentURL?.includes('/src/lib/') ? `${name}.ts` : name, context) })
const { blowsSince, currentTask, heroHealth, monsterFor, monsterHealth, plainTitle, scoreOf, statusOf } = await import('../src/lib/duel.ts')
const { MONSTERS } = await import('../src/lib/monsters.ts')
const { drawDuel, landsAt, lengthOf } = await import('../src/lib/duelArt.ts')
const { FINISHERS } = await import('../src/lib/finishers.ts')
const { STAGE_H, STAGE_W } = await import('../src/lib/stage.ts')
const { VICTORY_LINES } = await import('../src/lib/victoryLines.ts')
const { ar } = await import('../src/lib/ar.ts')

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
test('a potion heals the blows so far, and the next one hurts again', () => {
  assert.equal(heroHealth({ hits: 0, hurts: 2 }, 3, 2), 100)
  assert.equal(heroHealth({ hits: 0, hurts: 3 }, 3, 2), 70)
  // A review was changed after he drank it.
  assert.equal(heroHealth({ hits: 0, hurts: 1 }, 3, 2), 100)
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
test('a class keeps its boss, and every boss turns up', () => {
  const met = Array.from({ length: 5000 }, (_, n) => monsterFor(`id-${n}`))
  assert.deepEqual(met, Array.from({ length: 5000 }, (_, n) => monsterFor(`id-${n}`)))
  assert.equal(new Set(met).size, MONSTERS.length)
})
test('there are over 100 bosses, 30 films and 50 lines, all different', () => {
  assert.ok(new Set(MONSTERS.map(({ label }) => label)).size > 100)
  assert.equal(new Set(MONSTERS.map(({ label }) => ar[label])).size, MONSTERS.length)
  assert.equal(new Set(FINISHERS.map(({ name }) => name)).size, 30)
  assert.equal(new Set(VICTORY_LINES).size, 50)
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
const picture = (scene, width = STAGE_W) => {
  const image = { data: new Uint8ClampedArray(width * STAGE_H * 4) }
  drawDuel(image, { monster: 0, weak: false, shot: 0, ...scene })
  return image.data
}
test('every boss is a clean rectangle and fits the stage in every act', () => {
  for (const [monster, { label, frames }] of MONSTERS.entries()) {
    for (const art of frames) assert.ok(art.every((line) => line.length === art[0].length) && art.length === frames[0].length, label)
    for (const act of ['spar', 'hurt', 'hit', 'heal', 'won']) for (let frame = 0; frame < lengthOf(act, 0); frame += 7) picture({ act, frame, monster })
  }
})
test('every film runs with small and large bosses, on narrow and wide screens', () => {
  const sizes = MONSTERS.map(({ frames }, n) => [frames[0].length * frames[0][0].length, n]).sort((a, b) => a[0] - b[0])
  for (const [shot, { name }] of FINISHERS.entries()) {
    assert.ok(landsAt('kill', shot) < lengthOf('kill', shot), name)
    for (const [, monster] of [sizes[0], sizes.at(-1)]) for (const width of [80, 160]) for (let frame = 0; frame < lengthOf('kill', shot); frame++) {
      const data = picture({ act: 'kill', shot, frame, monster }, width)
      assert.ok(data.every((value, i) => i % 4 !== 3 || value === 255), `${name} ${frame}: a hole in the picture`)
    }
  }
})
