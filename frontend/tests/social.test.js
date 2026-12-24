import assert from 'node:assert/strict'
import { test } from 'node:test'
import { SERVICE_ITEMS } from '../src/lib/sprites.ts'
import { readFileSync } from 'node:fs'
import { stripTypeScriptTypes } from 'node:module'

// social.ts imports the page's API client, which needs a browser; only its pure parts are tested here.
const source = readFileSync(new URL('../src/lib/social.ts', import.meta.url), 'utf8').replace(/^import .*$/gm, '')
const code = "const api = () => {}; const rows = (art) => art.trim().split('\\n').map((line) => line.trim());" + stripTypeScriptTypes(source)
const { fullUrl, inkOn, siteOf, SOCIAL_SITES } = await import(`data:text/javascript;base64,${Buffer.from(code).toString('base64')}`)

test('a user name or a bare address becomes a full link', () => {
  assert.equal(fullUrl('@ryan', 'pixel:tiktok'), 'https://www.tiktok.com/@ryan')
  assert.equal(fullUrl(' @ryan ', 'pixel:github'), 'https://github.com/ryan')
  assert.equal(fullUrl('x.com/ryan', 'pixel:x'), 'https://x.com/ryan')
  assert.equal(fullUrl('https://x.com/ryan', 'pixel:x'), 'https://x.com/ryan')
  assert.equal(fullUrl('@ryan', '/api/uploads/site/a.webp'), '@ryan')
  assert.equal(fullUrl('', 'pixel:x'), '')
})
test('icons are readable on their colours', () => {
  assert.equal(inkOn('#fffc00'), '#000000')
  assert.equal(inkOn('#ffffff'), '#000000')
  assert.equal(inkOn('#1c6be8'), '#ffffff')
})
test('every drawn icon is a clean rectangle that fits its tile', () => {
  for (const [name, { art }] of Object.entries(SOCIAL_SITES)) {
    assert.ok(art.every((line) => line.length === art[0].length && /^[.#]+$/.test(line)), name)
    assert.ok(art.length <= 16 && art[0].length <= 16, name)
  }
  assert.equal(siteOf('pixel:unknown'), null)
})
test('every service drawing is a clean rectangle', () => {
  for (const [name, art] of Object.entries(SERVICE_ITEMS)) assert.ok(art.every((line) => line.length === art[0].length), name)
})
