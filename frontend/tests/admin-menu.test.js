import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'
import { TABS, tabOf } from '../src/admin/menu.ts'

const router = readFileSync(new URL('../src/router/index.ts', import.meta.url), 'utf8')
const addresses = [...router.matchAll(/\{ path: '([^']*)', name: 'admin[a-z-]*'/g)].map(([, path]) => `/admin/${path.replace(/:\w+\??/g, '1')}`.replace(/\/$/, ''))

test('every admin page stands in exactly one tab', () => {
  assert.ok(addresses.length > 25)
  const pages = TABS.flatMap((tab) => tab.pages.map((page) => page.to))
  assert.equal(new Set(pages).size, pages.length)
  for (const address of addresses) {
    const listed = pages.some((page) => address === page || (page !== '/admin' && address.startsWith(`${page}/`)))
    assert.ok(listed, `${address} is in no tab: add it to src/admin/menu.ts`)
  }
  for (const page of pages) assert.ok(addresses.includes(page) || addresses.includes(`${page}/1`), `${page} has no route`)
})

test('an address opened inside a page keeps the tab of that page', () => {
  assert.equal(tabOf('/admin').name, 'Overview')
  assert.equal(tabOf('/admin/').name, 'Overview')
  assert.equal(tabOf('/admin/payments/settings').name, 'Money')
  assert.equal(tabOf('/admin/submissions/42').name, 'Students')
  assert.equal(tabOf('/admin/courses/42').name, 'Content')
})
