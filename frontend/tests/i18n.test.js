import assert from 'node:assert/strict'
import { readdirSync, readFileSync } from 'node:fs'
import { test } from 'node:test'
import { ar, arPlurals, arServer } from '../src/lib/ar.ts'

const SRC = new URL('../src/', import.meta.url)
const files = readdirSync(SRC, { recursive: true }).filter((f) => /\.(vue|ts)$/.test(f) && !f.startsWith('admin') && !/lib\/(ar|i18n)\.ts$/.test(f))
const sources = files.map((file) => ({ file, text: readFileSync(new URL(file, SRC), 'utf8') }))

/** Every phrase given to t('...'), key('...') or <Phrase text="...">, and where it is used. */
export const phrases = new Map()
for (const { file, text } of sources) {
  const quoted = [...text.matchAll(/(?<![\w.$])(?:t|key)\(\s*'((?:[^'\\]|\\.)*)'/g)].map((m) => m[1].replace(/\\(.)/g, '$1').replaceAll('&quot;', '"'))
  const sentences = [...text.matchAll(/<Phrase text="([^"]*)"/g)].map((m) => m[1])
  for (const phrase of [...quoted, ...sentences]) phrases.set(phrase, file)
}
const names = (text) => (text.match(/\{\w+}/g) ?? []).sort().join()

test('every phrase on the site has an Arabic translation', () => {
  const missing = [...phrases].filter(([phrase]) => !Object.hasOwn(ar, phrase)).map(([phrase, file]) => `${file}: ${phrase}`)
  assert.deepEqual(missing, [])
})
test('no translation is left over from removed text', () => {
  assert.deepEqual(Object.keys(ar).filter((phrase) => !phrases.has(phrase)), [])
})
test('translations keep the same {names} and are really Arabic', () => {
  for (const [english, arabic] of Object.entries({ ...ar, ...arServer })) {
    assert.equal(names(arabic), names(english), english)
    assert.match(arabic, /[\u0600-\u06ff]|^\{/, english)
  }
})
test('plurals cover the Arabic forms', () => {
  for (const [noun, forms] of Object.entries(arPlurals)) for (const form of ['one', 'two', 'few', 'many', 'other']) assert.ok(forms[form], `${noun}.${form}`)
})
test('no plain English text is left in the templates', () => {
  const left = []
  for (const { file, text } of sources.filter((s) => s.file.endsWith('.vue'))) {
    const template = text.slice(text.indexOf('<template>'), text.lastIndexOf('</template>')).replace(/<!--[\s\S]*?-->/g, '')
    for (const [, words] of template.matchAll(/>([^<>{}]*[A-Za-z]{2}[^<>{}]*)</g)) if (!/^\s*(BashMobarmeg|Academy|BashMobarmeg Academy|LinkedIn|GitHub|WhatsApp|IP|VF)?\s*$/.test(words) && !/["=]/.test(words)) left.push(`${file}: ${words.trim()}`)
    for (const [, words] of template.matchAll(/\s(?:placeholder|aria-label|title|alt)="([^"]*[a-z]{2}[^"]*)"/g)) if (!/^(01x+|BASH-XXXX-XXXX)$/.test(words)) left.push(`${file}: ${words}`)
  }
  assert.deepEqual(left, [])
})
