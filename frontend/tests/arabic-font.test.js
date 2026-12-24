import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'
import { brotliDecompressSync } from 'node:zlib'

// Places in the woff2 format's list of known tables.
const GLYF = 10, LOCA = 11, GPOS = 27, GSUB = 28, UNLISTED = 63

/** The scripts (writing systems) that one of a woff2 file's tables has rules for. */
function scripts(file, wanted) {
  let at = 48
  const number = () => {
    let value = 0, byte
    do { byte = file[at++]; value = value * 128 + (byte & 127) } while (byte & 128)
    return value
  }
  let start = -1
  for (let i = 0, offset = 0; i < file.readUInt16BE(12); i++) {
    const flags = file[at++], table = flags & 63, version = flags >> 6
    if (table === UNLISTED) at += 4
    let size = number()
    if (table === GLYF || table === LOCA ? version !== 3 : version !== 0) size = number()
    if (table === wanted) start = offset
    offset += size
  }
  const data = brotliDecompressSync(file.subarray(at, at + file.readUInt32BE(20)))
  const list = start + data.readUInt16BE(start + 4)
  return Array.from({ length: data.readUInt16BE(list) }, (_, i) => data.toString('latin1', list + 2 + i * 6, list + 6 + i * 6))
}

test('the pixel font joins Arabic letters on iPhone, iPad and Safari', () => {
  const font = readFileSync(new URL('../src/assets/pixel/handjet-arabic.woff2', import.meta.url))
  assert.ok(scripts(font, GSUB).includes('arab'), 'no Arabic entry for joining letters')
  assert.ok(scripts(font, GPOS).includes('arab'), 'no Arabic entry for placing marks')
})
test('the pixel type asks for the fixed Arabic before the one from Google', () => {
  const css = readFileSync(new URL('../src/assets/main.css', import.meta.url), 'utf8')
  assert.match(css, /--font-pixel:.*'Handjet Arabic', 'Handjet'/)
})
