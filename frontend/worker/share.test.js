import assert from 'node:assert/strict'
import { existsSync, readFileSync } from 'node:fs'
import { afterEach, test } from 'node:test'
import { ITEM_SCENE, ITEMS, SCENES } from '../src/lib/sprites.ts'
import worker from './index.js'
import { describe, summary } from './share.js'

const INDEX = readFileSync(new URL('../index.html', import.meta.url), 'utf8')
const ID = '7e105f19-947c-4455-9bc4-9cd968d7efe5'
const SITE = 'https://site.example'
const realFetch = globalThis.fetch
afterEach(() => (globalThis.fetch = realFetch))

const env = {
  API_ORIGIN: 'https://api.example',
  ASSETS: { fetch: async () => new Response(INDEX, { headers: { 'content-type': 'text/html', etag: '"x"' } }) },
}
function api(replies) {
  const calls = []
  globalThis.fetch = async (url) => {
    calls.push(String(url.url ?? url))
    const reply = replies[new URL(url.url ?? url).pathname]
    if (reply instanceof Error) throw reply
    return reply ? Response.json(reply) : new Response('{}', { status: 404 })
  }
  return calls
}
const visit = async (path, agent = 'WhatsApp/2.23.20') =>
  (await worker.fetch(new Request(SITE + path, { headers: { 'user-agent': agent } }), env)).text()
const tag = (html, name) => html.match(new RegExp(`(?:property|name)="${name}" content="([^"]*)"`))?.[1]

test('a shared course has its own title, text and picture', async () => {
  api({ [`/api/courses/${ID}`]: { title: 'Build REST APIs with Spring Boot', description: 'Go from **zero**.', thumbnailLink: null } })
  const html = await visit(`/courses/${ID}`)
  assert.equal(tag(html, 'og:title'), 'Build REST APIs with Spring Boot')
  assert.equal(tag(html, 'og:description'), 'Go from zero .')
  assert.equal(tag(html, 'og:image'), `${SITE}/share/spring-forest.png`)
  assert.equal(tag(html, 'og:url'), `${SITE}/courses/${ID}`)
  assert.match(html, /<title>Build REST APIs with Spring Boot · Ryan Abdaul<\/title>/)
  assert.equal(html.match(/<title>/g).length, 1)
  assert.match(html, /id="app"/)
})

test('chosen covers and uploaded pictures are used', async () => {
  api({ [`/api/courses/${ID}`]: { title: 'X', description: 'x', thumbnailLink: 'pixel:rocket/rose' } })
  assert.equal(tag(await visit(`/courses/${ID}`), 'og:image'), `${SITE}/share/rocket-rose.png`)
  api({ [`/api/courses/${ID}`]: { title: 'X', description: 'x', thumbnailLink: '/api/uploads/courses/a.webp' } })
  assert.equal(tag(await visit(`/courses/${ID}`), 'og:image'), `${SITE}/api/uploads/courses/a.webp`)
})

test('a shared certificate says who finished what', async () => {
  api({ [`/api/course-certificates/${ID}`]: { studentName: 'Mona <b>', courseTitle: 'Python for Beginners', lessonCount: 59 } })
  const html = await visit(`/certificates/${ID}`)
  assert.equal(tag(html, 'og:title'), 'Mona &#60;b&#62; finished Python for Beginners')
  assert.match(tag(html, 'og:image'), /\/share\/python-/)
  api({})
  assert.equal(tag(await visit(`/certificates/${ID}`), 'og:title'), 'Courses')
})

test('articles, shorts and the About page', async () => {
  api({
    [`/api/articles/${ID}`]: { title: "DON'T USE NOT IN", content: '# Why\n\nIt `fails`.', tags: ['sql'] },
    [`/api/feeds/${ID}`]: { title: 'AND vs OR', youtubeId: 'abcdefghijk', course: { title: 'SQL' } },
    '/api/profile': { name: 'Ryan Mohammed', headline: 'Backend Engineer' },
  })
  const article = await visit(`/articles/${ID}`)
  assert.equal(tag(article, 'og:image'), `${SITE}/share/database-ocean.png`)
  assert.equal(tag(article, 'og:type'), 'article')
  assert.equal(tag(await visit(`/feeds/${ID}`), 'og:image'), 'https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg')
  const about = await visit('/about')
  assert.equal(tag(about, 'og:title'), 'Ryan Mohammed')
  assert.equal(tag(about, 'og:image'), `${SITE}/share/about.png`)
})

test('titles cannot break out of the page', async () => {
  api({ [`/api/courses/${ID}`]: { title: '"><script>alert(1)</script> $& $1', description: '</title><img>', thumbnailLink: null } })
  const html = await visit(`/courses/${ID}`)
  assert.doesNotMatch(html, /<script>alert/)
  assert.doesNotMatch(html, /<img>/)
  assert.match(tag(html, 'og:title'), /\$&#38; \$1$/)
})

test('a missing item or a broken API still gives a normal page', async () => {
  api({})
  assert.equal(tag(await visit(`/courses/${ID}`), 'og:title'), 'Courses')
  api({ [`/api/courses/${ID}`]: new Error('down') })
  assert.equal(tag(await visit(`/courses/${ID}`), 'og:title'), 'Courses')
  assert.equal(tag(await visit('/anything-else'), 'og:image'), `${SITE}/share/home.png`)
})

test('people get the page untouched, without waiting for the API', async () => {
  const calls = api({})
  assert.equal(await visit(`/courses/${ID}`, 'Mozilla/5.0 (iPhone) Safari/604.1'), INDEX)
  assert.deepEqual(calls, [])
})

test('no other site can show a page in a frame', async () => {
  const page = await worker.fetch(new Request(`${SITE}/admin/payments`, { headers: { 'user-agent': 'Mozilla/5.0 Safari/604.1' } }), env)
  assert.equal(page.status, 200)
  assert.equal(page.headers.get('x-frame-options'), 'DENY')
  assert.match(page.headers.get('content-security-policy'), /frame-ancestors 'none'/)
  const same = await worker.fetch(new Request(`${SITE}/about`, { headers: { 'user-agent': 'Safari' } }), { ...env, ASSETS: { fetch: async () => new Response(null, { status: 304 }) } })
  assert.equal(same.status, 304)
})

test('every picture the worker can point to exists', async () => {
  for (const item of Object.keys(ITEMS)) for (const scene of Object.keys(SCENES)) assert.ok(existsSync(new URL(`../public/share/${item}-${scene}.png`, import.meta.url)), `${item}-${scene}`)
  assert.equal(Object.keys(ITEM_SCENE).length, Object.keys(ITEMS).length)
  for (const path of ['/', '/courses', '/articles', '/feeds', '/about']) {
    const page = await describe(path, async () => null)
    assert.ok(existsSync(new URL(`../public${page.image}`, import.meta.url)), page.image)
  }
})

test('summary drops markdown and shortens', () => {
  assert.equal(summary('## Hi\n\n[link](https://x.y) ```code```'), 'Hi link')
  assert.equal(summary('a'.repeat(300)).length, 181)
})

test('video reflections and events', async () => {
  api({
    [`/api/articles/${ID}`]: { title: 'Looking back at my SQL video', content: 'I would start with **joins**.', youtubeId: 'abcdefghijk' },
    [`/api/events/${ID}`]: { title: 'Ask me anything', description: 'Bring questions.', startsAt: '2027-07-01T17:00:00Z' },
  })
  const video = await visit(`/videos/${ID}`)
  assert.equal(tag(video, 'og:title'), 'Looking back at my SQL video')
  assert.equal(tag(video, 'og:image'), 'https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg')
  const event = await visit(`/events/${ID}`)
  assert.match(tag(event, 'og:description'), /^Thursday,? 1 July.* 8:00 pm, Cairo time\. Bring questions\.$/)
  assert.equal(tag(event, 'og:image'), `${SITE}/share/rocket-violet.png`)
})

test('a project of the portfolio', async () => {
  api({ [`/api/projects/${ID}`]: { title: 'Shop', description: 'Sells clothes.', technologies: ['Python'], imagePath: null }, '/api/profile': { name: 'Ryan' } })
  const html = await visit(`/about/projects/${ID}`)
  assert.equal(tag(html, 'og:title'), 'Shop')
  assert.equal(tag(html, 'og:description'), 'Sells clothes.')
  assert.equal(tag(html, 'og:image'), `${SITE}/share/python-lagoon.png`)
  api({ '/api/profile': { name: 'Ryan' } })
  assert.equal(tag(await visit(`/about/projects/${ID}`), 'og:title'), 'Ryan')
})

test('the API gets the real visitor address, and a dead server gives a clear answer', async () => {
  let sent
  globalThis.fetch = async (request) => ((sent = request), Response.json({}))
  await worker.fetch(new Request(`${SITE}/api/courses?x=1`, { headers: { 'CF-Connecting-IP': '41.32.1.9', 'X-Visitor-Address': '6.6.6.6' } }), env)
  assert.equal(sent.url, 'https://api.example/api/courses?x=1')
  assert.equal(sent.headers.get('X-Visitor-Address'), '41.32.1.9')
  globalThis.fetch = async () => { throw new TypeError('connection refused') }
  assert.equal((await worker.fetch(new Request(`${SITE}/api/courses`), env)).status, 502)
})

const file = async (response) => worker.fetch(new Request(`${SITE}/assets/index-abc.js`), { ...env, ASSETS: { fetch: async () => response } })
test('browsers keep the built files, also after asking whether one changed', async () => {
  const fresh = await file(new Response('code', { headers: { 'content-type': 'text/javascript', 'cache-control': 'public, max-age=0, must-revalidate' } }))
  assert.equal(await fresh.text(), 'code')
  assert.match(fresh.headers.get('cache-control'), /immutable/)
  const same = await file(new Response(null, { status: 304 }))
  assert.equal(same.status, 304)
  assert.match(same.headers.get('cache-control'), /immutable/)
})
test('a built file that is gone is never kept, and is not the home page', async () => {
  const gone = await file(new Response(INDEX, { headers: { 'content-type': 'text/html; charset=utf-8' } }))
  assert.equal(gone.status, 404)
  assert.equal(gone.headers.get('cache-control'), 'no-store')
})
