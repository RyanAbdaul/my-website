import assert from 'node:assert/strict'
import { test } from 'node:test'
import { byUse, matching, slashBefore } from '../src/admin/templateSearch.ts'

const template = (name, uses = 0, text = 'x', box = 'message') => ({ id: name, name, uses, text, box })
const names = (list) => list.map(({ name }) => name)

test('the most used template is on top, then the ones of this box', () => {
  const list = [template('A', 0, 'x', 'offer'), template('B'), template('C', 5, 'x', 'offer')]
  assert.deepEqual(names(byUse(list, 'message')), ['C', 'B', 'A'])
})
test('every letter narrows the list, and the start of a word wins', () => {
  const list = [template('Show the work', 9), template('How to pay', 3), template('Say hello', 1, 'how are you')]
  assert.deepEqual(names(matching(list, '')), names(list))
  assert.deepEqual(names(matching(list, 'HOW')), ['How to pay', 'Show the work'])
  assert.deepEqual(names(matching(list, 'how', true)), ['How to pay', 'Show the work', 'Say hello'])
  assert.deepEqual(names(matching(list, 'how to')), ['How to pay'])
  assert.deepEqual(matching(list, 'nothing'), [])
})
test('Arabic titles are found without hamzas and tashkeel', () => {
  assert.deepEqual(names(matching([template('أهلًا بيك')], 'اهلا')), ['أهلًا بيك'])
})
test('a slash opens the menu only at the start of a word', () => {
  assert.deepEqual(slashBefore('/', 1), { from: 0, to: 1, term: '' })
  assert.deepEqual(slashBefore('Hi\n/how to and more', 10), { from: 3, to: 10, term: 'how to' })
  assert.deepEqual(slashBefore('a /b c /he', 10), { from: 7, to: 10, term: 'he' })
  for (const text of ['and/or', 'https://site.com', '5 / 10', '/how\n', 'plain']) assert.equal(slashBefore(text, text.length), undefined, text)
})
