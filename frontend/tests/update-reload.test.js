import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'
import vm from 'node:vm'

const HTML = readFileSync(new URL('../index.html', import.meta.url), 'utf8')
const CODE = HTML.match(/<script>([\s\S]*?)<\/script>/)[1]

/** Runs the inline script of index.html in a pretend browser. */
function browser({ started = false, online = true, storage = new Map(), clock = { now: 1_000_000 } } = {}) {
  const loads = [], delays = []
  const app = { childElementCount: started ? 1 : 0, innerHTML: '' }
  let onError
  const context = {
    navigator: { onLine: online }, JSON, Math, RegExp, Date: { now: () => clock.now },
    sessionStorage: storage && { getItem: (k) => storage.get(k) ?? null, setItem: (k, v) => storage.set(k, v) },
    location: { reload: () => loads.push('reload'), assign: (path) => loads.push(path) },
    document: { getElementById: () => app },
    setTimeout: (run, delay) => { delays.push(delay); run() },
    addEventListener: (type, listener, capture) => { if (type === 'error' && capture) onError = listener },
  }
  context.window = context
  vm.runInNewContext(CODE, context)
  return { loads, delays, app, context, fail: (tagName, url) => onError({ target: { tagName, src: url } }) }
}
const FILE = 'https://site.example/assets/index-old.js'

test('a missing app file loads the page again', () => {
  const page = browser()
  page.fail('SCRIPT', FILE)
  assert.deepEqual(page.loads, ['reload'])
})
test('it gives up after four tries, waits longer each time, and then says so', () => {
  const storage = new Map(), clock = { now: 1_000_000 }, delays = []
  for (let i = 0; i < 4; i++) {
    const page = browser({ storage, clock })
    page.fail('SCRIPT', FILE)
    assert.deepEqual(page.loads, ['reload'])
    delays.push(...page.delays)
    clock.now += 5_000
  }
  assert.deepEqual(delays, [400, 1200, 3600, 10800])
  const last = browser({ storage, clock })
  last.fail('SCRIPT', FILE)
  assert.deepEqual(last.loads, [])
  assert.match(last.app.innerHTML, /refresh it in a minute/)
  clock.now += 4 * 60 * 1000 // a later update starts counting again
  const later = browser({ storage, clock })
  later.fail('SCRIPT', FILE)
  assert.deepEqual(later.loads, ['reload'])
})
test('a running page is never reloaded for a missing file, and other errors are ignored', () => {
  const running = browser({ started: true })
  running.fail('SCRIPT', FILE)
  assert.deepEqual(running.loads, [])
  const page = browser()
  page.fail('IMG', 'https://site.example/assets/ryan.webp')
  page.fail('LINK', 'https://fonts.googleapis.com/css2')
  assert.deepEqual(page.loads, [])
})
test('the next page is opened directly', () => {
  const page = browser({ started: true })
  assert.equal(page.context.reloadForUpdate('/about'), true)
  assert.deepEqual(page.loads, ['/about'])
})
test('no loop when offline or when storage is blocked', () => {
  assert.equal(browser({ online: false }).context.reloadForUpdate(), false)
  assert.equal(browser({ storage: null }).context.reloadForUpdate(), false)
})
